package cn.cheniy.ai.domain.agent.adapter.repository;

import cn.cheniy.ai.domain.agent.model.valobj.*;

import java.util.List;
import java.util.Map;

/**
 * 仓储服务
 * @author cheniy
 */
public interface IAgentRepository {

    /**
     * 获取客户端聊天模型
     * @param clientIdList
     * @return
     */
    List<AiClientModelVO> queryAiClientModelVOListByClientIds(List<Long> clientIdList);

    /**
     * 获取客户端对应MCP
     * @param clientIdList
     * @return
     */
    List<AiClientToolMcpVO> queryAiClientToolMcpVOListByClientIds(List<Long> clientIdList);

    /**
     * 获取客户端对应顾问
     * @param clientIdList
     * @return
     */
    List<AiClientAdvisorVO> queryAdvisorConfigByClientIds(List<Long> clientIdList);

    /**
     * 获取客户端对应提示词
     * @param clientIdList
     * @return
     */
    Map<Long, AiClientSystemPromptVO> querySystemPromptConfigByClientIds(List<Long> clientIdList);

    /**
     * 获取客户端
     * @param clientIdList
     * @return
     */
    List<AiClientVO> queryAiClientByClientIds(List<Long> clientIdList);

    /**
     * 查询流式对话智能体关联的模型ID
     * @param aiAgentId
     * @return
     */
    Long queryAiClientModelIdByAgentId(Long aiAgentId);

    /**
     * 查询RAG知识库标签
     * @param ragId
     * @return
     */
    String queryRagKnowledgeTag(Long ragId);

    /**
     * 根据智能体ID查询关联的所有AI客户端ID列表
     * @param aiAgentId
     * @return
     */
    List<Long> queryAiClientIdsByAiAgentId(Long aiAgentId);

    /**
     * 从数据库查询所有AI客户端ID列表
     * @return
     */
    List<Long> queryAiClientIds();

    /**
     * 保存RAG记录Tag到数据库
     * @param aiRagOrderVO
     */
    void createTagOrder(AiRagOrderVO aiRagOrderVO);

    /**
     * 查询所有有效的任务调度配置
     * @return
     */
    List<AiAgentTaskScheduleVO> queryAllValidTaskSchedule();

    /**
     * 查询所有无效的任务调度ID列表
     * @return
     */
    List<Long> queryAllInvalidTaskScheduleIds();
}
