package cn.cheniy.ai.domain.agent.service.preheat;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import cn.cheniy.ai.domain.agent.adapter.repository.IAgentRepository;
import cn.cheniy.ai.domain.agent.model.entity.AiAgentEngineStarterEntity;
import cn.cheniy.ai.domain.agent.service.IAiAgentPreheatService;
import cn.cheniy.ai.domain.agent.service.armory.factory.DefaultArmoryStrategyFactory;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * AI智能体预热装配服务
 * @author cheniy
 */
@Slf4j
@Service
public class AiAgentPreheatService implements IAiAgentPreheatService {

    /**
     * 默认装配策略工厂
     * 负责创建和管理AI智能体的各种组件装配策略
     */
    @Resource
    private DefaultArmoryStrategyFactory defaultArmoryStrategyFactory;

    /**
     * AI智能体仓储接口
     * 用于查询数据库中的AI客户端配置信息
     */
    @Resource
    private IAgentRepository repository;

    @Override
    public void preheat() throws Exception {
        // 1. 从数据库查询所有AI客户端ID列表
        List<Long> aiClientIds = repository.queryAiClientIds();

        // 2. 获取策略处理器，用于执行装配流程
        StrategyHandler<AiAgentEngineStarterEntity, DefaultArmoryStrategyFactory.DynamicContext, String> handler =
                defaultArmoryStrategyFactory.strategyHandler();

        // 3. 构建引擎启动实体，包含所有需要预热的客户端ID
        // 4. 执行装配策略，预热所有AI智能体组件
        handler.apply(AiAgentEngineStarterEntity.builder()
                .clientIdList(aiClientIds)  // 传入所有客户端ID列表
                .build(), new DefaultArmoryStrategyFactory.DynamicContext());
    }

    @Override
    public void preheat(Long aiClientId) throws Exception {
        // 1. 获取策略处理器
        StrategyHandler<AiAgentEngineStarterEntity, DefaultArmoryStrategyFactory.DynamicContext, String> handler =
                defaultArmoryStrategyFactory.strategyHandler();

        // 2. 构建引擎启动实体，只包含单个客户端ID
        // 3. 执行装配策略，预热指定的AI智能体组件
        handler.apply(AiAgentEngineStarterEntity.builder()
                .clientIdList(Collections.singletonList(aiClientId))  // 只预热指定的客户端
                .build(), new DefaultArmoryStrategyFactory.DynamicContext());
    }

}
