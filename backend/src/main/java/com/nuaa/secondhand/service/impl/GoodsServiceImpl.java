package com.nuaa.secondhand.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nuaa.secondhand.dto.GoodsPublishDTO;
import com.nuaa.secondhand.dto.GoodsUpdateDTO;
import com.nuaa.secondhand.dto.Result;
import com.nuaa.secondhand.entity.Goods;
import com.nuaa.secondhand.exception.BusinessException;
import com.nuaa.secondhand.mapper.GoodsMapper;
import com.nuaa.secondhand.service.FeedPushService;
import com.nuaa.secondhand.service.GoodsService;
import com.nuaa.secondhand.utils.RedisConstants;
import com.nuaa.secondhand.utils.SimpleRedisLock;
import com.nuaa.secondhand.utils.UserHolder;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.geo.Circle;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.Metrics;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.geo.GeoResult;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 商品服务。详情页缓存解决三大问题：
 * 缓存穿透（空值缓存）、缓存击穿（互斥锁重建）、缓存雪崩（TTL 随机）。
 * 另含：附近商品（GeoHash）、UV 统计（HyperLogLog）、Feed 推送。
 */
@Slf4j
@Service
public class GoodsServiceImpl extends ServiceImpl<GoodsMapper, Goods> implements GoodsService {

    private static final String GEO_KEY = "geo:goods";
    private static final String FANS_KEY = "fans:";

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private ObjectMapper objectMapper;

    @Resource
    private FeedPushService feedPushService;

    @Override
    public Result detail(Long id) {
        String key = RedisConstants.CACHE_GOODS_KEY + id;
        String json = stringRedisTemplate.opsForValue().get(key);

        // 1. 缓存命中（含空值缓存 "NULL"）
        if (json != null) {
            if ("NULL".equals(json)) {
                return Result.fail("商品不存在或已下架");
            }
            try {
                recordUv(id);
                return Result.ok(objectMapper.readValue(json, Goods.class));
            } catch (Exception e) {
                log.warn("缓存反序列化失败，重建缓存：{}", e.getMessage());
            }
        }

        // 2. 缓存未命中，互斥锁重建（防击穿）
        String lockKey = RedisConstants.LOCK_KEY + key;
        SimpleRedisLock lock = new SimpleRedisLock(stringRedisTemplate, lockKey);
        boolean locked = false;
        try {
            locked = lock.tryLock(10);
            if (!locked) {
                Thread.sleep(50);
                return detail(id);
            }
            json = stringRedisTemplate.opsForValue().get(key);
            if (json != null) {
                if ("NULL".equals(json)) {
                    return Result.fail("商品不存在或已下架");
                }
                recordUv(id);
                return Result.ok(objectMapper.readValue(json, Goods.class));
            }

            // 3. 查数据库
            Goods goods = baseMapper.selectById(id);
            if (goods == null) {
                stringRedisTemplate.opsForValue().set(key, "NULL", RedisConstants.CACHE_NULL_TTL, TimeUnit.MINUTES);
                return Result.fail("商品不存在或已下架");
            }

            // 4. 写缓存，TTL 加随机值（防雪崩）
            stringRedisTemplate.opsForValue().set(
                    key,
                    objectMapper.writeValueAsString(goods),
                    RedisConstants.CACHE_GOODS_TTL + ThreadLocalRandom.current().nextInt(10),
                    TimeUnit.MINUTES
            );
            recordUv(id);
            return Result.ok(goods);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            if (locked) {
                lock.unlock();
            }
        }
    }

    @Override
    public Result pageList(int page, int size, String category, String keyword, String sort,
                           BigDecimal priceMin, BigDecimal priceMax, String condition) {
        Page<Goods> p = new Page<>(page, size);
        LambdaQueryWrapper<Goods> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Goods::getStatus, 1);
        if (StringUtils.hasText(category)) {
            wrapper.eq(Goods::getCategory, category);
        }
        if (StringUtils.hasText(condition)) {
            wrapper.eq(Goods::getConditionDesc, condition);
        }
        if (priceMin != null) {
            wrapper.ge(Goods::getPrice, priceMin);
        }
        if (priceMax != null) {
            wrapper.le(Goods::getPrice, priceMax);
        }
        if (StringUtils.hasText(keyword)) {
            // 记录搜索历史 + 热门搜索词
            Long userId = UserHolder.getUserId();
            if (userId != null) {
                stringRedisTemplate.opsForZSet().add(
                        RedisConstants.SEARCH_HISTORY_KEY + userId, keyword, System.currentTimeMillis());
            }
            stringRedisTemplate.opsForZSet().incrementScore(RedisConstants.SEARCH_HOT_KEY, keyword, 1);
            wrapper.and(w -> w.like(Goods::getTitle, keyword).or().like(Goods::getDescription, keyword));
        }
        if ("price".equals(sort)) {
            wrapper.orderByAsc(Goods::getPrice);
        } else if ("price_desc".equals(sort)) {
            wrapper.orderByDesc(Goods::getPrice);
        } else {
            wrapper.orderByDesc(Goods::getCreateTime);
        }
        page(p, wrapper);
        return Result.ok(p.getRecords(), p.getTotal());
    }

    @Override
    public Result publish(GoodsPublishDTO dto) {
        Long userId = UserHolder.getUserId();
        if (userId == null) {
            return Result.fail("未登录");
        }
        // 图片数量校验：images 为逗号分隔的 URL，最多 9 张
        if (dto.getImages() != null) {
            String[] urls = dto.getImages().split(",");
            long nonEmpty = java.util.Arrays.stream(urls).map(String::trim).filter(s -> !s.isEmpty()).count();
            if (nonEmpty > 9) {
                return Result.fail("最多上传 9 张图片");
            }
        }
        Goods goods = new Goods();
        goods.setTitle(dto.getTitle());
        goods.setDescription(dto.getDescription());
        goods.setCategory(dto.getCategory());
        goods.setPrice(dto.getPrice());
        goods.setImages(dto.getImages());
        goods.setLocation(dto.getLocation());
        goods.setLongitude(dto.getLongitude());
        goods.setLatitude(dto.getLatitude());
        goods.setConditionDesc(dto.getConditionDesc());
        goods.setStock(dto.getStock() == null ? 1 : dto.getStock());
        goods.setIsHot(dto.getIsHot() == null ? 0 : dto.getIsHot());
        // 服务端字段：卖家取自登录态，状态/浏览量/删除标记由服务端固定
        goods.setSellerId(userId);
        goods.setStatus(1);
        goods.setViewCount(0);
        goods.setDeleted(0);
        goods.setCreateTime(LocalDateTime.now());
        goods.setUpdateTime(LocalDateTime.now());
        save(goods);

        // 地理位置索引（附近商品）
        if (goods.getLongitude() != null && goods.getLatitude() != null) {
            stringRedisTemplate.opsForGeo().add(
                    GEO_KEY, new Point(goods.getLongitude(), goods.getLatitude()), goods.getId().toString());
        }

        // Feed 推送给粉丝（推模式，异步线程池执行）
        feedPushService.pushToFans(userId, goods.getId());
        return Result.ok(goods.getId());
    }

    @Override
    public Result updateGoods(GoodsUpdateDTO dto) {
        Long userId = UserHolder.getUserId();
        Goods db = baseMapper.selectById(dto.getId());
        if (db == null || !db.getSellerId().equals(userId)) {
            return Result.fail("无权操作该商品");
        }
        // 只映射允许修改的字段，库存/上下架/热门标记/卖家/浏览量/删除标记均不受普通编辑影响
        Goods changes = new Goods();
        changes.setId(db.getId());
        changes.setTitle(dto.getTitle());
        changes.setDescription(dto.getDescription());
        changes.setCategory(dto.getCategory());
        changes.setPrice(dto.getPrice());
        changes.setImages(dto.getImages());
        changes.setLocation(dto.getLocation());
        changes.setLongitude(dto.getLongitude());
        changes.setLatitude(dto.getLatitude());
        changes.setConditionDesc(dto.getConditionDesc());
        changes.setUpdateTime(LocalDateTime.now());
        if (!updateById(changes)) return Result.fail("商品已变更，请刷新后重试");
        // 同步 GEO：位置变更后更新附近商品索引
        syncGeo(changes);
        stringRedisTemplate.delete(RedisConstants.CACHE_GOODS_KEY + dto.getId());
        return Result.ok();
    }

    @Override
    public Result deleteGoods(Long id) {
        Long userId = UserHolder.getUserId();
        Goods db = baseMapper.selectById(id);
        if (db == null || !db.getSellerId().equals(userId)) {
            return Result.fail("无权操作该商品");
        }
        removeById(id);
        // 下架/删除后从附近商品索引移除
        stringRedisTemplate.opsForGeo().remove(GEO_KEY, id.toString());
        stringRedisTemplate.delete(RedisConstants.CACHE_GOODS_KEY + id);
        return Result.ok();
    }

    @Override
    public Result offlineGoods(Long id) {
        Long userId = UserHolder.getUserId();
        Goods db = baseMapper.selectById(id);
        if (db == null || !db.getSellerId().equals(userId)) {
            throw BusinessException.forbidden("无权操作该商品");
        }
        if (!Integer.valueOf(1).equals(db.getStatus())) {
            throw BusinessException.conflict("商品不在售，无法下架");
        }
        // 下架：保留商品信息，仅将状态改为下架
        db.setStatus(3);
        db.setUpdateTime(LocalDateTime.now());
        updateById(db);
        stringRedisTemplate.opsForGeo().remove(GEO_KEY, id.toString());
        stringRedisTemplate.delete(RedisConstants.CACHE_GOODS_KEY + id);
        return Result.ok();
    }

    @Override
    public Result myGoods() {
        Long userId = UserHolder.getUserId();
        if (userId == null) {
            return Result.ok(List.of());
        }
        List<Goods> goods = list(new LambdaQueryWrapper<Goods>()
                .eq(Goods::getSellerId, userId)
                .orderByDesc(Goods::getCreateTime).orderByDesc(Goods::getId));
        return Result.ok(goods);
    }

    @Override
    public Result hotList() {
        LambdaQueryWrapper<Goods> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Goods::getIsHot, 1).eq(Goods::getStatus, 1).orderByDesc(Goods::getCreateTime);
        return Result.ok(list(wrapper));
    }

    @Override
    public Result nearby(Double longitude, Double latitude, Double radius, int page, int size) {
        page = Math.max(1, page);
        size = Math.min(50, Math.max(1, size));
        // 懒加载：GEO 为空时从数据库同步有经纬度的在售商品（兼容直接 INSERT 的测试数据）
        Long geoSize = stringRedisTemplate.opsForZSet().zCard(GEO_KEY);
        if (geoSize == null || geoSize == 0) {
            loadGeoFromDb();
        }
        Circle circle = new Circle(new Point(longitude, latitude), new Distance(radius, Metrics.KILOMETERS));
        GeoResults<RedisGeoCommands.GeoLocation<String>> results =
                stringRedisTemplate.opsForGeo().radius(GEO_KEY, circle);
        // 收集 Geo 结果里的商品 id（按距离从近到远）
        List<Long> ids = new ArrayList<>();
        if (results != null) {
            for (GeoResult<RedisGeoCommands.GeoLocation<String>> r : results) {
                ids.add(Long.valueOf(r.getContent().getName()));
            }
        }
        if (ids.isEmpty()) {
            return Result.ok(List.of(), 0L);
        }
        // 一次 IN 批量查询，再按 Geo 距离顺序重排（消除逐条 selectById）
        Map<Long, Goods> goodsById = baseMapper.selectBatchIds(ids).stream()
                .filter(g -> Integer.valueOf(1).equals(g.getStatus()))
                .collect(Collectors.toMap(Goods::getId, g -> g, (a, b) -> a));
        List<Goods> goodsList = new ArrayList<>();
        for (Long id : ids) {
            Goods goods = goodsById.get(id);
            if (goods != null) {
                goodsList.add(goods);
            }
        }
        // Geo 结果按距离排序，做内存分页
        int total = goodsList.size();
        int from = (page - 1) * size;
        int to = Math.min(from + size, total);
        List<Goods> pageList = from < total ? goodsList.subList(from, to) : List.of();
        return Result.ok(pageList, (long) total);
    }

    /** 从数据库同步有经纬度的在售商品到 GEO（附近商品索引） */
    private void loadGeoFromDb() {
        List<Goods> all = list(new LambdaQueryWrapper<Goods>().eq(Goods::getStatus, 1));
        for (Goods g : all) {
            if (g.getLongitude() != null && g.getLatitude() != null) {
                stringRedisTemplate.opsForGeo().add(
                        GEO_KEY, new Point(g.getLongitude(), g.getLatitude()), g.getId().toString());
            }
        }
    }

    /** 单个商品位置同步：先删旧坐标，有经纬度再写入（幂等） */
    private void syncGeo(Goods goods) {
        stringRedisTemplate.opsForGeo().remove(GEO_KEY, goods.getId().toString());
        if (goods.getLongitude() != null && goods.getLatitude() != null) {
            stringRedisTemplate.opsForGeo().add(
                    GEO_KEY, new Point(goods.getLongitude(), goods.getLatitude()), goods.getId().toString());
        }
    }

    /** 对账：清空 GEO 后以 MySQL 为依据全量重建（幂等，重复执行不多不少） */
    @Override
    public Result reconcileGeo() {
        stringRedisTemplate.delete(GEO_KEY);
        loadGeoFromDb();
        Long count = stringRedisTemplate.opsForZSet().zCard(GEO_KEY);
        return Result.ok(count == null ? 0 : count);
    }

    @Override
    public Result uvCount(Long id) {
        Long uv = stringRedisTemplate.opsForHyperLogLog().size(RedisConstants.GOODS_UV_KEY + id);
        return Result.ok(uv);
    }

    @Override
    public Result searchHistory() {
        Long userId = UserHolder.getUserId();
        if (userId == null) {
            return Result.ok(List.of());
        }
        Set<String> history = stringRedisTemplate.opsForZSet().reverseRange(
                RedisConstants.SEARCH_HISTORY_KEY + userId, 0, 9);
        return Result.ok(history == null ? List.of() : new ArrayList<>(history));
    }

    @Override
    public Result searchHot() {
        Set<String> hot = stringRedisTemplate.opsForZSet().reverseRange(RedisConstants.SEARCH_HOT_KEY, 0, 9);
        return Result.ok(hot == null ? List.of() : new ArrayList<>(hot));
    }

    /** 记录 UV（HyperLogLog） */
    private void recordUv(Long goodsId) {
        Long userId = UserHolder.getUserId();
        if (userId != null) {
            stringRedisTemplate.opsForHyperLogLog().add(RedisConstants.GOODS_UV_KEY + goodsId, userId.toString());
        }
    }
}
