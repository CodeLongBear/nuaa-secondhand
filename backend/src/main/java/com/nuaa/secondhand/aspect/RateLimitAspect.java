package com.nuaa.secondhand.aspect;

import com.nuaa.secondhand.annotation.RateLimit;
import com.nuaa.secondhand.exception.RateLimitException;
import com.nuaa.secondhand.utils.UserHolder;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Collections;

/**
 * 接口限流切面：基于 Redis 固定窗口计数（Lua 原子 INCR + EXPIRE）。
 * 命中上限后抛 RateLimitException，由全局异常处理器转成统一失败响应。
 */
@Aspect
@Component
public class RateLimitAspect {

    /** Lua：原子计数，首次写入时设置过期时间 */
    private static final DefaultRedisScript<Long> RATE_LIMIT_SCRIPT = new DefaultRedisScript<>(
            "local count = redis.call('incr', KEYS[1])\n" +
            "if count == 1 then\n" +
            "  redis.call('expire', KEYS[1], ARGV[1])\n" +
            "end\n" +
            "return count",
            Long.class
    );

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Around("@annotation(rateLimit)")
    public Object around(ProceedingJoinPoint pjp, RateLimit rateLimit) throws Throwable {
        String key = buildKey(pjp);
        Long count = stringRedisTemplate.execute(
                RATE_LIMIT_SCRIPT,
                Collections.singletonList(key),
                String.valueOf(rateLimit.seconds())
        );
        if (count != null && count > rateLimit.limit()) {
            throw new RateLimitException(rateLimit.message());
        }
        return pjp.proceed();
    }

    /** 限流维度：已登录按用户 id，未登录按客户端 IP */
    private String buildKey(ProceedingJoinPoint pjp) {
        String method = pjp.getSignature().getName();
        Long userId = UserHolder.getUserId();
        String subject = userId != null ? String.valueOf(userId) : getClientIp();
        return "rate:" + method + ":" + subject;
    }

    private String getClientIp() {
        ServletRequestAttributes attrs =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            return "unknown";
        }
        HttpServletRequest request = attrs.getRequest();
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isBlank()) {
            ip = request.getRemoteAddr();
        }
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}
