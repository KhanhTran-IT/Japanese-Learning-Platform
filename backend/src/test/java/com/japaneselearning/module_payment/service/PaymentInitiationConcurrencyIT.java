package com.japaneselearning.module_payment.service;

import com.japaneselearning.common.exception.AppException;
import com.japaneselearning.common.exception.ErrorCode;
import com.japaneselearning.module_course.entity.Course;
import com.japaneselearning.module_course.enums.CourseLevel;
import com.japaneselearning.module_course.enums.CourseStatus;
import com.japaneselearning.module_course.enums.CourseType;
import com.japaneselearning.module_course.repository.CourseRepository;
import com.japaneselearning.module_enrollment.repository.CourseEnrollmentRepository;
import com.japaneselearning.module_order.entity.Order;
import com.japaneselearning.module_order.entity.OrderItem;
import com.japaneselearning.module_order.enums.OrderStatus;
import com.japaneselearning.module_order.repository.OrderRepository;
import com.japaneselearning.module_payment.dto.PaymentCreateReq;
import com.japaneselearning.module_payment.dto.PaymentInitRes;
import com.japaneselearning.module_payment.entity.Payment;
import com.japaneselearning.module_payment.enums.PaymentMethod;
import com.japaneselearning.module_payment.enums.PaymentStatus;
import com.japaneselearning.module_payment.repository.PaymentRepository;
import com.japaneselearning.module_user.entity.User;
import com.japaneselearning.module_user.enums.UserStatus;
import com.japaneselearning.module_user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.annotation.DirtiesContext;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class PaymentInitiationConcurrencyIT {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private CourseEnrollmentRepository enrollmentRepository;

    @Autowired
    private UserRepository userRepository;

    private User student;
    private Order pendingOrder;

    @BeforeEach
    void setUp() {
        paymentRepository.deleteAll();
        enrollmentRepository.deleteAll();
        orderRepository.deleteAll();
        courseRepository.deleteAll();
        userRepository.deleteAll();

        student = userRepository.save(User.builder()
                .email("payment-concurrency@test.local")
                .fullName("Payment Concurrency Student")
                .passwordHash("hashed")
                .status(UserStatus.ACTIVE)
                .build());

        User teacher = userRepository.save(User.builder()
                .email("payment-teacher@test.local")
                .fullName("Payment Teacher")
                .passwordHash("hashed")
                .status(UserStatus.ACTIVE)
                .build());

        Course course = courseRepository.save(Course.builder()
                .teacher(teacher)
                .title("JLPT N2 Intensive")
                .slug("jlpt-n2-intensive-" + UUID.randomUUID())
                .level(CourseLevel.N2)
                .courseType(CourseType.PAID)
                .originalPrice(BigDecimal.valueOf(800000))
                .status(CourseStatus.PUBLISHED)
                .totalStudents(0)
                .build());

        pendingOrder = Order.builder()
                .user(student)
                .orderCode("ORD-INIT-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase())
                .totalAmount(BigDecimal.valueOf(800000))
                .discountAmount(BigDecimal.ZERO)
                .finalAmount(BigDecimal.valueOf(800000))
                .status(OrderStatus.PENDING)
                .items(new ArrayList<>())
                .build();
        pendingOrder.addItem(OrderItem.builder()
                .course(course)
                .courseTitle(course.getTitle())
                .price(BigDecimal.valueOf(800000))
                .quantity(1)
                .build());
        pendingOrder = orderRepository.saveAndFlush(pendingOrder);

        authenticateStudent();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateStudent() {
        SecurityContext ctx = SecurityContextHolder.createEmptyContext();
        ctx.setAuthentication(new UsernamePasswordAuthenticationToken(student.getEmail(), "N/A"));
        SecurityContextHolder.setContext(ctx);
    }

    @Test
    @DisplayName("Repeated createPayment calls return the exact same initiation response and create only one PENDING payment")
    void repeatedCreatePayment_isIdempotent() {
        PaymentCreateReq req = PaymentCreateReq.builder()
                .orderId(pendingOrder.getId())
                .paymentMethod(PaymentMethod.VNPAY)
                .returnUrl("http://localhost:5173/student/checkout/vnpay-return")
                .build();

        PaymentInitRes first = paymentService.createPayment(req);
        PaymentInitRes second = paymentService.createPayment(req);
        PaymentInitRes third = paymentService.createPayment(req);

        assertThat(second.getTransactionCode()).isEqualTo(first.getTransactionCode());
        assertThat(second.getPaymentUrl()).isEqualTo(first.getPaymentUrl());
        assertThat(third.getTransactionCode()).isEqualTo(first.getTransactionCode());
        assertThat(third.getPaymentUrl()).isEqualTo(first.getPaymentUrl());

        List<Payment> orderPayments = paymentRepository.findByOrderId(pendingOrder.getId());
        assertThat(orderPayments).hasSize(1);
        assertThat(orderPayments.get(0).getStatus()).isEqualTo(PaymentStatus.PENDING);
        assertThat(orderPayments.get(0).getPendingOrderId()).isEqualTo(pendingOrder.getId());
    }

    @Test
    @DisplayName("Concurrent createPayment requests create at most one PENDING payment and converge on one response")
    void concurrentCreatePayment_createsSinglePendingPayment() throws Exception {
        int threads = 6;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CyclicBarrier barrier = new CyclicBarrier(threads);
        List<PaymentInitRes> results = Collections.synchronizedList(new ArrayList<>());

        PaymentCreateReq req = PaymentCreateReq.builder()
                .orderId(pendingOrder.getId())
                .paymentMethod(PaymentMethod.VNPAY)
                .returnUrl("http://localhost:5173/student/checkout/vnpay-return")
                .build();

        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    authenticateStudent();
                    try {
                        barrier.await(5, TimeUnit.SECONDS);
                        results.add(paymentService.createPayment(req));
                    } finally {
                        SecurityContextHolder.clearContext();
                    }
                    return null;
                }));
            }

            for (Future<?> f : futures) {
                f.get(15, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }

        assertThat(results).hasSize(threads);
        Set<String> distinctTxnCodes = results.stream()
                .map(PaymentInitRes::getTransactionCode)
                .collect(Collectors.toSet());
        Set<String> distinctUrls = results.stream()
                .map(PaymentInitRes::getPaymentUrl)
                .collect(Collectors.toSet());

        assertThat(distinctTxnCodes).hasSize(1);
        assertThat(distinctUrls).hasSize(1);

        List<Payment> orderPayments = paymentRepository.findByOrderId(pendingOrder.getId());
        assertThat(orderPayments).hasSize(1);
        assertThat(orderPayments.get(0).getStatus()).isEqualTo(PaymentStatus.PENDING);
        assertThat(orderPayments.get(0).getPendingOrderId()).isEqualTo(pendingOrder.getId());
    }

    @Test
    @DisplayName("Completing order via simulation clears pendingOrderId and rejects further createPayment calls")
    void completingOrder_clearsPendingOrderId() {
        PaymentCreateReq req = PaymentCreateReq.builder()
                .orderId(pendingOrder.getId())
                .paymentMethod(PaymentMethod.VNPAY)
                .returnUrl("http://localhost:5173/student/checkout/vnpay-return")
                .build();

        paymentService.createPayment(req);
        paymentService.simulatePayment(pendingOrder.getId());

        assertThat(paymentRepository.findByPendingOrderId(pendingOrder.getId())).isEmpty();
        assertThatThrownBy(() -> paymentService.createPayment(req))
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.PAYMENT_ALREADY_COMPLETED);
    }
}
