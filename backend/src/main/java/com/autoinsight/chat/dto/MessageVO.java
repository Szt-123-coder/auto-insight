package com.autoinsight.chat.dto;

import com.autoinsight.knowledge.dto.SourceChunk;

import java.time.LocalDateTime;
import java.util.List;

public record MessageVO(Long id, String role, String content, List<SourceChunk> sources, LocalDateTime createdAt) {
}
