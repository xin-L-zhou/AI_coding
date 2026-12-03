-- 创建并选择数据库
CREATE DATABASE IF NOT EXISTS `library`
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE `library`;

-- 角色表
CREATE TABLE `role` (
    `id` INT NOT NULL AUTO_INCREMENT COMMENT '角色ID',
    `role_name` VARCHAR(50) NOT NULL COMMENT '角色名称',
    `role_code` VARCHAR(50) NOT NULL COMMENT '角色编码',
    `description` VARCHAR(255) DEFAULT NULL COMMENT '角色描述',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_role_name` (`role_name`),
    UNIQUE KEY `uk_role_code` (`role_code`)
) ENGINE = INNODB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '角色表';

-- 角色权限关系表
CREATE TABLE `role_permission` (
    `role_id` INT NOT NULL COMMENT '角色ID',
    `permission_code` VARCHAR(64) NOT NULL COMMENT '权限编码',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '分配时间',
    PRIMARY KEY (`role_id`, `permission_code`),
    CONSTRAINT `fk_role_permission_role`
        FOREIGN KEY (`role_id`) REFERENCES `role` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = INNODB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '角色权限关系表';

-- 图书分类表
CREATE TABLE `category` (
    `id` INT NOT NULL AUTO_INCREMENT COMMENT '分类ID',
    `parent_id` INT DEFAULT NULL COMMENT '父分类ID，NULL表示顶级分类',
    `category_name` VARCHAR(100) NOT NULL COMMENT '分类名称',
    `sort_no` INT NOT NULL DEFAULT 0 COMMENT '排序号，数值越小越靠前',
    `description` VARCHAR(255) DEFAULT NULL COMMENT '分类描述',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_category_name` (`category_name`),
    KEY `idx_category_parent_id` (`parent_id`),
    CONSTRAINT `fk_category_parent`
        FOREIGN KEY (`parent_id`) REFERENCES `category` (`id`)
        ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = INNODB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '图书分类表';

-- 图书表
CREATE TABLE `book` (
    `id` INT NOT NULL AUTO_INCREMENT COMMENT '图书ID',
    `category_id` INT NOT NULL COMMENT '分类ID',
    `book_name` VARCHAR(200) NOT NULL COMMENT '图书名称',
    `author` VARCHAR(100) NOT NULL COMMENT '作者',
    `isbn` VARCHAR(20) DEFAULT NULL COMMENT '国际标准书号',
    `publisher` VARCHAR(100) DEFAULT NULL COMMENT '出版社',
    `publish_date` DATE DEFAULT NULL COMMENT '出版日期',
    `price` DECIMAL(10, 2) DEFAULT NULL COMMENT '图书价格',
    `total_quantity` INT NOT NULL DEFAULT 0 COMMENT '图书总数量',
    `available_quantity` INT NOT NULL DEFAULT 0 COMMENT '可借阅数量',
    `location` VARCHAR(100) DEFAULT NULL COMMENT '馆藏位置',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '图书状态：0-下架，1-上架',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_book_isbn` (`isbn`),
    KEY `idx_book_category_id` (`category_id`),
    CONSTRAINT `fk_book_category`
        FOREIGN KEY (`category_id`) REFERENCES `category` (`id`)
        ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = INNODB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '图书表';

-- 用户表
CREATE TABLE `user` (
    `id` INT NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    `role_id` INT NOT NULL COMMENT '角色ID',
    `username` VARCHAR(50) NOT NULL COMMENT '登录用户名',
    `password` VARCHAR(255) NOT NULL COMMENT '登录密码，存储加密后的密码',
    `real_name` VARCHAR(50) NOT NULL COMMENT '真实姓名',
    `gender` TINYINT DEFAULT NULL COMMENT '性别：0-未知，1-男，2-女',
    `phone` VARCHAR(20) DEFAULT NULL COMMENT '手机号码',
    `email` VARCHAR(100) DEFAULT NULL COMMENT '电子邮箱',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '用户状态：0-禁用，1-启用',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_username` (`username`),
    KEY `idx_user_role_id` (`role_id`),
    CONSTRAINT `fk_user_role`
        FOREIGN KEY (`role_id`) REFERENCES `role` (`id`)
        ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = INNODB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '用户表';

-- 借阅表
CREATE TABLE `borrow` (
    `id` INT NOT NULL AUTO_INCREMENT COMMENT '借阅记录ID',
    `book_id` INT NOT NULL COMMENT '图书ID',
    `user_id` INT NOT NULL COMMENT '借阅用户ID',
    `borrow_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '借阅时间',
    `due_time` DATETIME NOT NULL COMMENT '应还时间',
    `return_time` DATETIME DEFAULT NULL COMMENT '实际归还时间',
    `renew_count` INT NOT NULL DEFAULT 0 COMMENT '续借次数',
    `status` ENUM('借阅中', '已归还', '已逾期') NOT NULL DEFAULT '借阅中' COMMENT '借阅状态：借阅中、已归还、已逾期',
    `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_borrow_book_id` (`book_id`),
    KEY `idx_borrow_user_id` (`user_id`),
    CONSTRAINT `fk_borrow_book`
        FOREIGN KEY (`book_id`) REFERENCES `book` (`id`)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT `fk_borrow_user`
        FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
        ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = INNODB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '图书借阅记录表';

-- ============================================================
-- 图书库存流水表
-- 用途：记录图书入库、出库、报损三种库存变动，便于追踪每次库存调整。
-- 每次变动同时保存变动前后的总库存和可借库存，用于核对 book 表中的当前库存。
-- 库存变动与流水写入必须在同一个数据库事务中完成，任一步失败则全部回滚。
-- 登录模块完成前，operator_id 允许为空，operator_name 暂记为“系统管理员”；
-- 登录模块完成后，操作人信息应从当前登录用户中获取，不能信任前端提交的操作人。
-- ============================================================
CREATE TABLE IF NOT EXISTS `book_stock_record` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '库存流水ID，数据库自动生成的主键',
    `book_id` INT NOT NULL COMMENT '图书ID，关联 book 表的 id，标识本次变动属于哪本图书',
    `change_type` VARCHAR(20) NOT NULL COMMENT '库存变动类型：INBOUND-入库，OUTBOUND-出库，DAMAGE-报损',
    `quantity` INT NOT NULL COMMENT '本次变动数量，必须大于0；入库为增加，出库和报损为减少',
    `before_total_quantity` INT NOT NULL COMMENT '变动前总库存，记录本次操作前 book.total_quantity 的值',
    `after_total_quantity` INT NOT NULL COMMENT '变动后总库存，记录本次操作后 book.total_quantity 的值',
    `before_available_quantity` INT NOT NULL COMMENT '变动前可借库存，记录本次操作前 book.available_quantity 的值',
    `after_available_quantity` INT NOT NULL COMMENT '变动后可借库存，记录本次操作后 book.available_quantity 的值',
    `reason` VARCHAR(500) NOT NULL COMMENT '变动原因，例如新购入库、馆际调出或图书破损报损',
    `operator_id` INT DEFAULT NULL COMMENT '操作用户ID，登录模块未完成时允许为空，完成后记录当前登录用户的 id',
    `operator_name` VARCHAR(50) NOT NULL DEFAULT '系统管理员' COMMENT '操作人姓名，登录模块未完成前暂记为系统管理员，完成后记录当前登录用户姓名',
    `operate_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '库存变动时间，记录本次操作发生的时间',
    PRIMARY KEY (`id`),
    KEY `idx_stock_record_book_id` (`book_id`),
    KEY `idx_stock_record_operate_time` (`operate_time`),
    CONSTRAINT `fk_stock_record_book`
        FOREIGN KEY (`book_id`) REFERENCES `book` (`id`)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT `chk_stock_record_quantity` CHECK (`quantity` > 0),
    CONSTRAINT `chk_stock_record_type` CHECK (`change_type` IN ('INBOUND', 'OUTBOUND', 'DAMAGE')),
    CONSTRAINT `chk_stock_record_total` CHECK (`before_total_quantity` >= 0 AND `after_total_quantity` >= 0),
    CONSTRAINT `chk_stock_record_available` CHECK (
        `before_available_quantity` >= 0
        AND `after_available_quantity` >= 0
        AND `before_available_quantity` <= `before_total_quantity`
        AND `after_available_quantity` <= `after_total_quantity`
    )
) ENGINE = INNODB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '图书库存流水表，记录入库、出库、报损的操作人、原因、时间及变动前后数量';

-- 逾期处理登记表：一条借阅记录只登记一次，保留处理时的逾期快照。
CREATE TABLE IF NOT EXISTS `overdue_handle_record` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '处理记录ID',
    `borrow_id` INT NOT NULL COMMENT '借阅记录ID',
    `operator_id` INT NOT NULL COMMENT '处理人用户ID',
    `handle_type` VARCHAR(16) NOT NULL COMMENT '处理方式：RETURN-归还，RENEW-续借',
    `overdue_days` INT NOT NULL COMMENT '处理时逾期天数',
    `remark` VARCHAR(500) DEFAULT NULL COMMENT '处理备注',
    `original_due_time` DATETIME NOT NULL COMMENT '处理前原应还时间',
    `new_due_time` DATETIME DEFAULT NULL COMMENT '续借后的新应还时间',
    `handle_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '处理时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_overdue_handle_borrow` (`borrow_id`),
    KEY `idx_overdue_handle_operator` (`operator_id`),
    KEY `idx_overdue_handle_time` (`handle_time`),
    CONSTRAINT `fk_overdue_handle_borrow`
        FOREIGN KEY (`borrow_id`) REFERENCES `borrow` (`id`)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT `fk_overdue_handle_operator`
        FOREIGN KEY (`operator_id`) REFERENCES `user` (`id`)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT `chk_overdue_handle_type` CHECK (`handle_type` IN ('RETURN', 'RENEW')),
    CONSTRAINT `chk_overdue_handle_days` CHECK (`overdue_days` > 0)
) ENGINE = INNODB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '逾期归还和续借处理登记表';

-- 站内逾期通知表：同一借阅记录仅生成一条通知，重复请求返回原记录。
CREATE TABLE IF NOT EXISTS `overdue_notification` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '通知ID',
    `borrow_id` INT NOT NULL COMMENT '借阅记录ID',
    `recipient_id` INT NOT NULL COMMENT '接收人用户ID',
    `sender_id` INT NOT NULL COMMENT '通知生成人用户ID',
    `content` VARCHAR(500) NOT NULL COMMENT '通知内容',
    `send_method` VARCHAR(20) NOT NULL DEFAULT 'IN_STATION' COMMENT '发送方式：IN_STATION-站内记录',
    `notify_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '通知生成时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_overdue_notification_borrow` (`borrow_id`),
    KEY `idx_overdue_notification_recipient` (`recipient_id`, `notify_time`),
    KEY `idx_overdue_notification_sender` (`sender_id`),
    CONSTRAINT `fk_overdue_notification_borrow`
        FOREIGN KEY (`borrow_id`) REFERENCES `borrow` (`id`)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT `fk_overdue_notification_recipient`
        FOREIGN KEY (`recipient_id`) REFERENCES `user` (`id`)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT `fk_overdue_notification_sender`
        FOREIGN KEY (`sender_id`) REFERENCES `user` (`id`)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT `chk_overdue_notification_method` CHECK (`send_method` = 'IN_STATION')
) ENGINE = INNODB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '逾期站内通知记录表';