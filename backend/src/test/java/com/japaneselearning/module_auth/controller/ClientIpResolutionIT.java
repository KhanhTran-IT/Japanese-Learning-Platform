package com.japaneselearning.module_auth.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.japaneselearning.common.exception.AppException;
import com.japaneselearning.common.exception.ErrorCode;
import com.japaneselearning.module_auth.dto.LoginRequest;
import com.japaneselearning.module_auth.service.AuthService;
import com.japaneselearning.module_auth.util.CookieUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "app.rate-limit.login.max-attempts-per-ip=5",
        "app.rate-limit.login.max-attempts-per-email=100",
        "app.security.client-ip.trust-forwarded-headers=true",
        "app.security.client-ip.trusted-proxies=127.0.0.1/32,10.0.0.0/8"
})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ClientIpResolutionIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AuthService authService;

    @MockBean
    private CookieUtil cookieUtil;

    @Test
    @DisplayName("Trusted proxy: rate limits by resolved client IP, not proxy IP")
    void trustedProxy_rateLimitsByClientIp() throws Exception {
        doThrow(new AppException(ErrorCode.LOGIN_FAILED)).when(authService).login(any());

        for (int i = 0; i < 5; i++) {
            LoginRequest req = new LoginRequest("trusted" + i + "@example.com", "password");
            mockMvc.perform(post("/api/auth/login")
                            .with(r -> { r.setRemoteAddr("127.0.0.1"); return r; })
                            .header("X-Forwarded-For", "203.0.113.10")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isUnauthorized());
        }

        // 6th attempt for same client IP 203.0.113.10 -> 429
        mockMvc.perform(post("/api/auth/login")
                        .with(r -> { r.setRemoteAddr("127.0.0.1"); return r; })
                        .header("X-Forwarded-For", "203.0.113.10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("trusted5@example.com", "password"))))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value(ErrorCode.TOO_MANY_REQUESTS.getCode()));

        // Different client IP 203.0.113.11 behind same trusted proxy -> still allowed (401, not 429)
        mockMvc.perform(post("/api/auth/login")
                        .with(r -> { r.setRemoteAddr("127.0.0.1"); return r; })
                        .header("X-Forwarded-For", "203.0.113.11")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("other@example.com", "password"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Direct spoofing attempt: untrusted client cannot bypass IP rate limit via X-Forwarded-For")
    void untrustedDirectClient_cannotBypassRateLimitViaXForwardedFor() throws Exception {
        doThrow(new AppException(ErrorCode.LOGIN_FAILED)).when(authService).login(any());

        for (int i = 0; i < 5; i++) {
            LoginRequest req = new LoginRequest("spoof" + i + "@example.com", "password");
            mockMvc.perform(post("/api/auth/login")
                            .with(r -> { r.setRemoteAddr("198.51.100.5"); return r; })
                            .header("X-Forwarded-For", "1.2.3." + i)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isUnauthorized());
        }

        // 6th attempt from same untrusted socket IP with new spoofed X-Forwarded-For -> 429!
        mockMvc.perform(post("/api/auth/login")
                        .with(r -> { r.setRemoteAddr("198.51.100.5"); return r; })
                        .header("X-Forwarded-For", "9.9.9.9")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("spoof5@example.com", "password"))))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value(ErrorCode.TOO_MANY_REQUESTS.getCode()));
    }
}
