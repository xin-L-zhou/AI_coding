package com.library.service;

import com.library.common.PageResult;
import com.library.dto.BookQuery;
import com.library.entity.Book;
import com.library.entity.Category;
import com.library.mapper.BookMapper;
import com.library.mapper.CategoryMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 图书服务集成测试，验证图书增删改查及库存保持规则。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@SpringBootTest
@Transactional
class BookServiceTest {

    /** 已存在图书的测试ISBN，用于精确查询和删除结果校验。 */
    private static final String EXISTING_ISBN = "BOOK-SERVICE-0001";
    /** 新增图书的测试ISBN，避免与已存在图书重复。 */
    private static final String NEW_ISBN = "BOOK-SERVICE-0002";

    @Autowired
    private BookService bookService;
    @Autowired
    private BookMapper bookMapper;
    @Autowired
    private CategoryMapper categoryMapper;

    private Category category;
    private Book existingBook;
    private Book newBook;
    private Book updatedBook;
    private BookQuery bookQuery;

    /**
     * 每个用例执行前创建独立分类、三本库存的图书以及新增、修改和查询参数。
     */
    @BeforeEach
    void setUp() {
        category = new Category();
        category.setCategoryName("BookService测试分类");
        category.setSortNo(999);
        category.setDescription("仅用于图书服务集成测试");
        categoryMapper.insert(category);

        existingBook = buildBook("原有图书", "原作者", EXISTING_ISBN);
        bookMapper.insert(existingBook);

        newBook = buildBook("新增图书", "新增作者", NEW_ISBN);
        newBook.setPublisher("新增出版社");

        updatedBook = buildBook("更新后图书", "更新后作者", EXISTING_ISBN);
        updatedBook.setPublisher("更新后出版社");
        updatedBook.setPrice(new BigDecimal("88.00"));
        updatedBook.setLocation("更新后书库-02排");

        bookQuery = new BookQuery();
        bookQuery.setIsbn(EXISTING_ISBN);
        bookQuery.setPageNum(1);
        bookQuery.setPageSize(10);
    }

    /**
     * 每个用例执行后按关联顺序清理图书和分类，事务回滚进一步保证不污染数据库。
     */
    @AfterEach
    void tearDown() {
        if (newBook != null && newBook.getId() != null) {
            bookMapper.deleteById(newBook.getId());
        }
        if (existingBook != null && existingBook.getId() != null) {
            bookMapper.deleteById(existingBook.getId());
        }
        if (category != null && category.getId() != null) {
            categoryMapper.deleteById(category.getId());
        }
    }

    /**
     * 验证新增图书成功落库，并将总库存和可借库存都初始化为3。
     */
    @Test
    void addBook_shouldCreateBookWithThreeAvailableCopies() {
        // Arrange（准备）：新增图书资料已在@BeforeEach中构造，尚未写入数据库。

        // Act（执行）：调用图书服务新增图书并取得数据库生成的主键。
        Integer addedBookId = bookService.addBook(newBook);

        // Assert（断言）：新增后的资料准确，总库存和可借库存均为3，状态为上架。
        Book savedBook = bookMapper.selectById(addedBookId);
        assertEquals(newBook.getId(), addedBookId);
        assertEquals("新增图书", savedBook.getBookName());
        assertEquals("新增作者", savedBook.getAuthor());
        assertEquals(3, savedBook.getTotalQuantity());
        assertEquals(3, savedBook.getAvailableQuantity());
        assertEquals(1, savedBook.getStatus());
    }

    /**
     * 验证修改图书只更新基础资料，原有总库存3和可借库存3保持不变。
     */
    @Test
    void updateBook_shouldUpdateBasicInfoAndKeepStockUnchanged() {
        // Arrange（准备）：数据库已有原图书，修改参数使用新书名、作者、出版社和价格。

        // Act（执行）：按原图书ID修改基础资料。
        bookService.updateBook(existingBook.getId(), updatedBook);

        // Assert（断言）：基础资料更新为指定值，库存3和上架状态1不被修改。
        Book actualBook = bookMapper.selectById(existingBook.getId());
        assertEquals("更新后图书", actualBook.getBookName());
        assertEquals("更新后作者", actualBook.getAuthor());
        assertEquals("更新后出版社", actualBook.getPublisher());
        assertEquals(new BigDecimal("88.00"), actualBook.getPrice());
        assertEquals(3, actualBook.getTotalQuantity());
        assertEquals(3, actualBook.getAvailableQuantity());
        assertEquals(1, actualBook.getStatus());
    }

    /**
     * 验证按ISBN查询只返回目标图书，并正确返回分类和库存信息。
     */
    @Test
    void pageBooks_shouldReturnExactBookForGivenIsbn() {
        // Arrange（准备）：查询条件已指定唯一ISBN、第一页和每页10条。

        // Act（执行）：调用图书服务进行组合条件分页查询。
        PageResult<Book> result = bookService.pageBooks(bookQuery);

        // Assert（断言）：只查到1本指定图书，分类正确且可借库存为3。
        assertEquals(1, result.getTotal());
        assertEquals(1, result.getList().size());
        assertEquals(1, result.getPageNum());
        assertEquals(10, result.getPageSize());
        Book actualBook = result.getList().get(0);
        assertEquals("原有图书", actualBook.getBookName());
        assertEquals("BookService测试分类", actualBook.getCategoryName());
        assertEquals(EXISTING_ISBN, actualBook.getIsbn());
        assertEquals(3, actualBook.getAvailableQuantity());
    }

    /**
     * 验证没有借阅历史和库存流水的图书可以删除，删除后ISBN查询数量为0。
     */
    @Test
    void deleteBook_shouldRemoveBookWithoutRelatedRecords() {
        // Arrange（准备）：原图书没有借阅记录和库存流水，满足删除约束。

        // Act（执行）：调用图书服务删除原图书。
        bookService.deleteBook(existingBook.getId());

        // Assert（断言）：原ISBN对应图书记录数从1变为0。
        assertEquals(0, bookMapper.countByIsbn(EXISTING_ISBN, null));
    }

    /**
     * 构造库存为3的上架图书，保证各用例使用一致的初始数据。
     *
     * @param bookName 书名
     * @param author 作者
     * @param isbn 图书ISBN
     * @return 完整图书测试数据
     */
    private Book buildBook(String bookName, String author, String isbn) {
        Book book = new Book();
        book.setCategoryId(category.getId());
        book.setBookName(bookName);
        book.setAuthor(author);
        book.setIsbn(isbn);
        book.setPublisher("测试出版社");
        book.setPublishDate(LocalDate.of(2026, 1, 1));
        book.setPrice(new BigDecimal("49.80"));
        book.setTotalQuantity(3);
        book.setAvailableQuantity(3);
        book.setLocation("测试书库-01排");
        book.setStatus(1);
        return book;
    }
}