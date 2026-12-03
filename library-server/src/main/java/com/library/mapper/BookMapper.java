package com.library.mapper;

import com.library.dto.BookQuery;
import com.library.dto.CategoryOption;
import com.library.entity.Book;
import com.library.entity.BookStockRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 图书及库存流水数据访问接口。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Mapper
public interface BookMapper {

    /** @param query 图书筛选条件 @return 当前页图书列表 */
    List<Book> selectPage(@Param("query") BookQuery query);

    /** @param query 图书筛选条件 @return 图书总数 */
    long countBooks(@Param("query") BookQuery query);

    /** @param id 图书ID @return 图书实体 */
    Book selectById(Integer id);

    /** @param id 图书ID @return 已加行锁的图书实体 */
    Book selectByIdForUpdate(Integer id);

    /** @return 已上架且可借库存大于零的图书 */
    List<Book> selectAvailableBooks();

    /** @param id 图书ID @return 成功扣减时为1，库存不足时为0 */
    int decreaseAvailableQuantity(Integer id);

    /** @param id 图书ID @return 成功恢复库存时为1 */
    int increaseAvailableQuantity(Integer id);

    /** @param book 图书实体 @return 受影响行数 */
    int insert(Book book);

    /** @param book 图书实体 @return 受影响行数 */
    int update(Book book);

    /** @param id 图书ID @return 受影响行数 */
    int deleteById(Integer id);

    /** @param isbn 图书ISBN @param excludeId 唯一性校验时排除的图书ID @return 同ISBN图书数量 */
    int countByIsbn(@Param("isbn") String isbn, @Param("excludeId") Integer excludeId);

    /** @param categoryId 分类ID @return 分类是否存在对应的数量结果 */
    int countCategoryById(Integer categoryId);

    /** @param bookId 图书ID @return 未归还借阅记录数 */
    int countUnreturnedByBookId(Integer bookId);

    /** @param bookId 图书ID @return 历史借阅记录数 */
    int countBorrowHistoryByBookId(Integer bookId);

    /** @param bookId 图书ID @return 库存流水记录数 */
    int countStockRecordsByBookId(Integer bookId);

    /** @param id 图书ID @param status 上下架状态 @return 受影响行数 */
    int updateStatus(@Param("id") Integer id, @Param("status") Integer status);

    /** @param id 图书ID @param totalQuantity 总库存 @param availableQuantity 可借库存 @return 受影响行数 */
    int updateStock(@Param("id") Integer id,
                    @Param("totalQuantity") Integer totalQuantity,
                    @Param("availableQuantity") Integer availableQuantity);

    /** @param record 库存流水 @return 受影响行数 */
    int insertStockRecord(BookStockRecord record);

    /** @return 图书分类选项 */
    List<CategoryOption> selectCategoryOptions();
}