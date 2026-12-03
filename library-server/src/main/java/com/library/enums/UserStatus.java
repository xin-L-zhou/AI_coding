package com.library.enums;

import lombok.Getter;

import java.util.Arrays;

/**
 * 用户状态枚举，冻结仅限制借书，注销后不允许恢复为正常状态。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Getter
public enum UserStatus {
    FROZEN(0, "冻结"),
    NORMAL(1, "正常"),
    CANCELLED(2, "注销");

    private final Integer code;
    private final String description;

    UserStatus(Integer code, String description) {
        this.code = code;
        this.description = description;
    }

    public static UserStatus fromCode(Integer code) {
        return Arrays.stream(values())
                .filter(status -> status.code.equals(code))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("用户状态不正确"));
    }
}