package cn.cheniy.ai.domain.agent.service;

/**
 * AiAgent 装配服务接口
 * @author cheniy
 */
public interface IAiAgentPreheatService {
    /**
     * 服务预热，启动时触达
     * 预热所有AI智能体，提前初始化各种组件以提升响应速度
     * @throws Exception 预热过程中可能出现的异常
     */
    void preheat() throws Exception;

    /**
     * 预热指定的AI智能体
     * @param aiClientId AI客户端ID
     * @throws Exception 预热过程中可能出现的异常
     */
    void preheat(Long aiClientId) throws Exception;
}
