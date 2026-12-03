package com.library.dto;

import com.library.entity.LibraryUser;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 读者下拉选项，仅暴露借阅和逾期页面筛选所需的最小字段。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
@NoArgsConstructor
public class ReaderOption {
    private Integer id;
    private String username;
    private String realName;

    /**
     * 将用户实体裁剪为读者下拉选项，避免向前端暴露联系方式等无关字段。
     *
     * @param user 用户实体
     * @return 仅含ID、账号和姓名的读者选项
     */
    public static ReaderOption from(LibraryUser user) {
        ReaderOption option = new ReaderOption();
        option.setId(user.getId());
        option.setUsername(user.getUsername());
        option.setRealName(user.getRealName());
        return option;
    }
}