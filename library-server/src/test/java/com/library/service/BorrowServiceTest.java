package com.library.service;

import com.library.dto.BorrowCreateRequest;
import com.library.dto.UserSaveRequest;
import com.library.entity.Book;
import com.library.entity.BorrowRecord;
import com.library.entity.Category;
import com.library.entity.Role;
import com.library.mapper.BookMapper;
import com.library.mapper.BorrowMapper;
import com.library.mapper.CategoryMapper;
import com.library.mapper.RoleMapper;
import com.library.mapper.UserMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 借阅服务集成测试，验证借书扣减库存和还书恢复库存的事务结果。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@SpringBootTest
@Transactional
class BorrowServiceTest {

    /** 归还用例方法名，用于仅在归还场景准备一条在借记录。 */
    private static final String RETURN_TEST_METHOD =
            "returnBook_shouldRestoreAvailableQuantityFromTwoToThree";
    /** 测试读者账号使用纯数字，符合学号工号规则。 */
    private static final String TEST_USERNAME = "9999990001";

    @Autowired
    private BorrowService borrowService;
    @Autowired
    private BorrowMapper borrowMapper;
    @Autowired
    private BookMapper bookMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private RoleMapper roleMapper;
    @Autowired
    private CategoryMapper categoryMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Integer roleId;
    private Integer readerId;
    private Integer categoryId;
    private Integer bookId;
    private Integer borrowedRecordId;
    private BorrowCreateRequest borrowRequest;

    /**
     * 每个用例执行前创建测试角色、读者和三本库存图书，归还用例额外准备在借记录。
     *
     * @param testInfo 当前测试信息，用于识别是否需要归还在借数据
     */
    @BeforeEach
    void setUp(TestInfo testInfo) {
        Role role = new Role();
        role.setRoleCode("BORROW_SERVICE_TEST");
        role.setRoleName("借还测试读者");
        role.setDescription("仅用于借阅服务集成测试");
        roleMapper.insertRole(role);
        roleId = role.getId();
        roleMapper.insertPermissions(roleId, List.of("borrow:create", "borrow:return"));

        UserSaveRequest reader = new UserSaveRequest();
        reader.setRoleId(roleId);
        reader.setUsername(TEST_USERNAME);
        reader.setRealName("借还测试读者");
        reader.setGender(1);
        reader.setPhone("13900009999");
        reader.setEmail("borrow-service-test@example.com");
        String encodedPassword = new BCryptPasswordEncoder().encode("123456");
        userMapper.insertUser(reader, encodedPassword);
        readerId = userMapper.selectLoginCredential(TEST_USERNAME).getId();

        Category category = new Category();
        category.setCategoryName("BorrowService测试分类");
        category.setSortNo(999);
        category.setDescription("仅用于借阅服务集成测试");
        categoryMapper.insert(category);
        categoryId = category.getId();

        Book book = new Book();
        book.setCategoryId(categoryId);
        book.setBookName("借还测试图书");
        book.setAuthor("借还测试作者");
        book.setIsbn("BORROW-SERVICE-0001");
        book.setPublisher("测试出版社");
        book.setPublishDate(LocalDate.of(2026, 1, 1));
        book.setTotalQuantity(3);
        book.setAvailableQuantity(3);
        book.setLocation("测试书库-03排");
        book.setStatus(1);
        bookMapper.insert(book);
        bookId = book.getId();

        borrowRequest = new BorrowCreateRequest();
        borrowRequest.setUserId(readerId);
        borrowRequest.setBookId(bookId);
        borrowRequest.setBorrowDays(30);
        borrowRequest.setRemark("借书测试");

        // 归还用例必须先存在一条未归还记录，并将可借库存从3调整为2。
        if (testInfo.getTestMethod().orElseThrow().getName().equals(RETURN_TEST_METHOD)) {
            LocalDateTime borrowTime = LocalDateTime.now().minusDays(1);
            BorrowRecord borrowedRecord = new BorrowRecord();
            borrowedRecord.setBookId(bookId);
            borrowedRecord.setUserId(readerId);
            borrowedRecord.setBorrowTime(borrowTime);
            borrowedRecord.setDueTime(borrowTime.plusDays(30));
            borrowedRecord.setRemark("归还测试在借数据");
            borrowMapper.insert(borrowedRecord);
            borrowedRecordId = borrowedRecord.getId();
            bookMapper.decreaseAvailableQuantity(bookId);
        }
    }

    /**
     * 每个用例执行后依次清理借阅、图书、用户和角色权限，避免外键约束冲突。
     */
    @AfterEach
    void tearDown() {
        if (readerId != null) {
            jdbcTemplate.update("DELETE FROM borrow WHERE user_id = ?", readerId);
        }
        if (bookId != null) {
            bookMapper.deleteById(bookId);
        }
        if (categoryId != null) {
            categoryMapper.deleteById(categoryId);
        }
        if (readerId != null) {
            userMapper.deleteById(readerId);
        }
        if (roleId != null) {
            roleMapper.deletePermissionsByRoleId(roleId);
            roleMapper.deleteById(roleId);
        }
    }

    /**
     * 验证借书生成30天借阅记录，未归还数量变为1且可借库存从3扣减为2。
     */
    @Test
    void borrowBook_shouldDecreaseAvailableQuantityFromThreeToTwo() {
        // Arrange（准备）：读者状态正常，图书已上架且总库存、可借库存均为3。

        // Act（执行）：当前读者为本人借出指定图书，借期30天。
        BorrowRecord result = borrowService.borrowBook(readerId, borrowRequest);

        // Assert（断言）：生成1条借阅中记录，到期日相差30天，可借库存3变为2。
        assertEquals(readerId, result.getUserId());
        assertEquals(bookId, result.getBookId());
        assertEquals("借阅中", result.getStatus());
        assertEquals(0, result.getRenewCount());
        assertEquals(30L, ChronoUnit.DAYS.between(result.getBorrowTime(), result.getDueTime()));
        assertEquals(1, borrowMapper.countActiveByUserId(readerId));
        Book actualBook = bookMapper.selectById(bookId);
        assertEquals(3, actualBook.getTotalQuantity());
        assertEquals(2, actualBook.getAvailableQuantity());
    }

    /**
     * 验证还书将记录改为已归还，未归还数量归零且可借库存从2恢复为3。
     */
    @Test
    void returnBook_shouldRestoreAvailableQuantityFromTwoToThree() {
        // Arrange（准备）：@BeforeEach已创建在借记录，图书可借库存已从3扣减为2。

        // Act（执行）：当前读者归还本人在借图书。
        BorrowRecord result = borrowService.returnBook(readerId, borrowedRecordId);

        // Assert（断言）：记录状态为已归还，未归还数量变为0，可借库存2恢复为3。
        assertEquals(borrowedRecordId, result.getId());
        assertEquals("已归还", result.getStatus());
        assertEquals(0, result.getRenewCount());
        assertEquals(0, borrowMapper.countActiveByUserId(readerId));
        Book actualBook = bookMapper.selectById(bookId);
        assertEquals(3, actualBook.getTotalQuantity());
        assertEquals(3, actualBook.getAvailableQuantity());
    }
}