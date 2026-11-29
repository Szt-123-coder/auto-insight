package com.autoinsight.chat.dto;

import com.autoinsight.knowledge.dto.SourceChunk;

import java.util.List;

/**
 * SSE 事件负载。用 JSON 包一层而不是直接推纯文本，
 * 是为了避免模型输出里的换行符破坏 SSE 的 data: 行格式。
 *
 * @param type meta（首包：会话 id + 引用来源）/ delta（增量内容）/ done / error
 */
public record StreamEvent(String type, Long conversationId, String content, List<SourceChunk> sources) {

    public static StreamEvent meta(Long conversationId, List<SourceChunk> sources) {
        return new StreamEvent("meta", conversationId, null, sources);
    }

    public static StreamEvent delta(String content) {
        return new StreamEvent("delta", null, content, null);
    }

    public static StreamEvent done() {
        return new StreamEvent("done", null, null, null);
    }

    public static StreamEvent error(String msg) {
        return new StreamEvent("error", null, msg, null);
    }
}
