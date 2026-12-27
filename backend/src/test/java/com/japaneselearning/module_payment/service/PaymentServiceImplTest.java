package com.japaneselearning.module_payment.service;

import com.japaneselearning.common.exception.AppException;
import com.japaneselearning.common.exception.ErrorCode;
import com.japaneselearning.module_course.entity.Course;
import com.japaneselearning.module_course.repository.CourseRepository;
import com.japaneselearning.module_enrollment.entity.CourseEnrollment;
import com.japaneselearning.module_enrollment.enums.EnrollmentStatus;
import com.japaneselearning.module_enrollment.repository.CourseEnrollmentRepository;
import com.japaneselearning.module_order.entity.Order;
import com.japaneselearning.module_order.entity.OrderItem;
import com.japaneselearning.module_order.enums.OrderStatus;
import com.japaneselearning.module_order.repository.OrderRepository;
import com.japaneselearning.module_payment.dto.PaymentCreateReq;
import com.japaneselearning.module_payment.dto.PaymentInitRes;
import com.japaneselearning.module_payment.dto.PaymentRes;
import com.japaneselearning.module_payment.entity.Payment;
import com.japaneselearning.module_payment.enums.PaymentMethod;
import com.japaneselearning.module_payment.enums.PaymentStatus;
import com.japaneselearning.module_payment.gateway.PaymentEventStatus;
import com.japaneselearning.module_payment.gateway.PaymentGateway;
import com.japaneselearning.module_payment.gateway.PaymentGatewayRegistry;
import com.japaneselearning.module_payment.gateway.PaymentInitCommand;
import com.japaneselearning.module_payment.gateway.PaymentInitResult;
import com.japaneselearning.module_payment.gateway.PaymentWebhookPayload;
import com.japaneselearning.module_payment.gateway.PaymentWebhookResult;
import com.japaneselearning.module_payment.repository.PaymentRepository;
import com.japaneselearning.module_user.entity.User;
import com.japaneselearning.module_user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.env.Environment;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.japaneselearning.common.observability.ObservabilityMetrics;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private CourseEnrollmentRepository enrollmentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ObservabilityMetrics observabilityMetrics;

    @Mock
    private com.japaneselearning.common.audit.AuditService auditService;

    @Mock
    private PaymentGatewayRegistry gatewayRegistry;

    @Mock
    private Environment environment;

    @InjectMocks
    private PaymentServiceImpl paymentService;

    private User student;
    private User otherStudent;
    private Course paidCourse;
    private Order pendingOrder;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(paymentService, "simulationEnabled", true);
        lenient().when(environment.getActiveProfiles()).thenReturn(new String[]{"dev"});

        student = User.builder().id(1L).email("student@example.com").build();
        otherStudent = User.builder().id(2L).email("other@example.com").build();

        paidCourse = Course.builder()
                .id(10L)
                .title("Khóa học N3 Cấp Tốc")
                .totalStudents(5)
                .build();

        OrderItem item = OrderItem.builder()
                .id(100L)
                .course(paidCourse)
                .courseTitle(paidCourse.getTitle())
                .price(BigDecimal.valueOf(500000))
                .quantity(1)
                .build();

        pendingOrder = Order.builder()
                .id(1000L)
                .orderCode("ORD-20261019-123456")
                .user(student)
                .totalAmount(BigDecimal.valueOf(500000))
                .finalAmount(BigDecimal.valueOf(500000))
                .status(OrderStatus.PENDING)
                .items(new ArrayList<>(List.of(item)))
                .build();
        item.setOrder(pendingOrder);

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken("student@example.com", "password"));
        SecurityContextHolder.setContext(context);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("simulatePayment: Thành công khi thanh toán order PENDING, tạo payment, set PAID, ghi danh và tăng totalStudents")
    void simulatePayment_Success() {
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(student));
        when(orderRepository.findByIdForUpdate(1000L)).thenReturn(Optional.of(pendingOrder));
        when(enrollmentRepository.findByUserIdAndCourseId(1L, 10L)).thenReturn(Optional.empty());

        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
            Payment p = invocation.getArgument(0);
            p.setId(500L);
            p.setCreatedAt(LocalDateTime.now());
            return p;
        });
        when(enrollmentRepository.saveAndFlush(any(CourseEnrollment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PaymentRes result = paymentService.simulatePayment(1000L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(500L);
        assertThat(result.getOrderId()).isEqualTo(1000L);
        assertThat(result.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(result.getOrderStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(result.getAmount()).isEqualByComparingTo(BigDecimal.valueOf(500000));
        assertThat(result.getPaymentMethod()).isEqualTo(PaymentMethod.SIMULATION);
        assertThat(result.getTransactionCode()).startsWith("SIM-ORD-20261019-123456-");

        assertThat(pendingOrder.getStatus()).isEqualTo(OrderStatus.PAID);
        verify(orderRepository).save(pendingOrder);
        verify(enrollmentRepository).saveAndFlush(any(CourseEnrollment.class));
        verify(courseRepository).incrementTotalStudents(10L);
    }

    @Test
    @DisplayName("simulatePayment: Kích hoạt lại enrollment bị CANCELLED thành ACTIVE và tăng totalStudents")
    void simulatePayment_ReactivatesCancelledEnrollment() {
        CourseEnrollment cancelledEnrollment = CourseEnrollment.builder()
                .id(200L)
                .user(student)
                .course(paidCourse)
                .status(EnrollmentStatus.CANCELLED)
                .progressPercent(20)
                .build();

        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(student));
        when(orderRepository.findByIdForUpdate(1000L)).thenReturn(Optional.of(pendingOrder));
        when(enrollmentRepository.findByUserIdAndCourseId(1L, 10L)).thenReturn(Optional.of(cancelledEnrollment));
        when(enrollmentRepository.reactivateIfInactive(1L, 10L, EnrollmentStatus.ACTIVE,
                com.japaneselearning.module_enrollment.policy.EnrollmentAccessPolicy.REACTIVATABLE_STATUSES))
                .thenReturn(1);

        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
            Payment p = invocation.getArgument(0);
            p.setId(501L);
            return p;
        });

        PaymentRes result = paymentService.simulatePayment(1000L);

        assertThat(result.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        verify(enrollmentRepository).reactivateIfInactive(1L, 10L, EnrollmentStatus.ACTIVE,
                com.japaneselearning.module_enrollment.policy.EnrollmentAccessPolicy.REACTIVATABLE_STATUSES);
        verify(courseRepository).incrementTotalStudents(10L);
    }

    @Test
    @DisplayName("simulatePayment: Idempotent retry khi order đã PAID không tạo duplicate payment hay tăng counter")
    void simulatePayment_IdempotentRetry_AlreadyPaid() {
        pendingOrder.setStatus(OrderStatus.PAID);

        Payment existingPayment = Payment.builder()
                .id(502L)
                .order(pendingOrder)
                .paymentMethod(PaymentMethod.SIMULATION)
                .paymentProvider("LOCAL_SIMULATION")
                .transactionCode("SIM-ORD-20261019-123456-EXISTING")
                .amount(BigDecimal.valueOf(500000))
                .status(PaymentStatus.SUCCESS)
                .paidAt(LocalDateTime.now().minusMinutes(5))
                .createdAt(LocalDateTime.now().minusMinutes(5))
                .build();

        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(student));
        when(orderRepository.findByIdForUpdate(1000L)).thenReturn(Optional.of(pendingOrder));
        when(paymentRepository.findFirstByOrderIdAndStatusOrderByCreatedAtDesc(1000L, PaymentStatus.SUCCESS))
                .thenReturn(Optional.of(existingPayment));

        PaymentRes result = paymentService.simulatePayment(1000L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(502L);
        assertThat(result.getTransactionCode()).isEqualTo("SIM-ORD-20261019-123456-EXISTING");
        assertThat(result.getOrderStatus()).isEqualTo(OrderStatus.PAID);

        verify(paymentRepository, never()).save(any());
        verify(enrollmentRepository, never()).save(any());
        verify(courseRepository, never()).incrementTotalStudents(any());
    }

    @Test
    @DisplayName("simulatePayment: Ném lỗi PAYMENT_SIMULATION_DISABLED khi tính năng bị tắt bởi cấu hình")
    void simulatePayment_SimulationDisabled_ThrowsAppException() {
        ReflectionTestUtils.setField(paymentService, "simulationEnabled", false);

        assertThatThrownBy(() -> paymentService.simulatePayment(1000L))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.PAYMENT_SIMULATION_DISABLED));

        verifyNoInteractions(orderRepository, paymentRepository, enrollmentRepository, courseRepository);
    }

    @Test
    @DisplayName("simulatePayment: Ném lỗi ORDER_ACCESS_DENIED khi học viên thanh toán order của học viên khác")
    void simulatePayment_CrossUserAccess_ThrowsAppException() {
        pendingOrder.setUser(otherStudent);

        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(student));
        when(orderRepository.findByIdForUpdate(1000L)).thenReturn(Optional.of(pendingOrder));

        assertThatThrownBy(() -> paymentService.simulatePayment(1000L))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.ORDER_ACCESS_DENIED));

        verify(paymentRepository, never()).save(any());
        verify(enrollmentRepository, never()).save(any());
        verify(courseRepository, never()).incrementTotalStudents(any());
    }

    @Test
    @DisplayName("simulatePayment: Ném lỗi ORDER_INVALID_STATUS khi order ở trạng thái CANCELLED")
    void simulatePayment_InvalidStatus_Cancelled_ThrowsAppException() {
        pendingOrder.setStatus(OrderStatus.CANCELLED);

        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(student));
        when(orderRepository.findByIdForUpdate(1000L)).thenReturn(Optional.of(pendingOrder));

        assertThatThrownBy(() -> paymentService.simulatePayment(1000L))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.ORDER_INVALID_STATUS));

        verify(paymentRepository, never()).save(any());
        verify(enrollmentRepository, never()).save(any());
        verify(courseRepository, never()).incrementTotalStudents(any());
    }

    @Test
    @DisplayName("simulatePayment: Ném lỗi ORDER_NOT_FOUND khi order không tồn tại")
    void simulatePayment_OrderNotFound_ThrowsAppException() {
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(student));
        when(orderRepository.findByIdForUpdate(9999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> paymentService.simulatePayment(9999L))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.ORDER_NOT_FOUND));

        verify(paymentRepository, never()).save(any());
    }

    @Test
    @DisplayName("simulatePayment: Không tăng counter nếu học viên đã có ACTIVE enrollment")
    void simulatePayment_AlreadyActiveEnrollment_DoesNotIncrementCounter() {
        CourseEnrollment activeEnrollment = CourseEnrollment.builder()
                .id(205L)
                .user(student)
                .course(paidCourse)
                .status(EnrollmentStatus.ACTIVE)
                .progressPercent(10)
                .build();

        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(student));
        when(orderRepository.findByIdForUpdate(1000L)).thenReturn(Optional.of(pendingOrder));
        when(enrollmentRepository.findByUserIdAndCourseId(1L, 10L)).thenReturn(Optional.of(activeEnrollment));

        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
            Payment p = invocation.getArgument(0);
            p.setId(503L);
            return p;
        });

        PaymentRes result = paymentService.simulatePayment(1000L);

        assertThat(result.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        verify(courseRepository, never()).incrementTotalStudents(any());
    }

    @Test
    @DisplayName("createPayment: Khởi tạo lần đầu lưu pendingOrderId và paymentUrl")
    void createPayment_FirstInitiation_SavesPendingPayment() {
        PaymentCreateReq req = PaymentCreateReq.builder()
                .orderId(1000L)
                .paymentMethod(PaymentMethod.VNPAY)
                .returnUrl("http://localhost:5173/return")
                .build();

        PaymentGateway gateway = mock(PaymentGateway.class);
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(student));
        when(orderRepository.findById(1000L)).thenReturn(Optional.of(pendingOrder));
        when(orderRepository.findByIdForUpdate(1000L)).thenReturn(Optional.of(pendingOrder));
        when(paymentRepository.findByPendingOrderId(1000L)).thenReturn(Optional.empty());
        when(gatewayRegistry.getGateway(PaymentMethod.VNPAY)).thenReturn(gateway);
        when(gateway.initPayment(any(PaymentInitCommand.class))).thenReturn(PaymentInitResult.builder()
                .paymentUrl("https://sandbox.vnpayment.vn/pay?txn=1")
                .transactionCode("VNP-TXN-1")
                .paymentMethod(PaymentMethod.VNPAY)
                .paymentProvider("VNPAY")
                .amount(BigDecimal.valueOf(500000))
                .build());
        when(paymentRepository.saveAndFlush(any(Payment.class))).thenAnswer(inv -> {
            Payment p = inv.getArgument(0);
            p.setId(700L);
            return p;
        });

        PaymentInitRes res = paymentService.createPayment(req);

        assertThat(res.getTransactionCode()).isEqualTo("VNP-TXN-1");
        assertThat(res.getPaymentUrl()).isEqualTo("https://sandbox.vnpayment.vn/pay?txn=1");
        verify(gateway, times(1)).initPayment(any(PaymentInitCommand.class));
        verify(paymentRepository).saveAndFlush(argThat(p ->
                Long.valueOf(1000L).equals(p.getPendingOrderId())
                        && "https://sandbox.vnpayment.vn/pay?txn=1".equals(p.getPaymentUrl())
                        && p.getStatus() == PaymentStatus.PENDING));
    }

    @Test
    @DisplayName("createPayment: Retry khi đã có PENDING payment trả về kết quả cũ mà không gọi lại gateway")
    void createPayment_RepeatedRetry_ReusesExistingWithoutGatewayCall() {
        PaymentCreateReq req = PaymentCreateReq.builder()
                .orderId(1000L)
                .paymentMethod(PaymentMethod.VNPAY)
                .build();

        Payment existing = Payment.builder()
                .id(701L)
                .order(pendingOrder)
                .paymentMethod(PaymentMethod.VNPAY)
                .paymentProvider("VNPAY")
                .transactionCode("VNP-EXISTING-1")
                .paymentUrl("https://sandbox.vnpayment.vn/pay?txn=existing")
                .amount(BigDecimal.valueOf(500000))
                .status(PaymentStatus.PENDING)
                .pendingOrderId(1000L)
                .build();

        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(student));
        when(orderRepository.findById(1000L)).thenReturn(Optional.of(pendingOrder));
        when(paymentRepository.findByPendingOrderId(1000L)).thenReturn(Optional.of(existing));

        PaymentInitRes res = paymentService.createPayment(req);

        assertThat(res.getTransactionCode()).isEqualTo("VNP-EXISTING-1");
        assertThat(res.getPaymentUrl()).isEqualTo("https://sandbox.vnpayment.vn/pay?txn=existing");
        verifyNoInteractions(gatewayRegistry);
        verify(orderRepository, never()).findByIdForUpdate(any());
        verify(paymentRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("createPayment: Phục hồi idempotent khi va chạm unique constraint uq_payments_pending_order")
    void createPayment_UniqueConstraintRace_ReturnsWinnerPayment() {
        PaymentCreateReq req = PaymentCreateReq.builder()
                .orderId(1000L)
                .paymentMethod(PaymentMethod.VNPAY)
                .build();

        Payment winner = Payment.builder()
                .id(702L)
                .order(pendingOrder)
                .paymentMethod(PaymentMethod.VNPAY)
                .paymentProvider("VNPAY")
                .transactionCode("VNP-WINNER-1")
                .paymentUrl("https://sandbox.vnpayment.vn/pay?txn=winner")
                .amount(BigDecimal.valueOf(500000))
                .status(PaymentStatus.PENDING)
                .pendingOrderId(1000L)
                .build();

        PaymentGateway gateway = mock(PaymentGateway.class);
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(student));
        when(orderRepository.findById(1000L)).thenReturn(Optional.of(pendingOrder));
        when(orderRepository.findByIdForUpdate(1000L)).thenReturn(Optional.of(pendingOrder));
        when(paymentRepository.findByPendingOrderId(1000L))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(winner));
        when(gatewayRegistry.getGateway(PaymentMethod.VNPAY)).thenReturn(gateway);
        when(gateway.initPayment(any(PaymentInitCommand.class))).thenReturn(PaymentInitResult.builder()
                .paymentUrl("https://sandbox.vnpayment.vn/pay?txn=loser")
                .transactionCode("VNP-LOSER-1")
                .paymentMethod(PaymentMethod.VNPAY)
                .paymentProvider("VNPAY")
                .amount(BigDecimal.valueOf(500000))
                .build());
        when(paymentRepository.saveAndFlush(any(Payment.class)))
                .thenThrow(new DataIntegrityViolationException("Duplicate uq_payments_pending_order"));

        PaymentInitRes res = paymentService.createPayment(req);

        assertThat(res.getTransactionCode()).isEqualTo("VNP-WINNER-1");
        assertThat(res.getPaymentUrl()).isEqualTo("https://sandbox.vnpayment.vn/pay?txn=winner");
    }

    @Test
    @DisplayName("createPayment: Từ chối khi đã có PENDING payment với phương thức thanh toán khác")
    void createPayment_DifferentMethodWhilePending_ThrowsInvalidRequest() {
        PaymentCreateReq req = PaymentCreateReq.builder()
                .orderId(1000L)
                .paymentMethod(PaymentMethod.SIMULATION)
                .build();

        Payment existing = Payment.builder()
                .id(703L)
                .order(pendingOrder)
                .paymentMethod(PaymentMethod.VNPAY)
                .status(PaymentStatus.PENDING)
                .pendingOrderId(1000L)
                .build();

        when(environment.getActiveProfiles()).thenReturn(new String[]{"dev"});
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(student));
        when(orderRepository.findById(1000L)).thenReturn(Optional.of(pendingOrder));
        when(paymentRepository.findByPendingOrderId(1000L)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> paymentService.createPayment(req))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.INVALID_REQUEST));

        verifyNoInteractions(gatewayRegistry);
    }

    @Test
    @DisplayName("createPayment: Từ chối returnUrl độc hại hoặc ngoài allow-list trước khi gọi DB hoặc gateway")
    void createPayment_UntrustedReturnUrl_RejectsBeforeGatewayOrDb() {
        for (String badUrl : List.of(
                "https://evil.com/student/checkout/vnpay-return",
                "javascript:alert(1)",
                "http://localhost:9999/student/checkout",
                "http://localhost:5173/admin/users",
                "http://localhost:5173@evil.com/student/checkout")) {
            PaymentCreateReq req = PaymentCreateReq.builder()
                    .orderId(1000L)
                    .paymentMethod(PaymentMethod.VNPAY)
                    .returnUrl(badUrl)
                    .build();

            assertThatThrownBy(() -> paymentService.createPayment(req))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.INVALID_REQUEST));
        }

        verifyNoInteractions(orderRepository, paymentRepository, gatewayRegistry);
    }

    @Test
    @DisplayName("handleGenericWebhook: Chấp nhận số tiền khớp theo BigDecimal.compareTo (khác scale 500000.00 vs 500000)")
    void handleGenericWebhook_ValidAmountDifferentScale_Succeeds() {
        PaymentGateway gateway = mock(PaymentGateway.class);
        when(gatewayRegistry.getGateway(PaymentMethod.VNPAY)).thenReturn(gateway);
        when(gateway.processWebhook(any(PaymentWebhookPayload.class))).thenReturn(PaymentWebhookResult.builder()
                .signatureValid(true)
                .eventStatus(PaymentEventStatus.SUCCESS)
                .orderCode(pendingOrder.getOrderCode())
                .transactionCode("VNP-TXN-SCALE")
                .amount(new BigDecimal("500000.00"))
                .rawResponse("ok")
                .build());
        when(orderRepository.findByOrderCodeForUpdate(pendingOrder.getOrderCode())).thenReturn(Optional.of(pendingOrder));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> {
            Payment p = inv.getArgument(0);
            p.setId(99L);
            return p;
        });
        when(enrollmentRepository.findByUserIdAndCourseId(student.getId(), paidCourse.getId())).thenReturn(Optional.empty());

        PaymentRes res = paymentService.handleGenericWebhook(PaymentMethod.VNPAY, java.util.Map.of(), null, null);

        assertThat(res.getOrderStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(res.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        verify(orderRepository).save(pendingOrder);
        verify(enrollmentRepository).saveAndFlush(any(CourseEnrollment.class));
    }

    @Test
    @DisplayName("handleGenericWebhook: Từ chối missing, zero, negative, lower, và higher amount bằng PAYMENT_AMOUNT_MISMATCH")
    void handleGenericWebhook_InvalidOrMismatchedAmounts_RejectedWithoutMutation() {
        PaymentGateway gateway = mock(PaymentGateway.class);
        when(gatewayRegistry.getGateway(PaymentMethod.VNPAY)).thenReturn(gateway);
        when(orderRepository.findByOrderCodeForUpdate(pendingOrder.getOrderCode())).thenReturn(Optional.of(pendingOrder));

        for (BigDecimal badAmount : new BigDecimal[]{
                null,
                BigDecimal.ZERO,
                BigDecimal.valueOf(-1000),
                BigDecimal.valueOf(499999),
                BigDecimal.valueOf(500001)
        }) {
            when(gateway.processWebhook(any(PaymentWebhookPayload.class))).thenReturn(PaymentWebhookResult.builder()
                    .signatureValid(true)
                    .eventStatus(PaymentEventStatus.SUCCESS)
                    .orderCode(pendingOrder.getOrderCode())
                    .transactionCode("VNP-TXN-BAD")
                    .amount(badAmount)
                    .rawResponse("bad")
                    .build());

            assertThatThrownBy(() -> paymentService.handleGenericWebhook(PaymentMethod.VNPAY, java.util.Map.of(), null, null))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.PAYMENT_AMOUNT_MISMATCH));
        }

        assertThat(pendingOrder.getStatus()).isEqualTo(OrderStatus.PENDING);
        verify(orderRepository, never()).save(any());
        verify(paymentRepository, never()).save(any());
        verify(paymentRepository, never()).clearPendingOrderId(any());
        verifyNoInteractions(enrollmentRepository);
    }

    @Test
    @DisplayName("handleVnPayIpn: Từ chối missing hoặc zero amount với mã 04 Invalid Amount")
    void handleVnPayIpn_MissingOrZeroAmount_ReturnsInvalidAmount() {
        PaymentGateway gateway = mock(PaymentGateway.class);
        when(gatewayRegistry.getGateway(PaymentMethod.VNPAY)).thenReturn(gateway);
        when(orderRepository.findByOrderCodeForUpdate(pendingOrder.getOrderCode())).thenReturn(Optional.of(pendingOrder));

        for (BigDecimal badAmount : new BigDecimal[]{null, BigDecimal.ZERO}) {
            when(gateway.processWebhook(any(PaymentWebhookPayload.class))).thenReturn(PaymentWebhookResult.builder()
                    .signatureValid(true)
                    .eventStatus(PaymentEventStatus.SUCCESS)
                    .orderCode(pendingOrder.getOrderCode())
                    .transactionCode("VNP-TXN-MISSING")
                    .amount(badAmount)
                    .responseCode("00")
                    .rawResponse("missing")
                    .build());

            var res = paymentService.handleVnPayIpn(java.util.Map.of("vnp_TxnRef", pendingOrder.getOrderCode()));
            assertThat(res.getRspCode()).isEqualTo("04");
            assertThat(res.getMessage()).isEqualTo("Invalid Amount");
        }

        assertThat(pendingOrder.getStatus()).isEqualTo(OrderStatus.PENDING);
        verify(orderRepository, never()).save(any());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    @DisplayName("createPayment: Chuyển tiếp IPv4/IPv6 đã resolve vào PaymentInitCommand và fallback 127.0.0.1 khi null/unknown")
    void createPayment_ForwardsResolvedClientIpAndFallsBackSafely() {
        PaymentGateway gateway = mock(PaymentGateway.class);
        when(gatewayRegistry.getGateway(PaymentMethod.VNPAY)).thenReturn(gateway);
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(student));
        when(orderRepository.findById(1000L)).thenReturn(Optional.of(pendingOrder));
        when(orderRepository.findByIdForUpdate(1000L)).thenReturn(Optional.of(pendingOrder));
        when(paymentRepository.findByPendingOrderId(1000L)).thenReturn(Optional.empty());
        when(gateway.initPayment(any(PaymentInitCommand.class))).thenAnswer(inv -> {
            PaymentInitCommand cmd = inv.getArgument(0);
            return PaymentInitResult.builder()
                    .paymentUrl("https://sandbox.vnpayment.vn/pay?vnp_IpAddr=" + cmd.getClientIp())
                    .transactionCode("VNP-IP-TEST")
                    .paymentMethod(PaymentMethod.VNPAY)
                    .paymentProvider("VNPAY")
                    .amount(cmd.getAmount())
                    .build();
        });
        when(paymentRepository.saveAndFlush(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

        PaymentCreateReq req = PaymentCreateReq.builder()
                .orderId(1000L)
                .paymentMethod(PaymentMethod.VNPAY)
                .build();

        PaymentInitRes ipv4Res = paymentService.createPayment(req, "203.0.113.42");
        assertThat(ipv4Res.getPaymentUrl()).contains("vnp_IpAddr=203.0.113.42");

        PaymentInitRes ipv6Res = paymentService.createPayment(req, "2001:db8::42");
        assertThat(ipv6Res.getPaymentUrl()).contains("vnp_IpAddr=2001:db8::42");

        PaymentInitRes fallbackRes = paymentService.createPayment(req, "unknown");
        assertThat(fallbackRes.getPaymentUrl()).contains("vnp_IpAddr=127.0.0.1");
    }
}
