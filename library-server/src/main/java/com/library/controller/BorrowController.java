package com.library.controller;

import com.library.common.ApiResponse;
import com.library.common.AuthTokenInterceptor;
import com.library.common.PageResult;
import com.library.common.RequirePermission;
import com.library.dto.BorrowContext;
import com.library.dto.BorrowCreateRequest;
import com.library.dto.BorrowQuery;
import com.library.dto.BorrowRenewRequest;
import com.library.entity.BorrowRecord;
import com.library.service.BorrowService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 借阅管理控制器，负责查询条件和借还请求参数校验。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@RestController
@RequestMapping("/api/borrows")
@RequiredArgsConstructor
@RequirePermission("borrow:list")
public class BorrowController {

    private final BorrowService borrowService;

    @GetMapping("/context")
    /**
     * 获取当前用户的借阅工作台上下文。
     * @param currentUserId 当前登录用户ID
     * @return 借阅工作台上下文
     */
    public ApiResponse<BorrowContext> getContext(
            @RequestAttribute(AuthTokenInterceptor.CURRENT_USER_ID_ATTRIBUTE) Integer currentUserId) {
        return ApiResponse.success(borrowService.getContext(currentUserId));
    }

    @GetMapping
    /**
     * 分页查询权限范围内的借阅记录。
     * @param currentUserId 当前登录用户ID
     * @param query 借阅筛选和分页条件
     * @return 借阅记录分页响应
     */
    public ApiResponse<PageResult<BorrowRecord>> pageRecords(
            @RequestAttribute(AuthTokenInterceptor.CURRENT_USER_ID_ATTRIBUTE) Integer currentUserId,
            BorrowQuery query) {
        validateQuery(query);
        return ApiResponse.success(borrowService.pageRecords(currentUserId, query));
    }

    @PostMapping
    @RequirePermission("borrow:create")
    /**
     * 校验借出参数并登记借阅。
     * @param currentUserId 当前登录用户ID
     * @param request 借出登记参数
     * @return 新增借阅记录
     */
    public ApiResponse<BorrowRecord> borrowBook(
            @RequestAttribute(AuthTokenInterceptor.CURRENT_USER_ID_ATTRIBUTE) Integer currentUserId,
            @RequestBody BorrowCreateRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("借出参数不能为空");
        }
        validateUserId(request.getUserId(), "读者ID不正确");
        validateUserId(request.getBookId(), "图书ID不正确");
        if (request.getBorrowDays() != null
                && (request.getBorrowDays() < 1 || request.getBorrowDays() > 365)) {
            throw new IllegalArgumentException("借期天数必须在1到365天之间");
        }
        if (request.getRemark() != null && request.getRemark().trim().length() > 500) {
            throw new IllegalArgumentException("备注不能超过500个字符");
        }
        return ApiResponse.success(borrowService.borrowBook(currentUserId, request));
    }

    @PutMapping("/{id}/return")
    @RequirePermission("borrow:return")
    /**
     * 归还指定借阅记录。
     * @param currentUserId 当前登录用户ID
     * @param id 借阅记录ID
     * @return 更新后的借阅记录
     */
    public ApiResponse<BorrowRecord> returnBook(
            @RequestAttribute(AuthTokenInterceptor.CURRENT_USER_ID_ATTRIBUTE) Integer currentUserId,
            @PathVariable Integer id) {
        if (id == null || id < 1) {
            throw new IllegalArgumentException("借阅记录ID不正确");
        }
        return ApiResponse.success(borrowService.returnBook(currentUserId, id));
    }

    @PutMapping("/{id}/renew")
    @RequirePermission("borrow:renew")
    /**
     * 校验续借参数并延长应还日期。
     * @param currentUserId 当前登录用户ID
     * @param id 借阅记录ID
     * @param request 续借参数，可为空并使用默认天数
     * @return 更新后的借阅记录
     */
    public ApiResponse<BorrowRecord> renewRecord(
            @RequestAttribute(AuthTokenInterceptor.CURRENT_USER_ID_ATTRIBUTE) Integer currentUserId,
            @PathVariable Integer id,
            @RequestBody(required = false) BorrowRenewRequest request) {
        if (id == null || id < 1) {
            throw new IllegalArgumentException("借阅记录ID不正确");
        }
        if (request != null && request.getRenewDays() != null
                && (request.getRenewDays() < 1 || request.getRenewDays() > 7)) {
            throw new IllegalArgumentException("每次续借天数必须在1到7天之间");
        }
        return ApiResponse.success(borrowService.renewRecord(currentUserId, id, request));
    }

    private void validateQuery(BorrowQuery query) {
        if (query == null || query.getPageNum() == null || query.getPageSize() == null
                || query.getPageNum() < 1 || query.getPageSize() < 1 || query.getPageSize() > 100) {
            throw new IllegalArgumentException("分页参数不正确");
        }
        if (query.getUserId() != null && query.getUserId() < 1) {
            throw new IllegalArgumentException("读者ID不正确");
        }
        if (query.getStatus() != null && !query.getStatus().isBlank()
                && !List.of("借阅中", "借出中", "已归还", "已逾期").contains(query.getStatus())) {
            throw new IllegalArgumentException("借阅状态不正确");
        }
        if (query.getStartDate() != null && query.getEndDate() != null
                && query.getEndDate().isBefore(query.getStartDate())) {
            throw new IllegalArgumentException("结束日期不能早于开始日期");
        }
    }

    private void validateUserId(Integer userId, String message) {
        if (userId == null || userId < 1) {
            throw new IllegalArgumentException(message);
        }
    }
}