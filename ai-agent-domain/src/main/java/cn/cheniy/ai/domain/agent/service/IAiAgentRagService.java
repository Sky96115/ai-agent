package cn.cheniy.ai.domain.agent.service;

import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * RAG 知识库服务接口
 * @author cheniy
 */
public interface IAiAgentRagService {

    /**
     * 存储RAG知识库文件
     * @param name RAG知识库名称
     * @param tag 知识库标签，用于分类和检索
     * @param files 要上传的文件列表
     */
    void storeRagFile(String name, String tag, List<MultipartFile> files);

}