package com.library;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 图书馆管理系统后端启动类。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@SpringBootApplication
public class LibraryServerApplication {

	/**
	 * 启动Spring Boot应用。
	 * @param args 命令行启动参数
	 */
	public static void main(String[] args) {
		SpringApplication.run(LibraryServerApplication.class, args);
	}

}