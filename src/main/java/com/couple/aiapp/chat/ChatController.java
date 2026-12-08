package com.couple.aiapp.chat;

import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/**
 * 对话接口。
 *
 * <ul>
 *     <li>POST /api/chat          同步对话</li>
 *     <li>GET  /api/chat?message= 同步对话（便于浏览器直接测试）</li>
 *     <li>POST /api/chat/stream   流式对话（SSE）</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    /**
     * 同步对话。
     * 请求体示例：{"message": "你好", "conversationId": "xxx"}
     */
    @PostMapping
    public ChatResponse chat(@RequestBody ChatRequest request) {
        String message = requireMessage(request);
        return new ChatResponse(chatService.chat(message, request.conversationId()));
    }

    /**
     * 同步对话（GET 形式）。
     */
    @GetMapping
    public ChatResponse chatByGet(@RequestParam("message") String message) {
        if (!StringUtils.hasText(message)) {
            throw new IllegalArgumentException("message 不能为空");
        }
        return new ChatResponse(chatService.chat(message.trim(), null));
    }

    /**
     * 流式对话（SSE），逐段返回生成内容。
     */
    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> stream(@RequestBody ChatRequest request) {
        return chatService.stream(requireMessage(request), request.conversationId());
    }

    private String requireMessage(ChatRequest request) {
        if (request == null || !StringUtils.hasText(request.message())) {
            throw new IllegalArgumentException("message 不能为空");
        }
        return request.message().trim();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }
}
