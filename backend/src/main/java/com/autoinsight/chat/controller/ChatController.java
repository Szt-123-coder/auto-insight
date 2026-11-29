package com.autoinsight.chat.controller;

import com.autoinsight.chat.dto.*;
import com.autoinsight.chat.service.ChatService;
import com.autoinsight.common.PageResult;
import com.autoinsight.common.Result;
import com.autoinsight.common.UserContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.List;

@Validated
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    /**
     * 流式问答（SSE）。用 POST 而不是 EventSource 的 GET，是因为问题可能很长、且不应出现在 URL/访问日志里；
     * 前端用 fetch + ReadableStream 解析事件流。
     */
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<StreamEvent>> stream(@Valid @RequestBody ChatRequest request) {
        // UserContext 基于 ThreadLocal，必须在切换到 Reactor 线程之前取出
        Long userId = UserContext.get();
        return chatService.stream(userId, request)
                .map(e -> ServerSentEvent.builder(e).event(e.type()).build());
    }

    @GetMapping("/conversations")
    public Result<PageResult<ConversationVO>> list(@RequestParam(defaultValue = "1") @Min(1) int page,
                                                   @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return Result.ok(chatService.listConversations(UserContext.get(), page, size));
    }

    @GetMapping("/conversations/{id}/messages")
    public Result<List<MessageVO>> messages(@PathVariable Long id) {
        return Result.ok(chatService.listMessages(UserContext.get(), id));
    }

    @PatchMapping("/conversations/{id}")
    public Result<Void> rename(@PathVariable Long id, @Valid @RequestBody RenameRequest req) {
        chatService.rename(UserContext.get(), id, req.title());
        return Result.ok();
    }

    @DeleteMapping("/conversations/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        chatService.delete(UserContext.get(), id);
        return Result.ok();
    }
}
