package com.couple.aiapp.config;

import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 多轮对话记忆配置。
 *
 * <p>用内存版 {@link MessageWindowChatMemory} 保存每个会话最近的消息，
 * 并注册 {@link MessageChatMemoryAdvisor}，让 {@code ChatClient} 在每次请求前
 * 把历史消息注入、请求后把新消息写回。</p>
 *
 * <p>当前为内存实现，应用重启后记忆清空；后续可替换为持久化实现（如 Redis / 数据库）。</p>
 */
@Configuration
public class ChatMemoryConfig {

    @Bean
    ChatMemory chatMemory() {
        return MessageWindowChatMemory.builder()
                .chatMemoryRepository(new InMemoryChatMemoryRepository())
                .maxMessages(20)
                .build();
    }

    @Bean
    MessageChatMemoryAdvisor chatMemoryAdvisor(ChatMemory chatMemory) {
        return MessageChatMemoryAdvisor.builder(chatMemory).build();
    }
}
