package com.autoinsight.knowledge.dto;

/**
 * 检索命中的知识片段，回传给前端用于"引用来源"展示。
 */
public record SourceChunk(Long docId, String title, String snippet, Double score) {
}
