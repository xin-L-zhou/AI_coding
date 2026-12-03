package com.library.mapper;

import com.library.dto.BorrowQuery;
import com.library.entity.BorrowRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 借阅记录数据访问接口，提供分页查询和借阅状态维护操作。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Mapper
public interface BorrowMapper {

    /** @param query 借阅筛选条件 @return 当前页借阅记录 */
    List<BorrowRecord> selectPage(@Param("query") BorrowQuery query);

    /** @param query 借阅筛选条件 @return 符合条件的记录总数 */
    long countRecords(@Param("query") BorrowQuery query);

    /** @param id 借阅记录ID @return 已加行锁的借阅记录 */
    BorrowRecord selectByIdForUpdate(Integer id);

    /** @param id 借阅记录ID @return 包含图书和读者信息的借阅详情 */
    BorrowRecord selectDetailById(Integer id);

    /** @param userId 读者用户ID @return 当前未归还记录数 */
    int countActiveByUserId(Integer userId);

    /** @param record 借阅记录 @return 受影响行数 */
    int insert(BorrowRecord record);

    /** @param id 借阅记录ID @param returnTime 实际归还时间 @return 受影响行数 */
    int markReturned(@Param("id") Integer id, @Param("returnTime") LocalDateTime returnTime);

    /** @param id 借阅记录ID @param dueTime 新的应还时间 @return 受影响行数 */
    int renew(@Param("id") Integer id, @Param("dueTime") LocalDateTime dueTime);
}