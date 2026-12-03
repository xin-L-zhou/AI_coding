package com.library.dto;

import com.library.entity.LibraryUser;
import lombok.Data;

import java.util.List;

/**
 * 逾期管理工作台上下文，提供当前身份、可筛选读者和续借规则。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
public class OverdueContext {
    private LibraryUser currentUser;
    private List<ReaderOption> readers;
    private boolean canViewAll;
    private Integer maxRenewDays;
}