package com.autoinsight.chat.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ChatMessage {
    public static final String ROLE_USER = "user";
    public static final String ROLE_ASSISTANT = "assistant";

    private Long id;
    private Long conversationId;
    /** user / assistant */
    private String role;
    private String content;
    /** 知识库模式下引用的片段（JSON 数组字符串） */
    private String sources;
    private LocalDateTime createdAt;
}
