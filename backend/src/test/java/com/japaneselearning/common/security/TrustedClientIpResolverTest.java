package com.japaneselearning.common.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TrustedClientIpResolverTest {

    @Test
    @DisplayName("Untrusted direct client: ignores X-Forwarded-For and Forwarded headers")
    void untrustedDirectClient_ignoresForwardedHeaders() {
        TrustedClientIpResolver resolver = new TrustedClientIpResolver(
                true, List.of("127.0.0.1/32", "10.0.0.0/8"));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("203.0.113.50");
        request.addHeader("X-Forwarded-For", "1.2.3.4");
        request.addHeader("Forwarded", "for=5.6.7.8");

        assertThat(resolver.resolve(request)).isEqualTo("203.0.113.50");
    }

    @Test
    @DisplayName("trustForwardedHeaders=false: ignores headers even from loopback proxy")
    void trustDisabled_ignoresHeadersEvenFromLoopback() {
        TrustedClientIpResolver resolver = new TrustedClientIpResolver(
                false, List.of("127.0.0.1/32"));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("127.0.0.1");
        request.addHeader("X-Forwarded-For", "198.51.100.10");

        assertThat(resolver.resolve(request)).isEqualTo("127.0.0.1");
    }

    @Test
    @DisplayName("Trusted proxy with multiple hops: walks right-to-left and ignores spoofed leftmost IP")
    void multipleProxyHops_walksRightToLeftAndIgnoresSpoofedLeftmost() {
        TrustedClientIpResolver resolver = new TrustedClientIpResolver(
                true, List.of("10.0.0.0/8", "172.16.0.0/12"));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("172.16.0.10");
        // Attacker spoofed "6.6.6.6"; real client "198.51.100.42" connected to proxy "10.0.0.5"
        request.addHeader("X-Forwarded-For", "6.6.6.6, 198.51.100.42, 10.0.0.5");

        assertThat(resolver.resolve(request)).isEqualTo("198.51.100.42");
    }

    @Test
    @DisplayName("RFC 7239 Forwarded header: resolves IPv6 client with brackets and port")
    void rfc7239ForwardedHeader_resolvesIpv6Client() {
        TrustedClientIpResolver resolver = new TrustedClientIpResolver(
                true, List.of("::1/128", "fd00::/8"));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("::1");
        request.addHeader("Forwarded", "for=\"[2001:db8::1]:4711\";proto=https, for=fd00::2");

        assertThat(resolver.resolve(request)).isEqualTo("2001:db8::1");
    }

    @Test
    @DisplayName("IPv4 with port in X-Forwarded-For: strips port cleanly")
    void ipv4WithPort_stripsPort() {
        TrustedClientIpResolver resolver = new TrustedClientIpResolver(
                true, List.of("127.0.0.1/32"));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("127.0.0.1");
        request.addHeader("X-Forwarded-For", "198.51.100.20:54321");

        assertThat(resolver.resolve(request)).isEqualTo("198.51.100.20");
    }

    @Test
    @DisplayName("Malformed addresses in forwarded chain: stops and falls back safely without DNS lookup")
    void malformedAddresses_fallsBackSafely() {
        TrustedClientIpResolver resolver = new TrustedClientIpResolver(
                true, List.of("127.0.0.1/32", "10.0.0.0/8"));

        MockHttpServletRequest request1 = new MockHttpServletRequest();
        request1.setRemoteAddr("127.0.0.1");
        request1.addHeader("X-Forwarded-For", "198.51.100.1, not-an-ip");
        assertThat(resolver.resolve(request1)).isEqualTo("127.0.0.1");

        MockHttpServletRequest request2 = new MockHttpServletRequest();
        request2.setRemoteAddr("127.0.0.1");
        request2.addHeader("X-Forwarded-For", "198.51.100.1, 999.999.999.999, 10.0.0.2");
        assertThat(resolver.resolve(request2)).isEqualTo("10.0.0.2");

        MockHttpServletRequest request3 = new MockHttpServletRequest();
        request3.setRemoteAddr("127.0.0.1");
        request3.addHeader("Forwarded", "for=unknown");
        assertThat(resolver.resolve(request3)).isEqualTo("127.0.0.1");
    }
}
