package com.japaneselearning.common.audit;

import org.slf4j.MDC;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskDecorator;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Map;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * Configuration for asynchronous audit logging thread pool.
 * <p>
 * Uses {@link ThreadPoolExecutor.CallerRunsPolicy} so if the queue is full,
 * the calling thread persists the audit record rather than dropping it.
 * Enables graceful shutdown waiting for queued tasks to drain.
 */
@Configuration
@EnableAsync
@EnableScheduling
public class AuditAsyncConfig {

    public static final String AUDIT_EXECUTOR_BEAN = "auditExecutor";
    public static final int AWAIT_TERMINATION_SECONDS = 30;

    @Bean(name = AUDIT_EXECUTOR_BEAN)
    public ThreadPoolTaskExecutor auditExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(10);
        executor.setQueueCapacity(500);
        executor.setThreadNamePrefix("audit-exec-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(AWAIT_TERMINATION_SECONDS);
        executor.setTaskDecorator(contextPropagatingTaskDecorator());
        executor.initialize();
        return executor;
    }

    private TaskDecorator contextPropagatingTaskDecorator() {
        return runnable -> {
            Map<String, String> mdcContext = MDC.getCopyOfContextMap();
            SecurityContext securityContext = SecurityContextHolder.getContext();
            return () -> {
                Map<String, String> previousMdc = MDC.getCopyOfContextMap();
                SecurityContext previousSecurity = SecurityContextHolder.getContext();
                try {
                    if (mdcContext != null) {
                        MDC.setContextMap(mdcContext);
                    } else {
                        MDC.clear();
                    }
                    if (securityContext != null) {
                        SecurityContextHolder.setContext(securityContext);
                    } else {
                        SecurityContextHolder.clearContext();
                    }
                    runnable.run();
                } finally {
                    if (previousMdc != null) {
                        MDC.setContextMap(previousMdc);
                    } else {
                        MDC.clear();
                    }
                    if (previousSecurity != null) {
                        SecurityContextHolder.setContext(previousSecurity);
                    } else {
                        SecurityContextHolder.clearContext();
                    }
                }
            };
        };
    }
}
