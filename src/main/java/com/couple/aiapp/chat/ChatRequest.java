package com.couple.aiapp.chat;

/**
 * 对话请求体。
 *
 * @param message        用户输入的消息内容
 * @param conversationId 会话 ID，用于多轮记忆；同一会话应传同一个值，不传则为单轮
 */
public record ChatRequest(String message, String conversationId) {

}
