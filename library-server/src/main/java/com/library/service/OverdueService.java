package com.library.service;

import com.library.common.PageResult;
import com.library.dto.OverdueContext;
import com.library.dto.OverdueHandleRecord;
import com.library.dto.OverdueHandleRequest;
import com.library.dto.OverdueItem;
import com.library.dto.OverdueNotification;
import com.library.dto.OverdueQuery;

/**
 * 逾期管理业务接口，提供清单查询、借还处理登记和站内通知能力。
 *
 * @author Kimi
 * @date 2026-12-03
 */
public interface OverdueService {

    /**
     * 构建逾期工作台上下文，并按身份限制可选读者范围。
     *
     * @param currentUserId 当前登录用户ID
     * @return 逾期工作台上下文
     */
    OverdueContext getContext(Integer currentUserId);

    /**
     * 分页查询逾期清单，读者仅能查看本人记录。
     *
     * @param currentUserId 当前登录用户ID
     * @param query 逾期筛选和分页条件
     * @return 逾期记录分页结果
     */
    PageResult<OverdueItem> pageRecords(Integer currentUserId, OverdueQuery query);

    /**
     * 对未归还逾期记录执行归还或续借，并保存逾期天数快照。
     *
     * @param currentUserId 当前登录用户ID
     * @param borrowId 借阅记录ID
     * @param request 处理方式和续借参数
     * @return 逾期处理登记结果
     */
    OverdueHandleRecord handleOverdue(Integer currentUserId, Integer borrowId, OverdueHandleRequest request);

    /**
     * 为借阅人生成一条站内逾期通知。
     *
     * @param currentUserId 当前登录用户ID
     * @param borrowId 借阅记录ID
     * @return 已保存的通知记录
     */
    OverdueNotification createNotification(Integer currentUserId, Integer borrowId);

    /**
     * 分页查询通知记录，读者仅能查看本人收到的通知。
     *
     * @param currentUserId 当前登录用户ID
     * @param pageNum 页码，从1开始
     * @param pageSize 每页条数
     * @return 通知记录分页结果
     */
    PageResult<OverdueNotification> pageNotifications(Integer currentUserId, int pageNum, int pageSize);
}