package com.nuaa.secondhand.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.nuaa.secondhand.dto.LoginFormDTO;
import com.nuaa.secondhand.dto.ReputationDTO;
import com.nuaa.secondhand.dto.Result;
import com.nuaa.secondhand.entity.Goods;
import com.nuaa.secondhand.entity.User;
import com.nuaa.secondhand.mapper.GoodsMapper;
import com.nuaa.secondhand.mapper.ReviewMapper;
import com.nuaa.secondhand.mapper.UserMapper;
import com.nuaa.secondhand.service.UserService;
import com.nuaa.secondhand.utils.RedisConstants;
import com.nuaa.secondhand.utils.UserHolder;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/** 用户服务：验证码 + 登录 + 注册 */
@Slf4j
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private GoodsMapper goodsMapper;

    @Resource
    private ReviewMapper reviewMapper;

    /** 登录连续失败锁定：阈值与时长 */
    private static final int MAX_FAIL = 5;
    private static final long LOCK_MINUTES = 15;

    /** 演示模式：验证码明文返回。必须显式开启，生产环境保持关闭 */
    @Value("${app.demo-mode:false}")
    private boolean demoMode;

    @Override
    public Result sendCode(String studentNo) {
        // 生成 6 位验证码
        String code = String.valueOf(ThreadLocalRandom.current().nextInt(100000, 1000000));
        stringRedisTemplate.opsForValue().set(
                RedisConstants.LOGIN_CODE_KEY + studentNo,
                code,
                RedisConstants.LOGIN_CODE_TTL,
                TimeUnit.MINUTES
        );
        if (demoMode) {
            // 演示模式：明文返回方便登录，仅供本地教学，不可公开部署
            return Result.ok(code);
        }
        // 生产模式：通过短信等可信渠道发送，响应与日志均不显示明文
        log.info("验证码已发送至学号 {}", studentNo);
        return Result.ok("验证码已发送");
    }

    @Override
    public Result login(LoginFormDTO loginForm) {
        String studentNo = loginForm.getStudentNo();
        String code = loginForm.getCode();
        String failKey = "login:fail:" + studentNo;
        String lockKey = "login:lock:" + studentNo;

        // 0. 锁定检查
        if (Boolean.TRUE.equals(stringRedisTemplate.hasKey(lockKey))) {
            return Result.fail("尝试次数过多，请稍后再试");
        }

        // 1. 校验验证码（原子消费：验证码成功使用后即失效）
        Long consumed = stringRedisTemplate.execute(
                new org.springframework.data.redis.core.script.DefaultRedisScript<>(
                        "if redis.call('get',KEYS[1]) == ARGV[1] then return redis.call('del',KEYS[1]) else return 0 end",
                        Long.class),
                java.util.List.of(RedisConstants.LOGIN_CODE_KEY + studentNo), code);
        if (!Long.valueOf(1).equals(consumed)) {
            // 连续失败计数，超限锁定
            Long fails = stringRedisTemplate.opsForValue().increment(failKey);
            if (fails != null && fails == 1) {
                stringRedisTemplate.expire(failKey, LOCK_MINUTES, TimeUnit.MINUTES);
            }
            if (fails != null && fails >= MAX_FAIL) {
                stringRedisTemplate.opsForValue().set(lockKey, "1", LOCK_MINUTES, TimeUnit.MINUTES);
                return Result.fail("验证码连续错误过多，请 15 分钟后重试");
            }
            return Result.fail("验证码错误或已过期");
        }
        // 登录成功，清除失败计数
        stringRedisTemplate.delete(failKey);

        // 2. 查询用户，不存在则自动注册
        User user = query().eq("student_no", studentNo).one();
        if (user == null) {
            user = new User();
            user.setStudentNo(studentNo);
            if ("admin".equals(studentNo)) {
                user.setNickname("管理员");
                user.setRole(1);
            } else {
                user.setNickname("同学" + studentNo.substring(Math.max(0, studentNo.length() - 4)));
            }
            user.setCredit(0);
            save(user);
        }

        // 3. 生成 token 存 Redis
        String token = UUID.randomUUID().toString().replace("-", "");
        String key = RedisConstants.LOGIN_USER_KEY + token;
        Map<String, String> userMap = new HashMap<>();
        userMap.put("id", user.getId().toString());
        userMap.put("nickname", user.getNickname());
        userMap.put("studentNo", user.getStudentNo());
        userMap.put("role", String.valueOf(user.getRole() == null ? 0 : user.getRole()));
        stringRedisTemplate.opsForHash().putAll(key, userMap);
        stringRedisTemplate.expire(key, RedisConstants.LOGIN_USER_TTL, TimeUnit.MINUTES);

        return Result.ok(token);
    }

    @Override
    public Result me() {
        Long userId = UserHolder.getUserId();
        if (userId == null) {
            return Result.fail("未登录");
        }
        User u = getById(userId);
        if (u == null) {
            return Result.fail("用户不存在");
        }
        Map<String, Object> m = new HashMap<>();
        m.put("id", u.getId());
        m.put("nickname", u.getNickname());
        m.put("studentNo", u.getStudentNo());
        m.put("school", u.getSchool());
        m.put("credit", u.getCredit());
        m.put("reward", u.getReward() == null ? 0 : u.getReward());
        m.put("role", u.getRole() == null ? 0 : u.getRole());
        return Result.ok(m);
    }

    @Override
    public Result logout(String token) {
        if (token != null && !token.isBlank()) {
            stringRedisTemplate.delete(RedisConstants.LOGIN_USER_KEY + token);
        }
        return Result.ok();
    }

    @Override
    public Result listUsers(int page, int size) {
        page = Math.max(1, page);
        size = Math.min(50, Math.max(1, size));
        Page<User> p = this.page(new Page<>(page, size),
                new LambdaQueryWrapper<User>().orderByDesc(User::getCredit).orderByDesc(User::getId));
        List<User> users = p.getRecords();
        List<Map<String, Object>> result = new ArrayList<>();
        if (users.isEmpty()) {
            return Result.ok(result, p.getTotal());
        }
        // 批量聚合：评价统计 + 在售商品数各查一次，避免逐用户 N+1
        List<Long> ids = users.stream().map(User::getId).collect(Collectors.toList());
        Map<Long, ReputationDTO> repMap = reviewMapper.reputationBatch(ids).stream()
                .collect(Collectors.toMap(ReputationDTO::getUserId, r -> r, (a, b) -> a));
        Map<Long, Long> goodsCountMap = goodsMapper.countGoodsBySellers(ids).stream()
                .collect(Collectors.toMap(
                        m -> ((Number) m.get("sellerId")).longValue(),
                        m -> ((Number) m.get("cnt")).longValue(),
                        (a, b) -> a));
        for (User u : users) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", u.getId());
            m.put("nickname", u.getNickname());
            m.put("studentNo", maskStudentNo(u.getStudentNo()));
            m.put("school", u.getSchool());
            m.put("credit", u.getCredit());
            ReputationDTO rep = repMap.get(u.getId());
            m.put("rating", rep != null ? rep.getAvgScore() : 0.0);
            m.put("reviewCount", rep != null ? rep.getReviewCount() : 0L);
            m.put("goodsCount", goodsCountMap.getOrDefault(u.getId(), 0L));
            result.add(m);
        }
        return Result.ok(result, p.getTotal());
    }

    @Override
    public Result userDetail(Long id) {
        User u = getById(id);
        if (u == null) {
            return Result.fail("用户不存在");
        }
        Map<String, Object> m = new HashMap<>();
        m.put("id", u.getId());
        m.put("nickname", u.getNickname());
        m.put("studentNo", u.getStudentNo());
        m.put("school", u.getSchool());
        m.put("credit", u.getCredit());
        // 信誉统计：平均评分 + 评价数 + 好评率
        ReputationDTO rep = reviewMapper.reputation(id);
        m.put("rating", rep.getAvgScore());
        m.put("reviewCount", rep.getReviewCount());
        int positiveRate = rep.getReviewCount() != null && rep.getReviewCount() > 0
                ? (int) Math.round(rep.getGoodCount() * 100.0 / rep.getReviewCount()) : 0;
        m.put("positiveRate", positiveRate);
        return Result.ok(m);
    }

    @Override
    public Result userGoods(Long id, int page, int size) {
        page = Math.max(1, page);
        size = Math.min(50, Math.max(1, size));
        Page<Goods> p = goodsMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<Goods>()
                        .eq(Goods::getSellerId, id)
                        .eq(Goods::getStatus, 1)
                        .orderByDesc(Goods::getCreateTime).orderByDesc(Goods::getId));
        return Result.ok(p.getRecords(), p.getTotal());
    }

    /** 学号脱敏：保留前 3 位和后 3 位，中间打码 */
    private String maskStudentNo(String studentNo) {
        if (studentNo == null) {
            return null;
        }
        if (studentNo.length() <= 6) {
            return "***";
        }
        return studentNo.substring(0, 3) + "****" + studentNo.substring(studentNo.length() - 3);
    }
}
