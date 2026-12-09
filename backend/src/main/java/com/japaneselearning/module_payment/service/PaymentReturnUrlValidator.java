package com.japaneselearning.module_payment.service;

import com.japaneselearning.common.exception.AppException;
import com.japaneselearning.common.exception.ErrorCode;
import com.japaneselearning.module_payment.gateway.vnpay.VnPayProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Validates client-supplied payment {@code returnUrl} values against a strict server-side
 * allow-list of trusted origins (scheme + host + port) and path prefixes to prevent open redirects.
 */
@Component
public class PaymentReturnUrlValidator {

    private static final Pattern CONTROL_CHARS_PATTERN = Pattern.compile("[\\x00-\\x1F\\x7F]");

    private final List<TrustedOrigin> trustedOrigins;
    private final Set<String> allowedSchemes;
    private final List<String> allowedPathPrefixes;
    private final boolean prodProfile;

    public PaymentReturnUrlValidator(
            String allowedOriginsConfig,
            String allowedSchemesConfig,
            String allowedPathPrefixesConfig,
            String fallbackReturnUrl,
            boolean prodProfile) {
        this.prodProfile = prodProfile;
        this.allowedSchemes = parseSchemes(allowedSchemesConfig, prodProfile);
        this.allowedPathPrefixes = parsePathPrefixes(allowedPathPrefixesConfig, prodProfile);
        this.trustedOrigins = parseTrustedOrigins(allowedOriginsConfig, fallbackReturnUrl, this.allowedSchemes);
    }

    @Autowired
    public PaymentReturnUrlValidator(
            @Value("${app.payment.return-url.allowed-origins:http://localhost:5173,http://127.0.0.1:5173}") String allowedOriginsConfig,
            @Value("${app.payment.return-url.allowed-schemes:http,https}") String allowedSchemesConfig,
            @Value("${app.payment.return-url.allowed-path-prefixes:/student/checkout,/return}") String allowedPathPrefixesConfig,
            @Autowired(required = false) VnPayProperties vnPayProperties,
            @Autowired(required = false) Environment environment) {
        this(
                allowedOriginsConfig,
                allowedSchemesConfig,
                allowedPathPrefixesConfig,
                vnPayProperties != null ? vnPayProperties.getReturnUrl() : null,
                isProd(environment)
        );
    }

    /**
     * Returns a default dev-compatible validator when Spring does not inject one (e.g. unit tests).
     */
    public static PaymentReturnUrlValidator defaultDevValidator() {
        return new PaymentReturnUrlValidator(
                "http://localhost:5173,http://127.0.0.1:5173",
                "http,https",
                "/student/checkout,/return",
                null,
                false
        );
    }

    /**
     * Validates and returns the normalized {@code returnUrl}, or {@code null} if blank/null
     * (indicating the gateway should use its server-configured default return URL).
     *
     * @throws AppException with {@link ErrorCode#INVALID_REQUEST} if malformed or untrusted
     */
    public String validateAndNormalize(String rawReturnUrl) {
        if (rawReturnUrl == null || rawReturnUrl.isBlank()) {
            return null;
        }

        if (!rawReturnUrl.equals(rawReturnUrl.trim())
                || CONTROL_CHARS_PATTERN.matcher(rawReturnUrl).find()
                || rawReturnUrl.contains("\\")) {
            throw invalidReturnUrl();
        }

        URI uri;
        try {
            uri = new URI(rawReturnUrl);
        } catch (URISyntaxException ex) {
            throw invalidReturnUrl();
        }

        if (!uri.isAbsolute() || uri.isOpaque()) {
            throw invalidReturnUrl();
        }

        // Reject userinfo (e.g. https://localhost:5173@evil.com/...)
        if (uri.getRawUserInfo() != null || uri.getRawAuthority() != null && uri.getRawAuthority().contains("@")) {
            throw invalidReturnUrl();
        }

        String scheme = uri.getScheme() != null ? uri.getScheme().toLowerCase(Locale.ROOT) : "";
        if (!allowedSchemes.contains(scheme)) {
            throw invalidReturnUrl();
        }

        if (prodProfile && !"https".equals(scheme)) {
            throw invalidReturnUrl();
        }

        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw invalidReturnUrl();
        }
        String normalizedHost = host.toLowerCase(Locale.ROOT);
        int effectivePort = resolveEffectivePort(scheme, uri.getPort());

        boolean originMatched = trustedOrigins.stream().anyMatch(origin ->
                origin.scheme().equals(scheme)
                        && origin.host().equals(normalizedHost)
                        && origin.port() == effectivePort);
        if (!originMatched) {
            throw invalidReturnUrl();
        }

        String rawPath = uri.getRawPath();
        if (rawPath == null || rawPath.isEmpty()) {
            throw invalidReturnUrl();
        }

        String lowerRawPath = rawPath.toLowerCase(Locale.ROOT);
        if (lowerRawPath.contains("%2e") || lowerRawPath.contains("%5c") || lowerRawPath.contains("//")) {
            throw invalidReturnUrl();
        }

        String normalizedPath = uri.normalize().getPath();
        if (normalizedPath == null || !normalizedPath.equals(rawPath) || normalizedPath.contains("..")) {
            throw invalidReturnUrl();
        }

        boolean pathAllowed = allowedPathPrefixes.stream().anyMatch(prefix ->
                normalizedPath.equals(prefix) || normalizedPath.startsWith(prefix + "/"));
        if (!pathAllowed) {
            throw invalidReturnUrl();
        }

        return uri.toASCIIString();
    }

    private static AppException invalidReturnUrl() {
        return new AppException(ErrorCode.INVALID_REQUEST,
                "Đường dẫn trả về (returnUrl) không hợp lệ hoặc không thuộc danh sách tin cậy");
    }

    private static boolean isProd(Environment environment) {
        if (environment == null || environment.getActiveProfiles() == null) {
            return false;
        }
        return Arrays.stream(environment.getActiveProfiles())
                .anyMatch(profile -> "prod".equalsIgnoreCase(profile));
    }

    private static Set<String> parseSchemes(String config, boolean prodProfile) {
        Set<String> schemes = new LinkedHashSet<>();
        if (config != null && !config.isBlank()) {
            Arrays.stream(config.split(","))
                    .map(String::trim)
                    .map(s -> s.toLowerCase(Locale.ROOT))
                    .filter(s -> "https".equals(s) || (!prodProfile && "http".equals(s)))
                    .forEach(schemes::add);
        }
        if (schemes.isEmpty()) {
            schemes.add("https");
            if (!prodProfile) {
                schemes.add("http");
            }
        }
        return Set.copyOf(schemes);
    }

    private static List<String> parsePathPrefixes(String config, boolean prodProfile) {
        String effective = (config != null && !config.isBlank())
                ? config
                : (prodProfile ? "/student/checkout" : "/student/checkout,/return");
        return Arrays.stream(effective.split(","))
                .map(String::trim)
                .filter(p -> p.startsWith("/") && !p.contains(".."))
                .map(p -> p.length() > 1 && p.endsWith("/") ? p.substring(0, p.length() - 1) : p)
                .distinct()
                .toList();
    }

    private static List<TrustedOrigin> parseTrustedOrigins(
            String allowedOriginsConfig,
            String fallbackReturnUrl,
            Set<String> allowedSchemes) {
        Set<TrustedOrigin> origins = new LinkedHashSet<>();

        if (allowedOriginsConfig != null && !allowedOriginsConfig.isBlank()) {
            for (String candidate : allowedOriginsConfig.split(",")) {
                parseOrigin(candidate.trim(), allowedSchemes).ifPresent(origins::add);
            }
        }

        if (fallbackReturnUrl != null && !fallbackReturnUrl.isBlank()) {
            parseOrigin(fallbackReturnUrl.trim(), allowedSchemes).ifPresent(origins::add);
        }

        return List.copyOf(origins);
    }

    private static java.util.Optional<TrustedOrigin> parseOrigin(String raw, Set<String> allowedSchemes) {
        if (raw.isEmpty()) {
            return java.util.Optional.empty();
        }
        try {
            URI uri = new URI(raw);
            if (!uri.isAbsolute() || uri.isOpaque() || uri.getRawUserInfo() != null) {
                return java.util.Optional.empty();
            }
            String scheme = uri.getScheme() != null ? uri.getScheme().toLowerCase(Locale.ROOT) : "";
            if (!allowedSchemes.contains(scheme)) {
                return java.util.Optional.empty();
            }
            String host = uri.getHost();
            if (host == null || host.isBlank()) {
                return java.util.Optional.empty();
            }
            int port = resolveEffectivePort(scheme, uri.getPort());
            return java.util.Optional.of(new TrustedOrigin(scheme, host.toLowerCase(Locale.ROOT), port));
        } catch (URISyntaxException ex) {
            return java.util.Optional.empty();
        }
    }

    private static int resolveEffectivePort(String scheme, int explicitPort) {
        if (explicitPort != -1) {
            return explicitPort;
        }
        return "https".equals(scheme) ? 443 : 80;
    }

    private record TrustedOrigin(String scheme, String host, int port) {}
}
