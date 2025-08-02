package cn.cheniy.ai.domain.agent.service.armory.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import cn.cheniy.ai.domain.agent.model.entity.AiAgentEngineStarterEntity;
import cn.cheniy.ai.domain.agent.model.valobj.*;
import cn.cheniy.ai.domain.agent.service.armory.AbstractArmorySupport;
import cn.cheniy.ai.domain.agent.service.armory.factory.DefaultArmoryStrategyFactory;
import com.alibaba.fastjson.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

/**
 * 装配策略根节点
 * 负责并发加载AI智能体的各种配置数据，是装配流程的起始点
 * 通过多线程方式提高数据加载效率
 *
 * @author cheniy
 */
@Slf4j
@Component
public class RootNode extends AbstractArmorySupport {

    /**
     * AI客户端工具MCP节点，下一个处理节点
     */
    @Resource
    private AiClientToolMcpNode aiClientToolMcpNode;

    /**
     * 多线程数据加载方法
     * 并发查询AI智能体的各种配置数据，提高加载效率
     *
     * @param requestParameter 请求参数，包含客户端ID列表
     * @param dynamicContext 动态上下文，用于存储查询结果
     * @throws ExecutionException 执行异常
     * @throws InterruptedException 中断异常
     * @throws TimeoutException 超时异常
     */
    @Override
    protected void multiThread(AiAgentEngineStarterEntity requestParameter, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws ExecutionException, InterruptedException, TimeoutException {
        // 异步查询AI客户端模型配置
        CompletableFuture<List<AiClientModelVO>> aiClientModelListFuture = CompletableFuture.supplyAsync(() -> {
            log.info("查询配置数据(ai_client_model) {}", requestParameter.getClientIdList());
            return repository.queryAiClientModelVOListByClientIds(requestParameter.getClientIdList());
        }, threadPoolExecutor);

        // 异步查询AI客户端工具MCP配置
        CompletableFuture<List<AiClientToolMcpVO>> aiClientToolMcpListFuture = CompletableFuture.supplyAsync(() -> {
            log.info("查询配置数据(ai_client_tool_mcp) {}", requestParameter.getClientIdList());
            return repository.queryAiClientToolMcpVOListByClientIds(requestParameter.getClientIdList());
        }, threadPoolExecutor);

        // 异步查询AI客户端顾问配置
        CompletableFuture<List<AiClientAdvisorVO>> aiClientAdvisorListFuture = CompletableFuture.supplyAsync(() -> {
            log.info("查询配置数据(ai_client_advisor) {}", requestParameter.getClientIdList());
            return repository.queryAdvisorConfigByClientIds(requestParameter.getClientIdList());
        }, threadPoolExecutor);

        // 异步查询AI客户端系统提示词配置
        CompletableFuture<Map<Long, AiClientSystemPromptVO>> aiSystemPromptConfigFuture = CompletableFuture.supplyAsync(() -> {
            log.info("查询配置数据(ai_client_system_prompt) {}", requestParameter.getClientIdList());
            return repository.querySystemPromptConfigByClientIds(requestParameter.getClientIdList());
        }, threadPoolExecutor);

        // 异步查询AI客户端基础配置
        CompletableFuture<List<AiClientVO>> aiClientListFuture = CompletableFuture.supplyAsync(() -> {
            log.info("查询配置数据(ai_client) {}", requestParameter.getClientIdList());
            return repository.queryAiClientByClientIds(requestParameter.getClientIdList());
        }, threadPoolExecutor);

        // 等待所有异步任务完成，并将结果存储到动态上下文中
        CompletableFuture.allOf(aiClientModelListFuture)
                .thenRun(() -> {
                    // 将查询结果存储到动态上下文中，供后续节点使用
                    dynamicContext.setValue("aiClientModelList", aiClientModelListFuture.join());
                    dynamicContext.setValue("aiClientToolMcpList", aiClientToolMcpListFuture.join());
                    dynamicContext.setValue("aiClientAdvisorList", aiClientAdvisorListFuture.join());
                    dynamicContext.setValue("aiSystemPromptConfig", aiSystemPromptConfigFuture.join());
                    dynamicContext.setValue("aiClientList", aiClientListFuture.join());
                }).join();
    }

    /**
     * 执行装配逻辑的核心方法
     *
     * @param requestParameter 请求参数
     * @param dynamicContext 动态上下文
     * @return 处理结果
     * @throws Exception 处理异常
     */
    @Override
    protected String doApply(AiAgentEngineStarterEntity requestParameter, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws Exception {
        log.info("Ai Agent 构建，数据加载节点 {}", JSON.toJSONString(requestParameter));
        return router(requestParameter, dynamicContext); // 路由到下一个节点
    }

    /**
     * 获取下一个处理节点
     *
     * @param requestParameter 请求参数
     * @param dynamicContext 动态上下文
     * @return 下一个策略处理器
     * @throws Exception 处理异常
     */
    @Override
    public StrategyHandler<AiAgentEngineStarterEntity, DefaultArmoryStrategyFactory.DynamicContext, String> get(AiAgentEngineStarterEntity requestParameter, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws Exception {
        return aiClientToolMcpNode; // 返回AI客户端工具MCP节点
    }
}
