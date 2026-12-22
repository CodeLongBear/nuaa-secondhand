package com.nuaa.secondhand.exception;

/** 接口限流异常，由全局异常处理器转为 Result.fail */
public class RateLimitException extends RuntimeException {

    public RateLimitException(String message) {
        super(message);
    }
}
