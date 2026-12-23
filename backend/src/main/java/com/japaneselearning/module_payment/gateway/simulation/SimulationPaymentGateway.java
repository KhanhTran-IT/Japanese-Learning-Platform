package com.japaneselearning.module_payment.gateway.simulation;

import com.japaneselearning.common.exception.AppException;
import com.japaneselearning.common.exception.ErrorCode;
import com.japaneselearning.module_payment.enums.PaymentMethod;
import com.japaneselearning.module_payment.gateway.*;
import com.japaneselearning.module_payment.service.PaymentReturnUrlValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class SimulationPaymentGateway implements PaymentGateway {

    private PaymentReturnUrlValidator returnUrlValidator;
    private Environment environment;

    @Value("${app.payment.simulation-enabled:false}")
    private boolean simulationEnabled;

    @Autowired(required = false)
    public void setReturnUrlValidator(PaymentReturnUrlValidator returnUrlValidator) {
        this.returnUrlValidator = returnUrlValidator;
    }

    @Autowired(required = false)
    public void setEnvironment(Environment environment) {
        this.environment = environment;
    }

    @Override
    public PaymentMethod getSupportedMethod() {
        return PaymentMethod.SIMULATION;
    }

    @Override
    public PaymentInitResult initPayment(PaymentInitCommand command) {
        ensureSimulationAllowed();

        String transactionCode = "SIM-" + command.getOrderCode() + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
        String returnUrl = "/student/checkout?orderId=" + command.getOrderId();
        if (command.getReturnUrl() != null && !command.getReturnUrl().isBlank()) {
            returnUrl = returnUrlValidator != null
                    ? returnUrlValidator.validateAndNormalize(command.getReturnUrl())
                    : command.getReturnUrl();
        }

        return PaymentInitResult.builder()
                .paymentUrl(returnUrl)
                .transactionCode(transactionCode)
                .paymentMethod(PaymentMethod.SIMULATION)
                .paymentProvider("LOCAL_SIMULATION")
                .amount(command.getAmount())
                .build();
    }

    @Override
    public PaymentWebhookResult processWebhook(PaymentWebhookPayload payload) {
        ensureSimulationAllowed();

        String orderCode = payload.getParams() != null ? payload.getParams().get("orderCode") : null;
        String transactionCode = "SIM-WEBHOOK-" + (orderCode != null ? orderCode : UUID.randomUUID().toString().substring(0, 8));

        return PaymentWebhookResult.builder()
                .signatureValid(true)
                .eventStatus(PaymentEventStatus.SUCCESS)
                .orderCode(orderCode)
                .transactionCode(transactionCode)
                .responseCode("00")
                .message("Simulation webhook confirmed")
                .rawResponse("SIMULATION")
                .build();
    }

    private void ensureSimulationAllowed() {
        if (isProductionProfile() || !simulationEnabled) {
            throw new AppException(ErrorCode.PAYMENT_SIMULATION_DISABLED);
        }
    }

    private boolean isProductionProfile() {
        if (environment == null) {
            return false;
        }
        return Arrays.asList(environment.getActiveProfiles()).contains("prod") ||
                environment.matchesProfiles("prod");
    }
}
