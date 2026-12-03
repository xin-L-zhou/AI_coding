package com.library.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 图书分类实体，对应 category 表。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
@NoArgsConstructor
public class Category {

    private Integer id;
    private Integer parentId;
    private String categoryName;
    private Integer sortNo;
    private String description;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
}