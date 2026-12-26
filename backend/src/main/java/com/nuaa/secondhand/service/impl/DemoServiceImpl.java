package com.nuaa.secondhand.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nuaa.secondhand.dto.Result;
import com.nuaa.secondhand.entity.DemoRecord;
import com.nuaa.secondhand.entity.Goods;
import com.nuaa.secondhand.entity.Order;
import com.nuaa.secondhand.exception.BusinessException;
import com.nuaa.secondhand.mapper.DemoRecordMapper;
import com.nuaa.secondhand.mapper.GoodsMapper;
import com.nuaa.secondhand.mapper.OrderMapper;
import com.nuaa.secondhand.service.DemoService;
import com.nuaa.secondhand.service.OrderService;
import com.nuaa.secondhand.utils.UserHolder;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/** 并发演示服务：用线程池模拟多个虚拟用户同时抢购，直观展示超卖防护效果，并持久化演示记录 */
@Service
public class DemoServiceImpl implements DemoService {

    /** 线程池固定大小，支持万级人数但不会开上万线程 */
    private static final int MAX_THREADS = 400;

    @Resource
    private OrderService orderService;

    @Resource
    private GoodsMapper goodsMapper;

    @Resource
    private DemoRecordMapper demoRecordMapper;

    @Resource
    private ObjectMapper objectMapper;

    @Resource
    private OrderMapper orderMapper;

    @Override
    public Result concurrent(Long goodsId, int count) {
        Goods goods = goodsMapper.selectById(goodsId);
        if (goods == null) {
            throw BusinessException.notFound("商品不存在");
        }
        int stockBefore = goods.getStock() == null ? 0 : goods.getStock();
        // 热门商品走秒杀，普通商品走普通下单
        boolean hot = Integer.valueOf(1).equals(goods.getIsHot());

        ExecutorService pool = Executors.newFixedThreadPool(Math.min(count, MAX_THREADS));
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(count);
        AtomicInteger success = new AtomicInteger();
        Map<String, AtomicInteger> failReasons = new ConcurrentHashMap<>();

        for (int i = 0; i < count; i++) {
            final long uid = 100000L + i; // 虚拟用户，避免与真实用户冲突
            pool.submit(() -> {
                try {
                    start.await();
                    UserHolder.saveUser(Map.of("id", uid));
                    Result r = hot ? orderService.seckill(goodsId) : orderService.createOrder(goodsId);
                    if (Boolean.TRUE.equals(r.getSuccess())) {
                        success.incrementAndGet();
                    } else {
                        record(failReasons, r.getErrorMsg());
                    }
                } catch (BusinessException e) {
                    record(failReasons, e.getMessage());
                } catch (Exception e) {
                    record(failReasons, "系统异常");
                } finally {
                    UserHolder.removeUser();
                    done.countDown();
                }
            });
        }
        start.countDown();
        try {
            done.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            pool.shutdown();
        }

        Map<String, Integer> reasons = new HashMap<>();
        failReasons.forEach((k, v) -> reasons.put(k, v.get()));
        Goods after = goodsMapper.selectById(goodsId);
        int stockAfter = after == null ? 0 : (after.getStock() == null ? 0 : after.getStock());
        // 数据库铁证：实际生成订单数（虚拟用户对该商品落库的订单），证明没有超卖
        long actualOrders = orderMapper.selectCount(new LambdaQueryWrapper<Order>()
                .eq(Order::getGoodsId, goodsId)
                .ge(Order::getBuyerId, 100000L));

        Map<String, Object> data = new HashMap<>();
        data.put("total", count);
        data.put("success", success.get());
        data.put("fail", count - success.get());
        data.put("failReasons", reasons);
        data.put("stockBefore", stockBefore);
        data.put("stockAfter", stockAfter);
        data.put("actualOrders", actualOrders);

        // 持久化演示记录
        try {
            DemoRecord rec = new DemoRecord();
            rec.setGoodsId(goodsId);
            rec.setGoodsTitle(goods.getTitle());
            rec.setCount(count);
            rec.setSuccess(success.get());
            rec.setFail(count - success.get());
            rec.setStockBefore(stockBefore);
            rec.setStockAfter(stockAfter);
            rec.setFailReasons(objectMapper.writeValueAsString(reasons));
            rec.setCreateTime(LocalDateTime.now());
            demoRecordMapper.insert(rec);
            data.put("recordId", rec.getId());
        } catch (Exception e) {
            // 记录失败不影响演示结果
        }
        return Result.ok(data);
    }

    @Override
    public Result restoreStock(Long goodsId, int stock) {
        Goods goods = goodsMapper.selectById(goodsId);
        if (goods == null) {
            throw BusinessException.notFound("商品不存在");
        }
        goods.setStock(stock);
        goods.setStatus(1); // 恢复在售
        goodsMapper.updateById(goods);
        return Result.ok();
    }

    @Override
    public Result listRecords() {
        List<DemoRecord> records = demoRecordMapper.selectList(
                new LambdaQueryWrapper<DemoRecord>().orderByDesc(DemoRecord::getCreateTime));
        return Result.ok(records);
    }

    @Override
    public Result deleteRecord(Long id) {
        demoRecordMapper.deleteById(id);
        return Result.ok();
    }

    @Override
    public Result listOrders(Long goodsId) {
        List<Order> orders = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .eq(Order::getGoodsId, goodsId)
                .ge(Order::getBuyerId, 100000L)
                .orderByAsc(Order::getId));
        return Result.ok(orders);
    }

    private void record(Map<String, AtomicInteger> map, String reason) {
        String key = reason == null || reason.isBlank() ? "失败" : reason;
        map.computeIfAbsent(key, k -> new AtomicInteger()).incrementAndGet();
    }
}
