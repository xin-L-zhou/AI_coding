package com.library.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 全局统一接口返回结构。
 *
 * @param <T> 数据类型
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse<T> {

    private Integer code;
    private String msg;
    private T data;

    /**
     * 构造成功响应。
     * @param data 业务数据
     * @param <T> 业务数据类型
     * @return 状态码为200的统一响应
     */
    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(200, "success", data);
    }

    /**
     * 构造失败响应。
     * @param code 错误状态码
     * @param msg 错误提示
     * @param <T> 业务数据类型
     * @return 不含业务数据的统一响应
     */
    public static <T> ApiResponse<T> error(Integer code, String msg) {
        return new ApiResponse<>(code, msg, null);
    }
}