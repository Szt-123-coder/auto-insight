package com.autoinsight.knowledge.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class KbDocument {
    public static final String PROCESSING = "PROCESSING";
    public static final String READY = "READY";
    public static final String FAILED = "FAILED";

    private Long id;
    private String title;
    private String fileName;
    private Long fileSize;
    private Integer chunkCount;
    private String status;
    private String errorMsg;
    private Long createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
