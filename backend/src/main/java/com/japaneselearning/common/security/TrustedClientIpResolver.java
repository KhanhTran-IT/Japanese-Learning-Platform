package com.japaneselearning.common.security;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Single authoritative resolver for client IP addresses across rate limiting,
 * correlation logging (MDC), and audit events.
 * <p>
 * Security guarantees:
 * <ul>
 *     <li>Never trusts {@code X-Forwarded-For} or {@code Forwarded} headers from untrusted direct clients.</li>
 *     <li>Only inspects forwarded headers when {@code trustForwardedHeaders=true} AND the socket
 *         {@code remoteAddr} matches a configured trusted proxy CIDR (IPv4 or IPv6).</li>
 *     <li>Walks forwarded hops from right to left and returns the rightmost untrusted IP so
 *         spoofed leftmost client entries are ignored.</li>
 *     <li>Validates IP literals without triggering DNS lookups and falls back safely to
 *         the socket remote address on malformed or missing headers.</li>
 * </ul>
 */
@Component
@Slf4j
public class TrustedClientIpResolver {

    private static final Pattern IPV4_LITERAL =
            Pattern.compile("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$");
    private static final Pattern IPV6_ALLOWED_CHARS =
            Pattern.compile("^[0-9a-fA-F:.]+$");

    private final boolean trustForwardedHeaders;
    private final List<CidrBlock> trustedCidrs;

    public TrustedClientIpResolver() {
        this(false, Collections.emptyList());
    }

    @Autowired
    public TrustedClientIpResolver(ClientIpProperties properties) {
        this(
                properties != null && properties.isTrustForwardedHeaders(),
                properties != null ? properties.getTrustedProxies() : Collections.emptyList()
        );
    }

    public TrustedClientIpResolver(boolean trustForwardedHeaders, List<String> trustedProxyCidrs) {
        this.trustForwardedHeaders = trustForwardedHeaders;
        this.trustedCidrs = parseCidrs(trustedProxyCidrs);
    }

    /**
     * Resolves the effective client IP for the given HTTP request.
     */
    public String resolve(HttpServletRequest request) {
        if (request == null) {
            return "unknown";
        }

        String rawRemoteAddr = request.getRemoteAddr();
        String remoteIp = parseValidIp(rawRemoteAddr);
        String fallback = remoteIp != null ? remoteIp : (rawRemoteAddr != null ? rawRemoteAddr.trim() : "unknown");

        if (!trustForwardedHeaders || trustedCidrs.isEmpty() || remoteIp == null || !isTrustedProxy(remoteIp)) {
            return fallback;
        }

        List<String> hops = extractForwardedHops(request);
        if (hops.isEmpty()) {
            return remoteIp;
        }

        String lastValidTrustedIp = remoteIp;
        for (int i = hops.size() - 1; i >= 0; i--) {
            String hopIp = parseValidIp(hops.get(i));
            if (hopIp == null) {
                // Stop at malformed hop; never trust anything to its left
                return lastValidTrustedIp;
            }
            if (!isTrustedProxy(hopIp)) {
                return hopIp;
            }
            lastValidTrustedIp = hopIp;
        }
        return lastValidTrustedIp;
    }

    private List<String> extractForwardedHops(HttpServletRequest request) {
        List<String> xffHops = extractXForwardedForHops(request);
        if (!xffHops.isEmpty()) {
            return xffHops;
        }
        return extractRfc7239ForwardedHops(request);
    }

    private List<String> extractXForwardedForHops(HttpServletRequest request) {
        Enumeration<String> headers = request.getHeaders("X-Forwarded-For");
        if (headers == null) {
            return Collections.emptyList();
        }
        List<String> hops = new ArrayList<>();
        while (headers.hasMoreElements()) {
            String header = headers.nextElement();
            if (header == null || header.isBlank()) {
                continue;
            }
            for (String part : header.split(",")) {
                String trimmed = part.trim();
                if (!trimmed.isEmpty()) {
                    hops.add(trimmed);
                }
            }
        }
        return hops;
    }

    private List<String> extractRfc7239ForwardedHops(HttpServletRequest request) {
        Enumeration<String> headers = request.getHeaders("Forwarded");
        if (headers == null) {
            return Collections.emptyList();
        }
        List<String> hops = new ArrayList<>();
        while (headers.hasMoreElements()) {
            String header = headers.nextElement();
            if (header == null || header.isBlank()) {
                continue;
            }
            for (String element : header.split(",")) {
                for (String param : element.split(";")) {
                    String trimmed = param.trim();
                    if (trimmed.toLowerCase(Locale.ROOT).startsWith("for=")) {
                        String value = trimmed.substring(4).trim();
                        if (!value.isEmpty()) {
                            hops.add(value);
                        }
                        break;
                    }
                }
            }
        }
        return hops;
    }

    private boolean isTrustedProxy(String ip) {
        InetAddress addr = parseNumericInetAddress(ip);
        if (addr == null) {
            return false;
        }
        for (CidrBlock cidr : trustedCidrs) {
            if (cidr.matches(addr)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Parses and validates an IPv4 or IPv6 literal, stripping optional quotes,
     * RFC 7239 brackets, and ports. Returns {@code null} for hostnames,
     * {@code unknown}, obfuscated tokens, or malformed strings.
     */
    static String parseValidIp(String raw) {
        if (raw == null) {
            return null;
        }
        String candidate = raw.trim();
        if (candidate.isEmpty()) {
            return null;
        }

        // Strip surrounding quotes (e.g., Forwarded: for="[2001:db8::1]:4711")
        if (candidate.length() >= 2 && candidate.startsWith("\"") && candidate.endsWith("\"")) {
            candidate = candidate.substring(1, candidate.length() - 1).trim();
        }
        if (candidate.isEmpty()) {
            return null;
        }

        // Handle bracketed IPv6: [2001:db8::1] or [2001:db8::1]:8080
        if (candidate.startsWith("[")) {
            int closeIdx = candidate.indexOf(']');
            if (closeIdx <= 1) {
                return null;
            }
            String inside = candidate.substring(1, closeIdx);
            String after = candidate.substring(closeIdx + 1);
            if (!after.isEmpty() && (!after.startsWith(":") || !isNumericPort(after.substring(1)))) {
                return null;
            }
            candidate = inside;
        } else {
            // Handle IPv4:port (single colon, digits after colon)
            int firstColon = candidate.indexOf(':');
            int lastColon = candidate.lastIndexOf(':');
            if (firstColon > 0 && firstColon == lastColon) {
                String hostPart = candidate.substring(0, firstColon);
                String portPart = candidate.substring(firstColon + 1);
                if (isValidIpv4(hostPart) && isNumericPort(portPart)) {
                    candidate = hostPart;
                } else {
                    return null;
                }
            }
        }

        // Strip IPv6 zone index if present (e.g. fe80::1%eth0)
        int zoneIdx = candidate.indexOf('%');
        if (zoneIdx > 0) {
            candidate = candidate.substring(0, zoneIdx);
        }

        if (parseNumericInetAddress(candidate) == null) {
            return null;
        }
        return candidate;
    }

    private static boolean isNumericPort(String port) {
        if (port == null || port.isEmpty() || port.length() > 5) {
            return false;
        }
        for (int i = 0; i < port.length(); i++) {
            if (!Character.isDigit(port.charAt(i))) {
                return false;
            }
        }
        int val = Integer.parseInt(port);
        return val >= 1 && val <= 65535;
    }

    private static boolean isValidIpv4(String ip) {
        var matcher = IPV4_LITERAL.matcher(ip);
        if (!matcher.matches()) {
            return false;
        }
        for (int i = 1; i <= 4; i++) {
            int octet = Integer.parseInt(matcher.group(i));
            if (octet < 0 || octet > 255) {
                return false;
            }
        }
        return true;
    }

    private static InetAddress parseNumericInetAddress(String ip) {
        if (ip == null || ip.isEmpty()) {
            return null;
        }
        if (isValidIpv4(ip)) {
            try {
                return InetAddress.getByName(ip);
            } catch (UnknownHostException ignored) {
                return null;
            }
        }
        // Only allow IPv6 characters (must contain ':') so InetAddress.getByName never performs DNS lookup
        if (ip.indexOf(':') >= 0 && IPV6_ALLOWED_CHARS.matcher(ip).matches()) {
            try {
                return InetAddress.getByName(ip);
            } catch (UnknownHostException ignored) {
                return null;
            }
        }
        return null;
    }

    private static List<CidrBlock> parseCidrs(List<String> rawCidrs) {
        if (rawCidrs == null || rawCidrs.isEmpty()) {
            return Collections.emptyList();
        }
        List<CidrBlock> parsed = new ArrayList<>();
        for (String entry : rawCidrs) {
            if (entry == null || entry.isBlank()) {
                continue;
            }
            CidrBlock block = CidrBlock.parse(entry.trim());
            if (block != null) {
                parsed.add(block);
            } else {
                log.warn("Ignoring invalid trusted proxy CIDR entry: '{}'", entry);
            }
        }
        return Collections.unmodifiableList(parsed);
    }

    private record CidrBlock(byte[] networkBytes, int prefixLength) {

        static CidrBlock parse(String cidr) {
            String ipPart = cidr;
            int slashIdx = cidr.indexOf('/');
            Integer explicitPrefix = null;
            if (slashIdx >= 0) {
                ipPart = cidr.substring(0, slashIdx).trim();
                String prefixStr = cidr.substring(slashIdx + 1).trim();
                try {
                    explicitPrefix = Integer.parseInt(prefixStr);
                } catch (NumberFormatException e) {
                    return null;
                }
            }

            String validIp = parseValidIp(ipPart);
            if (validIp == null) {
                return null;
            }
            InetAddress addr = parseNumericInetAddress(validIp);
            if (addr == null) {
                return null;
            }
            byte[] bytes = addr.getAddress();
            int maxPrefix = bytes.length * 8;
            int prefix = explicitPrefix != null ? explicitPrefix : maxPrefix;
            if (prefix < 0 || prefix > maxPrefix) {
                return null;
            }
            return new CidrBlock(bytes, prefix);
        }

        boolean matches(InetAddress candidate) {
            byte[] candidateBytes = candidate.getAddress();
            if (candidateBytes.length != networkBytes.length) {
                return false;
            }
            int fullBytes = prefixLength / 8;
            for (int i = 0; i < fullBytes; i++) {
                if (candidateBytes[i] != networkBytes[i]) {
                    return false;
                }
            }
            int remainingBits = prefixLength % 8;
            if (remainingBits > 0) {
                int mask = (0xFF << (8 - remainingBits)) & 0xFF;
                return (candidateBytes[fullBytes] & mask) == (networkBytes[fullBytes] & mask);
            }
            return true;
        }
    }
}
