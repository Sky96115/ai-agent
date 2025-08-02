package cn.cheniy.ai.domain.agent.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Ai 对话客户端
 * @author cheniy
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AiClientVO {

    /**
     * 主键ID
     */
    private Long clientId;

    /**
     * 客户端默认系统提示词ID
     */
    private Long systemPromptId;

    /**
     * 客户端对应聊天模型
     */
    private String modelBeanId;

    /**
     * 客户端对应MCP列表
     */
    private List<String> mcpBeanIdList;

    /**
     * 客户端对应顾问列表
     */
    private List<String> advisorBeanIdList;

    /**
     * 获取客户端模型名称
     */
    public String getModelBeanName() {
        return "AiClientModel_" + modelBeanId;
    }

    /**
     * 获取客户端MCP列表名称
     */
    public List<String> getMcpBeanNameList() {
        List<String> beanNameList = new ArrayList<>();
        for (String mcpBeanId : mcpBeanIdList) {
            beanNameList.add("AiClientToolMcp_" + mcpBeanId);
        }
        return beanNameList;
    }

    /**
     * 获取客户端顾问列表名称
     */
    public List<String> getAdvisorBeanNameList() {
        List<String> beanNameList = new ArrayList<>();
        for (String mcpBeanId : advisorBeanIdList) {
            beanNameList.add("AiClientAdvisor_" + mcpBeanId);
        }
        return beanNameList;
    }

}
