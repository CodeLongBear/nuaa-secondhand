package com.nuaa.secondhand.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.nuaa.secondhand.dto.Result;
import com.nuaa.secondhand.entity.Goods;
import com.nuaa.secondhand.entity.User;
import com.nuaa.secondhand.exception.BusinessException;
import com.nuaa.secondhand.entity.Order;
import com.nuaa.secondhand.mapper.GoodsMapper;
import com.nuaa.secondhand.mapper.OrderMapper;
import com.nuaa.secondhand.mapper.UserMapper;
import com.nuaa.secondhand.service.MessageService;
import com.nuaa.secondhand.service.OrderService;
import com.nuaa.secondhand.utils.RedisConstants;
import com.nuaa.secondhand.utils.UserHolder;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import java.util.concurrent.ThreadLocalRandom;

/** 订单服务：普通下单 + 秒杀（同一事务扣库存和建单） */
@Slf4j
@Service
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order> implements OrderService {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private GoodsMapper goodsMapper;

    @Resource
    private MessageService messageService;

    @Resource
    private UserMapper userMapper;

    @Override
    @Transactional
    public Result createOrder(Long goodsId) {
        return purchase(goodsId, false);
    }

    @Override
    @Transactional
    public Result seckill(Long goodsId) {
        return purchase(goodsId, true);
    }

    private Result purchase(Long goodsId, boolean hot) {
        Long userId = UserHolder.getUserId();
        // 快路径：普通查询预判，售罄/下架直接返回，避免大量请求排队行锁
        Goods snapshot = goodsMapper.selectById(goodsId);
        if (snapshot == null) {
            throw BusinessException.notFound("商品不存在");
        }
        if (Integer.valueOf(2).equals(snapshot.getStatus())) {
            throw BusinessException.conflict("库存不足，已售罄");
        }
        if (!Integer.valueOf(1).equals(snapshot.getStatus())) {
            throw BusinessException.notFound("商品已下架");
        }
        // 慢路径：在售才加行锁串行扣库存（真正的并发竞争点）
        Goods goods = goodsMapper.lockGoods(goodsId);
        if (goods == null) {
            throw BusinessException.notFound("商品不存在");
        }
        if (Integer.valueOf(2).equals(goods.getStatus())) {
            throw BusinessException.conflict("库存不足，已售罄");
        }
        if (!Integer.valueOf(1).equals(goods.getStatus())) {
            throw BusinessException.notFound("商品已下架");
        }
        if (goods.getSellerId().equals(userId)) {
            throw BusinessException.forbidden("不能购买自己的商品");
        }
        if (hot != Integer.valueOf(1).equals(goods.getIsHot())) {
            throw BusinessException.conflict(hot ? "该商品不支持抢购" : "热门商品请使用抢购入口");
        }
        if (hot && query().eq("goods_id", goodsId).eq("buyer_id", userId).ne("status", 4).exists()) {
            throw BusinessException.conflict("请勿重复抢购");
        }
        if (goodsMapper.deductStock(goodsId) != 1) {
            throw BusinessException.conflict("库存不足");
        }
        // 奖励金抵扣：抵扣额不超过奖励金余额与商品价格
        int discount = applyReward(userId, goods.getPrice());
        Order order = insertOrder(goods, userId, goods.getPrice().subtract(BigDecimal.valueOf(discount)), discount);
        afterCommit(goodsId, order);
        return Result.ok(order.getId());
    }

    /** 使用奖励金抵扣，返回抵扣金额并扣减用户奖励金 */
    private int applyReward(Long userId, BigDecimal price) {
        // 虚拟用户（并发演示用，id >= 100000）无奖励金，跳过数据库查询，提升演示性能
        if (userId != null && userId >= 100000) {
            return 0;
        }
        User user = userMapper.selectById(userId);
        if (user == null || user.getReward() == null || user.getReward() <= 0) {
            return 0;
        }
        int reward = user.getReward();
        int discount = Math.min(reward, price.intValue());
        if (discount > 0) {
            user.setReward(reward - discount);
            userMapper.updateById(user);
        }
        return discount;
    }

    private Order insertOrder(Goods goods, Long userId, BigDecimal payPrice, int rewardDiscount) {
        Order order = new Order();
        order.setOrderNo(generateOrderNo());
        order.setGoodsId(goods.getId());
        order.setBuyerId(userId);
        order.setSellerId(goods.getSellerId());
        order.setPrice(payPrice);
        order.setRewardDiscount(rewardDiscount);
        order.setStatus(1);
        order.setCreateTime(LocalDateTime.now());
        order.setUpdateTime(LocalDateTime.now());
        if (!save(order)) {
            throw new IllegalStateException("创建订单失败");
        }
        return order;
    }

    private void afterCommit(Long goodsId, Order order) {
        if (order != null) {
            messageService.notify(order.getBuyerId(), order.getSellerId(), 1, "有用户下单了你的商品", goodsId);
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    stringRedisTemplate.delete(RedisConstants.CACHE_GOODS_KEY + goodsId);
                } catch (RuntimeException ex) {
                    log.warn("商品缓存失效失败 goodsId={}", goodsId, ex);
                }
            }
        });
    }

    @Override
    public Result myOrders(boolean selling, int page, int size) {
        Long userId = UserHolder.getUserId();
        page = Math.max(1, page);
        size = Math.min(50, Math.max(1, size));
        Page<Order> p = new Page<>(page, size);
        page(p, new QueryWrapper<Order>()
                .eq(selling ? "seller_id" : "buyer_id", userId)
                .orderByDesc("create_time").orderByDesc("id"));
        List<Order> orders = p.getRecords();
        if (!orders.isEmpty()) {
            var ids = orders.stream().map(Order::getGoodsId).collect(Collectors.toSet());
            var titles = goodsMapper.selectList(new QueryWrapper<Goods>()
                    .select("id", "title").in("id", ids)).stream()
                    .collect(Collectors.toMap(Goods::getId, Goods::getTitle));
            orders.forEach(o -> o.setGoodsTitle(titles.getOrDefault(o.getGoodsId(), "商品#" + o.getGoodsId())));
        }
        return Result.ok(orders, p.getTotal());
    }

    @Override
    @Transactional
    public Result updateStatus(Long orderId, Integer status) {
        Long userId = UserHolder.getUserId();
        Order order = getById(orderId);
        if (order == null) {
            throw BusinessException.notFound("订单不存在");
        }
        boolean isBuyer = order.getBuyerId().equals(userId);
        boolean isSeller = order.getSellerId().equals(userId);
        if (!isBuyer && !isSeller) {
            throw BusinessException.forbidden("无权操作该订单");
        }

        int current = order.getStatus();
        // 终态不可再改
        if (current == 3 || current == 4) {
            throw BusinessException.conflict("订单已结束，无法再修改状态");
        }

        // 状态机：1已拍 → 2面交中(卖家发货) / 4已取消；2面交中 → 3已完成(买家收货)
        if (current == 1 && status == 2) {
            if (!isSeller) {
                throw BusinessException.forbidden("仅卖家可确认发货");
            }
        } else if (current == 2 && status == 3) {
            if (!isBuyer) {
                throw BusinessException.forbidden("仅买家可确认收货");
            }
        } else if (current != 1 || status != 4) {
            throw BusinessException.conflict("非法的状态流转");
        }
        if (baseMapper.transition(orderId, current, status) != 1) {
            throw BusinessException.conflict("订单状态已变更，请刷新后重试");
        }
        if (status == 4) {
            if (goodsMapper.addStock(order.getGoodsId()) != 1) {
                throw new IllegalStateException("商品不存在，取消已回滚");
            }
            // 退回本单抵扣的奖励金
            if (order.getRewardDiscount() != null && order.getRewardDiscount() > 0) {
                User buyer = userMapper.selectById(order.getBuyerId());
                if (buyer != null) {
                    int cur = buyer.getReward() == null ? 0 : buyer.getReward();
                    buyer.setReward(cur + order.getRewardDiscount());
                    userMapper.updateById(buyer);
                }
            }
            afterCommit(order.getGoodsId(), null);
        }
        return Result.ok();
    }

    // 兼容升级前已扣库存、仍在队列中的消息。新订单不再投递到此队列。
    @Override
    @Transactional
    public void createOrderAsync(Long goodsId, Long userId) {
        Goods goods = goodsMapper.lockGoods(goodsId);
        if (goods != null && !query().eq("goods_id", goodsId).eq("buyer_id", userId).ne("status", 4).exists()) {
            afterCommit(goodsId, insertOrder(goods, userId, goods.getPrice(), 0));
        }
    }

    private String generateOrderNo() {
        return System.currentTimeMillis() + "" + ThreadLocalRandom.current().nextInt(1000, 9999);
    }
}
