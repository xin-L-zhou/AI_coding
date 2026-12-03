package com.library.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理器，保证异常响应也使用统一结构。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(DuplicateKeyException.class)
    /**
     * 将数据库唯一键冲突转换为明确的业务提示。
     * @param exception 唯一键冲突异常
     * @return 状态码为400的统一响应
     */
    public ApiResponse<Void> handleDuplicateKeyException(DuplicateKeyException exception) {
        String message = exception.getMessage();
        if (message != null && message.contains("uk_category_name")) {
            return ApiResponse.error(400, "分类名称已存在");
        }
        if (message != null && message.contains("uk_user_username")) {
            return ApiResponse.error(400, "学号/工号已存在");
        }
        if (message != null && message.contains("uk_book_isbn")) {
            return ApiResponse.error(400, "ISBN已存在");
        }
        return ApiResponse.error(400, "数据已存在，请勿重复提交");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    /**
     * 处理参数和业务规则异常。
     * @param exception 参数异常
     * @return 状态码为400的统一响应
     */
    public ApiResponse<Void> handleIllegalArgumentException(IllegalArgumentException exception) {
        return ApiResponse.error(400, exception.getMessage());
    }

    @ExceptionHandler(Exception.class)
    /**
     * 记录未预期异常并隐藏内部实现细节。
     * @param exception 未预期异常
     * @return 状态码为500的统一响应
     */
    public ApiResponse<Void> handleException(Exception exception) {
        log.error("系统异常", exception);
        return ApiResponse.error(500, "服务器内部错误");
    }
}