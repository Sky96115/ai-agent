package cn.cheniy.ai.domain.agent.service.armory;

import cn.bugstack.wrench.design.framework.tree.AbstractMultiThreadStrategyRouter;
import cn.cheniy.ai.domain.agent.adapter.repository.IAgentRepository;
import cn.cheniy.ai.domain.agent.model.entity.AiAgentEngineStarterEntity;
import cn.cheniy.ai.domain.agent.service.armory.factory.DefaultArmoryStrategyFactory;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.support.BeanDefinitionBuilder;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.context.ApplicationContext;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeoutException;

/**
 * 装配器抽象支持类【节点模版】
 * @author cheniy
 */
public abstract class AbstractArmorySupport extends AbstractMultiThreadStrategyRouter<AiAgentEngineStarterEntity, DefaultArmoryStrategyFactory.DynamicContext, String> {

    /**
     * 日志记录器
     */
    private final Logger log = LoggerFactory.getLogger(AbstractArmorySupport.class);

    /**
     * Spring应用上下文，用于Bean的注册和获取
     */
    @Resource
    protected ApplicationContext applicationContext;

    /**
     * 线程池执行器，用于并发处理装配任务
     */
    @Resource
    protected ThreadPoolExecutor threadPoolExecutor;

    /**
     * 智能体仓储接口，用于查询配置数据
     */
    @Resource
    protected IAgentRepository repository;

    /**
     * 多线程处理方法的默认实现
     * 子类可以重写此方法来实现具体的并发处理逻辑
     *
     * @param requestParameter 请求参数
     * @param dynamicContext 动态上下文
     * @throws ExecutionException 执行异常
     * @throws InterruptedException 中断异常
     * @throws TimeoutException 超时异常
     */
    @Override
    protected void multiThread(AiAgentEngineStarterEntity requestParameter, DefaultArmoryStrategyFactory.DynamicContext dynamicContext) throws ExecutionException, InterruptedException, TimeoutException {
        // 默认实现为空，子类可根据需要重写
    }

    /**
     * 生成Bean名称的方法
     * 子类可以重写此方法来定义特定的Bean命名规则
     *
     * @param id 实体ID
     * @return Bean名称
     */
    protected String beanName(Long id) {
        // 默认返回"default"，子类应该重写此方法
        return "default";
    }

    /**
     * 通用的Bean注册方法
     * 支持动态注册Bean到Spring容器中，如果Bean已存在则先移除再注册
     *
     * @param beanName Bean名称
     * @param beanClass Bean类型
     * @param beanInstance Bean实例
     * @param <T> Bean类型泛型
     */
    protected synchronized <T> void registerBean(String beanName, Class<T> beanClass, T beanInstance) {
        // 获取Spring的Bean工厂
        DefaultListableBeanFactory beanFactory = (DefaultListableBeanFactory) applicationContext.getAutowireCapableBeanFactory();

        // 构建Bean定义
        BeanDefinitionBuilder beanDefinitionBuilder = BeanDefinitionBuilder.genericBeanDefinition(beanClass, () -> beanInstance);
        BeanDefinition beanDefinition = beanDefinitionBuilder.getRawBeanDefinition();
        beanDefinition.setScope(BeanDefinition.SCOPE_SINGLETON); // 设置为单例模式

        // 如果Bean已存在，先移除旧的Bean定义
        if (beanFactory.containsBeanDefinition(beanName)) {
            beanFactory.removeBeanDefinition(beanName);
        }

        // 注册新的Bean定义
        beanFactory.registerBeanDefinition(beanName, beanDefinition);

        log.info("成功注册Bean: {}", beanName);
    }

    /**
     * 从Spring容器中获取Bean实例
     *
     * @param beanName Bean名称
     * @param <T> Bean类型
     * @return Bean实例
     */
    protected <T> T getBean(String beanName) {
        return (T) applicationContext.getBean(beanName);
    }
}
