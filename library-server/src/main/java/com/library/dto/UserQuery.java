package com.library.dto;

import lombok.Data;

/**
 * 用户分页查询参数，支持姓名、学号工号、手机号和状态筛选。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
public class UserQuery {
    private Integer pageNum = 1;
    private Integer pageSize = 10;
    private String realName;
    private String username;
    private String phone;
    private Integer status;

    public int getOffset() {
        return (pageNum - 1) * pageSize;
    }
}