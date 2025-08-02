package cn.cheniy.ai.domain.agent.service.task;

import cn.cheniy.ai.domain.agent.adapter.repository.IAgentRepository;
import cn.cheniy.ai.domain.agent.model.valobj.AiAgentTaskScheduleVO;
import cn.cheniy.ai.domain.agent.service.IAiAgentTaskService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 智能体执行任务服务实现类
 * @author cheniy
 */
@Service
public class AiAgentTaskService implements IAiAgentTaskService {

    /**
     * 智能体仓储接口，用于数据库操作
     */
    @Resource
    private IAgentRepository repository;

    /**
     * 查询所有有效的任务调度配置
     * 用于获取当前可执行的任务列表
     *
     * @return 有效的任务调度配置列表
     */
    @Override
    public List<AiAgentTaskScheduleVO> queryAllValidTaskSchedule() {
        return repository.queryAllValidTaskSchedule();
    }

    /**
     * 查询所有无效的任务调度ID列表
     * 用于清理或重新激活无效的任务
     *
     * @return 无效的任务调度ID列表
     */
    @Override
    public List<Long> queryAllInvalidTaskScheduleIds() {
        return repository.queryAllInvalidTaskScheduleIds();
    }

}
