package com.japaneselearning.module_enrollment.service;

import com.japaneselearning.common.exception.AppException;
import com.japaneselearning.common.exception.ErrorCode;
import com.japaneselearning.module_course.entity.Course;
import com.japaneselearning.module_course.enums.CourseLevel;
import com.japaneselearning.module_course.enums.CourseStatus;
import com.japaneselearning.module_course.enums.CourseType;
import com.japaneselearning.module_course.repository.CourseRepository;
import com.japaneselearning.module_enrollment.entity.CourseEnrollment;
import com.japaneselearning.module_enrollment.enums.EnrollmentStatus;
import com.japaneselearning.module_enrollment.repository.CourseEnrollmentRepository;
import com.japaneselearning.module_order.entity.Order;
import com.japaneselearning.module_order.entity.OrderItem;
import com.japaneselearning.module_order.enums.OrderStatus;
import com.japaneselearning.module_order.repository.OrderRepository;
import com.japaneselearning.module_payment.repository.PaymentRepository;
import com.japaneselearning.module_payment.service.PaymentService;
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
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class EnrollmentActivationConcurrencyIT {

    @Autowired
    private CourseEnrollmentService enrollmentService;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private CourseEnrollmentRepository enrollmentRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private UserRepository userRepository;

    private User student;
    private Course freeCourse;
    private Course paidCourse;

    @BeforeEach
    void setUp() {
        paymentRepository.deleteAll();
        enrollmentRepository.deleteAll();
        orderRepository.deleteAll();
        courseRepository.deleteAll();
        userRepository.deleteAll();

        student = userRepository.save(User.builder()
                .email("enroll-concurrency@test.local")
                .fullName("Enrollment Student")
                .passwordHash("hashed")
                .status(UserStatus.ACTIVE)
                .build());

        User teacher = userRepository.save(User.builder()
                .email("enroll-teacher@test.local")
                .fullName("Enrollment Teacher")
                .passwordHash("hashed")
                .status(UserStatus.ACTIVE)
                .build());

        freeCourse = courseRepository.save(Course.builder()
                .teacher(teacher)
                .title("Free Hiragana Course")
                .slug("free-hiragana-" + UUID.randomUUID())
                .level(CourseLevel.N5)
                .courseType(CourseType.FREE)
                .originalPrice(BigDecimal.ZERO)
                .status(CourseStatus.PUBLISHED)
                .totalStudents(0)
                .build());

        paidCourse = courseRepository.save(Course.builder()
                .teacher(teacher)
                .title("Paid N2 Course")
                .slug("paid-n2-" + UUID.randomUUID())
                .level(CourseLevel.N2)
                .courseType(CourseType.PAID)
                .originalPrice(BigDecimal.valueOf(500000))
                .status(CourseStatus.PUBLISHED)
                .totalStudents(2)
                .build());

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

    private Order createPendingOrderForPaidCourse() {
        Order order = Order.builder()
                .user(student)
                .orderCode("ORD-ENR-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase())
                .totalAmount(BigDecimal.valueOf(500000))
                .discountAmount(BigDecimal.ZERO)
                .finalAmount(BigDecimal.valueOf(500000))
                .status(OrderStatus.PENDING)
                .items(new ArrayList<>())
                .build();
        order.addItem(OrderItem.builder()
                .course(paidCourse)
                .courseTitle(paidCourse.getTitle())
                .price(BigDecimal.valueOf(500000))
                .quantity(1)
                .build());
        return orderRepository.saveAndFlush(order);
    }

    @Test
    @DisplayName("Concurrent free enrollments create exactly one enrollment and increment totalStudents once")
    void concurrentFreeEnrollment_new_incrementsOnce() throws Exception {
        int threads = 6;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CyclicBarrier barrier = new CyclicBarrier(threads);
        AtomicInteger successes = new AtomicInteger(0);
        List<ErrorCode> failures = Collections.synchronizedList(new ArrayList<>());

        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    authenticateStudent();
                    try {
                        barrier.await(5, TimeUnit.SECONDS);
                        enrollmentService.enrollFreeCourse(freeCourse.getId());
                        successes.incrementAndGet();
                    } catch (AppException ex) {
                        failures.add(ex.getErrorCode());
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

        assertThat(successes.get()).isEqualTo(1);
        assertThat(failures).hasSize(threads - 1).containsOnly(ErrorCode.USER_ALREADY_ENROLLED);

        Course reloaded = courseRepository.findById(freeCourse.getId()).orElseThrow();
        assertThat(reloaded.getTotalStudents()).isEqualTo(1);
        assertThat(enrollmentRepository.findByUserIdAndCourseId(student.getId(), freeCourse.getId()))
                .isPresent()
                .get()
                .extracting(CourseEnrollment::getStatus)
                .isEqualTo(EnrollmentStatus.ACTIVE);
    }

    @Test
    @DisplayName("Concurrent free reactivation from CANCELLED preserves history and increments totalStudents once")
    void concurrentFreeReactivation_incrementsOnce() throws Exception {
        CourseEnrollment cancelled = enrollmentRepository.saveAndFlush(CourseEnrollment.builder()
                .user(student)
                .course(freeCourse)
                .status(EnrollmentStatus.CANCELLED)
                .progressPercent(40)
                .build());

        int threads = 6;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CyclicBarrier barrier = new CyclicBarrier(threads);
        AtomicInteger successes = new AtomicInteger(0);
        List<ErrorCode> failures = Collections.synchronizedList(new ArrayList<>());

        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    authenticateStudent();
                    try {
                        barrier.await(5, TimeUnit.SECONDS);
                        enrollmentService.enrollFreeCourse(freeCourse.getId());
                        successes.incrementAndGet();
                    } catch (AppException ex) {
                        failures.add(ex.getErrorCode());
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

        assertThat(successes.get()).isEqualTo(1);
        assertThat(failures).hasSize(threads - 1).containsOnly(ErrorCode.USER_ALREADY_ENROLLED);

        Course reloaded = courseRepository.findById(freeCourse.getId()).orElseThrow();
        assertThat(reloaded.getTotalStudents()).isEqualTo(1);

        CourseEnrollment reactivated = enrollmentRepository.findByUserIdAndCourseId(student.getId(), freeCourse.getId()).orElseThrow();
        assertThat(reactivated.getId()).isEqualTo(cancelled.getId());
        assertThat(reactivated.getStatus()).isEqualTo(EnrollmentStatus.ACTIVE);
        assertThat(reactivated.getProgressPercent()).isEqualTo(40);
    }

    @Test
    @DisplayName("Concurrent paid completions reactivating PAUSED enrollment increment totalStudents exactly once")
    void concurrentPaidReactivation_acrossTwoOrders_incrementsOnce() throws Exception {
        CourseEnrollment paused = enrollmentRepository.saveAndFlush(CourseEnrollment.builder()
                .user(student)
                .course(paidCourse)
                .status(EnrollmentStatus.PAUSED)
                .progressPercent(30)
                .build());

        Order order1 = createPendingOrderForPaidCourse();
        Order order2 = createPendingOrderForPaidCourse();

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CyclicBarrier barrier = new CyclicBarrier(2);
        try {
            Future<?> f1 = pool.submit(() -> {
                authenticateStudent();
                try {
                    barrier.await(5, TimeUnit.SECONDS);
                    paymentService.simulatePayment(order1.getId());
                } finally {
                    SecurityContextHolder.clearContext();
                }
                return null;
            });
            Future<?> f2 = pool.submit(() -> {
                authenticateStudent();
                try {
                    barrier.await(5, TimeUnit.SECONDS);
                    paymentService.simulatePayment(order2.getId());
                } finally {
                    SecurityContextHolder.clearContext();
                }
                return null;
            });
            f1.get(15, TimeUnit.SECONDS);
            f2.get(15, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }

        Course reloaded = courseRepository.findById(paidCourse.getId()).orElseThrow();
        assertThat(reloaded.getTotalStudents()).isEqualTo(3); // started at 2 -> +1 only

        CourseEnrollment reactivated = enrollmentRepository.findByUserIdAndCourseId(student.getId(), paidCourse.getId()).orElseThrow();
        assertThat(reactivated.getId()).isEqualTo(paused.getId());
        assertThat(reactivated.getStatus()).isEqualTo(EnrollmentStatus.ACTIVE);
        assertThat(reactivated.getProgressPercent()).isEqualTo(30);
    }

    @Test
    @DisplayName("Concurrent paid completions for new enrollment create one row and increment totalStudents once")
    void concurrentPaidNewEnrollment_acrossTwoOrders_incrementsOnce() throws Exception {
        Order order1 = createPendingOrderForPaidCourse();
        Order order2 = createPendingOrderForPaidCourse();

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CyclicBarrier barrier = new CyclicBarrier(2);
        try {
            Future<?> f1 = pool.submit(() -> {
                authenticateStudent();
                try {
                    barrier.await(5, TimeUnit.SECONDS);
                    paymentService.simulatePayment(order1.getId());
                } finally {
                    SecurityContextHolder.clearContext();
                }
                return null;
            });
            Future<?> f2 = pool.submit(() -> {
                authenticateStudent();
                try {
                    barrier.await(5, TimeUnit.SECONDS);
                    paymentService.simulatePayment(order2.getId());
                } finally {
                    SecurityContextHolder.clearContext();
                }
                return null;
            });
            f1.get(15, TimeUnit.SECONDS);
            f2.get(15, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }

        Course reloaded = courseRepository.findById(paidCourse.getId()).orElseThrow();
        assertThat(reloaded.getTotalStudents()).isEqualTo(3); // started at 2 -> +1 only
        assertThat(enrollmentRepository.findByUserIdAndCourseId(student.getId(), paidCourse.getId()))
                .isPresent()
                .get()
                .extracting(CourseEnrollment::getStatus)
                .isEqualTo(EnrollmentStatus.ACTIVE);
    }

    @Test
    @DisplayName("Repeated activation on already ACTIVE or COMPLETED enrollment never increments totalStudents")
    void repeatedActivation_alreadyActiveOrCompleted_doesNotIncrement() {
        enrollmentRepository.saveAndFlush(CourseEnrollment.builder()
                .user(student)
                .course(freeCourse)
                .status(EnrollmentStatus.COMPLETED)
                .progressPercent(100)
                .build());

        assertThatThrownBy(() -> enrollmentService.enrollFreeCourse(freeCourse.getId()))
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.USER_ALREADY_ENROLLED);
        assertThat(courseRepository.findById(freeCourse.getId()).orElseThrow().getTotalStudents()).isZero();

        enrollmentRepository.saveAndFlush(CourseEnrollment.builder()
                .user(student)
                .course(paidCourse)
                .status(EnrollmentStatus.ACTIVE)
                .progressPercent(50)
                .build());

        Order order = createPendingOrderForPaidCourse();
        paymentService.simulatePayment(order.getId());

        assertThat(courseRepository.findById(paidCourse.getId()).orElseThrow().getTotalStudents()).isEqualTo(2);
    }
}
