package com.nuaa.secondhand.exception;

import org.springframework.http.HttpStatus;

/** 业务异常：携带 HTTP 状态码，由全局异常处理器转成对应状态码的失败响应 */
public class BusinessException extends RuntimeException {

    private final HttpStatus status;

    public BusinessException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }

    /** 资源不存在 404 */
    public static BusinessException notFound(String message) {
        return new BusinessException(HttpStatus.NOT_FOUND, message);
    }

    /** 状态冲突 409（库存不足、重复操作、非法流转等） */
    public static BusinessException conflict(String message) {
        return new BusinessException(HttpStatus.CONFLICT, message);
    }

    /** 无权限 403 */
    public static BusinessException forbidden(String message) {
        return new BusinessException(HttpStatus.FORBIDDEN, message);
    }
}
