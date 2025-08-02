package cn.cheniy.ai.domain.agent.service;

import cn.cheniy.ai.domain.agent.model.valobj.AiAgentTaskScheduleVO;

import java.util.List;

/**
 * 智能体任务服务
 * @author cheniy
 */
public interface IAiAgentTaskService {

    /**
     * 查询所有有效的任务调度配置
     * @return 有效的任务调度配置列表
     */
    List<AiAgentTaskScheduleVO> queryAllValidTaskSchedule();

    /**
     * 查询所有无效的任务调度ID列表
     * @return 无效的任务调度ID列表
     */
    List<Long> queryAllInvalidTaskScheduleIds();
}
