package cn.cheniy.ai.api;

import cn.cheniy.ai.api.response.Response;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;

import java.util.List;

/**
 * AiAgent 智能体对话服务接口
 * @author cheniy
 */
public interface IAiAgentService {

    /**
     * 装配指定客户端
     * @param aiClientId
     * @return
     */
    Response<Boolean> preheat(Long aiClientId);

    /**
     * 非流式对话
     * @param aiAgentId
     * @param message
     * @return
     */
    Response<String> chatAgent(Long aiAgentId, String message);

    /**
     * 流式对话
     * @param aiAgentId
     * @param ragId
     * @param message
     * @return
     */
    Flux<ChatResponse> chatStream(Long aiAgentId, Long ragId, String message);

    /**
     * 上传知识库
     * @param name
     * @param tag
     * @param files
     * @return
     */
    Response<Boolean> uploadRagFile(String name, String tag, List<MultipartFile> files);

}
