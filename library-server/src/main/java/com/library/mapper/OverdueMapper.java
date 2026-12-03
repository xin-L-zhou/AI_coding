package com.library.mapper;

import com.library.dto.OverdueHandleRecord;
import com.library.dto.OverdueItem;
import com.library.dto.OverdueNotification;
import com.library.dto.OverdueQuery;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 逾期管理数据访问接口，负责逾期清单、处理登记和站内通知持久化。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Mapper
public interface OverdueMapper {

    /** @param query 逾期筛选条件 @return 符合条件的逾期或处理记录总数 */
    long countRecords(@Param("query") OverdueQuery query);

    /** @param query 逾期筛选条件 @return 当前页逾期清单 */
    List<OverdueItem> selectPage(@Param("query") OverdueQuery query);

    /** @param borrowId 借阅记录ID @return 尚未归还的逾期记录 */
    OverdueItem selectPendingByBorrowId(@Param("borrowId") Integer borrowId);

    /** @param record 逾期处理快照 @return 受影响行数 */
    int insertHandleRecord(OverdueHandleRecord record);

    /** @param borrowId 借阅记录ID @return 该借阅记录对应的站内通知 */
    OverdueNotification selectNotificationByBorrowId(@Param("borrowId") Integer borrowId);

    /** @param notification 站内通知内容 @return 受影响行数 */
    int insertNotification(OverdueNotification notification);

    /** @param recipientId 接收人ID，为空表示查询全部 @return 通知总数 */
    long countNotifications(@Param("recipientId") Integer recipientId);

    /**
     * 分页查询站内通知。
     *
     * @param recipientId 接收人ID，为空表示查询全部
     * @param offset 分页偏移量
     * @param pageSize 每页条数
     * @return 当前页通知列表
     */
    List<OverdueNotification> selectNotificationPage(@Param("recipientId") Integer recipientId,
                                                     @Param("offset") long offset,
                                                     @Param("pageSize") int pageSize);
}