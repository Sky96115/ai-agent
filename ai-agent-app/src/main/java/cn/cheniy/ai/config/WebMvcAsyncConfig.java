package cn.cheniy.ai.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.web.servlet.config.annotation.AsyncSupportConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * @author cheniy
 */
@Configuration
public class WebMvcAsyncConfig implements WebMvcConfigurer {

    // 定义 MVC 异步请求专用的执行器（名称必须是 mvcAsyncExecutor，或通过 configureAsyncSupport 指定）
    @Bean (name = "mvcAsyncExecutor")
    public ThreadPoolTaskExecutor mvcAsyncExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(10);       // 核心线程数
        executor.setMaxPoolSize(50);        // 最大线程数
        executor.setQueueCapacity(200);     // 队列容量
        executor.setKeepAliveSeconds(60);   // 线程空闲时间
        executor.setThreadNamePrefix("mvc-async-"); // 线程名前缀
        // 拒绝策略（队列满+线程满时的处理）
        executor.setRejectedExecutionHandler(new java.util.concurrent.ThreadPoolExecutor.CallerRunsPolicy());
        executor.initialize();
        return executor;
    }

    // 配置异步请求支持
    @Override
    public void configureAsyncSupport(AsyncSupportConfigurer configurer) {
        // 指定异步请求使用的线程池
        configurer.setTaskExecutor(mvcAsyncExecutor());
        // 设置异步请求超时时间（30秒）
        configurer.setDefaultTimeout(300000);
        // 可以注册拦截器（可选）
        // configurer.registerCallableInterceptors(...);
    }
}