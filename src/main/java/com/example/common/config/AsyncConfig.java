package com.example.common.config;

import com.example.common.constants.AppConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.aop.interceptor.AsyncUncaughtExceptionHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * Configuration for asynchronous task execution.
 * Configures thread pool for handling notification delivery asynchronously.
 */
@Slf4j
@Configuration
public class AsyncConfig implements AsyncConfigurer {

    private static final int CORE_POOL_SIZE = 5;

    /**
     * Creates the async executor for notification processing.
     *
     * @return the configured thread pool executor
     */
    @Override
    public Executor getAsyncExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(CORE_POOL_SIZE);
        executor.setMaxPoolSize(AppConstants.ThreadPool.MAX_POOL_SIZE);
        executor.setQueueCapacity(AppConstants.ThreadPool.QUEUE_CAPACITY);
        executor.setThreadNamePrefix(AppConstants.ThreadPool.NOTIFICATION_THREAD_PREFIX);
        executor.initialize();
        return executor;
    }

    /**
     * Handles uncaught exceptions in async methods.
     *
     * @return the exception handler
     */
    @Override
    public AsyncUncaughtExceptionHandler getAsyncUncaughtExceptionHandler() {
        return (throwable, method, params) ->
                log.error("Async error in method {}: {}", method.getName(), throwable.getMessage(), throwable);
    }
}
