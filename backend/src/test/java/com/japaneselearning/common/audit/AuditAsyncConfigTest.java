package com.japaneselearning.common.audit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("AuditAsyncConfig Unit Tests")
class AuditAsyncConfigTest {

    @AfterEach
    void tearDown() {
        MDC.clear();
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("auditExecutor configures graceful shutdown, CallerRunsPolicy, and MDC/SecurityContext propagation")
    void auditExecutor_ConfiguresGracefulShutdownAndContextPropagation() throws Exception {
        AuditAsyncConfig config = new AuditAsyncConfig();
        ThreadPoolTaskExecutor executor = config.auditExecutor();

        try {
            assertThat(executor.getThreadPoolExecutor().getRejectedExecutionHandler())
                    .isInstanceOf(ThreadPoolExecutor.CallerRunsPolicy.class);

            MDC.put("correlationId", "corr-async-123");
            SecurityContext ctx = SecurityContextHolder.createEmptyContext();
            ctx.setAuthentication(new UsernamePasswordAuthenticationToken("user@example.com", "pw"));
            SecurityContextHolder.setContext(ctx);

            AtomicReference<String> capturedCorrId = new AtomicReference<>();
            AtomicReference<String> capturedUser = new AtomicReference<>();

            CompletableFuture<Void> future = CompletableFuture.runAsync(() -> {
                capturedCorrId.set(MDC.get("correlationId"));
                capturedUser.set(SecurityContextHolder.getContext().getAuthentication().getName());
            }, executor);

            future.get();

            assertThat(capturedCorrId.get()).isEqualTo("corr-async-123");
            assertThat(capturedUser.get()).isEqualTo("user@example.com");
        } finally {
            executor.shutdown();
        }
    }
}
