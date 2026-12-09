package com.japaneselearning.module_payment.service;

import com.japaneselearning.common.exception.AppException;
import com.japaneselearning.common.exception.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaymentReturnUrlValidatorTest {

    private PaymentReturnUrlValidator devValidator() {
        return new PaymentReturnUrlValidator(
                "http://localhost:5173,http://127.0.0.1:5173",
                "http,https",
                "/student/checkout,/return",
                "http://localhost:5173/student/checkout/vnpay-return",
                false
        );
    }

    private PaymentReturnUrlValidator prodValidator() {
        return new PaymentReturnUrlValidator(
                "https://app.japaneselearning.vn",
                "https",
                "/student/checkout",
                "https://app.japaneselearning.vn/student/checkout/vnpay-return",
                true
        );
    }

    @Test
    @DisplayName("Allows null or blank returnUrl (delegating to server-configured default)")
    void nullOrBlank_returnsNull() {
        PaymentReturnUrlValidator validator = prodValidator();
        assertThat(validator.validateAndNormalize(null)).isNull();
        assertThat(validator.validateAndNormalize("")).isNull();
        assertThat(validator.validateAndNormalize("   ")).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "http://localhost:5173/student/checkout/vnpay-return",
            "http://localhost:5173/student/checkout",
            "http://127.0.0.1:5173/student/checkout/vnpay-return?status=ok",
            "http://localhost:5173/return"
    })
    @DisplayName("Dev validator accepts trusted localhost/127.0.0.1 origins and approved paths")
    void devValidator_acceptsValidUrls(String url) {
        assertThat(devValidator().validateAndNormalize(url)).isEqualTo(url);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "https://app.japaneselearning.vn/student/checkout/vnpay-return",
            "https://app.japaneselearning.vn:443/student/checkout/vnpay-return",
            "https://app.japaneselearning.vn/student/checkout"
    })
    @DisplayName("Prod validator accepts trusted HTTPS origin and approved checkout path")
    void prodValidator_acceptsValidHttpsUrls(String url) {
        assertThat(prodValidator().validateAndNormalize(url)).isEqualTo(url);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "http://app.japaneselearning.vn/student/checkout/vnpay-return",
            "http://localhost:5173/student/checkout/vnpay-return",
            "https://app.japaneselearning.vn/return"
    })
    @DisplayName("Prod validator rejects HTTP URLs, localhost, and dev-only paths")
    void prodValidator_rejectsHttpLocalhostAndDevPaths(String url) {
        assertThatThrownBy(() -> prodValidator().validateAndNormalize(url))
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_REQUEST);
    }

    @Test
    @DisplayName("Prod validator enforces HTTPS even if allowed-schemes was misconfigured to include http")
    void prodValidator_enforcesHttpsRegardlessOfHttpConfig() {
        PaymentReturnUrlValidator misconfiguredProd = new PaymentReturnUrlValidator(
                "http://app.japaneselearning.vn,https://app.japaneselearning.vn",
                "http,https",
                "/student/checkout",
                null,
                true
        );

        assertThatThrownBy(() -> misconfiguredProd.validateAndNormalize("http://app.japaneselearning.vn/student/checkout/vnpay-return"))
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_REQUEST);

        assertThat(misconfiguredProd.validateAndNormalize("https://app.japaneselearning.vn/student/checkout/vnpay-return"))
                .isEqualTo("https://app.japaneselearning.vn/student/checkout/vnpay-return");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "https://evil.com/student/checkout/vnpay-return",
            "http://localhost:5173.evil.com/student/checkout/vnpay-return",
            "https://evil-app.japaneselearning.vn/student/checkout/vnpay-return",
            "http://localhost:8080/student/checkout/vnpay-return",
            "http://localhost:5174/student/checkout/vnpay-return",
            "https://localhost:5173/student/checkout/vnpay-return",
            "http://localhost:5173/admin/users",
            "http://localhost:5173/student/checkout-evil",
            "http://localhost:5173/student/checkout/../../admin",
            "http://localhost:5173/student/checkout/%2e%2e/admin",
            "http://localhost:5173//student/checkout",
            "http://localhost:5173@evil.com/student/checkout",
            "http://localhost:5173\\evil.com/student/checkout",
            "javascript:alert(1)",
            "data:text/html,<script>alert(1)</script>",
            "//evil.com/student/checkout",
            "/student/checkout/vnpay-return",
            " http://localhost:5173/student/checkout/vnpay-return",
            "http://localhost:5173/student/checkout/vnpay-return\r\n",
            "not a valid url"
    })
    @DisplayName("Rejects external, wrong-port, wrong-scheme, traversal, userinfo, and malformed URLs")
    void rejectsUntrustedAndMalformedUrls(String badUrl) {
        assertThatThrownBy(() -> devValidator().validateAndNormalize(badUrl))
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_REQUEST);
    }

    @Test
    @DisplayName("Fails closed when no trusted origins are configured")
    void emptyAllowedOrigins_failsClosed() {
        PaymentReturnUrlValidator emptyProd = new PaymentReturnUrlValidator(
                "",
                "https",
                "/student/checkout",
                null,
                true
        );

        assertThatThrownBy(() -> emptyProd.validateAndNormalize("https://app.japaneselearning.vn/student/checkout"))
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_REQUEST);
    }
}
