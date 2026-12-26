package com.nuaa.secondhand.handler;

import com.nuaa.secondhand.dto.Result;
import com.nuaa.secondhand.exception.BusinessException;
import com.nuaa.secondhand.exception.RateLimitException;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** 全局异常处理器：统一错误码约定（400 参数 / 403 无权限 / 404 不存在 / 409 冲突 / 429 限流 / 500 系统） */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 限流 429 */
    @ExceptionHandler(RateLimitException.class)
    public ResponseEntity<Result> handleRateLimit(RateLimitException e) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(Result.fail(e.getMessage()));
    }

    /** 业务异常：按异常携带的状态码返回（403/404/409 等） */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Result> handleBusiness(BusinessException e) {
        return ResponseEntity.status(e.getStatus()).body(Result.fail(e.getMessage()));
    }

    /** 参数校验失败（@RequestBody + @Valid）400 */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result> handleValid(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .findFirst().orElse("参数错误");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Result.fail(msg));
    }

    /** 参数校验失败（@RequestParam/@PathVariable + @Validated）400 */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Result> handleConstraint(ConstraintViolationException e) {
        String msg = e.getConstraintViolations().stream()
                .map(v -> v.getMessage())
                .findFirst().orElse("参数错误");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Result.fail(msg));
    }

    /** 缺少必填参数 400 */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Result> handleMissingParam(MissingServletRequestParameterException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Result.fail("缺少参数：" + e.getParameterName()));
    }

    /** 参数类型不匹配（如 id 传了非数字）400 */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Result> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Result.fail("参数格式错误：" + e.getName()));
    }

    /** 兜底：未预期异常 500 */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result> handleException(Exception e) {
        log.error("系统异常", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Result.fail("系统繁忙，请稍后再试"));
    }
}
