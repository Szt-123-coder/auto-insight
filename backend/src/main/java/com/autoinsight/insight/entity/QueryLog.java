package com.autoinsight.insight.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class QueryLog {
    private Long id;
    private Long userId;
    private String question;
    private String generatedSql;
    private String chartType;
    private Integer rowCount;
    private Integer costMs;
    private Integer success;
    private String errorMsg;
    private Integer fromCache;
    private LocalDateTime createdAt;
}
