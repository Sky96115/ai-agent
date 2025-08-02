package cn.cheniy.ai.domain.agent.service.rag;

import cn.cheniy.ai.domain.agent.adapter.repository.IAgentRepository;
import cn.cheniy.ai.domain.agent.model.valobj.AiRagOrderVO;
import cn.cheniy.ai.domain.agent.service.IAiAgentRagService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * RAG 知识库服务实现类
 * @author cheniy
 */
@Slf4j
@Service
public class AiAgentRagService implements IAiAgentRagService {

    /**
     * 文本分割器，用于将长文档分割成适合向量化的小块
     */
    @Resource
    private TokenTextSplitter tokenTextSplitter;

    /**
     * PgVector向量数据库，用于存储文档向量
     */
    @Resource
    private PgVectorStore vectorStore;

    /**
     * 智能体仓储接口，用于数据库操作
     */
    @Resource
    private IAgentRepository repository;

    /**
     * 存储RAG知识库文件
     * 处理流程：文件解析 -> 文本分割 -> 添加标签 -> 向量化存储 -> 数据库记录
     *
     * @param name RAG知识库名称
     * @param tag 知识库标签，用于分类和检索过滤
     * @param files 要处理的文件列表
     */
    @Override
    public void storeRagFile(String name, String tag, List<MultipartFile> files) {
        // 遍历处理每个上传的文件
        for (MultipartFile file : files) {
            // 使用Tika文档读取器解析文件内容（支持多种格式：PDF、Word、TXT等）
            TikaDocumentReader documentReader = new TikaDocumentReader(file.getResource());
            // 使用文本分割器将文档分割成小块，便于向量化和检索
            List<Document> documentList = tokenTextSplitter.apply(documentReader.get());

            // 为每个文档块添加知识库标签元数据
            documentList.forEach(doc -> doc.getMetadata().put("knowledge", tag));

            // 将文档块向量化并存储到PgVector数据库
            vectorStore.accept(documentList);

            // 在业务数据库中记录RAG订单信息
            AiRagOrderVO aiRagOrderVO = new AiRagOrderVO();
            aiRagOrderVO.setRagName(name); // 设置知识库名称
            aiRagOrderVO.setKnowledgeTag(tag); // 设置知识库标签
            repository.createTagOrder(aiRagOrderVO); // 保存到数据库
        }
    }

}
