package com.autoinsight.chat.service;

import com.autoinsight.chat.dto.*;
import com.autoinsight.chat.entity.ChatMessage;
import com.autoinsight.chat.entity.Conversation;
import com.autoinsight.chat.mapper.ChatMessageMapper;
import com.autoinsight.chat.mapper.ConversationMapper;
import com.autoinsight.common.BizException;
import com.autoinsight.common.ErrorCode;
import com.autoinsight.common.PageResult;
import com.autoinsight.config.AppProperties;
import com.autoinsight.infra.CacheKeys;
import com.autoinsight.infra.RedisRateLimiter;
import com.autoinsight.knowledge.dto.SourceChunk;
import com.autoinsight.knowledge.service.KnowledgeService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.document.Document;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatService {

    /** 知识库模式的提示词模板：要求模型只依据检索到的资料作答，并标注引用编号 */
    private static final String KB_PROMPT = """
            你是汽车售后技术支持助手，请严格依据下面【参考资料】回答技师的问题。
            要求：
            1. 只使用参考资料中的信息；资料中没有的内容，直接回答"知识库中暂无相关资料"，不要编造。
            2. 排查步骤按序号列出，涉及的故障码、扭矩、油液规格等数值必须与资料一致。
            3. 在相关句子末尾用 [1]、[2] 标注引用的资料编号。

            【参考资料】
            %s
            """;

    private final ChatClient chatClient;
    private final ConversationMapper conversationMapper;
    private final ChatMessageMapper messageMapper;
    private final MessageWriter messageWriter;
    private final KnowledgeService knowledgeService;
    private final RedisRateLimiter rateLimiter;
    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;
    private final AppProperties props;

    /**
     * 流式问答主流程：
     * 限流 → 确定会话 → 读取历史 → (知识库模式)检索 → 保存用户消息 → 调用模型流式输出 → 异步保存回答
     */
    public Flux<StreamEvent> stream(Long userId, ChatRequest req) {
        rateLimiter.check("chat:" + userId, props.chat().rateLimitPerMinute(), 60);

        Conversation conv = req.conversationId() == null
                ? createConversation(userId, req.content(), req.modeOrDefault())
                : getOwnedConversation(userId, req.conversationId());

        // 先查历史再写入本轮问题，避免本轮问题被重复带入上下文
        List<Message> history = loadHistory(conv.getId());

        List<SourceChunk> sources = List.of();
        String system = null;
        if ("kb".equals(conv.getMode())) {
            List<Document> docs = knowledgeService.search(req.content());
            sources = docs.stream().map(KnowledgeService::toSource).toList();
            system = KB_PROMPT.formatted(buildContext(docs));
        }

        ChatMessage userMsg = new ChatMessage();
        userMsg.setConversationId(conv.getId());
        userMsg.setRole(ChatMessage.ROLE_USER);
        userMsg.setContent(req.content());
        messageMapper.insert(userMsg);

        StringBuilder answer = new StringBuilder();
        String sourcesJson = toJson(sources);

        ChatClient.ChatClientRequestSpec spec = chatClient.prompt().messages(history).user(req.content());
        if (system != null) {
            spec = spec.system(system);
        }

        Flux<StreamEvent> body = spec.stream().content()
                .doOnNext(answer::append)
                .map(StreamEvent::delta)
                .concatWith(Flux.just(StreamEvent.done()))
                // 正常结束才落库；客户端中途断开(cancel)时也保存已生成的部分，避免历史里只有问题没有回答
                .doOnComplete(() -> messageWriter.saveAssistant(userId, conv.getId(), answer.toString(), sourcesJson))
                .doOnCancel(() -> {
                    if (!answer.isEmpty()) {
                        messageWriter.saveAssistant(userId, conv.getId(), answer + "\n\n（回答已中断）", sourcesJson);
                    }
                })
                .onErrorResume(e -> {
                    log.error("AI 流式调用失败 conv={}", conv.getId(), e);
                    return Flux.just(StreamEvent.error(ErrorCode.AI_SERVICE_ERROR.getMessage()));
                });

        return Flux.just(StreamEvent.meta(conv.getId(), sources))
                .concatWith(body)
                .subscribeOn(Schedulers.boundedElastic());
    }

    /**
     * 会话列表。第一页最常访问，做 Redis 缓存（Cache-Aside）：
     * 读：先查缓存，未命中查库后回填；写：先改库，再删缓存。
     * TTL 加随机抖动，防止大量 key 同时过期造成缓存雪崩。
     */
    @SuppressWarnings("unchecked")
    public PageResult<ConversationVO> listConversations(Long userId, int page, int size) {
        boolean cacheable = page == 1 && size == 20;
        String key = CacheKeys.conversationList(userId);
        if (cacheable) {
            Object cached = redisTemplate.opsForValue().get(key);
            if (cached != null) {
                return objectMapper.convertValue(cached, new TypeReference<PageResult<ConversationVO>>() {
                });
            }
        }
        List<ConversationVO> records = conversationMapper.selectPageByUser(userId, (page - 1) * size, size)
                .stream()
                .map(c -> new ConversationVO(c.getId(), c.getTitle(), c.getMode(), c.getUpdatedAt()))
                .toList();
        PageResult<ConversationVO> result = new PageResult<>(records, conversationMapper.countByUser(userId), page, size);
        if (cacheable) {
            long ttl = 30 * 60 + ThreadLocalRandom.current().nextInt(300);
            redisTemplate.opsForValue().set(key, result, Duration.ofSeconds(ttl));
        }
        return result;
    }

    public List<MessageVO> listMessages(Long userId, Long conversationId) {
        getOwnedConversation(userId, conversationId);
        return messageMapper.selectByConversation(conversationId).stream()
                .map(m -> new MessageVO(m.getId(), m.getRole(), m.getContent(), parseSources(m.getSources()), m.getCreatedAt()))
                .toList();
    }

    public void rename(Long userId, Long conversationId, String title) {
        if (conversationMapper.updateTitle(conversationId, userId, title) == 0) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        redisTemplate.delete(CacheKeys.conversationList(userId));
    }

    public void delete(Long userId, Long conversationId) {
        if (conversationMapper.softDelete(conversationId, userId) == 0) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        redisTemplate.delete(CacheKeys.conversationList(userId));
    }

    // ------------------------------------------------------------------

    private Conversation createConversation(Long userId, String question, String mode) {
        Conversation conv = new Conversation();
        conv.setUserId(userId);
        conv.setTitle(question.length() > 20 ? question.substring(0, 20) + "…" : question);
        conv.setMode(mode);
        conversationMapper.insert(conv);
        redisTemplate.delete(CacheKeys.conversationList(userId));
        return conv;
    }

    /** 越权校验：会话必须属于当前用户，否则统一返回"不存在"，不暴露资源是否存在 */
    private Conversation getOwnedConversation(Long userId, Long conversationId) {
        Conversation conv = conversationMapper.selectById(conversationId);
        if (conv == null || !conv.getUserId().equals(userId)) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        return conv;
    }

    private List<Message> loadHistory(Long conversationId) {
        List<ChatMessage> recent = new ArrayList<>(messageMapper.selectRecent(conversationId, props.chat().historyWindow()));
        Collections.reverse(recent);
        return recent.stream()
                .map(m -> ChatMessage.ROLE_USER.equals(m.getRole())
                        ? (Message) new UserMessage(m.getContent())
                        : new AssistantMessage(m.getContent()))
                .toList();
    }

    private String buildContext(List<Document> docs) {
        if (docs.isEmpty()) {
            return "（未检索到相关资料）";
        }
        List<String> parts = new ArrayList<>();
        for (int i = 0; i < docs.size(); i++) {
            Document d = docs.get(i);
            parts.add("[%d]《%s》\n%s".formatted(i + 1, d.getMetadata().getOrDefault("title", ""), d.getText()));
        }
        return parts.stream().collect(Collectors.joining("\n\n"));
    }

    private String toJson(List<SourceChunk> sources) {
        if (sources.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(sources);
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    private List<SourceChunk> parseSources(String json) {
        if (json == null) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {
            });
        } catch (JsonProcessingException e) {
            return List.of();
        }
    }
}
