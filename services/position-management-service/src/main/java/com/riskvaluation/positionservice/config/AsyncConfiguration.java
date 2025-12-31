package com.riskvaluation.positionservice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.beans.factory.annotation.Value;
import java.util.concurrent.Executor;

/**
 * Async processing configuration for the Position Management Service.
 * 
 * Configures thread pools for async upload processing and other background tasks.
 */
@Configuration
public class AsyncConfiguration {

    @Value("${async.upload.thread-pool-size:5}")
    private int threadPoolSize;

    @Value("${async.upload.queue-capacity:100}")
    private int queueCapacity;

    @Value("${async.upload.keep-alive-seconds:60}")
    private int keepAliveSeconds;

    /**
     * Configures the thread pool executor for async upload processing.
     * 
     * @return Executor configured for upload processing
     */
    @Bean(name = "uploadProcessingExecutor")
    public Executor uploadProcessingExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(threadPoolSize);
        executor.setMaxPoolSize(threadPoolSize);
        executor.setQueueCapacity(queueCapacity);
        executor.setKeepAliveSeconds(keepAliveSeconds);
        executor.setThreadNamePrefix("upload-processor-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(60);
        executor.initialize();
        return executor;
    }

    /**
     * Configures the thread pool executor for scheduled tasks.
     * 
     * @return Executor configured for scheduled tasks
     */
    @Bean(name = "scheduledTaskExecutor")
    public Executor scheduledTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(10);
        executor.setMaxPoolSize(10);
        executor.setQueueCapacity(50);
        executor.setKeepAliveSeconds(60);
        executor.setThreadNamePrefix("scheduled-task-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(60);
        executor.initialize();
        return executor;
    }
}
