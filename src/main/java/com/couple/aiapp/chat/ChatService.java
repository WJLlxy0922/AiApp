package com.couple.aiapp.chat;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

/**
 * 对话服务：封装 Spring AI 的 {@link ChatClient}，对上提供同步与流式两种调用。
 */
@Service
public class ChatService {

    private final ChatClient chatClient;
    

    public ChatService(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    /**
     * 同步对话，返回完整的回复字符串。
     */
    public String chat(String message) {
        return chatClient.prompt()
                .user(message)
                .call()
                .content();
    }

    /**
     * 流式对话，逐段返回模型生成的内容。
     */
    public Flux<String> stream(String message) {
        return chatClient.prompt()
                .user(message)
                .stream()
                .content();
    }
}
