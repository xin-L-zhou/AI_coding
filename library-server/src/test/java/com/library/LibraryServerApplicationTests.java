package com.library;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * 后端应用上下文加载测试，验证 Spring 配置和组件能够正常装配。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@SpringBootTest
class LibraryServerApplicationTests {

    /**
     * 加载完整应用上下文；启动过程中发生配置或依赖错误时测试失败。
     */
    @Test
    void contextLoads() {
    }

}