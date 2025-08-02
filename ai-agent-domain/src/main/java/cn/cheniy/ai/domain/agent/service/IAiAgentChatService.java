package cn.cheniy.ai.domain.agent.service;

import org.springframework.ai.chat.model.ChatResponse;
import reactor.core.publisher.Flux;

/**
 * Ai智能体对话服务接口
 * @author cheniy
 */
public interface IAiAgentChatService {

    /**
     * 智能体对话
     * @param aiAgentId 智能体ID
     * @param message 用户消息内容
     * @return 智能体回复内容
     */
    String aiAgentChat(Long aiAgentId, String message);

    /**
     * 智能体RAG流式对话
     * @param aiAgentId 智能体ID
     * @param ragId RAG知识库ID，可为null
     * @param message 用户消息内容
     * @return 流式响应对象
     */
    Flux<ChatResponse> aiAgentChatStream(Long aiAgentId, Long ragId, String message);

}