package com.autoinsight.chat.dto;

import java.time.LocalDateTime;

public record ConversationVO(Long id, String title, String mode, LocalDateTime updatedAt) {
}
