package com.library.controller;

import com.library.common.ApiResponse;
import com.library.common.AuthTokenInterceptor;
import com.library.common.PageResult;
import com.library.common.RequirePermission;
import com.library.dto.OverdueContext;
import com.library.dto.OverdueHandleRecord;
import com.library.dto.OverdueHandleRequest;
import com.library.dto.OverdueItem;
import com.library.dto.OverdueNotification;
import com.library.dto.OverdueQuery;
import com.library.service.OverdueService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;
import java.util.Set;

/**
 * 逾期管理控制器。未处理口径为应还日期早于今天、状态为借出中且尚未归还；
 * 逾期天数按自然日计算，已处理记录使用处理时保存的逾期天数快照。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@RestController
@RequestMapping("/api/overdues")
@RequiredArgsConstructor
@RequirePermission("overdue:list")
public class OverdueController {

    private static final Set<String> PROCESS_STATUSES = Set.of("PENDING", "PROCESSED");
    private static final Set<String> HANDLE_TYPES = Set.of("RETURN", "RENEW");

    private final OverdueService overdueService;

    @GetMapping("/context")
    /**
     * 获取当前用户的逾期工作台上下文。
     * @param currentUserId 当前登录用户ID
     * @return 逾期工作台上下文
     */
    public ApiResponse<OverdueContext> getContext(
            @RequestAttribute(AuthTokenInterceptor.CURRENT_USER_ID_ATTRIBUTE) Integer currentUserId) {
        return ApiResponse.success(overdueService.getContext(currentUserId));
    }

    @GetMapping
    /**
     * 分页查询逾期清单或历史处理记录。
     * @param currentUserId 当前登录用户ID
     * @param query 逾期筛选和分页条件
     * @return 逾期记录分页响应
     */
    public ApiResponse<PageResult<OverdueItem>> pageRecords(
            @RequestAttribute(AuthTokenInterceptor.CURRENT_USER_ID_ATTRIBUTE) Integer currentUserId,
            OverdueQuery query) {
        validateQuery(query);
        return ApiResponse.success(overdueService.pageRecords(currentUserId, query));
    }

    @PostMapping("/{borrowId}/handle")
    @RequirePermission("overdue:handle")
    /**
     * 校验处理参数并执行逾期归还或续借。
     * @param currentUserId 当前登录用户ID
     * @param borrowId 借阅记录ID
     * @param request 逾期处理参数
     * @return 逾期处理记录
     */
    public ApiResponse<OverdueHandleRecord> handleOverdue(
            @RequestAttribute(AuthTokenInterceptor.CURRENT_USER_ID_ATTRIBUTE) Integer currentUserId,
            @PathVariable Integer borrowId,
            @RequestBody OverdueHandleRequest request) {
        validateId(borrowId);
        if (request == null || request.getHandleType() == null || request.getHandleType().isBlank()) {
            throw new IllegalArgumentException("请选择逾期处理方式");
        }
        String handleType = request.getHandleType().trim().toUpperCase(Locale.ROOT);
        if (!HANDLE_TYPES.contains(handleType)) {
            throw new IllegalArgumentException("处理方式仅支持 RETURN 或 RENEW");
        }
        request.setHandleType(handleType);
        if ("RENEW".equals(handleType)) {
            int renewDays = request.getRenewDays() == null ? 7 : request.getRenewDays();
            if (renewDays < 1 || renewDays > 7) {
                throw new IllegalArgumentException("续借天数必须在1到7天之间");
            }
            request.setRenewDays(renewDays);
        }
        if (request.getRemark() != null && request.getRemark().trim().length() > 500) {
            throw new IllegalArgumentException("处理备注不能超过500个字符");
        }
        return ApiResponse.success(overdueService.handleOverdue(currentUserId, borrowId, request));
    }

    @PostMapping("/{borrowId}/notifications")
    @RequirePermission("overdue:notify")
    /**
     * 为逾期借阅人生成站内通知。
     * @param currentUserId 当前登录用户ID
     * @param borrowId 借阅记录ID
     * @return 新增通知记录
     */
    public ApiResponse<OverdueNotification> createNotification(
            @RequestAttribute(AuthTokenInterceptor.CURRENT_USER_ID_ATTRIBUTE) Integer currentUserId,
            @PathVariable Integer borrowId) {
        validateId(borrowId);
        return ApiResponse.success(overdueService.createNotification(currentUserId, borrowId));
    }

    @GetMapping("/notifications")
    /**
     * 分页查询权限范围内的逾期通知记录。
     * @param currentUserId 当前登录用户ID
     * @param pageNum 页码，从1开始
     * @param pageSize 每页条数
     * @return 通知记录分页响应
     */
    public ApiResponse<PageResult<OverdueNotification>> pageNotifications(
            @RequestAttribute(AuthTokenInterceptor.CURRENT_USER_ID_ATTRIBUTE) Integer currentUserId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        validatePage(pageNum, pageSize);
        return ApiResponse.success(overdueService.pageNotifications(currentUserId, pageNum, pageSize));
    }

    private void validateQuery(OverdueQuery query) {
        if (query == null) {
            throw new IllegalArgumentException("查询参数不能为空");
        }
        validatePage(query.getPageNum(), query.getPageSize());
        if (query.getUserId() != null && query.getUserId() < 1) {
            throw new IllegalArgumentException("读者ID不正确");
        }
        if (query.getMinOverdueDays() != null && query.getMinOverdueDays() < 0) {
            throw new IllegalArgumentException("逾期天数下限不能小于0");
        }
        if (query.getMaxOverdueDays() != null && query.getMaxOverdueDays() < 0) {
            throw new IllegalArgumentException("逾期天数上限不能小于0");
        }
        if (query.getMinOverdueDays() != null && query.getMaxOverdueDays() != null
                && query.getMaxOverdueDays() < query.getMinOverdueDays()) {
            throw new IllegalArgumentException("逾期天数上限不能小于下限");
        }
        String processStatus = query.getProcessStatus() == null ? "PENDING"
                : query.getProcessStatus().trim().toUpperCase(Locale.ROOT);
        if (!PROCESS_STATUSES.contains(processStatus)) {
            throw new IllegalArgumentException("处理状态仅支持 PENDING 或 PROCESSED");
        }
        query.setProcessStatus(processStatus);
    }

    private void validatePage(Integer pageNum, Integer pageSize) {
        if (pageNum == null || pageSize == null || pageNum < 1 || pageSize < 1 || pageSize > 100) {
            throw new IllegalArgumentException("分页参数不正确");
        }
    }

    private void validateId(Integer borrowId) {
        if (borrowId == null || borrowId < 1) {
            throw new IllegalArgumentException("借阅记录ID不正确");
        }
    }
}