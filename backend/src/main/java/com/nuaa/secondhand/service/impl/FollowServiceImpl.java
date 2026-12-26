package com.nuaa.secondhand.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.nuaa.secondhand.dto.Result;
import com.nuaa.secondhand.entity.Follow;
import com.nuaa.secondhand.entity.Goods;
import com.nuaa.secondhand.mapper.FollowMapper;
import com.nuaa.secondhand.mapper.GoodsMapper;
import com.nuaa.secondhand.service.FollowService;
import com.nuaa.secondhand.service.MessageService;
import com.nuaa.secondhand.utils.RedisConstants;
import com.nuaa.secondhand.utils.UserHolder;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 关注服务：关注/粉丝/共同关注 + Feed 流（推模式） */
@Slf4j
@Service
public class FollowServiceImpl extends ServiceImpl<FollowMapper, Follow> implements FollowService {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private GoodsMapper goodsMapper;

    @Resource
    private MessageService messageService;

    @Override
    public Result follow(Long followUserId, Boolean isFollow) {
        Long userId = UserHolder.getUserId();
        if (Boolean.TRUE.equals(isFollow)) {
            // 落库（幂等：已存在则跳过，避免唯一键冲突）
            long exist = this.count(new LambdaQueryWrapper<Follow>()
                    .eq(Follow::getUserId, userId)
                    .eq(Follow::getFollowUserId, followUserId));
            if (exist == 0) {
                Follow follow = new Follow();
                follow.setUserId(userId);
                follow.setFollowUserId(followUserId);
                follow.setCreateTime(LocalDateTime.now());
                save(follow);
            }
            messageService.notify(userId, followUserId, 3, "有用户关注了你", null);
        } else {
            remove(new LambdaQueryWrapper<Follow>()
                    .eq(Follow::getUserId, userId)
                    .eq(Follow::getFollowUserId, followUserId));
        }
        return Result.ok();
    }

    @Override
    public Result isFollow(Long followUserId) {
        Long userId = UserHolder.getUserId();
        long exist = this.count(new LambdaQueryWrapper<Follow>()
                .eq(Follow::getUserId, userId)
                .eq(Follow::getFollowUserId, followUserId));
        return Result.ok(exist > 0);
    }

    @Override
    public Result commonFollow(Long otherId) {
        Long userId = UserHolder.getUserId();
        List<Long> mine = this.list(new LambdaQueryWrapper<Follow>()
                .eq(Follow::getUserId, userId))
                .stream().map(Follow::getFollowUserId).toList();
        List<Long> others = this.list(new LambdaQueryWrapper<Follow>()
                .eq(Follow::getUserId, otherId))
                .stream().map(Follow::getFollowUserId).toList();
        Set<Long> common = new HashSet<>(mine);
        common.retainAll(others);
        return Result.ok(common);
    }

    @Override
    public Result feed() {
        Long userId = UserHolder.getUserId();
        Set<String> goodsIds = stringRedisTemplate.opsForZSet().reverseRange(
                RedisConstants.FEED_KEY + userId, 0, 19);
        List<Goods> goodsList = new ArrayList<>();
        if (goodsIds != null) {
            for (String id : goodsIds) {
                Goods goods = goodsMapper.selectById(Long.valueOf(id));
                if (goods != null && Integer.valueOf(1).equals(goods.getStatus())) {
                    goodsList.add(goods);
                }
            }
        }
        return Result.ok(goodsList);
    }

    @Override
    public Result myFollows() {
        Long userId = UserHolder.getUserId();
        List<Long> ids = this.list(new LambdaQueryWrapper<Follow>()
                .eq(Follow::getUserId, userId))
                .stream().map(Follow::getFollowUserId).toList();
        return Result.ok(ids);
    }
}
