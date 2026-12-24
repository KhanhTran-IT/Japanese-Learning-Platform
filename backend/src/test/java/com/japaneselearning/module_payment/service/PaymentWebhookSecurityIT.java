package com.japaneselearning.module_payment.service;

import com.japaneselearning.module_course.entity.Course;
import com.japaneselearning.module_course.enums.CourseLevel;
import com.japaneselearning.module_course.enums.CourseStatus;
import com.japaneselearning.module_course.enums.CourseType;
import com.japaneselearning.module_course.repository.CourseRepository;
import com.japaneselearning.module_enrollment.enums.EnrollmentStatus;
import com.japaneselearning.module_enrollment.repository.CourseEnrollmentRepository;
import com.japaneselearning.module_order.entity.Order;
import com.japaneselearning.module_order.entity.OrderItem;
import com.japaneselearning.module_order.enums.OrderStatus;
import com.japaneselearning.module_order.repository.OrderRepository;
import com.japaneselearning.module_payment.enums.PaymentMethod;
import com.japaneselearning.module_payment.enums.PaymentStatus;
import com.japaneselearning.module_payment.gateway.vnpay.VnPayPaymentGateway;
import com.japaneselearning.module_payment.gateway.vnpay.VnPayProperties;
import com.japaneselearning.module_payment.repository.PaymentRepository;
import com.japaneselearning.module_user.entity.User;
import com.japaneselearning.module_user.enums.UserStatus;
import com.japaneselearning.module_user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "app.payment.simulation-enabled=false"
})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class PaymentWebhookSecurityIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private CourseEnrollmentRepository enrollmentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VnPayProperties vnPayProperties;

    private User student;
    private Course paidCourse;

    @BeforeEach
    void setUp() {
        student = userRepository.save(User.builder()
                .email("webhook_sec_student@example.com")
                .fullName("Webhook Sec Student")
                .passwordHash("hashed")
                .status(UserStatus.ACTIVE)
                .build());

        User teacher = userRepository.save(User.builder()
                .email("webhook_sec_teacher@example.com")
                .fullName("Webhook Sec Teacher")
                .passwordHash("hashed")
                .status(UserStatus.ACTIVE)
                .build());

        paidCourse = courseRepository.save(Course.builder()
                .teacher(teacher)
                .title("Khóa học N3 Webhook Guard")
                .slug("khoa-hoc-n3-webhook-guard")
                .level(CourseLevel.N3)
                .courseType(CourseType.PAID)
                .originalPrice(BigDecimal.valueOf(500000))
                .salePrice(BigDecimal.valueOf(400000))
                .status(CourseStatus.PUBLISHED)
                .totalStudents(0)
                .build());
    }

    @Test
    @DisplayName("Unauthenticated simulation webhook cannot mark PENDING order as PAID when simulation is disabled")
    void genericWebhook_SimulationBypassAttempt_RejectedAndOrderRemainsPending() throws Exception {
        Order pendingOrder = createPendingOrder("ORD-SIM-BYPASS-001", BigDecimal.valueOf(400000));

        mockMvc.perform(post("/api/v1/payments/webhook")
                        .param("method", "SIMULATION")
                        .param("orderCode", pendingOrder.getOrderCode()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(5007));

        Order reloadedOrder = orderRepository.findById(pendingOrder.getId()).orElseThrow();
        assertThat(reloadedOrder.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(paymentRepository.findByOrderId(pendingOrder.getId())).isEmpty();
        assertThat(enrollmentRepository.findByUserIdAndCourseId(student.getId(), paidCourse.getId())).isEmpty();
    }

    @Test
    @DisplayName("Valid signed VNPay generic webhook still completes order when simulation is disabled")
    void genericWebhook_ValidSignedVnPay_MarksOrderPaidAndActivatesEnrollment() throws Exception {
        Order pendingOrder = createPendingOrder("ORD-VNPAY-VALID-001", BigDecimal.valueOf(400000));

        Map<String, String> vnpParams = new TreeMap<>();
        vnpParams.put("vnp_Amount", "40000000");
        vnpParams.put("vnp_BankCode", "NCB");
        vnpParams.put("vnp_Command", "pay");
        vnpParams.put("vnp_CurrCode", "VND");
        vnpParams.put("vnp_OrderInfo", "Thanh toan don hang " + pendingOrder.getOrderCode());
        vnpParams.put("vnp_PayDate", "20261223083000");
        vnpParams.put("vnp_ResponseCode", "00");
        vnpParams.put("vnp_TmnCode", vnPayProperties.getTmnCode());
        vnpParams.put("vnp_TransactionNo", "VNP14599999");
        vnpParams.put("vnp_TransactionStatus", "00");
        vnpParams.put("vnp_TxnRef", pendingOrder.getOrderCode());
        vnpParams.put("vnp_Version", "2.1.0");

        StringBuilder hashData = new StringBuilder();
        for (Map.Entry<String, String> entry : vnpParams.entrySet()) {
            if (hashData.length() > 0) {
                hashData.append('&');
            }
            hashData.append(entry.getKey())
                    .append('=')
                    .append(URLEncoder.encode(entry.getValue(), StandardCharsets.US_ASCII));
        }
        String secureHash = VnPayPaymentGateway.hmacSHA512(vnPayProperties.getHashSecret(), hashData.toString());
        vnpParams.put("vnp_SecureHash", secureHash);

        var requestBuilder = post("/api/v1/payments/webhook");
        for (Map.Entry<String, String> entry : vnpParams.entrySet()) {
            requestBuilder.param(entry.getKey(), entry.getValue());
        }

        mockMvc.perform(requestBuilder)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1000))
                .andExpect(jsonPath("$.result.orderStatus").value("PAID"))
                .andExpect(jsonPath("$.result.paymentMethod").value("VNPAY"))
                .andExpect(jsonPath("$.result.status").value("SUCCESS"));

        Order reloadedOrder = orderRepository.findById(pendingOrder.getId()).orElseThrow();
        assertThat(reloadedOrder.getStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(paymentRepository.findFirstByOrderIdAndStatusOrderByCreatedAtDesc(pendingOrder.getId(), PaymentStatus.SUCCESS))
                .isPresent()
                .get()
                .satisfies(p -> assertThat(p.getPaymentMethod()).isEqualTo(PaymentMethod.VNPAY));
        assertThat(enrollmentRepository.findByUserIdAndCourseId(student.getId(), paidCourse.getId()))
                .isPresent()
                .get()
                .satisfies(e -> assertThat(e.getStatus()).isEqualTo(EnrollmentStatus.ACTIVE));
    }

    @Test
    @DisplayName("Generic webhook rejects lower, higher, and missing amount without mutating order, payment, or enrollment")
    void genericWebhook_AmountMismatchOrMissing_RejectedWithoutMutation() throws Exception {
        Order pendingOrder = createPendingOrder("ORD-VNPAY-TAMPER-001", BigDecimal.valueOf(400000));

        // Lower amount (100,000 VND)
        performSignedVnPayWebhook(pendingOrder.getOrderCode(), "10000000", "VNP-TAMPER-LOW")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(5011));

        // Higher amount (900,000 VND)
        performSignedVnPayWebhook(pendingOrder.getOrderCode(), "90000000", "VNP-TAMPER-HIGH")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(5011));

        // Missing vnp_Amount
        performSignedVnPayWebhook(pendingOrder.getOrderCode(), null, "VNP-TAMPER-MISS")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(5011));

        Order reloadedOrder = orderRepository.findById(pendingOrder.getId()).orElseThrow();
        assertThat(reloadedOrder.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(paymentRepository.findByOrderId(pendingOrder.getId())).isEmpty();
        assertThat(enrollmentRepository.findByUserIdAndCourseId(student.getId(), paidCourse.getId())).isEmpty();
    }

    @Test
    @DisplayName("Generic webhook handles duplicate and concurrent callbacks idempotently without double enrollment")
    void genericWebhook_DuplicateAndConcurrentCallbacks_AreIdempotent() throws Exception {
        Order pendingOrder = createPendingOrder("ORD-VNPAY-CONC-001", BigDecimal.valueOf(400000));

        int threads = 4;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch startLatch = new CountDownLatch(1);
        List<Future<Integer>> futures = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            final int idx = i;
            futures.add(pool.submit(() -> {
                startLatch.await();
                return performSignedVnPayWebhook(pendingOrder.getOrderCode(), "40000000", "VNP-CONC-" + idx)
                        .andReturn()
                        .getResponse()
                        .getStatus();
            }));
        }

        startLatch.countDown();
        for (Future<Integer> future : futures) {
            assertThat(future.get()).isEqualTo(200);
        }
        pool.shutdown();

        // Explicit sequential duplicate callback
        performSignedVnPayWebhook(pendingOrder.getOrderCode(), "40000000", "VNP-CONC-DUP")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.orderStatus").value("PAID"));

        assertThat(orderRepository.findById(pendingOrder.getId()).orElseThrow().getStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(paymentRepository.findByOrderId(pendingOrder.getId())).hasSize(1);
        assertThat(enrollmentRepository.findByUserId(student.getId())).hasSize(1);
        assertThat(courseRepository.findById(paidCourse.getId()).orElseThrow().getTotalStudents()).isEqualTo(1);
    }

    private org.springframework.test.web.servlet.ResultActions performSignedVnPayWebhook(
            String orderCode, String vnpAmount, String transactionNo) throws Exception {
        Map<String, String> vnpParams = new TreeMap<>();
        if (vnpAmount != null) {
            vnpParams.put("vnp_Amount", vnpAmount);
        }
        vnpParams.put("vnp_BankCode", "NCB");
        vnpParams.put("vnp_Command", "pay");
        vnpParams.put("vnp_CurrCode", "VND");
        vnpParams.put("vnp_OrderInfo", "Thanh toan don hang " + orderCode);
        vnpParams.put("vnp_PayDate", "20261224083000");
        vnpParams.put("vnp_ResponseCode", "00");
        vnpParams.put("vnp_TmnCode", vnPayProperties.getTmnCode());
        vnpParams.put("vnp_TransactionNo", transactionNo);
        vnpParams.put("vnp_TransactionStatus", "00");
        vnpParams.put("vnp_TxnRef", orderCode);
        vnpParams.put("vnp_Version", "2.1.0");

        StringBuilder hashData = new StringBuilder();
        for (Map.Entry<String, String> entry : vnpParams.entrySet()) {
            if (hashData.length() > 0) {
                hashData.append('&');
            }
            hashData.append(entry.getKey())
                    .append('=')
                    .append(URLEncoder.encode(entry.getValue(), StandardCharsets.US_ASCII));
        }
        vnpParams.put("vnp_SecureHash", VnPayPaymentGateway.hmacSHA512(vnPayProperties.getHashSecret(), hashData.toString()));

        var requestBuilder = post("/api/v1/payments/webhook");
        for (Map.Entry<String, String> entry : vnpParams.entrySet()) {
            requestBuilder.param(entry.getKey(), entry.getValue());
        }
        return mockMvc.perform(requestBuilder);
    }

    private Order createPendingOrder(String orderCode, BigDecimal amount) {
        Order order = Order.builder()
                .user(student)
                .orderCode(orderCode)
                .totalAmount(amount)
                .discountAmount(BigDecimal.ZERO)
                .finalAmount(amount)
                .status(OrderStatus.PENDING)
                .build();

        OrderItem item = OrderItem.builder()
                .course(paidCourse)
                .courseTitle(paidCourse.getTitle())
                .price(amount)
                .quantity(1)
                .build();
        order.addItem(item);

        return orderRepository.save(order);
    }
}
