package cn.cheniy.ai.domain.agent.service.armory.factory;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import cn.cheniy.ai.domain.agent.model.entity.AiAgentEngineStarterEntity;
import cn.cheniy.ai.domain.agent.service.armory.node.RootNode;
import jakarta.annotation.Resource;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 默认装配策略工厂类
 *
 * 负责管理AI智能体的装配策略和组件获取
 * 提供统一的入口来获取预配置的聊天客户端和模型
 * @author cheniy
 */
@Service
public class DefaultArmoryStrategyFactory {

    /**
     * Spring应用上下文，用于获取Bean实例
     */
    @Resource
    private ApplicationContext applicationContext;

    /**
     * 根节点，装配策略的起始节点
     */
    private final RootNode rootNode;

    /**
     * 构造函数，注入根节点
     *
     * @param rootNode 装配策略的根节点
     */
    public DefaultArmoryStrategyFactory(RootNode rootNode) {
        this.rootNode = rootNode;
    }

    /**
     * 获取策略处理器
     * 返回装配策略的入口点，用于执行完整的装配流程
     *
     * @return 策略处理器实例
     */
    public StrategyHandler<AiAgentEngineStarterEntity, DynamicContext, String> strategyHandler() {
        return rootNode;
    }

    /**
     * 根据客户端ID获取预配置的聊天客户端
     *
     * @param clientId 客户端ID
     * @return 聊天客户端实例
     */
    public ChatClient chatClient(Long clientId) {
        return (ChatClient) applicationContext.getBean("ChatClient_" + clientId);
    }

    /**
     * 根据模型ID获取预配置的聊天模型
     *
     * @param modelId 模型ID
     * @return 聊天模型实例
     */
    public ChatModel chatModel(Long modelId) {
        return (ChatModel) applicationContext.getBean("AiClientModel_" + modelId);
    }

    /**
     * 动态上下文类
     * 用于在装配过程中传递和存储临时数据
     * 支持多层级的数据传递和类型安全的数据存取
     */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class DynamicContext {

        /**
         * 当前处理层级
         */
        private int level;

        /**
         * 数据对象存储Map，用于在装配过程中传递各种配置数据
         */
        private Map<String, Object> dataObjects = new HashMap<>();

        /**
         * 设置键值对数据
         *
         * @param key 数据键
         * @param value 数据值
         * @param <T> 数据类型
         */
        public <T> void setValue(String key, T value) {
            dataObjects.put(key, value);
        }

        /**
         * 获取指定键的数据值
         *
         * @param key 数据键
         * @param <T> 数据类型
         * @return 数据值
         */
        public <T> T getValue(String key) {
            return (T) dataObjects.get(key);
        }

    }
}
