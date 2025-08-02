package cn.cheniy.ai.infrastructure.adapter.repository;

import cn.cheniy.ai.domain.agent.adapter.repository.IAgentRepository;
import cn.cheniy.ai.domain.agent.model.valobj.*;
import cn.cheniy.ai.infrastructure.dao.*;
import cn.cheniy.ai.infrastructure.dao.po.*;
import com.alibaba.fastjson.JSON;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 智能体仓储服务实现类
 * @author cheniy
 */
@Slf4j
@Repository
public class AgentRepository implements IAgentRepository {

    /** 智能体数据访问对象 - 处理智能体基础信息的CRUD操作 */
    @Resource
    private IAiAgentDao aiAgentDao;

    /** 客户端模型数据访问对象 - 处理AI模型配置信息 */
    @Resource
    private IAiClientModelDao aiClientModelDao;

    /** 客户端模型配置数据访问对象 - 处理客户端与模型的关联配置 */
    @Resource
    private IAiClientModelConfigDao aiClientModelConfigDao;

    /** 客户端模型工具配置数据访问对象 - 处理模型工具的配置信息 */
    @Resource
    private IAIClientModelToolConfigDao aiClientModelToolConfigDao;

    /** 客户端MCP工具数据访问对象 - 处理MCP（Model Context Protocol）工具配置 */
    @Resource
    private IAiClientToolMcpDao aiClientToolMcpDao;

    /** 客户端工具配置数据访问对象 - 处理客户端工具的配置信息 */
    @Resource
    private IAiClientToolConfigDao aiClientToolConfigDao;

    /** 客户端顾问数据访问对象 - 处理AI顾问配置信息 */
    @Resource
    private IAiClientAdvisorDao aiClientAdvisorDao;

    /** 客户端顾问配置数据访问对象 - 处理客户端与顾问的关联配置 */
    @Resource
    private IAiClientAdvisorConfigDao aiClientAdvisorConfigDao;

    /** 客户端系统提示词数据访问对象 - 处理系统提示词配置 */
    @Resource
    private IAiClientSystemPromptDao aiClientSystemPromptDao;

    /** 客户端系统提示词配置数据访问对象 - 处理客户端与系统提示词的关联配置 */
    @Resource
    private IAiClientSystemPromptConfigDao aiClientSystemPromptConfigDao;

    /** 智能体任务调度数据访问对象 - 处理定时任务调度配置 */
    @Resource
    private IAiAgentTaskScheduleDao aiAgentTaskScheduleDao;

    /** RAG订单数据访问对象 - 处理检索增强生成相关的订单信息 */
    @Resource
    private IAiRagOrderDao aiRagOrderDao;

    @Override
    public List<AiClientModelVO> queryAiClientModelVOListByClientIds(List<Long> clientIdList) {
        // 根据客户端ID列表查询模型配置
        List<AiClientModel> aiClientModels = aiClientModelDao.queryModelConfigByClientIds(clientIdList);
        if (null == aiClientModels || aiClientModels.isEmpty()) return new ArrayList<>();

        // 使用lambda表达式获取所有AiClientModel的id属性列表
        List<Long> modelIds = aiClientModels.stream().map(AiClientModel::getId).toList();

        // 查询模型工具配置信息
        List<AIClientModelToolConfig> aiClientModelToolConfigs = aiClientModelToolConfigDao.queryModelToolConfigByModelIds(modelIds);

        // 将List转换为Map，key为modelId，便于后续关联查询
        Map<Long, List<AIClientModelToolConfig>> toolConfigMap = aiClientModelToolConfigs.stream()
                .collect(Collectors.groupingBy(AIClientModelToolConfig::getModelId));

        // 将PO对象转换为VO对象，并组装工具配置信息
        List<AiClientModelVO> aiClientModelVOList = new ArrayList<>();
        for (AiClientModel aiClientModel : aiClientModels) {
            // 创建模型VO对象并设置基础属性
            AiClientModelVO vo = new AiClientModelVO();
            BeanUtils.copyProperties(aiClientModel,vo);

            // 设置工具配置信息
            List<AIClientModelToolConfig> toolConfigs = toolConfigMap.getOrDefault(aiClientModel.getId(), Collections.emptyList());
            if (!toolConfigs.isEmpty()) {
                List<AiClientModelVO.AIClientModelToolConfigVO> toolConfigVOs = new ArrayList<>();
                for (AIClientModelToolConfig toolConfig : toolConfigs) {
                    // 转换工具配置PO为VO对象
                    AiClientModelVO.AIClientModelToolConfigVO toolConfigVO = new AiClientModelVO.AIClientModelToolConfigVO();
                    BeanUtils.copyProperties(toolConfig,toolConfigVO);

                    toolConfigVOs.add(toolConfigVO);
                }
                vo.setAiClientModelToolConfigs(toolConfigVOs);
            }

            aiClientModelVOList.add(vo);
        }

        return aiClientModelVOList;
    }

    @Override
    public List<AiClientToolMcpVO> queryAiClientToolMcpVOListByClientIds(List<Long> clientIdList) {
        // 查询MCP工具配置数据
        List<AiClientToolMcp> aiClientToolMcps = aiClientToolMcpDao.queryMcpConfigByClientIds(clientIdList);

        // 将PO对象转换为VO对象
        List<AiClientToolMcpVO> aiClientToolMcpVOList = new ArrayList<>();
        if (null == aiClientToolMcps || aiClientToolMcps.isEmpty()) return aiClientToolMcpVOList;

        for (AiClientToolMcp aiClientToolMcp : aiClientToolMcps) {
            // 创建MCP工具VO对象并设置基础属性
            AiClientToolMcpVO vo = new AiClientToolMcpVO();
            BeanUtils.copyProperties(aiClientToolMcp,vo);

            // 根据传输类型解析JSON配置
            String transportType = aiClientToolMcp.getTransportType();
            String transportConfig = aiClientToolMcp.getTransportConfig();

            try {
                if ("sse".equals(transportType)) {
                    // 解析SSE（Server-Sent Events）配置
                    ObjectMapper objectMapper = new ObjectMapper();
                    log.info("cscscscs:{}",transportConfig);
                    AiClientToolMcpVO.TransportConfigSse sseConfig = objectMapper.readValue(transportConfig, AiClientToolMcpVO.TransportConfigSse.class);
                    vo.setTransportConfigSse(sseConfig);
                } else if ("stdio".equals(transportType)) {
                    // 解析STDIO（标准输入输出）配置
                    Map<String, AiClientToolMcpVO.TransportConfigStdio.Stdio> stdio = JSON.parseObject(transportConfig,
                            new com.alibaba.fastjson.TypeReference<>() {
                            });
                    AiClientToolMcpVO.TransportConfigStdio stdioConfig = new AiClientToolMcpVO.TransportConfigStdio();
                    stdioConfig.setStdio(stdio);

                    vo.setTransportConfigStdio(stdioConfig);
                }
            } catch (Exception e) {
                log.error("解析传输配置失败: {}", e.getMessage(), e);
            }
            aiClientToolMcpVOList.add(vo);
        }

        return aiClientToolMcpVOList;
    }

    @Override
    public List<AiClientAdvisorVO> queryAdvisorConfigByClientIds(List<Long> clientIdList) {
        // 查询顾问配置数据
        List<AiClientAdvisor> aiClientAdvisors = aiClientAdvisorDao.queryAdvisorConfigByClientIds(clientIdList);

        if (null == aiClientAdvisors || aiClientAdvisors.isEmpty()) return Collections.emptyList();

        // 使用Stream API转换PO对象为VO对象
        return aiClientAdvisors.stream().map(advisor -> {
            // 构建顾问VO对象的基础信息
            AiClientAdvisorVO vo = AiClientAdvisorVO.builder()
                    .id(advisor.getId())
                    .advisorName(advisor.getAdvisorName())
                    .advisorType(advisor.getAdvisorType())
                    .orderNum(advisor.getOrderNum())
                    .build();

            // 根据 advisorType 类型转换 extParam 扩展参数
            if (StringUtils.isNotEmpty(advisor.getExtParam())) {
                try {
                    if ("ChatMemory".equals(advisor.getAdvisorType())) {
                        // 解析聊天记忆顾问的扩展参数
                        AiClientAdvisorVO.ChatMemory chatMemory = JSON.parseObject(advisor.getExtParam(), AiClientAdvisorVO.ChatMemory.class);
                        vo.setChatMemory(chatMemory);
                    } else if ("RagAnswer".equals(advisor.getAdvisorType())) {
                        // 解析RAG回答顾问的扩展参数
                        AiClientAdvisorVO.RagAnswer ragAnswer = JSON.parseObject(advisor.getExtParam(), AiClientAdvisorVO.RagAnswer.class);
                        vo.setRagAnswer(ragAnswer);
                    }
                } catch (Exception e) {
                    log.error("解析 extParam 失败，advisorId={}，extParam={}", advisor.getId(), advisor.getExtParam(), e);
                }
            }

            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public Map<Long, AiClientSystemPromptVO> querySystemPromptConfigByClientIds(List<Long> clientIdList) {
        // 从DAO层查询系统提示词配置
        List<AiClientSystemPrompt> aiClientSystemPrompts = aiClientSystemPromptDao.querySystemPromptConfigByClientIds(clientIdList);

        // 检查查询结果是否为空
        if (null == aiClientSystemPrompts || aiClientSystemPrompts.isEmpty()) {
            return Collections.emptyMap();
        }

        // 将PO对象转换为VO对象，并构建Map结构便于快速查找
        return aiClientSystemPrompts.stream()
                .map(prompt -> AiClientSystemPromptVO.builder()
                        .id(prompt.getId())
                        .promptContent(prompt.getPromptContent())
                        .build())
                .collect(Collectors.toMap(
                        AiClientSystemPromptVO::getId,  // key: id
                        prompt -> prompt,               // value: AiClientSystemPromptVO对象
                        (existing, replacement) -> existing  // 如果有重复key，保留第一个
                ));
    }

    @Override
    public List<AiClientVO> queryAiClientByClientIds(List<Long> clientIdList) {
        if (null == clientIdList || clientIdList.isEmpty()) {
            return Collections.emptyList();
        }

        // 查询系统提示词配置并构建Map便于关联 -【每个client-->Prompt】
        List<AiClientSystemPromptConfig> systemPromptConfigs = aiClientSystemPromptConfigDao.querySystemPromptConfigByClientIds(clientIdList);
        Map<Long, AiClientSystemPromptConfig> systemPromptConfigMap = systemPromptConfigs.stream()
                .collect(Collectors.toMap(
                        AiClientSystemPromptConfig::getClientId, //ClientId作为key
                        prompt -> prompt, (a, b) -> a)
                );

        // 查询模型配置并构建Map便于关联 -【每个client-->model】
        List<AiClientModelConfig> modelConfigs = aiClientModelConfigDao.queryModelConfigByClientIds(clientIdList);
        Map<Long, AiClientModelConfig> modelConfigMap = modelConfigs.stream()
                .collect(Collectors.toMap(
                        AiClientModelConfig::getClientId, //ClientId作为key
                        model -> model, (a, b) -> a)
                );

        // 查询MCP工具配置，暂时只有 mcp，无 function call -【每个client-->多个MCP】
        List<AiClientToolConfig> clientToolConfigs = aiClientToolConfigDao.queryToolConfigByClientIds(clientIdList);
        Map<Long, List<AiClientToolConfig>> mcpMap = clientToolConfigs.stream()
                .filter(config -> "mcp".equals(config.getToolType()))
                .collect(Collectors.groupingBy(AiClientToolConfig::getClientId));

        // 查询顾问配置并构建Map便于关联 -【每个client-->多个Advisor】
        List<AiClientAdvisorConfig> advisorConfigs = aiClientAdvisorConfigDao.queryClientAdvisorConfigByClientIds(clientIdList);
        Map<Long, List<AiClientAdvisorConfig>> advisorConfigMap = advisorConfigs.stream()
                .collect(Collectors.groupingBy(AiClientAdvisorConfig::getClientId));

        // 构建AiClientVO列表，聚合所有配置信息
        List<AiClientVO> result = new ArrayList<>();
        for (Long clientId : clientIdList) {
            // 创建客户端VO对象
            AiClientVO clientVO = AiClientVO.builder()
                    .clientId(clientId)
                    .build();

            // 设置系统提示词ID
            if (systemPromptConfigMap.containsKey(clientId)) {
                clientVO.setSystemPromptId(systemPromptConfigMap.get(clientId).getSystemPromptId());
            }

            // 设置模型ID
            if (modelConfigMap.containsKey(clientId)) {
                clientVO.setModelBeanId(String.valueOf(modelConfigMap.get(clientId).getModelId()));
            }

            // 设置MCP工具ID列表
            if (mcpMap.containsKey(clientId)) {
                List<String> mcpBeanIdList = mcpMap.get(clientId).stream()
                        .map(mcp -> String.valueOf(mcp.getToolId()))
                        .collect(Collectors.toList());
                clientVO.setMcpBeanIdList(mcpBeanIdList);
            } else {
                clientVO.setMcpBeanIdList(new ArrayList<>());
            }

            // 设置顾问ID列表
            if (advisorConfigMap.containsKey(clientId)) {
                List<String> advisorBeanIdList = advisorConfigMap.get(clientId).stream()
                        .map(advisor -> String.valueOf(advisor.getAdvisorId()))
                        .collect(Collectors.toList());
                clientVO.setAdvisorBeanIdList(advisorBeanIdList);
            } else {
                clientVO.setAdvisorBeanIdList(new ArrayList<>());
            }

            result.add(clientVO);
        }

        return result;
    }

    @Override
    public Long queryAiClientModelIdByAgentId(Long aiAgentId) {
        // 查询流式对话智能体关联的模型ID
        return aiClientModelConfigDao.queryAiClientModelIdByAgentId(aiAgentId);
    }

    @Override
    public String queryRagKnowledgeTag(Long ragId) {
        // 查询RAG知识库标签
        AiRagOrder aiRagOrder = aiRagOrderDao.queryRagOrderById(ragId);
        return aiRagOrder.getKnowledgeTag();
    }

    @Override
    public List<Long> queryAiClientIdsByAiAgentId(Long aiAgentId) {
        // 根据智能体ID查询关联的所有AI客户端ID列表
        return aiAgentDao.queryClientIdsByAgentId(aiAgentId);
    }

    @Override
    public List<Long> queryAiClientIds() {
        // 查询所有有效的智能体关联的客户端ID
        return aiAgentDao.queryValidClientIds();
    }

    @Override
    public void createTagOrder(AiRagOrderVO aiRagOrderVO) {
        // 创建RAG订单PO对象并设置属性
        AiRagOrder aiRagOrder = new AiRagOrder();
        aiRagOrder.setRagName(aiRagOrderVO.getRagName());
        aiRagOrder.setKnowledgeTag(aiRagOrderVO.getKnowledgeTag());
        aiRagOrder.setStatus(1);  // 设置订单状态为有效
        aiRagOrder.setCreateTime(new Date());
        aiRagOrder.setUpdateTime(new Date());

        // 插入订单数据
        aiRagOrderDao.insert(aiRagOrder);
    }

    @Override
    public List<AiAgentTaskScheduleVO> queryAllValidTaskSchedule() {
        // 查询所有有效的任务调度配置
        List<AiAgentTaskSchedule> aiAgentTaskSchedules = aiAgentTaskScheduleDao.queryAllValidTaskSchedule();

        // 检查查询结果是否为空
        if (null == aiAgentTaskSchedules || aiAgentTaskSchedules.isEmpty()) {
            return Collections.emptyList();
        }

        // 将PO对象转换为VO对象
        return aiAgentTaskSchedules.stream()
                .map(schedule -> {
                    AiAgentTaskScheduleVO vo = new AiAgentTaskScheduleVO();
                    BeanUtils.copyProperties(schedule,vo);
                    return vo;
                })
                .collect(Collectors.toList());
    }


    @Override
    public List<Long> queryAllInvalidTaskScheduleIds() {
        return aiAgentTaskScheduleDao.queryAllInvalidTaskScheduleIds();
    }
}
