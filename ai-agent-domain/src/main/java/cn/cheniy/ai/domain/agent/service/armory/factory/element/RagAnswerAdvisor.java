package cn.cheniy.ai.domain.agent.service.armory.factory.element;

import org.springframework.ai.chat.client.advisor.api.*;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionTextParser;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * RAG（检索增强生成）答案顾问
 * @author cheniy
 */
public class RagAnswerAdvisor implements CallAroundAdvisor, StreamAroundAdvisor {

    /** 检索到的文档在上下文中的键名 */
    public static final String RETRIEVED_DOCUMENTS = "qa_retrieved_documents";

    /** 过滤表达式在上下文中的键名 */
    public static final String FILTER_EXPRESSION = "qa_filter_expression";

    /** 默认的用户文本建议模板 */
    private static final String DEFAULT_USER_TEXT_ADVISE =
            "\nContext information is below, surrounded by ---------------------\n\n" +
                    "---------------------\n{question_answer_context}\n---------------------\n\n" +
                    "Given the context and provided history information and not prior knowledge,\n" +
                    "reply to the user comment. If the answer is not in the context, inform\n" +
                    "the user that you can't answer the question.\n";

    /** 默认执行顺序 */
    private static final int DEFAULT_ORDER = 0;

    /** 向量存储，用于文档检索 */
    private final VectorStore vectorStore;

    /** 用户文本建议模板 */
    private final String userTextAdvise;

    /** 搜索请求配置 */
    private final SearchRequest searchRequest;

    /** 是否保护免受阻塞（用于异步处理） */
    private final boolean protectFromBlocking;

    /** 顾问执行顺序 */
    private final int order;

    /**
     * 构造函数：使用默认配置
     * @param vectorStore 向量存储实例
     */
    public RagAnswerAdvisor(VectorStore vectorStore) {
        this(vectorStore, SearchRequest.builder().build(), DEFAULT_USER_TEXT_ADVISE);
    }

    /**
     * 构造函数：指定搜索请求配置
     * @param vectorStore 向量存储实例
     * @param searchRequest 搜索请求配置
     */
    public RagAnswerAdvisor(VectorStore vectorStore, SearchRequest searchRequest) {
        this(vectorStore, searchRequest, DEFAULT_USER_TEXT_ADVISE);
    }

    /**
     * 构造函数：指定搜索配置和用户文本建议
     * @param vectorStore 向量存储实例
     * @param searchRequest 搜索请求配置
     * @param userTextAdvise 用户文本建议模板
     */
    public RagAnswerAdvisor(VectorStore vectorStore, SearchRequest searchRequest, String userTextAdvise) {
        this(vectorStore, searchRequest, userTextAdvise, true);
    }

    /**
     * 构造函数：指定阻塞保护配置
     * @param vectorStore 向量存储实例
     * @param searchRequest 搜索请求配置
     * @param userTextAdvise 用户文本建议模板
     * @param protectFromBlocking 是否保护免受阻塞
     */
    public RagAnswerAdvisor(VectorStore vectorStore, SearchRequest searchRequest, String userTextAdvise, boolean protectFromBlocking) {
        this(vectorStore, searchRequest, userTextAdvise, protectFromBlocking, DEFAULT_ORDER);
    }

    /**
     * 完整构造函数
     * @param vectorStore 向量存储实例
     * @param searchRequest 搜索请求配置
     * @param userTextAdvise 用户文本建议模板
     * @param protectFromBlocking 是否保护免受阻塞
     * @param order 执行顺序
     */
    public RagAnswerAdvisor(VectorStore vectorStore, SearchRequest searchRequest, String userTextAdvise, boolean protectFromBlocking, int order) {
        Assert.notNull(vectorStore, "The vectorStore must not be null!");
        Assert.notNull(searchRequest, "The searchRequest must not be null!");
        Assert.hasText(userTextAdvise, "The userTextAdvise must not be empty!");
        this.vectorStore = vectorStore;
        this.searchRequest = searchRequest;
        this.userTextAdvise = userTextAdvise;
        this.protectFromBlocking = protectFromBlocking;
        this.order = order;
    }

    /**
     * 创建建造者模式实例
     * @param vectorStore 向量存储实例
     * @return 建造者实例
     */
    public static Builder builder(VectorStore vectorStore) {
        return new Builder(vectorStore);
    }

    /**
     * 获取顾问名称
     * @return 顾问名称（类的简单名称）
     */
    public String getName() {
        return this.getClass().getSimpleName();
    }

    /**
     * 获取执行顺序
     * @return 执行顺序
     */
    public int getOrder() {
        return this.order;
    }

    /**
     * 同步调用的环绕处理
     *
     * 处理流程：
     * 1. 在调用前进行RAG检索和提示增强
     * 2. 执行实际的AI模型调用
     * 3. 在调用后处理响应，添加检索文档信息
     *
     * @param advisedRequest 建议请求
     * @param chain 调用链
     * @return 建议响应
     */
    public AdvisedResponse aroundCall(AdvisedRequest advisedRequest, CallAroundAdvisorChain chain) {
        // 前置处理：执行RAG检索和提示增强
        AdvisedRequest advisedRequest2 = this.before(advisedRequest);
        // 执行下一个顾问或实际的模型调用
        AdvisedResponse advisedResponse = chain.nextAroundCall(advisedRequest2);
        // 后置处理：添加检索文档信息到响应中
        return this.after(advisedResponse);
    }

    /**
     * 异步流式调用的环绕处理
     *
     * 支持流式响应的RAG处理，可选择是否在独立线程中执行检索操作
     *
     * @param advisedRequest 建议请求
     * @param chain 流式调用链
     * @return 流式建议响应
     */
    public Flux<AdvisedResponse> aroundStream(AdvisedRequest advisedRequest, StreamAroundAdvisorChain chain) {
        // 根据配置决定是否在独立线程中执行前置处理
        Flux<AdvisedResponse> advisedResponses = this.protectFromBlocking ?
                // 在弹性线程池中执行前置处理，避免阻塞主线程
                Mono.just(advisedRequest)
                        .publishOn(Schedulers.boundedElastic())
                        .map(this::before)
                        .flatMapMany(chain::nextAroundStream) :
                // 在当前线程中执行前置处理
                chain.nextAroundStream(this.before(advisedRequest));

        // 对流式响应进行后置处理
        return advisedResponses.map((ar) -> {
            // 只在响应完成时执行后置处理
            if (this.onFinishReason().test(ar)) {
                ar = this.after(ar);
            }
            return ar;
        });
    }

    /**
     * 前置处理：执行RAG检索和提示增强
     *
     * 核心RAG逻辑：
     * 1. 从用户输入构建搜索查询
     * 2. 执行向量相似度搜索
     * 3. 将检索到的文档内容注入到用户提示中
     * 4. 更新请求上下文
     *
     * @param request 原始请求
     * @return 增强后的请求
     */
    private AdvisedRequest before(AdvisedRequest request) {
        // 复制原始上下文【这里不是用，而是填充】
        HashMap<String, Object> context = new HashMap<>(request.adviseContext());

        // 构建增强后的用户文本（添加RAG指导语）【userText：用输入的数据  lineSeparator：系统换行符  userTextAdvise：默认RAG指导语模板】
        String advisedUserText = request.userText() + System.lineSeparator() + this.userTextAdvise;

        // 渲染用户查询，处理模板变量【userParams：填充的参数，将模板中的占位符替换为实际值】
        String query = (new PromptTemplate(request.userText(), request.userParams())).render();

        // 构建搜索请求，包含查询和过滤条件【from和builder效果一样】
        SearchRequest searchRequestToUse = SearchRequest.from(this.searchRequest)
                .query(query)
                .filterExpression(this.doGetFilterExpression(context))
                .build();

        // 执行向量相似度搜索
        List<Document> documents = this.vectorStore.similaritySearch(searchRequestToUse);

        // 将检索到的文档保存到上下文中
        context.put(RETRIEVED_DOCUMENTS, documents);

        // 将文档内容合并为字符串
        String documentContext = documents.stream()
                .map(Document::getText)
                .collect(Collectors.joining(System.lineSeparator()));

        // 更新用户参数，添加文档上下文
        Map<String, Object> advisedUserParams = new HashMap<>(request.userParams());
        advisedUserParams.put("question_answer_context", documentContext);

        // 构建增强后的请求
        return AdvisedRequest.from(request)
                .userText(advisedUserText)
                .userParams(advisedUserParams)
                .adviseContext(context)
                .build();
    }

    /**
     * 后置处理：将检索到的文档信息添加到响应元数据中
     *
     * @param advisedResponse 原始响应
     * @return 增强后的响应
     */
    private AdvisedResponse after(AdvisedResponse advisedResponse) {
        // 构建新的ChatResponse，添加检索文档元数据
        ChatResponse.Builder chatResponseBuilder = ChatResponse.builder()
                .from(advisedResponse.response());

        // 将检索到的文档添加到响应元数据中【用户和系统可以知道AI的回答是基于哪些具体文档生成的】
        chatResponseBuilder.metadata(RETRIEVED_DOCUMENTS,
                advisedResponse.adviseContext().get(RETRIEVED_DOCUMENTS));

        return new AdvisedResponse(chatResponseBuilder.build(), advisedResponse.adviseContext());
    }

    /**
     * 获取过滤表达式
     *这个方法决定在向量数据库中搜索时使用哪种过滤条件，支持两种过滤方式：
     *
     * 1.动态过滤 ：从上下文中获取运行时生成的过滤条件
     * 2.静态过滤 ：使用预配置的固定过滤条件
     *
     * 用户问："查找2023年的AI相关论文"
     * 动态生成复合过滤条件
     * context.put(FILTER_EXPRESSION, "category == 'AI' AND year == '2023'");
     * 解析后只搜索符合条件的文档
     *
     * @param context 请求上下文
     * @return 过滤表达式
     */
    protected Filter.Expression doGetFilterExpression(Map<String, Object> context) {
        // 检查上下文中是否有动态过滤表达式
        if (context.containsKey(FILTER_EXPRESSION) &&
                StringUtils.hasText(context.get(FILTER_EXPRESSION).toString())) {
            // 解析文本形式的过滤表达式
            return (new FilterExpressionTextParser())
                    .parse(context.get(FILTER_EXPRESSION).toString());
        }
        // 使用搜索请求中的静态过滤表达式
        return this.searchRequest.getFilterExpression();
    }

    /**
     * 判断响应是否完成的谓词
     *
     * @return 判断响应完成的谓词函数
     */
    private Predicate<AdvisedResponse> onFinishReason() {
        return (advisedResponse) -> advisedResponse.response().getResults().stream()
                .filter((result) -> result != null &&
                        result.getMetadata() != null &&
                        StringUtils.hasText(result.getMetadata().getFinishReason()))
                .findFirst().isPresent();
    }

    /**
     * 建造者模式内部类
     *
     * 提供灵活的RagAnswerAdvisor构建方式
     */
    public static final class Builder {
        /** 向量存储（必需） */
        private final VectorStore vectorStore;

        /** 搜索请求配置 */
        private SearchRequest searchRequest = SearchRequest.builder().build();

        /** 用户文本建议模板 */
        private String userTextAdvise = DEFAULT_USER_TEXT_ADVISE;

        /** 是否保护免受阻塞 */
        private boolean protectFromBlocking = true;

        /** 执行顺序 */
        private int order = DEFAULT_ORDER;

        /**
         * 私有构造函数
         * @param vectorStore 向量存储实例
         */
        private Builder(VectorStore vectorStore) {
            Assert.notNull(vectorStore, "The vectorStore must not be null!");
            this.vectorStore = vectorStore;
        }

        /**
         * 设置搜索请求配置
         * @param searchRequest 搜索请求配置
         * @return 建造者实例
         */
        public Builder searchRequest(SearchRequest searchRequest) {
            Assert.notNull(searchRequest, "The searchRequest must not be null!");
            this.searchRequest = searchRequest;
            return this;
        }

        /**
         * 设置用户文本建议模板
         * @param userTextAdvise 用户文本建议模板
         * @return 建造者实例
         */
        public Builder userTextAdvise(String userTextAdvise) {
            Assert.hasText(userTextAdvise, "The userTextAdvise must not be empty!");
            this.userTextAdvise = userTextAdvise;
            return this;
        }

        /**
         * 设置是否保护免受阻塞
         * @param protectFromBlocking 是否保护免受阻塞
         * @return 建造者实例
         */
        public Builder protectFromBlocking(boolean protectFromBlocking) {
            this.protectFromBlocking = protectFromBlocking;
            return this;
        }

        /**
         * 设置执行顺序
         * @param order 执行顺序
         * @return 建造者实例
         */
        public Builder order(int order) {
            this.order = order;
            return this;
        }

        /**
         * 构建RagAnswerAdvisor实例
         * @return RagAnswerAdvisor实例
         */
        public RagAnswerAdvisor build() {
            return new RagAnswerAdvisor(this.vectorStore, this.searchRequest,
                    this.userTextAdvise, this.protectFromBlocking, this.order);
        }
    }
}
