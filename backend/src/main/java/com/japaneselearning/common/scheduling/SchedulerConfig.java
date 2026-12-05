package com.japaneselearning.common.scheduling;

import com.japaneselearning.common.observability.ObservabilityMetrics;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tags;
import io.micrometer.core.instrument.binder.jvm.ExecutorServiceMetrics;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

/**
 * Configures an explicit, bounded {@link ThreadPoolTaskScheduler} for all {@code @Scheduled}
 * jobs with graceful shutdown, uncaught error handling, and Micrometer pool metrics.
 */
@Configuration
@EnableScheduling
@Slf4j
public class SchedulerConfig implements SchedulingConfigurer {

    public static final String TASK_SCHEDULER_BEAN = "taskScheduler";
    static final int MIN_POOL_SIZE = 2;
    static final int MAX_POOL_SIZE = 16;
    static final int MIN_AWAIT_TERMINATION_SECONDS = 5;
    static final int MAX_AWAIT_TERMINATION_SECONDS = 120;

    private final int configuredPoolSize;
    private final int configuredAwaitTerminationSeconds;
    private final ObservabilityMetrics observabilityMetrics;
    private final MeterRegistry meterRegistry;

    public SchedulerConfig(
            @Value("${app.scheduling.pool-size:4}") int configuredPoolSize,
            @Value("${app.scheduling.await-termination-seconds:30}") int configuredAwaitTerminationSeconds,
            ObjectProvider<ObservabilityMetrics> observabilityMetricsProvider,
            ObjectProvider<MeterRegistry> meterRegistryProvider) {
        this.configuredPoolSize = configuredPoolSize;
        this.configuredAwaitTerminationSeconds = configuredAwaitTerminationSeconds;
        this.observabilityMetrics = observabilityMetricsProvider.getIfAvailable();
        this.meterRegistry = meterRegistryProvider.getIfAvailable();
    }

    @Bean(name = TASK_SCHEDULER_BEAN)
    public ThreadPoolTaskScheduler taskScheduler() {
        int safePoolSize = Math.max(MIN_POOL_SIZE, Math.min(configuredPoolSize, MAX_POOL_SIZE));
        int safeAwaitSeconds = Math.max(
                MIN_AWAIT_TERMINATION_SECONDS,
                Math.min(configuredAwaitTerminationSeconds, MAX_AWAIT_TERMINATION_SECONDS));

        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(safePoolSize);
        scheduler.setThreadNamePrefix("app-scheduler-");
        scheduler.setWaitForTasksToCompleteOnShutdown(true);
        scheduler.setAwaitTerminationSeconds(safeAwaitSeconds);
        scheduler.setRemoveOnCancelPolicy(true);
        scheduler.setErrorHandler(throwable -> {
            log.error("Unhandled exception in scheduled task", throwable);
            if (observabilityMetrics != null) {
                observabilityMetrics.recordScheduledJobExecution("uncaught", "failure", 0L);
            }
        });
        scheduler.initialize();

        if (meterRegistry != null) {
            ExecutorServiceMetrics.monitor(
                    meterRegistry,
                    scheduler.getScheduledExecutor(),
                    "app.scheduler.pool",
                    Tags.empty());
        }

        log.info("Initialized bounded ThreadPoolTaskScheduler [poolSize={}, awaitTerminationSeconds={}]",
                safePoolSize, safeAwaitSeconds);
        return scheduler;
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar taskRegistrar) {
        taskRegistrar.setTaskScheduler(taskScheduler());
    }
}
