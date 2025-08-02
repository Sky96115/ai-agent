package cn.cheniy.ai.domain.agent.service.armory.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import cn.cheniy.ai.domain.agent.model.entity.AiAgentEngineStarterEntity;
import cn.cheniy.ai.domain.agent.model.valobj.AiClientToolMcpVO;
import cn.cheniy.ai.domain.agent.service.armory.AbstractArmorySupport;
import cn.cheniy.ai.domain.agent.service.armory.factory.DefaultArmoryStrategyFactory;
import com.alibaba.fastjson.JSON;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientSseClientTransport;
import io.modelcontextprotocol.client.transport.ServerParameters;
import io.modelcontextprotocol.client.transport.StdioClientTransport;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * AI客户端工具MCP节点
 * @author cheniy
 */
@Slf4j
@Component
public class AiClientToolMcpNode extends AbstractArmorySupport {

    /**
     * AI客户端顾问节点，装配流程中的下一个节点
     */
    @Resource
    private AiClientAdvisorNode aiClientAdvisorNode;
    
    @Override
    protected String doApply(AiAgentEngineStarterEntity requestParameter, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws Exception {
        log.info("Ai Agent 构建，tool mcp 节点 {}", JSON.toJSONString(requestParameter));

        // 从动态上下文中获取MCP工具配置列表
        List<AiClientToolMcpVO> aiClientToolMcpList = dynamicContext.getValue("aiClientToolMcpList");
        if (aiClientToolMcpList == null || aiClientToolMcpList.isEmpty()) {
            log.warn("没有可用的AI客户端工具配置 MCP");
            // 即使没有MCP工具配置，也继续执行后续装配流程
            return router(requestParameter, dynamicContext);
        }

        // 遍历每个MCP工具配置，创建对应的客户端实例
        for (AiClientToolMcpVO mcpVO : aiClientToolMcpList) {
            // 根据配置创建McpSyncClient对象
            McpSyncClient mcpSyncClient = createMcpSyncClient(mcpVO);
            // 将创建的客户端注册为Spring Bean，供后续使用
            registerBean(beanName(mcpVO.getId()), McpSyncClient.class, mcpSyncClient);
        }

        // 继续执行装配流程的下一个节点
        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<AiAgentEngineStarterEntity, DefaultArmoryStrategyFactory.DynamicContext, String> get(AiAgentEngineStarterEntity requestParameter, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws Exception {
        // 返回装配流程中的下一个节点：AI客户端顾问节点
        return aiClientAdvisorNode;
    }

    @Override
    protected String beanName(Long id) {
        // 生成MCP工具客户端的Bean名称
        return "AiClientToolMcp_" + id;
    }

    /**
     * 根据配置创建MCP同步客户端
     *
     * 支持两种传输方式：
     * 1. SSE（Server-Sent Events）：基于HTTP的实时通信
     * 2. Stdio：基于标准输入输出的进程间通信
     *
     * @param aiClientToolMcpVO MCP工具配置对象
     * @return 创建好的McpSyncClient实例
     */
    protected McpSyncClient createMcpSyncClient(AiClientToolMcpVO aiClientToolMcpVO) {
        // 获取传输类型配置
        String transportType = aiClientToolMcpVO.getTransportType();

        switch (transportType) {
            case "sse" -> {
                // SSE传输方式：适用于基于HTTP的MCP服务
                AiClientToolMcpVO.TransportConfigSse transportConfigSse = aiClientToolMcpVO.getTransportConfigSse();

                // 解析原始URI，分离baseUri和sseEndpoint
                // 例如：http://127.0.0.1:9999/sse?apikey=DElk89iu8Ehhnbu
                String originalBaseUri = transportConfigSse.getBaseUri();
                String baseUri;
                String sseEndpoint;

                // 查找"sse"关键字的位置，用于分离URI
                int queryParamStartIndex = originalBaseUri.indexOf("sse");
                if (queryParamStartIndex != -1) {
                    // 如果URI中包含"sse"，则分离baseUri和endpoint
                    baseUri = originalBaseUri.substring(0, queryParamStartIndex - 1);
                    sseEndpoint = originalBaseUri.substring(queryParamStartIndex - 1);
                } else {
                    // 如果URI中不包含"sse"，则使用完整URI作为baseUri
                    baseUri = originalBaseUri;
                    sseEndpoint = transportConfigSse.getSseEndpoint();
                }

                // 设置默认的SSE端点路径
                sseEndpoint = StringUtils.isBlank(sseEndpoint) ? "/sse" : sseEndpoint;

                // 构建SSE客户端传输对象
                HttpClientSseClientTransport sseClientTransport = HttpClientSseClientTransport
                        .builder(baseUri) // 使用解析后的baseUri
                        .sseEndpoint(sseEndpoint) // 使用解析或默认的sseEndpoint
                        .build();

                // 创建MCP同步客户端，设置请求超时时间
                McpSyncClient mcpSyncClient = McpClient.sync(sseClientTransport)
                        .requestTimeout(Duration.ofMinutes(aiClientToolMcpVO.getRequestTimeout()))
                        .build();

                // 初始化MCP连接
                var init_sse = mcpSyncClient.initialize();
                log.info("初始化MCP连接-sse {}", init_sse);
                return mcpSyncClient;
            }
            case "stdio" -> {
                // Stdio传输方式：适用于本地进程的MCP服务
                AiClientToolMcpVO.TransportConfigStdio transportConfigStdio = aiClientToolMcpVO.getTransportConfigStdio();
                Map<String, AiClientToolMcpVO.TransportConfigStdio.Stdio> stdioMap = transportConfigStdio.getStdio();

                // 根据MCP名称获取对应的Stdio配置
                AiClientToolMcpVO.TransportConfigStdio.Stdio stdio = stdioMap.get(aiClientToolMcpVO.getMcpName());

                // 构建服务器参数，包括命令和参数
                // 参考：https://github.com/modelcontextprotocol/servers/tree/main/src/filesystem
                var stdioParams = ServerParameters.builder(stdio.getCommand())
                        .args(stdio.getArgs()) // 命令行参数
                        .build();

                // 创建基于Stdio传输的MCP客户端
                var mcpClient = McpClient.sync(new StdioClientTransport(stdioParams))
                        .requestTimeout(Duration.ofSeconds(aiClientToolMcpVO.getRequestTimeout()))
                        .build();

                // 初始化MCP连接
                var init_stdio = mcpClient.initialize();
                log.info("初始化MCP连接-stdio {}", init_stdio);
                return mcpClient;
            }
        }

        // 如果传输类型不支持，抛出运行时异常
        throw new RuntimeException("传输类型不支持 " + transportType + " not exist!");
    }

}
