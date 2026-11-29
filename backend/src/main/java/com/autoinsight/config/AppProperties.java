package com.autoinsight.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app")
public record AppProperties(Chat chat, Insight insight, Knowledge knowledge) {

    public record Chat(int historyWindow, int rateLimitPerMinute) {
    }

    public record Insight(int maxRows, int queryTimeoutSeconds, int cacheTtlMinutes, List<String> allowedTables) {
    }

    public record Knowledge(String indexName, String prefix, int topK, double similarityThreshold) {
    }
}
