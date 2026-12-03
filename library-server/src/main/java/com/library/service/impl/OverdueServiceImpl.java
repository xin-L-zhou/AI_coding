package com.library.service.impl;

import com.library.common.PageResult;
import com.library.dto.BorrowRenewRequest;
import com.library.dto.OverdueContext;
import com.library.dto.OverdueHandleRecord;
import com.library.dto.OverdueHandleRequest;
import com.library.dto.OverdueItem;
import com.library.dto.OverdueNotification;
import com.library.dto.OverdueQuery;
import com.library.dto.ReaderOption;
import com.library.entity.BorrowRecord;
import com.library.entity.LibraryUser;
import com.library.mapper.OverdueMapper;
import com.library.mapper.RoleMapper;
import com.library.mapper.UserMapper;
import com.library.service.BorrowService;
import com.library.service.OverdueService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

/**
 * 逾期管理业务实现类，处理数据权限并复用借阅模块完成归还和续借。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Service
@RequiredArgsConstructor
public class OverdueServiceImpl implements OverdueService {

    private static final int MAX_RENEW_DAYS = 7;

    private final OverdueMapper overdueMapper;
    private final BorrowService borrowService;
    private final UserMapper userMapper;
    private final RoleMapper roleMapper;

    @Override
    public OverdueContext getContext(Integer currentUserId) {
        LibraryUser currentUser = getRequiredUser(currentUserId, "overdue:list");
        boolean canViewAll = canViewAll(currentUser);
        OverdueContext context = new OverdueContext();
        context.setCurrentUser(currentUser);
        context.setCanViewAll(canViewAll);
        context.setMaxRenewDays(MAX_RENEW_DAYS);
        context.setReaders(canViewAll ? userMapper.selectReaders() : List.of(ReaderOption.from(currentUser)));
        return context;
    }

    @Override
    public PageResult<OverdueItem> pageRecords(Integer currentUserId, OverdueQuery query) {
        LibraryUser currentUser = getRequiredUser(currentUserId, "overdue:list");
        if (!canViewAll(currentUser)) {
            query.setUserId(currentUserId);
        }
        long total = overdueMapper.countRecords(query);
        List<OverdueItem> records = overdueMapper.selectPage(query);
        return new PageResult<>(records, total, query.getPageNum(), query.getPageSize());
    }

    @Override
    @Transactional
    public OverdueHandleRecord handleOverdue(Integer currentUserId, Integer borrowId,
                                             OverdueHandleRequest request) {
        LibraryUser currentUser = getRequiredUser(currentUserId, "overdue:handle");
        OverdueItem overdueItem = getAccessiblePendingRecord(currentUser, borrowId);
        String handleType = request.getHandleType().trim().toUpperCase(Locale.ROOT);
        BorrowRecord borrowResult;
        if ("RETURN".equals(handleType)) {
            borrowResult = borrowService.returnBook(currentUserId, borrowId);
        } else {
            BorrowRenewRequest renewRequest = new BorrowRenewRequest();
            renewRequest.setRenewDays(request.getRenewDays());
            borrowResult = borrowService.renewOverdueRecord(currentUserId, borrowId, renewRequest);
        }

        OverdueHandleRecord handleRecord = new OverdueHandleRecord();
        handleRecord.setBorrowId(borrowId);
        handleRecord.setOperatorId(currentUserId);
        handleRecord.setHandleType(handleType);
        handleRecord.setOverdueDays(overdueItem.getOverdueDays());
        handleRecord.setRemark(trimToNull(request.getRemark()));
        handleRecord.setOriginalDueTime(overdueItem.getDueTime());
        handleRecord.setNewDueTime("RENEW".equals(handleType) ? borrowResult.getDueTime() : null);
        handleRecord.setReturnTime(borrowResult.getReturnTime());
        handleRecord.setHandleTime(LocalDateTime.now());
        if (overdueMapper.insertHandleRecord(handleRecord) != 1) {
            throw new IllegalArgumentException("逾期处理登记失败，请刷新后重试");
        }
        return handleRecord;
    }

    @Override
    public OverdueNotification createNotification(Integer currentUserId, Integer borrowId) {
        LibraryUser currentUser = getRequiredUser(currentUserId, "overdue:notify");
        OverdueItem overdueItem = getAccessiblePendingRecord(currentUser, borrowId);
        OverdueNotification existing = overdueMapper.selectNotificationByBorrowId(borrowId);
        if (existing != null) {
            return existing;
        }

        String content = "【逾期提醒】" + overdueItem.getReaderName() + "，您借阅的《"
                + overdueItem.getBookName() + "》已于" + overdueItem.getDueTime().toLocalDate()
                + "到期，目前已逾期" + overdueItem.getOverdueDays() + "天，请尽快归还或办理续借。";
        OverdueNotification notification = new OverdueNotification();
        notification.setBorrowId(borrowId);
        notification.setRecipientId(overdueItem.getUserId());
        notification.setSenderId(currentUserId);
        notification.setContent(content);
        notification.setSendMethod("IN_STATION");
        notification.setNotifyTime(LocalDateTime.now());
        if (overdueMapper.insertNotification(notification) != 1) {
            throw new IllegalArgumentException("逾期通知生成失败，请刷新后重试");
        }
        return overdueMapper.selectNotificationByBorrowId(borrowId);
    }

    @Override
    public PageResult<OverdueNotification> pageNotifications(Integer currentUserId, int pageNum, int pageSize) {
        LibraryUser currentUser = getRequiredUser(currentUserId, "overdue:list");
        Integer recipientId = canViewAll(currentUser) ? null : currentUserId;
        long total = overdueMapper.countNotifications(recipientId);
        long offset = (long) (pageNum - 1) * pageSize;
        List<OverdueNotification> notifications = overdueMapper.selectNotificationPage(
                recipientId, offset, pageSize);
        return new PageResult<>(notifications, total, pageNum, pageSize);
    }

    private OverdueItem getAccessiblePendingRecord(LibraryUser currentUser, Integer borrowId) {
        OverdueItem overdueItem = overdueMapper.selectPendingByBorrowId(borrowId);
        if (overdueItem == null) {
            throw new IllegalArgumentException("记录不存在、已处理或当前不属于逾期借出状态");
        }
        if (!canViewAll(currentUser) && !currentUser.getId().equals(overdueItem.getUserId())) {
            throw new IllegalArgumentException("只能处理本人的逾期记录");
        }
        return overdueItem;
    }

    private LibraryUser getRequiredUser(Integer userId, String permissionCode) {
        LibraryUser currentUser = userMapper.selectById(userId);
        if (currentUser == null) {
            throw new IllegalArgumentException("当前用户不存在，请重新登录");
        }
        if (!roleMapper.selectPermissionCodes(currentUser.getRoleId()).contains(permissionCode)) {
            throw new IllegalArgumentException("当前角色无此操作权限");
        }
        return currentUser;
    }

    private boolean canViewAll(LibraryUser currentUser) {
        return roleMapper.selectPermissionCodes(currentUser.getRoleId()).contains("borrow:view-all");
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}