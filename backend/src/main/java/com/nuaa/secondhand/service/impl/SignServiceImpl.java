package com.nuaa.secondhand.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.nuaa.secondhand.dto.Result;
import com.nuaa.secondhand.entity.Sign;
import com.nuaa.secondhand.entity.User;
import com.nuaa.secondhand.mapper.SignMapper;
import com.nuaa.secondhand.mapper.UserMapper;
import com.nuaa.secondhand.service.SignService;
import com.nuaa.secondhand.utils.UserHolder;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** 签到服务：持久化到 MySQL，签到发放奖励金（连续天数对应，封顶 5 元/天） */
@Service
public class SignServiceImpl extends ServiceImpl<SignMapper, Sign> implements SignService {

    @Resource
    private UserMapper userMapper;

    @Override
    public Result sign() {
        Long userId = UserHolder.getUserId();
        LocalDate today = LocalDate.now();
        // 幂等：当天已签到则跳过（不重复奖励）
        long exist = this.count(new LambdaQueryWrapper<Sign>()
                .eq(Sign::getUserId, userId)
                .eq(Sign::getSignDate, today));
        if (exist == 0) {
            Sign sign = new Sign();
            sign.setUserId(userId);
            sign.setSignDate(today);
            sign.setCreateTime(LocalDateTime.now());
            save(sign);
            // 奖励金 = 连续签到天数（封顶 5 元/天），合理不多给
            int streak = calcStreak(userId, today);
            int reward = Math.min(streak, 5);
            User user = userMapper.selectById(userId);
            if (user != null) {
                int cur = user.getReward() == null ? 0 : user.getReward();
                user.setReward(cur + reward);
                userMapper.updateById(user);
            }
            return Result.ok(1);
        }
        // 今日已签到
        return Result.ok(0);
    }

    @Override
    public Result signCount() {
        Long userId = UserHolder.getUserId();
        LocalDate today = LocalDate.now();
        return Result.ok(calcStreak(userId, today));
    }

    /** 从今天往前数连续签到天数 */
    private int calcStreak(Long userId, LocalDate today) {
        List<Sign> signs = this.list(new LambdaQueryWrapper<Sign>()
                .eq(Sign::getUserId, userId)
                .ge(Sign::getSignDate, today.withDayOfMonth(1))
                .le(Sign::getSignDate, today));
        Set<LocalDate> dates = signs.stream().map(Sign::getSignDate).collect(Collectors.toSet());
        int count = 0;
        LocalDate cursor = today;
        while (dates.contains(cursor)) {
            count++;
            cursor = cursor.minusDays(1);
        }
        return count;
    }
}
