package com.couple.aiapp.chat;

import java.util.UUID;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.couple.aiapp.booking.BookingTools;

import reactor.core.publisher.Flux;

/**
 * 对话服务：封装 Spring AI 的 {@link ChatClient}，对上提供同步与流式两种调用。
 *
 * <p>每次请求都注入：</p>
 * <ul>
 *     <li>领域系统提示词（客服人设 + 业务规则），来自 {@code prompts/system.txt}；</li>
 *     <li>业务工具 {@link BookingTools}，让模型能查询钓位、预订/取消订单；</li>
 *     <li>多轮记忆 {@link MessageChatMemoryAdvisor}，按 {@code conversationId} 记住上下文。</li>
 * </ul>
 */
@Service
public class ChatService {

    private final ChatClient chatClient;
    private final BookingTools bookingTools;
    private final MessageChatMemoryAdvisor chatMemoryAdvisor;
    private final Resource systemPrompt = new ClassPathResource("prompts/system.txt");

    public ChatService(ChatClient.Builder builder, BookingTools bookingTools,
                       MessageChatMemoryAdvisor chatMemoryAdvisor) {
        this.bookingTools = bookingTools;
        this.chatMemoryAdvisor = chatMemoryAdvisor;
        this.chatClient = builder.build();
    }

    /**
     * 同步对话，返回完整的回复字符串。
     */
    public String chat(String message, String conversationId) {
        return chatClient.prompt()
                .system(systemPrompt)
                .advisors(chatMemoryAdvisor)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, resolveConversationId(conversationId)))
                .tools(bookingTools)
                .user(message)
                .call()
                .content();
    }

    /**
     * 流式对话，逐段返回模型生成的内容。
     */
    public Flux<String> stream(String message, String conversationId) {
        return chatClient.prompt()
                .system(systemPrompt)
                .advisors(chatMemoryAdvisor)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, resolveConversationId(conversationId)))
                .tools(bookingTools)
                .user(message)
                .stream()
                .content();
    }

    /**
     * 客户端未传会话 ID 时，视为单轮：每次生成一个全新 ID，不共享历史。
     */
    private String resolveConversationId(String conversationId) {
        return StringUtils.hasText(conversationId) ? conversationId.trim() : UUID.randomUUID().toString();
    }
}
