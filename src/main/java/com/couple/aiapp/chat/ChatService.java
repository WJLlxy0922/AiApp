package com.couple.aiapp.chat;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import com.couple.aiapp.booking.BookingTools;

import reactor.core.publisher.Flux;

/**
 * 对话服务：封装 Spring AI 的 {@link ChatClient}，对上提供同步与流式两种调用。
 *
 * <p>每次请求都注入：</p>
 * <ul>
 *     <li>领域系统提示词（客服人设 + 业务规则），来自 {@code prompts/system.txt}；</li>
 *     <li>业务工具 {@link BookingTools}，让模型能查询钓位、预订/取消订单。</li>
 * </ul>
 */
@Service
public class ChatService {

    private final ChatClient chatClient;
    private final BookingTools bookingTools;
    private final Resource systemPrompt = new ClassPathResource("prompts/system.txt");

    public ChatService(ChatClient.Builder builder, BookingTools bookingTools) {
        this.bookingTools = bookingTools;
        this.chatClient = builder.build();
    }

    /**
     * 同步对话，返回完整的回复字符串。
     */
    public String chat(String message) {
        return chatClient.prompt()
                .system(systemPrompt)
                .tools(bookingTools)
                .user(message)
                .call()
                .content();
    }

    /**
     * 流式对话，逐段返回模型生成的内容。
     */
    public Flux<String> stream(String message) {
        return chatClient.prompt()
                .system(systemPrompt)
                .tools(bookingTools)
                .user(message)
                .stream()
                .content();
    }
}
