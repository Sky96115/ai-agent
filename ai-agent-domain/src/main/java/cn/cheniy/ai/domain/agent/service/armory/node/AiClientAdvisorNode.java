package cn.cheniy.ai.domain.agent.service.armory.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import cn.cheniy.ai.domain.agent.model.entity.AiAgentEngineStarterEntity;
import cn.cheniy.ai.domain.agent.model.valobj.AiClientAdvisorVO;
import cn.cheniy.ai.domain.agent.service.armory.AbstractArmorySupport;
import cn.cheniy.ai.domain.agent.service.armory.factory.DefaultArmoryStrategyFactory;
import cn.cheniy.ai.domain.agent.service.armory.factory.element.RagAnswerAdvisor;
import com.alibaba.fastjson.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.advisor.PromptChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * AI客户端顾问装配节点
 * @author cheniy
 */
@Slf4j
@Component
public class AiClientAdvisorNode extends AbstractArmorySupport {
    /**
     * AI客户端模型节点，下一个处理节点
     */
    @Resource
    private AiClientModelNode aiClientModelNode;

    /**
     * 向量存储，用于RAG顾问的知识检索
     */
    @Resource
    private VectorStore vectorStore;

    /**
     * 执行AI客户端顾问装配的核心方法
     */
    @Override
    protected String doApply(AiAgentEngineStarterEntity requestParameter, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws Exception {
        log.info("Ai Agent 构建，advisor 顾问节点 {}", JSON.toJSONString(requestParameter));

        // 从动态上下文获取AI客户端顾问配置列表
        List<AiClientAdvisorVO> aiClientAdvisorList = dynamicContext.getValue("aiClientAdvisorList");
        if (aiClientAdvisorList == null || aiClientAdvisorList.isEmpty()) {
            log.warn("没有可用的AI客户端顾问（advisor）配置");
            return router(requestParameter, dynamicContext); // 没有配置时直接路由到下一个节点
        }

        // 遍历顾问配置列表，为每个配置创建对应的顾问实例
        for (AiClientAdvisorVO aiClientAdvisorVO : aiClientAdvisorList) {
            // 根据配置创建顾问实例
            Advisor advisor = createAdvisor(aiClientAdvisorVO);
            // 注册顾问Bean到Spring容器
            registerBean(beanName(aiClientAdvisorVO.getId()), Advisor.class, advisor);
        }

        return router(requestParameter, dynamicContext); // 路由到下一个节点
    }

    /**
     * 获取下一个处理节点
     *
     * @param requestParameter 请求参数
     * @param dynamicContext 动态上下文
     * @return 下一个策略处理器（AI客户端模型节点）
     * @throws Exception 处理异常
     */
    @Override
    public StrategyHandler<AiAgentEngineStarterEntity, DefaultArmoryStrategyFactory.DynamicContext, String> get(AiAgentEngineStarterEntity requestParameter, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws Exception {
        return aiClientModelNode;
    }

    /**
     * 生成AI客户端顾问的Bean名称
     *
     * @param id 顾问ID
     * @return Bean名称
     */
    @Override
    protected String beanName(Long id) {
        return "AiClientAdvisor_" + id;
    }

    /**
     * 根据配置创建对应类型的顾问实例
     * 支持多种顾问类型：聊天记忆顾问、RAG回答顾问等
     *
     * @param aiClientAdvisorVO 顾问配置值对象
     * @return 创建的顾问实例
     */
    private Advisor createAdvisor(AiClientAdvisorVO aiClientAdvisorVO) {
        String advisorType = aiClientAdvisorVO.getAdvisorType();
        switch (advisorType) {
            case "ChatMemory" -> {
                // 创建聊天记忆顾问，用于维护对话上下文
                AiClientAdvisorVO.ChatMemory chatMemory = aiClientAdvisorVO.getChatMemory();
                return new PromptChatMemoryAdvisor(MessageWindowChatMemory.builder()
                        .maxMessages(chatMemory.getMaxMessages()) // 设置最大记忆消息数量
                        .build());
            }
            case "RagAnswer" -> {
                // 创建RAG回答顾问，用于基于知识库的智能回答
                AiClientAdvisorVO.RagAnswer ragAnswer = aiClientAdvisorVO.getRagAnswer();
                return new RagAnswerAdvisor(vectorStore, SearchRequest.builder()
                        .topK(ragAnswer.getTopK()) // 设置检索返回的文档数量
                        .filterExpression(ragAnswer.getFilterExpression())
                        .build());
            }
        }

        throw new RuntimeException("err! advisorType " + advisorType + " not exist!");
    }

}
