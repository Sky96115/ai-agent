package cn.cheniy.ai.domain.agent.service.chat;

import cn.cheniy.ai.domain.agent.adapter.repository.IAgentRepository;
import cn.cheniy.ai.domain.agent.service.IAiAgentChatService;
import cn.cheniy.ai.domain.agent.service.armory.factory.DefaultArmoryStrategyFactory;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.SystemPromptTemplate;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.springframework.ai.chat.client.advisor.AbstractChatMemoryAdvisor.CHAT_MEMORY_CONVERSATION_ID_KEY;
import static org.springframework.ai.chat.client.advisor.AbstractChatMemoryAdvisor.CHAT_MEMORY_RETRIEVE_SIZE_KEY;

/**
 * Ai智能体对话服务
 * @author cheniy
 */
@Slf4j
@Service
public class AiAgentChatService implements IAiAgentChatService {

    /**
     * 智能体仓储接口，用于查询智能体相关配置信息
     */
    @Resource
    private IAgentRepository repository;

    /**
     * PgVector向量数据库，用于RAG知识库检索
     */
    @Resource
    private PgVectorStore vectorStore;

    /**
     * 默认装配策略工厂，用于获取预配置的聊天客户端和模型
     */
    @Resource
    private DefaultArmoryStrategyFactory defaultArmoryStrategyFactory;

    @Override
    public String aiAgentChat(Long aiAgentId, String message) {
        log.info("智能体对话请求，参数 {} {}", aiAgentId, message);

        // 根据智能体ID查询关联的所有AI客户端ID列表
        List<Long> aiClientIds = repository.queryAiClientIdsByAiAgentId(aiAgentId);

        // 初始化对话内容
        String content = "";

        // 遍历所有客户端，进行级联对话
        for (Long aiClientId : aiClientIds) {
            // 获取预配置的聊天客户端
            ChatClient chatClient = defaultArmoryStrategyFactory.chatClient(aiClientId);

            // 执行对话，将用户消息和前一轮结果组合
            content = chatClient.prompt(message + "，" + content)
                    .system(s -> s.param("current_date", LocalDate.now().toString())) // 设置当前日期参数
                    .advisors(a -> a
                            .param(CHAT_MEMORY_CONVERSATION_ID_KEY, "chatId-101") // 设置对话ID
                            .param(CHAT_MEMORY_RETRIEVE_SIZE_KEY, 100)) // 设置记忆检索大小
                    .call().content();

            log.info("智能体对话进行，客户端ID {}", aiClientId);
        }

        log.info("智能体对话请求，结果 {} {}", aiAgentId, content);

        return content;
    }

    @Override
    public Flux<ChatResponse> aiAgentChatStream(Long aiAgentId, Long ragId, String message) {
        log.info("智能体对话请求，参数 aiAgentId {} message {}", aiAgentId, message);

        // 查询智能体关联的模型ID
        Long modelId = repository.queryAiClientModelIdByAgentId(aiAgentId);

        // 获取预配置的对话模型
        ChatModel chatModel = defaultArmoryStrategyFactory.chatModel(modelId);

        // 构建消息列表
        List<Message> messages = new ArrayList<>();

        // 如果指定了RAG知识库ID，则进行知识库检索
        if (null != ragId && 0 != ragId){
            // 查询RAG知识库标签
            String tag = repository.queryRagKnowledgeTag(ragId);

            // 构建向量检索请求
            SearchRequest searchRequest = SearchRequest.builder()
                    .query(message) // 使用用户消息作为检索查询
                    .topK(5) // 返回最相关的5个文档
                    .filterExpression("knowledge == '" + tag + "'") // 按知识库标签过滤
                    .build();

            // 执行相似性搜索
            List<Document> documents = vectorStore.similaritySearch(searchRequest);

            // 将检索到的文档内容合并
            String documentCollectors = documents.stream().map(Document::getFormattedContent).collect(Collectors.joining());

            // 构建RAG系统消息，指导AI基于检索到的文档回答
            Message ragMessage = new SystemPromptTemplate("""
                Use the information from the DOCUMENTS section to provide accurate answers but act as if you knew this information innately.
                If unsure, simply state that you don't know.
                Another thing you need to note is that your reply must be in Chinese!
                DOCUMENTS:
                    {documents}
                """).createMessage(Map.of("documents", documentCollectors));

            // 添加用户消息和RAG系统消息
            messages.add(new UserMessage(message));
            messages.add(ragMessage);
        } else {
            // 不使用RAG时，只添加用户消息
            messages.add(new UserMessage(message));
        }

        // 返回流式响应
        return chatModel.stream(Prompt.builder()
                .messages(messages)
                .build());
    }

}
