package com.nuaa.secondhand.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.nuaa.secondhand.dto.Result;
import com.nuaa.secondhand.entity.Order;
import com.nuaa.secondhand.entity.Review;
import com.nuaa.secondhand.entity.User;
import com.nuaa.secondhand.mapper.OrderMapper;
import com.nuaa.secondhand.mapper.ReviewMapper;
import com.nuaa.secondhand.mapper.UserMapper;
import com.nuaa.secondhand.service.MessageService;
import com.nuaa.secondhand.service.ReviewService;
import com.nuaa.secondhand.utils.UserHolder;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 评价服务：交易完成后互评 + 信誉积分联动 */
@Service
public class ReviewServiceImpl extends ServiceImpl<ReviewMapper, Review> implements ReviewService {

    @Resource
    private OrderMapper orderMapper;

    @Resource
    private UserMapper userMapper;

    @Resource
    private MessageService messageService;

    @Override
    @Transactional
    public Result create(Long orderId, Integer score, String content) {
        Long userId = UserHolder.getUserId();
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            return Result.fail("订单不存在");
        }
        boolean isBuyer = order.getBuyerId().equals(userId);
        boolean isSeller = order.getSellerId().equals(userId);
        if (!isBuyer && !isSeller) {
            return Result.fail("无权评价该订单");
        }
        if (!Integer.valueOf(3).equals(order.getStatus())) {
            return Result.fail("订单完成后才能评价");
        }
        if (score == null || score < 1 || score > 5) {
            return Result.fail("评分需在 1-5 之间");
        }
        // 一人一单一评
        long exist = this.count(new LambdaQueryWrapper<Review>()
                .eq(Review::getOrderId, orderId)
                .eq(Review::getReviewerId, userId));
        if (exist > 0) {
            return Result.fail("已评价过该订单");
        }

        // 被评人为对方
        Long targetUserId = isBuyer ? order.getSellerId() : order.getBuyerId();
        Review review = new Review();
        review.setOrderId(orderId);
        review.setReviewerId(userId);
        review.setTargetUserId(targetUserId);
        review.setScore(score);
        review.setContent(content);
        review.setCreateTime(LocalDateTime.now());
        save(review);

        // 回写信誉积分
        User target = userMapper.selectById(targetUserId);
        if (target != null) {
            int credit = target.getCredit() == null ? 0 : target.getCredit();
            target.setCredit(credit + score);
            userMapper.updateById(target);
        }
        messageService.notify(userId, targetUserId, 4, "你收到一条新评价", null);
        return Result.ok();
    }

    @Override
    public Result listByUser(Long userId, int page, int size) {
        page = Math.max(1, page);
        size = Math.min(50, Math.max(1, size));
        Page<Review> p = this.page(new Page<>(page, size),
                new LambdaQueryWrapper<Review>()
                        .eq(Review::getTargetUserId, userId)
                        .orderByDesc(Review::getCreateTime).orderByDesc(Review::getId));
        List<Review> reviews = p.getRecords();
        List<Map<String, Object>> result = new ArrayList<>();
        if (reviews.isEmpty()) {
            return Result.ok(result, p.getTotal());
        }
        // 批量查询评价人昵称，消除逐条 selectById
        List<Long> reviewerIds = reviews.stream().map(Review::getReviewerId).distinct().collect(Collectors.toList());
        Map<Long, String> nameMap = userMapper.selectBatchIds(reviewerIds).stream()
                .collect(Collectors.toMap(User::getId,
                        u -> u.getNickname() != null ? u.getNickname() : ("用户" + u.getId()),
                        (a, b) -> a));
        for (Review r : reviews) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", r.getId());
            m.put("reviewerId", r.getReviewerId());
            m.put("reviewerName", nameMap.getOrDefault(r.getReviewerId(), "用户" + r.getReviewerId()));
            m.put("score", r.getScore());
            m.put("content", r.getContent());
            m.put("createTime", r.getCreateTime());
            result.add(m);
        }
        return Result.ok(result, p.getTotal());
    }

    @Override
    public Result listByOrder(Long orderId) {
        return Result.ok(this.list(new LambdaQueryWrapper<Review>()
                .eq(Review::getOrderId, orderId)
                .orderByDesc(Review::getCreateTime)));
    }
}
