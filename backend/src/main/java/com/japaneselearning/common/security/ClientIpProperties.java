package com.japaneselearning.common.security;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Configuration properties for trusted proxy client-IP resolution.
 * <p>
 * Forwarded headers ({@code X-Forwarded-For}, {@code Forwarded}) are ignored
 * unless {@code trustForwardedHeaders} is {@code true} AND the direct socket
 * {@code remoteAddr} matches one of the configured {@code trustedProxies} CIDRs.
 */
@Component
@ConfigurationProperties(prefix = "app.security.client-ip")
@Getter
@Setter
public class ClientIpProperties {

    private boolean trustForwardedHeaders = false;

    private List<String> trustedProxies = new ArrayList<>(List.of("127.0.0.1/32", "::1/128"));
}
