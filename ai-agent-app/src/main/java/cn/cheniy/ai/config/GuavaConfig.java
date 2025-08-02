package cn.cheniy.ai.config;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

/**
 * Guava缓存配置
 * @author cheniy
 */
@Configuration
public class GuavaConfig {

    @Bean (name = "cache")
    public Cache<String, String> cache() {

        return CacheBuilder.newBuilder()
                .expireAfterWrite(3, TimeUnit.SECONDS)
                .build();
    }

}
