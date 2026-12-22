package com.nuaa.secondhand.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** 接口限流注解：标注在 Controller 方法上，配合 RateLimitAspect 生效 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RateLimit {

    /** 时间窗口内允许的最大请求次数 */
    int limit() default 10;

    /** 时间窗口（秒） */
    int seconds() default 60;

    /** 触发限流时的提示信息 */
    String message() default "操作过于频繁，请稍后再试";
}
