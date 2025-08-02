package cn.cheniy.ai.domain.agent.service.armory.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import cn.cheniy.ai.domain.agent.model.entity.AiAgentEngineStarterEntity;
import cn.cheniy.ai.domain.agent.model.valobj.AiClientModelVO;
import cn.cheniy.ai.domain.agent.service.armory.AbstractArmorySupport;
import cn.cheniy.ai.domain.agent.service.armory.factory.DefaultArmoryStrategyFactory;
import com.alibaba.fastjson.JSON;
import io.modelcontextprotocol.client.McpSyncClient;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * AI客户端模型装配节点
 * @author cheniy
 */
@Slf4j
@Component
public class AiClientModelNode extends AbstractArmorySupport {

    /**
     * AI客户端节点，下一个处理节点
     */
    @Resource
    private AiClientNode aiClientNode;


    /**
     * 执行AI客户端模型装配的核心方法
     *
     * @param requestParameter 请求参数
     * @param dynamicContext 动态上下文，包含模型配置数据
     * @return 处理结果
     * @throws Exception 装配异常
     */
    @Override
    protected String doApply(AiAgentEngineStarterEntity requestParameter, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws Exception {
        log.info("Ai Agent 构建，客户端构建节点 {}", JSON.toJSONString(requestParameter));

        // 从动态上下文获取AI客户端模型配置列表
        List<AiClientModelVO> aiClientModelList = dynamicContext.getValue("aiClientModelList");

        // 检查配置是否为空
        if (aiClientModelList == null || aiClientModelList.isEmpty()) {
            log.warn("没有可用的AI客户端模型配置");
            return null;
        }

        // 遍历模型配置列表，为每个模型创建对应的Bean
        for (AiClientModelVO modelVO : aiClientModelList) {
            // 创建OpenAiChatModel对象
            OpenAiChatModel chatModel = createOpenAiChatModel(modelVO);
            // 使用父类的通用注册方法将模型注册为Spring Bean
            registerBean(beanName(modelVO.getId()), OpenAiChatModel.class, chatModel);
        }

        return router(requestParameter, dynamicContext); // 路由到下一个节点
    }

    /**
     * 获取下一个处理节点
     *
     * @param requestParameter 请求参数
     * @param dynamicContext 动态上下文
     * @return 下一个策略处理器（AI客户端节点）
     * @throws Exception 处理异常
     */
    @Override
    public StrategyHandler<AiAgentEngineStarterEntity, DefaultArmoryStrategyFactory.DynamicContext, String> get(AiAgentEngineStarterEntity requestParameter, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws Exception {
        return aiClientNode;
    }

    /**
     * 生成AI客户端模型的Bean名称
     *
     * @param id 模型ID
     * @return Bean名称
     */
    @Override
    protected String beanName(Long id) {
        return "AiClientModel_" + id;
    }

    /**
     * 创建OpenAiChatModel对象
     * 根据配置构建完整的聊天模型，包括API配置和工具集成
     *
     * @param modelVO 模型配置值对象
     * @return 配置完成的OpenAiChatModel实例
     */
    private OpenAiChatModel createOpenAiChatModel(AiClientModelVO modelVO) {
        // 构建OpenAiApi配置
        OpenAiApi openAiApi = OpenAiApi.builder()
                .baseUrl(modelVO.getBaseUrl()) // 设置API基础URL
                .apiKey(modelVO.getApiKey()) // 设置API密钥
                .completionsPath(modelVO.getCompletionsPath()) // 设置对话完成接口路径
                .embeddingsPath(modelVO.getEmbeddingsPath()) // 设置嵌入向量接口路径
                .build();

        // 收集模型关联的MCP工具客户端
        List<McpSyncClient> mcpSyncClients = new ArrayList<>();
        List<AiClientModelVO.AIClientModelToolConfigVO> toolConfigs = modelVO.getAiClientModelToolConfigs();
        if (null != toolConfigs && !toolConfigs.isEmpty()) {
            for (AiClientModelVO.AIClientModelToolConfigVO toolConfig : toolConfigs) {
                Long toolId = toolConfig.getToolId();
                // 获取预配置的MCP同步客户端
                McpSyncClient mcpSyncClient = getBean("AiClientToolMcp_" + toolId);
                mcpSyncClients.add(mcpSyncClient);
            }
        }

        // 构建并返回OpenAiChatModel实例
        return OpenAiChatModel.builder()
                .openAiApi(openAiApi) // 设置API配置
                .defaultOptions(OpenAiChatOptions.builder()
                        .model(modelVO.getModelVersion()) // 设置模型版本
                        .toolCallbacks(new SyncMcpToolCallbackProvider(mcpSyncClients).getToolCallbacks()) // 设置工具回调
                        .toolChoice("auto")
                        .build())
                .build();
    }
}
