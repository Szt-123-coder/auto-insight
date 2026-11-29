package com.autoinsight.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * @param conversationId 为空表示新建会话
 * @param content        用户问题
 * @param mode           general 通用问答 / kb 售后知识库问答（仅新建会话时生效）
 */
public record ChatRequest(
        Long conversationId,
        @NotBlank(message = "问题不能为空")
        @Size(max = 4000, message = "问题不能超过 4000 字")
        String content,
        @Pattern(regexp = "general|kb", message = "mode 只能是 general 或 kb")
        String mode) {

    public String modeOrDefault() {
        return mode == null ? "general" : mode;
    }
}
