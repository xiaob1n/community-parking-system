package com.parking.common;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理（统一通过 SLF4J 记录分级日志）
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BizException.class)
    public Result<Void> handleBiz(BizException e, HttpServletRequest req) {
        log.warn("业务校验拦截 [{} {}]: {}", req.getMethod(), req.getRequestURI(), e.getMessage());
        return Result.fail(e.getCode(), e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValidation(MethodArgumentNotValidException e, HttpServletRequest req) {
        FieldError error = e.getBindingResult().getFieldError();
        String msg = error == null ? "参数校验失败" : error.getDefaultMessage();
        log.warn("参数校验失败 [{} {}]: {}", req.getMethod(), req.getRequestURI(), msg);
        return Result.fail(400, msg);
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public Result<Void> handleDuplicate(DuplicateKeyException e, HttpServletRequest req) {
        log.warn("唯一约束冲突 [{} {}]: {}", req.getMethod(), req.getRequestURI(), e.getMostSpecificCause().getMessage());
        return Result.fail(400, "数据已存在，请检查唯一字段（如账号、手机号、车牌号、编号）");
    }

    @ExceptionHandler(Exception.class)
    public Result<Void> handleOther(Exception e, HttpServletRequest req) {
        log.error("未捕获异常 [{} {}]", req.getMethod(), req.getRequestURI(), e);
        return Result.fail(500, "服务器内部错误: " + e.getMessage());
    }
}
