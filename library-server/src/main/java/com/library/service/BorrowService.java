package com.library.service;

import com.library.common.PageResult;
import com.library.dto.BorrowContext;
import com.library.dto.BorrowCreateRequest;
import com.library.dto.BorrowQuery;
import com.library.dto.BorrowRenewRequest;
import com.library.entity.BorrowRecord;

/**
 * 借阅业务接口，定义身份上下文、记录查询以及借出和归还操作。
 *
 * @author Kimi
 * @date 2026-12-03
 */
public interface BorrowService {

    /**
     * 构建借阅工作台上下文，返回当前身份可用的读者、图书和借阅规则。
     *
     * @param currentUserId 当前登录用户ID
     * @return 借阅工作台上下文
     */
    BorrowContext getContext(Integer currentUserId);

    /**
     * 分页查询借阅记录，读者仅能查看本人记录。
     *
     * @param currentUserId 当前登录用户ID
     * @param query 借阅筛选和分页条件
     * @return 借阅记录分页结果
     */
    PageResult<BorrowRecord> pageRecords(Integer currentUserId, BorrowQuery query);

    /**
     * 校验读者资格和图书库存后完成借出登记。
     *
     * @param currentUserId 当前登录用户ID
     * @param request 借出登记参数
     * @return 新增的借阅记录
     */
    BorrowRecord borrowBook(Integer currentUserId, BorrowCreateRequest request);

    /**
     * 归还借阅图书并同步恢复可借库存。
     *
     * @param currentUserId 当前登录用户ID
     * @param recordId 借阅记录ID
     * @return 更新后的借阅记录
     */
    BorrowRecord returnBook(Integer currentUserId, Integer recordId);

    /**
     * 对普通在借记录办理续借。
     *
     * @param currentUserId 当前登录用户ID
     * @param recordId 借阅记录ID
     * @param request 续借天数参数
     * @return 更新后的借阅记录
     */
    BorrowRecord renewRecord(Integer currentUserId, Integer recordId, BorrowRenewRequest request);

    /**
     * 对逾期记录办理续借，保留逾期处理模块所需的业务语义。
     *
     * @param currentUserId 当前登录用户ID
     * @param recordId 借阅记录ID
     * @param request 续借天数参数
     * @return 更新后的借阅记录
     */
    BorrowRecord renewOverdueRecord(Integer currentUserId, Integer recordId, BorrowRenewRequest request);
}