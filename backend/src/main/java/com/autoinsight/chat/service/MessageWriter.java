package com.autoinsight.chat.service;

import com.autoinsight.chat.entity.ChatMessage;
import com.autoinsight.chat.mapper.ChatMessageMapper;
import com.autoinsight.chat.mapper.ConversationMapper;
import com.autoinsight.infra.CacheKeys;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * 异步落库 AI 回答。流式回答结束的回调运行在 Reactor 线程上，
 * 不应在那里做阻塞的 JDBC 操作，因此切换到业务线程池。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MessageWriter {

    private final ChatMessageMapper messageMapper;
    private final ConversationMapper conversationMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    @Async("bizExecutor")
    public void saveAssistant(Long userId, Long conversationId, String content, String sourcesJson) {
        ChatMessage msg = new ChatMessage();
        msg.setConversationId(conversationId);
        msg.setRole(ChatMessage.ROLE_ASSISTANT);
        msg.setContent(content);
        msg.setSources(sourcesJson);
        messageMapper.insert(msg);
        conversationMapper.touch(conversationId);
        // 会话 updated_at 变化会影响列表排序，删除缓存（Cache-Aside：先写库，再删缓存）
        redisTemplate.delete(CacheKeys.conversationList(userId));
        log.debug("assistant 消息已保存 conv={} len={}", conversationId, content.length());
    }
}
