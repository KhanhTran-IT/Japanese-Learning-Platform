package com.japaneselearning.module_payment.service;

import com.japaneselearning.common.audit.AuditAction;
import com.japaneselearning.common.audit.AuditOutcome;
import com.japaneselearning.common.audit.AuditService;
import com.japaneselearning.common.exception.AppException;
import com.japaneselearning.common.exception.ErrorCode;
import com.japaneselearning.common.observability.ObservabilityMetrics;
import com.japaneselearning.module_course.entity.Course;
import com.japaneselearning.module_course.repository.CourseRepository;
import com.japaneselearning.module_enrollment.entity.CourseEnrollment;
import com.japaneselearning.module_enrollment.enums.EnrollmentStatus;
import com.japaneselearning.module_enrollment.policy.EnrollmentAccessPolicy;
import com.japaneselearning.module_enrollment.repository.CourseEnrollmentRepository;
import com.japaneselearning.module_order.entity.Order;
import com.japaneselearning.module_order.entity.OrderItem;
import com.japaneselearning.module_order.enums.OrderStatus;
import com.japaneselearning.module_order.repository.OrderRepository;
import com.japaneselearning.module_payment.dto.*;
import com.japaneselearning.module_payment.entity.Payment;
import com.japaneselearning.module_payment.enums.PaymentMethod;
import com.japaneselearning.module_payment.enums.PaymentStatus;
import com.japaneselearning.module_payment.gateway.*;
import com.japaneselearning.module_payment.policy.PaymentRetentionPolicy;
import com.japaneselearning.module_payment.repository.PaymentRepository;
import com.japaneselearning.module_user.entity.User;
import com.japaneselearning.module_user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.*;

@Service
@Slf4j
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final CourseRepository courseRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;
    private final ObservabilityMetrics observabilityMetrics;
    private final PaymentGatewayRegistry gatewayRegistry;
    private final Environment environment;
    private final AuditService auditService;
    private final Clock clock;
    private TransactionTemplate txTemplate;
    private TransactionTemplate requiresNewTxTemplate;
    private PaymentReturnUrlValidator returnUrlValidator;

    @Autowired(required = false)
    public void setTransactionManager(PlatformTransactionManager transactionManager) {
        if (transactionManager != null) {
            this.txTemplate = new TransactionTemplate(transactionManager);
            TransactionTemplate requiresNew = new TransactionTemplate(transactionManager);
            requiresNew.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
            this.requiresNewTxTemplate = requiresNew;
        }
    }

    @Autowired(required = false)
    public void setReturnUrlValidator(PaymentReturnUrlValidator returnUrlValidator) {
        this.returnUrlValidator = returnUrlValidator;
    }

    private PaymentReturnUrlValidator getEffectiveReturnUrlValidator() {
        return returnUrlValidator != null ? returnUrlValidator : PaymentReturnUrlValidator.defaultDevValidator();
    }

    public PaymentServiceImpl(
            PaymentRepository paymentRepository,
            OrderRepository orderRepository,
            CourseRepository courseRepository,
            CourseEnrollmentRepository enrollmentRepository,
            UserRepository userRepository,
            ObservabilityMetrics observabilityMetrics,
            PaymentGatewayRegistry gatewayRegistry,
            Environment environment,
            AuditService auditService
    ) {
        this(paymentRepository, orderRepository, courseRepository, enrollmentRepository,
             userRepository, observabilityMetrics, gatewayRegistry, environment, auditService, Clock.systemUTC());
    }

    @org.springframework.beans.factory.annotation.Autowired
    public PaymentServiceImpl(
            PaymentRepository paymentRepository,
            OrderRepository orderRepository,
            CourseRepository courseRepository,
            CourseEnrollmentRepository enrollmentRepository,
            UserRepository userRepository,
            ObservabilityMetrics observabilityMetrics,
            PaymentGatewayRegistry gatewayRegistry,
            Environment environment,
            AuditService auditService,
            Clock clock
    ) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.userRepository = userRepository;
        this.observabilityMetrics = observabilityMetrics;
        this.gatewayRegistry = gatewayRegistry;
        this.environment = environment;
        this.auditService = auditService;
        this.clock = clock != null ? clock : Clock.systemUTC();
    }

    @Value("${app.payment.simulation-enabled:false}")
    private boolean simulationEnabled;

    private record PreparedInitiation(
            Long orderId,
            String orderCode,
            BigDecimal amount,
            PaymentInitRes existingResponse
    ) {}

    @Override
    public PaymentInitRes createPayment(PaymentCreateReq req) {
        return createPayment(req, null);
    }

    @Override
    public PaymentInitRes createPayment(PaymentCreateReq req, String clientIp) {
        if (req.getPaymentMethod() == PaymentMethod.SIMULATION) {
            ensureSimulationAllowed();
        }

        // Validate returnUrl against server-side allow-list before any DB lookup or gateway call
        String validatedReturnUrl = getEffectiveReturnUrlValidator().validateAndNormalize(req.getReturnUrl());

        // Phase 1: Short read-only validation & idempotent reuse check (no PESSIMISTIC_WRITE lock held)
        PreparedInitiation prepared = executeInTx(() -> preparePaymentInitiation(req));
        if (prepared.existingResponse() != null) {
            return prepared.existingResponse();
        }

        // Phase 2: Call external payment gateway outside any DB transaction or row lock
        PaymentGateway gateway = gatewayRegistry.getGateway(req.getPaymentMethod());
        PaymentInitCommand command = PaymentInitCommand.builder()
                .orderId(prepared.orderId())
                .orderCode(prepared.orderCode())
                .amount(prepared.amount())
                .orderInfo("Thanh toan don hang " + prepared.orderCode())
                .clientIp(resolveEffectiveClientIp(clientIp))
                .returnUrl(validatedReturnUrl)
                .build();

        PaymentInitResult initResult = gateway.initPayment(command);

        // Phase 3: Short atomic persistence under order row lock + uq_payments_pending_order guard
        try {
            return executeInTx(() -> persistInitiatedPayment(prepared.orderId(), req, initResult));
        } catch (DataIntegrityViolationException ex) {
            log.info("Concurrent payment initiation detected for order {}; returning existing pending payment",
                    prepared.orderId());
            return executeInRequiresNew(() -> resolveExistingPendingPayment(prepared.orderId(), req.getPaymentMethod()));
        }
    }

    private PreparedInitiation preparePaymentInitiation(PaymentCreateReq req) {
        User currentUser = getCurrentUser();
        Order order = orderRepository.findById(req.getOrderId())
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_FOUND));

        validateOrderForInitiation(order, currentUser);

        Optional<Payment> existingOpt = paymentRepository.findByPendingOrderId(order.getId());
        if (existingOpt.isPresent()) {
            Payment existing = existingOpt.get();
            validatePendingPaymentMethod(existing, req.getPaymentMethod());
            if (existing.getPaymentUrl() != null && !existing.getPaymentUrl().isBlank()) {
                return new PreparedInitiation(
                        order.getId(),
                        order.getOrderCode(),
                        order.getFinalAmount(),
                        mapToPaymentInitRes(existing, order)
                );
            }
        }

        return new PreparedInitiation(order.getId(), order.getOrderCode(), order.getFinalAmount(), null);
    }

    private PaymentInitRes persistInitiatedPayment(Long orderId, PaymentCreateReq req, PaymentInitResult initResult) {
        User currentUser = getCurrentUser();
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_FOUND));

        validateOrderForInitiation(order, currentUser);

        Optional<Payment> existingOpt = paymentRepository.findByPendingOrderId(order.getId());
        if (existingOpt.isPresent()) {
            Payment existing = existingOpt.get();
            validatePendingPaymentMethod(existing, req.getPaymentMethod());
            if (existing.getPaymentUrl() != null && !existing.getPaymentUrl().isBlank()) {
                return mapToPaymentInitRes(existing, order);
            }
        }

        Payment payment = Payment.builder()
                .order(order)
                .paymentMethod(req.getPaymentMethod())
                .paymentProvider(initResult.getPaymentProvider())
                .transactionCode(initResult.getTransactionCode())
                .amount(order.getFinalAmount())
                .status(PaymentStatus.PENDING)
                .pendingOrderId(order.getId())
                .paymentUrl(initResult.getPaymentUrl())
                .rawResponse("Payment initiated via " + initResult.getPaymentProvider())
                .build();

        payment = paymentRepository.saveAndFlush(payment);

        auditService.record(AuditAction.PAYMENT_INITIATED, "PAYMENT", String.valueOf(payment.getId()), AuditOutcome.SUCCESS,
                Map.of("orderId", order.getId(), "orderCode", order.getOrderCode(),
                        "amount", order.getFinalAmount(), "method", req.getPaymentMethod().name()));

        return mapToPaymentInitRes(payment, order);
    }

    private PaymentInitRes resolveExistingPendingPayment(Long orderId, PaymentMethod requestedMethod) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_FOUND));

        if (order.getStatus() == OrderStatus.PAID) {
            throw new AppException(ErrorCode.PAYMENT_ALREADY_COMPLETED);
        }

        Payment existing = paymentRepository.findByPendingOrderId(orderId)
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_REQUEST, "Không thể khởi tạo thanh toán lúc này"));
        validatePendingPaymentMethod(existing, requestedMethod);
        return mapToPaymentInitRes(existing, order);
    }

    private void validateOrderForInitiation(Order order, User currentUser) {
        if (!order.getUser().getId().equals(currentUser.getId())) {
            throw new AppException(ErrorCode.ORDER_ACCESS_DENIED);
        }
        if (order.getStatus() == OrderStatus.PAID) {
            throw new AppException(ErrorCode.PAYMENT_ALREADY_COMPLETED);
        }
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new AppException(ErrorCode.ORDER_INVALID_STATUS);
        }
    }

    private void validatePendingPaymentMethod(Payment existing, PaymentMethod requestedMethod) {
        if (existing.getPaymentMethod() != requestedMethod) {
            throw new AppException(ErrorCode.INVALID_REQUEST,
                    "Đơn hàng đang có giao dịch chờ thanh toán với phương thức khác");
        }
    }

    private PaymentInitRes mapToPaymentInitRes(Payment payment, Order order) {
        return PaymentInitRes.builder()
                .orderId(order.getId())
                .orderCode(order.getOrderCode())
                .paymentUrl(payment.getPaymentUrl())
                .transactionCode(payment.getTransactionCode())
                .paymentMethod(payment.getPaymentMethod())
                .paymentProvider(payment.getPaymentProvider())
                .amount(payment.getAmount())
                .build();
    }

    private <T> T executeInTx(java.util.function.Supplier<T> action) {
        if (txTemplate != null) {
            return txTemplate.execute(status -> action.get());
        }
        return action.get();
    }

    private <T> T executeInRequiresNew(java.util.function.Supplier<T> action) {
        if (requiresNewTxTemplate != null) {
            return requiresNewTxTemplate.execute(status -> action.get());
        }
        return action.get();
    }

    @Override
    @Transactional
    public VnPayIpnResponse handleVnPayIpn(Map<String, String> allParams) {
        PaymentGateway gateway = gatewayRegistry.getGateway(PaymentMethod.VNPAY);
        PaymentWebhookPayload payload = PaymentWebhookPayload.builder()
                .params(allParams)
                .build();

        PaymentWebhookResult webhookResult = gateway.processWebhook(payload);

        if (!webhookResult.isSignatureValid()) {
            String safeOrderCode = webhookResult.getOrderCode() != null ? webhookResult.getOrderCode()
                    : (allParams != null ? allParams.get("vnp_TxnRef") : "UNKNOWN");
            log.warn("VNPay IPN invalid checksum for order: {}", safeOrderCode);
            auditService.record(AuditAction.PAYMENT_WEBHOOK_RECEIVED, "PAYMENT",
                    safeOrderCode, AuditOutcome.FAILURE, "Invalid Checksum",
                    Map.of("orderCode", safeOrderCode, "paymentMethod", PaymentMethod.VNPAY.name()));
            return new VnPayIpnResponse("97", "Invalid Checksum");
        }

        String orderCode = webhookResult.getOrderCode();
        if (orderCode == null || orderCode.isBlank()) {
            log.warn("VNPay IPN missing vnp_TxnRef");
            return new VnPayIpnResponse("01", "Order not found");
        }

        // Record incoming valid IPN webhook audit event with sanitized metadata
        auditService.record(AuditAction.PAYMENT_WEBHOOK_RECEIVED, "PAYMENT", orderCode, AuditOutcome.SUCCESS,
                Map.of("orderCode", orderCode,
                       "paymentMethod", PaymentMethod.VNPAY.name(),
                       "responseCode", webhookResult.getResponseCode() != null ? webhookResult.getResponseCode() : "UNKNOWN",
                       "eventStatus", webhookResult.getEventStatus().name()));

        Optional<Order> orderOpt = orderRepository.findByOrderCodeForUpdate(orderCode);
        if (orderOpt.isEmpty()) {
            log.warn("VNPay IPN order not found for code: {}", orderCode);
            return new VnPayIpnResponse("01", "Order not found");
        }

        Order order = orderOpt.get();

        // Amount verification: compare webhook amount with order amount using scale-insensitive compareTo
        if (!isWebhookAmountValid(webhookResult.getAmount(), order.getFinalAmount())) {
            log.error("VNPay IPN amount invalid/mismatch: expected {}, received {}",
                    order.getFinalAmount(), webhookResult.getAmount());
            return new VnPayIpnResponse("04", "Invalid Amount");
        }

        // Idempotency check: if order is already PAID, return success without re-processing
        if (order.getStatus() == OrderStatus.PAID) {
            log.info("VNPay IPN duplicate event for order {} which is already PAID. Acknowledging idempotently.", orderCode);
            return new VnPayIpnResponse("02", "Order already confirmed");
        }

        if (order.getStatus() != OrderStatus.PENDING) {
            log.warn("VNPay IPN received for non-pending order {} (status: {})", orderCode, order.getStatus());
            return new VnPayIpnResponse("02", "Order already closed");
        }

        // Process based on event status
        if (webhookResult.getEventStatus() == PaymentEventStatus.SUCCESS) {
            paymentRepository.clearPendingOrderId(order.getId());
            order.transitionTo(OrderStatus.PAID);
            orderRepository.save(order);

            Payment payment = Payment.builder()
                    .order(order)
                    .paymentMethod(PaymentMethod.VNPAY)
                    .paymentProvider("VNPAY")
                    .transactionCode(webhookResult.getTransactionCode())
                    .amount(order.getFinalAmount())
                    .status(PaymentStatus.SUCCESS)
                    .paidAt(LocalDateTime.now(clock))
                    .rawResponse(webhookResult.getRawResponse())
                    .build();
            paymentRepository.save(payment);

            activateEnrollmentsForOrder(order, order.getUser());

            observabilityMetrics.recordOrderProcessed(
                    OrderStatus.PAID.name(),
                    PaymentMethod.VNPAY.name()
            );

            auditService.record(AuditAction.PAYMENT_COMPLETED, "ORDER", String.valueOf(order.getId()), AuditOutcome.SUCCESS,
                    Map.of("orderCode", orderCode, "transactionCode", webhookResult.getTransactionCode(), "amount", order.getFinalAmount()));

            log.info("VNPay payment successfully processed and active enrollments created for order {}", orderCode);
            return new VnPayIpnResponse("00", "Confirm Success");

        } else if (webhookResult.getEventStatus() == PaymentEventStatus.CANCELLED) {
            paymentRepository.clearPendingOrderId(order.getId());
            order.transitionTo(OrderStatus.CANCELLED);
            orderRepository.save(order);

            Payment payment = Payment.builder()
                    .order(order)
                    .paymentMethod(PaymentMethod.VNPAY)
                    .paymentProvider("VNPAY")
                    .transactionCode(webhookResult.getTransactionCode())
                    .amount(order.getFinalAmount())
                    .status(PaymentStatus.CANCELLED)
                    .rawResponse(webhookResult.getRawResponse())
                    .build();
            paymentRepository.save(payment);

            auditService.record(AuditAction.PAYMENT_CANCELLED, "ORDER", String.valueOf(order.getId()), AuditOutcome.SUCCESS,
                    Map.of("orderCode", orderCode, "transactionCode", webhookResult.getTransactionCode()));

            log.info("VNPay payment cancelled for order {}", orderCode);
            return new VnPayIpnResponse("00", "Confirm Success");

        } else if (webhookResult.getEventStatus() == PaymentEventStatus.EXPIRED) {
            paymentRepository.clearPendingOrderId(order.getId());
            order.transitionTo(OrderStatus.EXPIRED);
            orderRepository.save(order);

            Payment payment = Payment.builder()
                    .order(order)
                    .paymentMethod(PaymentMethod.VNPAY)
                    .paymentProvider("VNPAY")
                    .transactionCode(webhookResult.getTransactionCode())
                    .amount(order.getFinalAmount())
                    .status(PaymentStatus.FAILED)
                    .rawResponse(webhookResult.getRawResponse())
                    .build();
            paymentRepository.save(payment);

            auditService.record(AuditAction.PAYMENT_FAILED, "ORDER", String.valueOf(order.getId()), AuditOutcome.FAILURE,
                    "Payment expired",
                    Map.of("orderCode", orderCode, "transactionCode", webhookResult.getTransactionCode()));

            log.info("VNPay payment expired for order {}", orderCode);
            return new VnPayIpnResponse("00", "Confirm Success");

        } else {
            paymentRepository.clearPendingOrderId(order.getId());
            order.transitionTo(OrderStatus.FAILED);
            orderRepository.save(order);

            Payment payment = Payment.builder()
                    .order(order)
                    .paymentMethod(PaymentMethod.VNPAY)
                    .paymentProvider("VNPAY")
                    .transactionCode(webhookResult.getTransactionCode())
                    .amount(order.getFinalAmount())
                    .status(PaymentStatus.FAILED)
                    .rawResponse(webhookResult.getRawResponse())
                    .build();
            paymentRepository.save(payment);

            auditService.record(AuditAction.PAYMENT_FAILED, "ORDER", String.valueOf(order.getId()), AuditOutcome.FAILURE,
                    "Payment failed with code " + webhookResult.getResponseCode(),
                    Map.of("orderCode", orderCode, "responseCode", webhookResult.getResponseCode()));

            log.info("VNPay payment failed for order {} with code {}", orderCode, webhookResult.getResponseCode());
            return new VnPayIpnResponse("00", "Confirm Success");
        }
    }

    @Override
    @Transactional
    public PaymentRes handleGenericWebhook(PaymentMethod method, Map<String, String> params, String rawBody, String signature) {
        if (method == PaymentMethod.SIMULATION) {
            ensureSimulationAllowed();
        }

        PaymentGateway gateway = gatewayRegistry.getGateway(method);
        PaymentWebhookPayload payload = PaymentWebhookPayload.builder()
                .params(params)
                .rawBody(rawBody)
                .signatureHeader(signature)
                .build();

        PaymentWebhookResult webhookResult = gateway.processWebhook(payload);

        if (!webhookResult.isSignatureValid()) {
            throw new AppException(ErrorCode.PAYMENT_SIGNATURE_INVALID);
        }

        String orderCode = webhookResult.getOrderCode();
        auditService.record(AuditAction.PAYMENT_WEBHOOK_RECEIVED, "PAYMENT",
                orderCode != null ? orderCode : "UNKNOWN", AuditOutcome.SUCCESS,
                Map.of("orderCode", orderCode != null ? orderCode : "UNKNOWN",
                       "paymentMethod", method.name(),
                       "eventStatus", webhookResult.getEventStatus().name()));

        Order order = orderRepository.findByOrderCodeForUpdate(orderCode)
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_FOUND));

        if (!isWebhookAmountValid(webhookResult.getAmount(), order.getFinalAmount())) {
            log.error("Generic webhook amount invalid/mismatch for order {}: expected {}, received {}",
                    orderCode, order.getFinalAmount(), webhookResult.getAmount());
            throw new AppException(ErrorCode.PAYMENT_AMOUNT_MISMATCH);
        }

        if (order.getStatus() == OrderStatus.PAID) {
            Payment existingPayment = paymentRepository
                    .findFirstByOrderIdAndStatusOrderByCreatedAtDesc(order.getId(), PaymentStatus.SUCCESS)
                    .orElseThrow(() -> new AppException(ErrorCode.PAYMENT_NOT_FOUND));
            return mapToPaymentRes(existingPayment, order);
        }

        if (order.getStatus() != OrderStatus.PENDING) {
            throw new AppException(ErrorCode.ORDER_INVALID_STATUS);
        }

        if (webhookResult.getEventStatus() == PaymentEventStatus.SUCCESS) {
            paymentRepository.clearPendingOrderId(order.getId());
            order.transitionTo(OrderStatus.PAID);
            orderRepository.save(order);

            Payment payment = Payment.builder()
                    .order(order)
                    .paymentMethod(method)
                    .paymentProvider(method.name())
                    .transactionCode(webhookResult.getTransactionCode())
                    .amount(order.getFinalAmount())
                    .status(PaymentStatus.SUCCESS)
                    .paidAt(LocalDateTime.now(clock))
                    .rawResponse(webhookResult.getRawResponse())
                    .build();
            payment = paymentRepository.save(payment);

            activateEnrollmentsForOrder(order, order.getUser());

            observabilityMetrics.recordOrderProcessed(
                    OrderStatus.PAID.name(),
                    method.name()
            );

            return mapToPaymentRes(payment, order);
        } else {
            paymentRepository.clearPendingOrderId(order.getId());
            OrderStatus targetStatus = webhookResult.getEventStatus() == PaymentEventStatus.EXPIRED
                    ? OrderStatus.EXPIRED
                    : OrderStatus.FAILED;
            order.transitionTo(targetStatus);
            orderRepository.save(order);

            Payment payment = Payment.builder()
                    .order(order)
                    .paymentMethod(method)
                    .paymentProvider(method.name())
                    .transactionCode(webhookResult.getTransactionCode())
                    .amount(order.getFinalAmount())
                    .status(PaymentStatus.FAILED)
                    .rawResponse(webhookResult.getRawResponse())
                    .build();
            payment = paymentRepository.save(payment);

            return mapToPaymentRes(payment, order);
        }
    }

    @Override
    @Transactional
    public PaymentRes simulatePayment(Long orderId) {
        ensureSimulationAllowed();

        User currentUser = getCurrentUser();

        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_FOUND));

        if (!order.getUser().getId().equals(currentUser.getId())) {
            throw new AppException(ErrorCode.ORDER_ACCESS_DENIED);
        }

        if (order.getStatus() == OrderStatus.PAID) {
            Payment existingPayment = paymentRepository
                    .findFirstByOrderIdAndStatusOrderByCreatedAtDesc(order.getId(), PaymentStatus.SUCCESS)
                    .orElseThrow(() -> new AppException(ErrorCode.PAYMENT_NOT_FOUND));
            return mapToPaymentRes(existingPayment, order);
        }

        if (order.getStatus() != OrderStatus.PENDING) {
            throw new AppException(ErrorCode.ORDER_INVALID_STATUS);
        }

        paymentRepository.clearPendingOrderId(order.getId());
        String transactionCode = "SIM-" + order.getOrderCode() + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        LocalDateTime now = LocalDateTime.now(clock);

        Payment payment = Payment.builder()
                .order(order)
                .paymentMethod(PaymentMethod.SIMULATION)
                .paymentProvider("LOCAL_SIMULATION")
                .transactionCode(transactionCode)
                .amount(order.getFinalAmount())
                .status(PaymentStatus.SUCCESS)
                .paidAt(now)
                .rawResponse("Local payment simulation successful for order " + order.getOrderCode())
                .build();

        payment = paymentRepository.save(payment);

        order.transitionTo(OrderStatus.PAID);
        orderRepository.save(order);

        // Record order processing metric
        observabilityMetrics.recordOrderProcessed(
                OrderStatus.PAID.name(),
                payment.getPaymentMethod().name()
        );

        activateEnrollmentsForOrder(order, currentUser);

        return mapToPaymentRes(payment, order);
    }

    @Override
    @Transactional
    public int purgeExpiredPaymentPayloads(int retentionDays) {
        int effectiveDays = retentionDays > 0 ? retentionDays : PaymentRetentionPolicy.DEFAULT_RAW_PAYLOAD_RETENTION_DAYS;
        LocalDateTime cutoff = LocalDateTime.now(clock).minusDays(effectiveDays);
        int purged = paymentRepository.purgeExpiredRawResponses(cutoff, PaymentRetentionPolicy.PURGED_PAYLOAD_MARKER);
        if (purged > 0) {
            log.info("Purged {} expired payment raw response payload(s) older than {} days (cutoff: {})",
                    purged, effectiveDays, cutoff);
        }
        return purged;
    }

    private void activateEnrollmentsForOrder(Order order, User user) {
        if (order.getItems() == null) {
            return;
        }

        for (OrderItem item : order.getItems()) {
            Course course = item.getCourse();
            if (course == null) {
                continue;
            }

            Optional<CourseEnrollment> existingOpt = enrollmentRepository.findByUserIdAndCourseId(user.getId(), course.getId());
            if (existingOpt.isPresent()) {
                CourseEnrollment existing = existingOpt.get();
                if (EnrollmentAccessPolicy.canReactivate(existing.getStatus())) {
                    int reactivated = enrollmentRepository.reactivateIfInactive(
                            user.getId(),
                            course.getId(),
                            EnrollmentStatus.ACTIVE,
                            EnrollmentAccessPolicy.REACTIVATABLE_STATUSES
                    );
                    if (reactivated == 1) {
                        courseRepository.incrementTotalStudents(course.getId());
                        auditService.record(AuditAction.COURSE_ENROLLMENT_CREATE, "COURSE", String.valueOf(course.getId()),
                                AuditOutcome.SUCCESS, Map.of("orderId", order.getId(), "courseTitle", course.getTitle() != null ? course.getTitle() : "", "userId", user.getId(), "type", "PAID_REACTIVATE"));
                    }
                }
                continue;
            }

            CourseEnrollment newEnrollment = CourseEnrollment.builder()
                    .user(user)
                    .course(course)
                    .status(EnrollmentStatus.ACTIVE)
                    .progressPercent(0)
                    .build();

            try {
                executeInRequiresNew(() -> enrollmentRepository.saveAndFlush(newEnrollment));
                courseRepository.incrementTotalStudents(course.getId());
                auditService.record(AuditAction.COURSE_ENROLLMENT_CREATE, "COURSE", String.valueOf(course.getId()),
                        AuditOutcome.SUCCESS, Map.of("orderId", order.getId(), "courseTitle", course.getTitle() != null ? course.getTitle() : "", "userId", user.getId(), "type", "PAID_NEW"));
            } catch (DataIntegrityViolationException raceEx) {
                // Another concurrent transaction inserted the enrollment row for (userId, courseId)
                int reactivated = enrollmentRepository.reactivateIfInactive(
                        user.getId(),
                        course.getId(),
                        EnrollmentStatus.ACTIVE,
                        EnrollmentAccessPolicy.REACTIVATABLE_STATUSES
                );
                if (reactivated == 1) {
                    courseRepository.incrementTotalStudents(course.getId());
                    auditService.record(AuditAction.COURSE_ENROLLMENT_CREATE, "COURSE", String.valueOf(course.getId()),
                            AuditOutcome.SUCCESS, Map.of("orderId", order.getId(), "courseTitle", course.getTitle() != null ? course.getTitle() : "", "userId", user.getId(), "type", "PAID_REACTIVATE"));
                }
            }
        }
    }

    private String resolveEffectiveClientIp(String clientIp) {
        if (clientIp == null) {
            return "127.0.0.1";
        }
        String trimmed = clientIp.trim();
        if (trimmed.isEmpty() || "unknown".equalsIgnoreCase(trimmed)) {
            return "127.0.0.1";
        }
        return trimmed;
    }

    private boolean isWebhookAmountValid(BigDecimal webhookAmount, BigDecimal expectedAmount) {
        if (webhookAmount == null || expectedAmount == null) {
            return false;
        }
        if (webhookAmount.compareTo(BigDecimal.ZERO) <= 0 || expectedAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return false;
        }
        return webhookAmount.compareTo(expectedAmount) == 0;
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

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
    }

    private PaymentRes mapToPaymentRes(Payment payment, Order order) {
        return PaymentRes.builder()
                .id(payment.getId())
                .orderId(order.getId())
                .orderCode(order.getOrderCode())
                .paymentMethod(payment.getPaymentMethod())
                .paymentProvider(payment.getPaymentProvider())
                .transactionCode(payment.getTransactionCode())
                .amount(payment.getAmount())
                .status(payment.getStatus())
                .orderStatus(order.getStatus())
                .paidAt(payment.getPaidAt())
                .createdAt(payment.getCreatedAt())
                .build();
    }
}
