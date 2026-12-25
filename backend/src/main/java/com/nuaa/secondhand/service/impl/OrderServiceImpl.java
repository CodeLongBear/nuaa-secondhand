package com.nuaa.secondhand.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.nuaa.secondhand.dto.Result;
import com.nuaa.secondhand.entity.Goods;
import com.nuaa.secondhand.entity.Order;
import com.nuaa.secondhand.mapper.GoodsMapper;
import com.nuaa.secondhand.mapper.OrderMapper;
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
        // 同一商品串行校验，取消后允许重新抢购。
        Goods goods = goodsMapper.lockGoods(goodsId);
        if (goods == null || !Integer.valueOf(1).equals(goods.getStatus())) {
            return Result.fail("商品不存在或已下架");
        }
        if (goods.getSellerId().equals(userId)) {
            return Result.fail("不能购买自己的商品");
        }
        if (hot != Integer.valueOf(1).equals(goods.getIsHot())) {
            return Result.fail(hot ? "该商品不支持抢购" : "热门商品请使用抢购入口");
        }
        if (hot && query().eq("goods_id", goodsId).eq("buyer_id", userId).ne("status", 4).exists()) {
            return Result.fail("请勿重复抢购");
        }
        if (goodsMapper.deductStock(goodsId) != 1) {
            return Result.fail("库存不足");
        }
        Order order = insertOrder(goods, userId);
        afterCommit(goodsId, order);
        return Result.ok(order.getId());
    }

    private Order insertOrder(Goods goods, Long userId) {
        Order order = new Order();
        order.setOrderNo(generateOrderNo());
        order.setGoodsId(goods.getId());
        order.setBuyerId(userId);
        order.setSellerId(goods.getSellerId());
        order.setPrice(goods.getPrice());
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
    public Result myOrders(boolean selling) {
        Long userId = UserHolder.getUserId();
        List<Order> orders = query().eq(selling ? "seller_id" : "buyer_id", userId)
                .orderByDesc("create_time", "id").list();
        if (!orders.isEmpty()) {
            var ids = orders.stream().map(Order::getGoodsId).collect(Collectors.toSet());
            var titles = goodsMapper.selectList(new QueryWrapper<Goods>()
                    .select("id", "title").in("id", ids)).stream()
                    .collect(Collectors.toMap(Goods::getId, Goods::getTitle));
            orders.forEach(o -> o.setGoodsTitle(titles.getOrDefault(o.getGoodsId(), "商品#" + o.getGoodsId())));
        }
        return Result.ok(orders);
    }

    @Override
    @Transactional
    public Result updateStatus(Long orderId, Integer status) {
        Long userId = UserHolder.getUserId();
        Order order = getById(orderId);
        if (order == null) {
            return Result.fail("订单不存在");
        }
        boolean isBuyer = order.getBuyerId().equals(userId);
        boolean isSeller = order.getSellerId().equals(userId);
        if (!isBuyer && !isSeller) {
            return Result.fail("无权操作该订单");
        }

        int current = order.getStatus();
        // 终态不可再改
        if (current == 3 || current == 4) {
            return Result.fail("订单已结束，无法再修改状态");
        }

        // 状态机：1已拍 → 2面交中(卖家发货) / 4已取消；2面交中 → 3已完成(买家收货)
        if (current == 1 && status == 2) {
            if (!isSeller) {
                return Result.fail("仅卖家可确认发货");
            }
        } else if (current == 2 && status == 3) {
            if (!isBuyer) {
                return Result.fail("仅买家可确认收货");
            }
        } else if (current != 1 || status != 4) {
            return Result.fail("非法的状态流转");
        }
        if (baseMapper.transition(orderId, current, status) != 1) {
            return Result.fail("订单状态已变更，请刷新后重试");
        }
        if (status == 4) {
            if (goodsMapper.addStock(order.getGoodsId()) != 1) {
                throw new IllegalStateException("商品不存在，取消已回滚");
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
            afterCommit(goodsId, insertOrder(goods, userId));
        }
    }

    private String generateOrderNo() {
        return System.currentTimeMillis() + "" + ThreadLocalRandom.current().nextInt(1000, 9999);
    }
}
