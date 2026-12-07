package com.japaneselearning.module_auth.service;

import com.japaneselearning.common.exception.AppException;
import com.japaneselearning.common.exception.ErrorCode;
import com.japaneselearning.module_auth.dto.LoginRequest;
import com.japaneselearning.module_auth.dto.LoginResponse;
import com.japaneselearning.module_auth.dto.RefreshTokenRequest;
import com.japaneselearning.module_auth.dto.RefreshTokenResponse;
import com.japaneselearning.module_auth.entity.RefreshToken;
import com.japaneselearning.module_auth.repository.RefreshTokenRepository;
import com.japaneselearning.module_auth.util.TokenHashUtil;
import com.japaneselearning.module_user.entity.Role;
import com.japaneselearning.module_user.entity.User;
import com.japaneselearning.module_user.enums.RoleName;
import com.japaneselearning.module_user.enums.UserStatus;
import com.japaneselearning.module_user.repository.RoleRepository;
import com.japaneselearning.module_user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class RefreshTokenConcurrencyIT {

    @Autowired
    private AuthService authService;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User student;
    private String initialRefreshToken;

    @BeforeEach
    void setUp() {
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();

        Role studentRole = roleRepository.findByName(RoleName.STUDENT)
                .orElseGet(() -> roleRepository.save(Role.builder().name(RoleName.STUDENT).build()));

        student = userRepository.save(User.builder()
                .email("concurrent-refresh@test.local")
                .fullName("Concurrent Refresh User")
                .passwordHash(passwordEncoder.encode("StrongPass123!"))
                .status(UserStatus.ACTIVE)
                .roles(Set.of(studentRole))
                .build());

        LoginResponse loginRes = authService.login(new LoginRequest(student.getEmail(), "StrongPass123!"));
        initialRefreshToken = loginRes.getRefreshToken();
    }

    @Test
    @DisplayName("Concurrent refresh requests with the same token allow at most one rotation and trigger reuse revocation on losers")
    void concurrentRefreshTokenRotation_onlyOneSucceeds() throws Exception {
        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CyclicBarrier barrier = new CyclicBarrier(threads);

        List<RefreshTokenResponse> successes = Collections.synchronizedList(new ArrayList<>());
        List<ErrorCode> failureCodes = Collections.synchronizedList(new ArrayList<>());

        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    barrier.await(5, TimeUnit.SECONDS);
                    try {
                        RefreshTokenResponse res = authService.refreshToken(new RefreshTokenRequest(initialRefreshToken));
                        successes.add(res);
                    } catch (AppException ex) {
                        failureCodes.add(ex.getErrorCode());
                    }
                    return null;
                }));
            }

            for (Future<?> f : futures) {
                f.get(15, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }

        // At most one request can ever rotate the refresh token successfully
        assertThat(successes).hasSize(1);
        assertThat(failureCodes)
                .hasSize(threads - 1)
                .containsOnly(ErrorCode.REFRESH_TOKEN_REVOKED);

        // Initial token is stored only as SHA-256 hash and is revoked
        String initialHash = TokenHashUtil.hashToken(initialRefreshToken);
        RefreshToken initialEntity = refreshTokenRepository.findByTokenHash(initialHash).orElseThrow();
        assertThat(initialEntity.getRevoked()).isTrue();
        assertThat(initialEntity.getToken()).isNull();

        // Exactly 2 token rows exist (initial + 1 rotated), no duplicate rotations
        List<RefreshToken> allTokens = refreshTokenRepository.findAll();
        assertThat(allTokens).hasSize(2);

        // Because concurrent reuse was detected by the losing threads, all sessions were revoked & tokenVersion incremented
        assertThat(allTokens).allSatisfy(t -> assertThat(t.getRevoked()).isTrue());
        User reloadedUser = userRepository.findById(student.getId()).orElseThrow();
        assertThat(reloadedUser.getTokenVersion()).isGreaterThan(1);
    }
}
