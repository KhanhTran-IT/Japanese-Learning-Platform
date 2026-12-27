package com.japaneselearning.module_payment.controller;

import com.japaneselearning.common.response.ApiResponse;
import com.japaneselearning.common.security.TrustedClientIpResolver;
import com.japaneselearning.module_payment.dto.*;
import com.japaneselearning.module_payment.enums.PaymentMethod;
import com.japaneselearning.module_payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@Tag(name = "Payment", description = "APIs for payment processing, initiation, and webhooks")
public class PaymentController {

    private final PaymentService paymentService;
    private final TrustedClientIpResolver clientIpResolver;

    @PostMapping("/create")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Initiate payment", description = "Generates a payment initiation URL (e.g., VNPay redirect) for a pending student order")
    public ApiResponse<PaymentInitRes> createPayment(
            @Valid @RequestBody PaymentCreateReq req,
            HttpServletRequest httpRequest
    ) {
        String resolvedClientIp = clientIpResolver.resolve(httpRequest);
        PaymentInitRes res = paymentService.createPayment(req, resolvedClientIp);
        return ApiResponse.success("Khởi tạo thanh toán thành công", res);
    }

    @GetMapping("/vnpay/ipn")
    @Operation(summary = "VNPay IPN webhook (GET)", description = "Public IPN callback endpoint invoked by VNPay server with signed query parameters")
    public VnPayIpnResponse handleVnPayIpnGet(@RequestParam Map<String, String> allParams) {
        if (allParams != null && allParams.size() > 50) {
            return VnPayIpnResponse.builder().rspCode("99").message("Too many parameters").build();
        }
        return paymentService.handleVnPayIpn(allParams);
    }

    @PostMapping("/vnpay/ipn")
    @Operation(summary = "VNPay IPN webhook (POST)", description = "Public IPN callback endpoint invoked by VNPay server with form parameters")
    public VnPayIpnResponse handleVnPayIpnPost(@RequestParam Map<String, String> allParams) {
        if (allParams != null && allParams.size() > 50) {
            return VnPayIpnResponse.builder().rspCode("99").message("Too many parameters").build();
        }
        return paymentService.handleVnPayIpn(allParams);
    }

    @PostMapping("/webhook")
    @Operation(summary = "Generic signed payment webhook", description = "Public webhook endpoint for signed provider notifications")
    public ApiResponse<PaymentRes> handleGenericWebhook(
            @RequestParam(required = false, defaultValue = "VNPAY") PaymentMethod method,
            @RequestParam Map<String, String> params,
            @RequestBody(required = false) String rawBody,
            @RequestHeader(value = "X-Signature", required = false) String signature
    ) {
        if (params != null && params.size() > 50) {
            throw new com.japaneselearning.common.exception.AppException(
                    com.japaneselearning.common.exception.ErrorCode.INVALID_REQUEST,
                    "Số lượng tham số vượt quá giới hạn cho phép");
        }
        if (rawBody != null && rawBody.length() > 65536) {
            throw new com.japaneselearning.common.exception.AppException(
                    com.japaneselearning.common.exception.ErrorCode.INVALID_REQUEST,
                    "Payload webhook vượt quá giới hạn 64KB");
        }
        if (signature != null && signature.length() > 512) {
            throw new com.japaneselearning.common.exception.AppException(
                    com.japaneselearning.common.exception.ErrorCode.INVALID_REQUEST,
                    "Signature vượt quá độ dài cho phép");
        }
        PaymentRes res = paymentService.handleGenericWebhook(method, params, rawBody, signature);
        return ApiResponse.success("Xử lý webhook thanh toán thành công", res);
    }

    @PostMapping("/simulate")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Simulate payment completion", description = "Allows a student to simulate a successful payment for their own pending order (demo/local only)")
    public ApiResponse<PaymentRes> simulatePayment(@Valid @RequestBody PaymentSimulateReq req) {
        PaymentRes res = paymentService.simulatePayment(req.getOrderId());
        return ApiResponse.success("Thanh toán thành công", res);
    }

    @PostMapping("/simulate/{orderId}")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Simulate payment completion by order ID", description = "Allows a student to simulate a successful payment for their own pending order via path variable")
    public ApiResponse<PaymentRes> simulatePaymentByPathVariable(@PathVariable Long orderId) {
        PaymentRes res = paymentService.simulatePayment(orderId);
        return ApiResponse.success("Thanh toán thành công", res);
    }
}
