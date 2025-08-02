package cn.cheniy.ai.domain.agent.service.armory.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import cn.cheniy.ai.domain.agent.model.entity.AiAgentEngineStarterEntity;
import cn.cheniy.ai.domain.agent.model.valobj.AiClientSystemPromptVO;
import cn.cheniy.ai.domain.agent.model.valobj.AiClientVO;
import cn.cheniy.ai.domain.agent.service.armory.AbstractArmorySupport;
import cn.cheniy.ai.domain.agent.service.armory.factory.DefaultArmoryStrategyFactory;
import com.alibaba.fastjson.JSON;
import io.modelcontextprotocol.client.McpSyncClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * AI客户端对话对象装配节点
 * ● 每个AiClient 包含：
 *   ○ 一个模型（通过 modelBeanId 引用）
 *   ○ 多个MCP工具（通过 mcpBeanIdList 引用）
 *   ○ 多个顾问（通过 advisorBeanIdList 引用）
 *   ○ 一个系统提示（通过 systemPromptId 引用）
 *
 * @author cheniy
 */
@Slf4j
@Component
public class AiClientNode extends AbstractArmorySupport {

    @Override
    protected String doApply(AiAgentEngineStarterEntity requestParameter, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws Exception {
        log.info("Ai Agent 构建，对话模型节点 {}", JSON.toJSONString(requestParameter));

        // 从动态上下文获取AI客户端配置列表
        List<AiClientVO> aiClientVOList = dynamicContext.getValue("aiClientList");

        // 从动态上下文获取系统提示词配置映射
        Map<Long, AiClientSystemPromptVO> aiClientSystemPromptVOMap = dynamicContext.getValue("aiSystemPromptConfig");

        // 遍历每个AI客户端配置，构建对应的ChatClient
        for (AiClientVO aiClientVO : aiClientVOList){
            // 1. 设置系统提示词（预设话术）
            String defaultSystem = "AI 智能体"; // 默认系统提示词
            AiClientSystemPromptVO systemPrompt = aiClientSystemPromptVOMap.get(aiClientVO.getSystemPromptId());
            if (null != systemPrompt) {
                defaultSystem = systemPrompt.getPromptContent(); // 使用配置的系统提示词
            }

            // 2. 获取预配置的聊天模型
            OpenAiChatModel chatModel = getBean(aiClientVO.getModelBeanName());


            // 3. 组装MCP工具回调提供者
            List<McpSyncClient> mcpSyncClients = new ArrayList<>();
            List<String> mcpBeanNameList = aiClientVO.getMcpBeanNameList();
            for (String mcpBeanName : mcpBeanNameList) {
                mcpSyncClients.add(getBean(mcpBeanName)); // 获取预配置的MCP客户端
            }

            // 4. 组装顾问列表
            List<Advisor> advisors = new ArrayList<>();
            List<String> advisorBeanNameList = aiClientVO.getAdvisorBeanNameList();
            for (String advisorBeanName : advisorBeanNameList) {
                advisors.add(getBean(advisorBeanName)); // 获取预配置的顾问
            }
            // 将顾问列表转换为数组
            Advisor[] advisorArray = advisors.toArray(new Advisor[]{});

            // 5. 构建完整的ChatClient对象
            ChatClient chatClient = ChatClient.builder(chatModel)
                    .defaultSystem(defaultSystem) // 设置默认系统提示词
                    .defaultToolCallbacks(new SyncMcpToolCallbackProvider(mcpSyncClients.toArray(new McpSyncClient[]{}))) // 设置工具回调
                    .defaultAdvisors(advisorArray) // 设置顾问
                    .build();

            // 6. 注册ChatClient到Spring容器中
            registerBean(beanName(aiClientVO.getClientId()), ChatClient.class, chatClient);
        }

        return router(requestParameter, dynamicContext); // 路由到下一个节点（通常是结束）
    }

    /**
     * 获取下一个处理节点
     * 这是装配流程的最后一个节点，返回默认策略处理器
     *
     * @param requestParameter 请求参数
     * @param dynamicContext 动态上下文
     * @return 下一个策略处理器
     * @throws Exception 处理异常
     */
    @Override
    public StrategyHandler<AiAgentEngineStarterEntity, DefaultArmoryStrategyFactory.DynamicContext, String> get(AiAgentEngineStarterEntity requestParameter, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws Exception {
        return defaultStrategyHandler; // 返回默认策略处理器，表示装配流程结束
    }

    /**
     * 生成ChatClient的Bean名称
     *
     * @param id 客户端ID
     * @return Bean名称
     */
    @Override
    protected String beanName(Long id) {
        return "ChatClient_" + id;
    }


}
