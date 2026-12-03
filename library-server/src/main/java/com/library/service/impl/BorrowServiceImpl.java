package com.library.service.impl;

import com.library.common.PageResult;
import com.library.dto.BorrowContext;
import com.library.dto.BorrowCreateRequest;
import com.library.dto.BorrowQuery;
import com.library.dto.BorrowRenewRequest;
import com.library.dto.ReaderOption;
import com.library.entity.Book;
import com.library.entity.BorrowRecord;
import com.library.entity.LibraryUser;
import com.library.mapper.BookMapper;
import com.library.mapper.BorrowMapper;
import com.library.mapper.RoleMapper;
import com.library.mapper.UserMapper;
import com.library.service.BorrowService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

/**
 * 借阅业务实现类，负责数据权限、借阅资格校验以及借还事务一致性。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Service
@RequiredArgsConstructor
public class BorrowServiceImpl implements BorrowService {

    private static final int MAX_BORROW_COUNT = 5;
    private static final int DEFAULT_BORROW_DAYS = 30;
    private static final int MAX_RENEW_COUNT = 3;
    private static final int MAX_RENEW_DAYS = 7;

    private final BorrowMapper borrowMapper;
    private final BookMapper bookMapper;
    private final UserMapper userMapper;
    private final RoleMapper roleMapper;

    @Override
    public BorrowContext getContext(Integer currentUserId) {
        LibraryUser currentUser = getUser(currentUserId);
        requirePermission(currentUser, "borrow:list");
        boolean canViewAll = hasPermission(currentUser, "borrow:view-all");

        BorrowContext context = new BorrowContext();
        context.setCurrentUser(currentUser);
        context.setRoleType(currentUser.getRoleCode());
        context.setCurrentBorrowCount(borrowMapper.countActiveByUserId(currentUserId));
        context.setMaxBorrowCount(MAX_BORROW_COUNT);
        context.setDefaultBorrowDays(DEFAULT_BORROW_DAYS);
        context.setMaxRenewCount(MAX_RENEW_COUNT);
        context.setMaxRenewDays(MAX_RENEW_DAYS);
        context.setReaders(canViewAll ? userMapper.selectReaders() : List.of(ReaderOption.from(currentUser)));
        context.setAvailableBooks(bookMapper.selectAvailableBooks());
        return context;
    }

    @Override
    public PageResult<BorrowRecord> pageRecords(Integer currentUserId, BorrowQuery query) {
        LibraryUser currentUser = getUser(currentUserId);
        requirePermission(currentUser, "borrow:list");
        normalizeQuery(query);
        if (!hasPermission(currentUser, "borrow:view-all")) {
            query.setUserId(currentUserId);
        }

        long total = borrowMapper.countRecords(query);
        List<BorrowRecord> records = borrowMapper.selectPage(query);
        return new PageResult<>(records, total, query.getPageNum(), query.getPageSize());
    }

    @Override
    @Transactional
    public BorrowRecord borrowBook(Integer currentUserId, BorrowCreateRequest request) {
        LibraryUser currentUser = getUser(currentUserId);
        requirePermission(currentUser, "borrow:create");
        if (!hasPermission(currentUser, "borrow:view-all") && !currentUserId.equals(request.getUserId())) {
            throw new IllegalArgumentException("读者只能为本人办理借阅");
        }

        LibraryUser reader = userMapper.selectByIdForUpdate(request.getUserId());
        if (reader == null) {
            throw new IllegalArgumentException("读者不存在");
        }
        if (isAdministrator(reader)) {
            throw new IllegalArgumentException("请选择读者账号办理借阅");
        }
        if (reader.getStatus() != null && reader.getStatus() == 2) {
            throw new IllegalArgumentException("该读者已注销，不能借书");
        }
        if (reader.getStatus() == null || reader.getStatus() != 1) {
            throw new IllegalArgumentException("该读者已被冻结，不能借书");
        }
        if (borrowMapper.countActiveByUserId(reader.getId()) >= MAX_BORROW_COUNT) {
            throw new IllegalArgumentException("该读者最多可同时借阅5本图书");
        }

        Book book = bookMapper.selectByIdForUpdate(request.getBookId());
        if (book == null) {
            throw new IllegalArgumentException("图书不存在");
        }
        if (book.getStatus() == null || book.getStatus() != 1) {
            throw new IllegalArgumentException("该图书已下架，不能借出");
        }
        if (book.getAvailableQuantity() == null || book.getAvailableQuantity() <= 0) {
            throw new IllegalArgumentException("该图书暂无可借库存");
        }
        if (bookMapper.decreaseAvailableQuantity(book.getId()) != 1) {
            throw new IllegalArgumentException("图书库存发生变化，请刷新后重试");
        }

        LocalDateTime now = LocalDateTime.now();
        int borrowDays = request.getBorrowDays() == null ? DEFAULT_BORROW_DAYS : request.getBorrowDays();
        BorrowRecord record = new BorrowRecord();
        record.setBookId(book.getId());
        record.setUserId(reader.getId());
        record.setBorrowTime(now);
        record.setDueTime(now.plusDays(borrowDays));
        record.setRemark(trimToNull(request.getRemark()));
        borrowMapper.insert(record);
        return borrowMapper.selectDetailById(record.getId());
    }

    @Override
    @Transactional
    public BorrowRecord returnBook(Integer currentUserId, Integer recordId) {
        LibraryUser currentUser = getUser(currentUserId);
        requirePermission(currentUser, "borrow:return");
        BorrowRecord record = borrowMapper.selectByIdForUpdate(recordId);
        if (record == null) {
            throw new IllegalArgumentException("借阅记录不存在");
        }
        if (!hasPermission(currentUser, "borrow:view-all") && !currentUserId.equals(record.getUserId())) {
            throw new IllegalArgumentException("读者只能归还本人的图书");
        }
        if (record.getReturnTime() != null
                || !("借阅中".equals(record.getStatus()) || "已逾期".equals(record.getStatus()))) {
            throw new IllegalArgumentException("该借阅记录已归还，请勿重复操作");
        }

        Book book = bookMapper.selectByIdForUpdate(record.getBookId());
        if (book == null) {
            throw new IllegalArgumentException("关联图书不存在");
        }
        if (bookMapper.increaseAvailableQuantity(book.getId()) != 1) {
            throw new IllegalArgumentException("图书可借数量异常，请核对馆藏库存");
        }

        LocalDateTime returnTime = LocalDateTime.now();
        if (borrowMapper.markReturned(recordId, returnTime) != 1) {
            throw new IllegalArgumentException("归还失败，请刷新后重试");
        }
        return borrowMapper.selectDetailById(recordId);
    }

    @Override
    @Transactional
    public BorrowRecord renewRecord(Integer currentUserId, Integer recordId, BorrowRenewRequest request) {
        return renewRecordInternal(currentUserId, recordId, request, false);
    }

    @Override
    @Transactional
    public BorrowRecord renewOverdueRecord(Integer currentUserId, Integer recordId, BorrowRenewRequest request) {
        return renewRecordInternal(currentUserId, recordId, request, true);
    }

    private BorrowRecord renewRecordInternal(Integer currentUserId, Integer recordId,
                                             BorrowRenewRequest request, boolean allowOverdue) {
        LibraryUser currentUser = getUser(currentUserId);
        requirePermission(currentUser, "borrow:renew");
        BorrowRecord record = borrowMapper.selectByIdForUpdate(recordId);
        if (record == null) {
            throw new IllegalArgumentException("借阅记录不存在");
        }
        if (!hasPermission(currentUser, "borrow:view-all") && !currentUserId.equals(record.getUserId())) {
            throw new IllegalArgumentException("读者只能续借本人的图书");
        }
        if (record.getReturnTime() != null || !"借阅中".equals(record.getStatus())) {
            throw new IllegalArgumentException("仅借出中的图书可以续借");
        }
        LocalDateTime now = LocalDateTime.now();
        if (record.getDueTime() == null || record.getDueTime().isBefore(now)) {
            if (!allowOverdue) {
                throw new IllegalArgumentException("图书已逾期，不能续借，请先归还");
            }
        }
        int renewCount = record.getRenewCount() == null ? 0 : record.getRenewCount();
        if (renewCount >= MAX_RENEW_COUNT) {
            throw new IllegalArgumentException("该图书最多续借3次");
        }

        int renewDays = request == null || request.getRenewDays() == null
                ? MAX_RENEW_DAYS : request.getRenewDays();
        // 逾期续借从当前时间重新计算借期，避免续借后仍然处于逾期状态。
        LocalDateTime renewBase = allowOverdue && record.getDueTime().isBefore(now) ? now : record.getDueTime();
        LocalDateTime newDueTime = renewBase.plusDays(renewDays);
        if (borrowMapper.renew(recordId, newDueTime) != 1) {
            throw new IllegalArgumentException("续借失败，请刷新后重试");
        }
        return borrowMapper.selectDetailById(recordId);
    }

    private LibraryUser getUser(Integer userId) {
        LibraryUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new IllegalArgumentException("当前用户不存在，请检查用户ID");
        }
        return user;
    }

    private boolean isAdministrator(LibraryUser user) {
        String roleCode = user.getRoleCode() == null ? "" : user.getRoleCode().toUpperCase(Locale.ROOT);
        String roleName = user.getRoleName() == null ? "" : user.getRoleName();
        return roleCode.contains("ADMIN") || roleName.contains("管理员");
    }

    private boolean hasPermission(LibraryUser user, String permissionCode) {
        return roleMapper.selectPermissionCodes(user.getRoleId()).contains(permissionCode);
    }

    private void requirePermission(LibraryUser user, String permissionCode) {
        if (!hasPermission(user, permissionCode)) {
            throw new IllegalArgumentException("当前角色无此操作权限");
        }
    }

    private void normalizeQuery(BorrowQuery query) {
        query.setReaderKeyword(trimToNull(query.getReaderKeyword()));
        query.setBookKeyword(trimToNull(query.getBookKeyword()));
        query.setStatus(trimToNull(query.getStatus()));
        if ("借出中".equals(query.getStatus())) {
            query.setStatus("借阅中");
        }
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}