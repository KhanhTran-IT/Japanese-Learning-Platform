package com.japaneselearning.common.scheduling;

import com.japaneselearning.common.observability.ObservabilityMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.util.ErrorHandler;

import java.lang.reflect.Field;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SchedulerConfigTest {

    @SuppressWarnings("unchecked")
    private <T> ObjectProvider<T> providerOf(T instance) {
        ObjectProvider<T> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(instance);
        return provider;
    }

    @Test
    @DisplayName("Clamps poolSize and awaitTerminationSeconds within safe bounds and binds Micrometer metrics")
    void taskScheduler_clampsBoundsAndRegistersMetrics() throws Exception {
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
        ObservabilityMetrics observabilityMetrics = new ObservabilityMetrics(meterRegistry);

        SchedulerConfig lowConfig = new SchedulerConfig(0, 1, providerOf(observabilityMetrics), providerOf(meterRegistry));
        ThreadPoolTaskScheduler lowScheduler = lowConfig.taskScheduler();
        try {
            assertThat(lowScheduler.getScheduledThreadPoolExecutor().getCorePoolSize())
                    .isEqualTo(SchedulerConfig.MIN_POOL_SIZE);
            assertThat(lowScheduler.getThreadNamePrefix()).isEqualTo("app-scheduler-");
            assertThat(meterRegistry.find("executor.pool.size").tags("name", "app.scheduler.pool").gauge()).isNotNull();

            // Verify ErrorHandler records uncaught failure metric
            Field errorHandlerField = ThreadPoolTaskScheduler.class.getDeclaredField("errorHandler");
            errorHandlerField.setAccessible(true);
            ErrorHandler errorHandler = (ErrorHandler) errorHandlerField.get(lowScheduler);
            errorHandler.handleError(new RuntimeException("boom"));

            double uncaughtCount = meterRegistry.get("app.scheduler.job.executions")
                    .tag("job", "uncaught")
                    .tag("outcome", "failure")
                    .counter()
                    .count();
            assertThat(uncaughtCount).isEqualTo(1.0);
        } finally {
            lowScheduler.shutdown();
        }

        SchedulerConfig highConfig = new SchedulerConfig(999, 999, providerOf(observabilityMetrics), providerOf(meterRegistry));
        ThreadPoolTaskScheduler highScheduler = highConfig.taskScheduler();
        try {
            assertThat(highScheduler.getScheduledThreadPoolExecutor().getCorePoolSize())
                    .isEqualTo(SchedulerConfig.MAX_POOL_SIZE);
        } finally {
            highScheduler.shutdown();
        }
    }
}
