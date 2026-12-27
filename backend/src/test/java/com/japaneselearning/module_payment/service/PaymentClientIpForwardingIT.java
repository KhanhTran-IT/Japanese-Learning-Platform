package com.japaneselearning.module_payment.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.japaneselearning.module_course.entity.Course;
import com.japaneselearning.module_course.enums.CourseLevel;
import com.japaneselearning.module_course.enums.CourseStatus;
import com.japaneselearning.module_course.enums.CourseType;
import com.japaneselearning.module_course.repository.CourseRepository;
import com.japaneselearning.module_order.entity.Order;
import com.japaneselearning.module_order.entity.OrderItem;
import com.japaneselearning.module_order.enums.OrderStatus;
import com.japaneselearning.module_order.repository.OrderRepository;
import com.japaneselearning.module_payment.dto.PaymentCreateReq;
import com.japaneselearning.module_payment.enums.PaymentMethod;
import com.japaneselearning.module_user.entity.Role;
import com.japaneselearning.module_user.entity.User;
import com.japaneselearning.module_user.enums.RoleName;
import com.japaneselearning.module_user.enums.UserStatus;
import com.japaneselearning.module_user.repository.RoleRepository;
import com.japaneselearning.module_user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "app.security.client-ip.trust-forwarded-headers=true",
        "app.security.client-ip.trusted-proxies=10.0.0.0/8,fd00::/8"
})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class PaymentClientIpForwardingIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private OrderRepository orderRepository;

    private User student;
    private Course paidCourse;

    @BeforeEach
    void setUp() {
        Role studentRole = roleRepository.findByName(RoleName.STUDENT)
                .orElseGet(() -> roleRepository.save(Role.builder().name(RoleName.STUDENT).build()));

        student = userRepository.save(User.builder()
                .email("ip_student@example.com")
                .fullName("IP Student")
                .passwordHash("hashed")
                .status(UserStatus.ACTIVE)
                .roles(new HashSet<>(Set.of(studentRole)))
                .build());

        User teacher = userRepository.save(User.builder()
                .email("ip_teacher@example.com")
                .fullName("IP Teacher")
                .passwordHash("hashed")
                .status(UserStatus.ACTIVE)
                .build());

        paidCourse = courseRepository.save(Course.builder()
                .teacher(teacher)
                .title("VNPay IP Forwarding Course")
                .slug("vnpay-ip-forwarding-course")
                .level(CourseLevel.N3)
                .courseType(CourseType.PAID)
                .originalPrice(BigDecimal.valueOf(500000))
                .salePrice(BigDecimal.valueOf(400000))
                .status(CourseStatus.PUBLISHED)
                .totalStudents(0)
                .build());
    }

    @Test
    @WithMockUser(username = "ip_student@example.com", roles = "STUDENT")
    @DisplayName("Direct untrusted client IP ignores spoofed X-Forwarded-For and forwards socket IPv4 to VNPay")
    void directUntrustedClient_ignoresSpoofedHeaders_forwardsDirectIp() throws Exception {
        Order order = createPendingOrder();
        PaymentCreateReq req = PaymentCreateReq.builder()
                .orderId(order.getId())
                .paymentMethod(PaymentMethod.VNPAY)
                .returnUrl("http://localhost:5173/student/checkout/vnpay-return")
                .build();

        MvcResult result = mockMvc.perform(post("/api/v1/payments/create")
                        .with(request -> {
                            request.setRemoteAddr("203.0.113.10");
                            return request;
                        })
                        .header("X-Forwarded-For", "1.2.3.4")
                        .header("Forwarded", "for=5.6.7.8")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1000))
                .andReturn();

        String paymentUrl = objectMapper.readTree(result.getResponse().getContentAsString())
                .path("result").path("paymentUrl").asText();
        assertThat(paymentUrl).contains("vnp_IpAddr=203.0.113.10");
        assertThat(paymentUrl).doesNotContain("1.2.3.4");
        assertThat(paymentUrl).doesNotContain("5.6.7.8");

        // Idempotent retry returns the exact same URL
        MvcResult retryResult = mockMvc.perform(post("/api/v1/payments/create")
                        .with(request -> {
                            request.setRemoteAddr("203.0.113.99");
                            return request;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();
        String retryUrl = objectMapper.readTree(retryResult.getResponse().getContentAsString())
                .path("result").path("paymentUrl").asText();
        assertThat(retryUrl).isEqualTo(paymentUrl);
    }

    @Test
    @WithMockUser(username = "ip_student@example.com", roles = "STUDENT")
    @DisplayName("Trusted IPv4 reverse proxy resolves rightmost untrusted X-Forwarded-For IP into VNPay URL")
    void trustedIpv4Proxy_resolvesForwardedClientIp_andPreservesReturnUrlValidation() throws Exception {
        Order order = createPendingOrder();

        // Untrusted returnUrl still rejected before gateway
        PaymentCreateReq badReturnReq = PaymentCreateReq.builder()
                .orderId(order.getId())
                .paymentMethod(PaymentMethod.VNPAY)
                .returnUrl("https://evil.example.com/phish")
                .build();

        mockMvc.perform(post("/api/v1/payments/create")
                        .with(request -> {
                            request.setRemoteAddr("10.0.0.5");
                            return request;
                        })
                        .header("X-Forwarded-For", "198.51.100.77")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badReturnReq)))
                .andExpect(status().isBadRequest());

        PaymentCreateReq validReq = PaymentCreateReq.builder()
                .orderId(order.getId())
                .paymentMethod(PaymentMethod.VNPAY)
                .returnUrl("http://localhost:5173/student/checkout/vnpay-return")
                .build();

        MvcResult result = mockMvc.perform(post("/api/v1/payments/create")
                        .with(request -> {
                            request.setRemoteAddr("10.0.0.5");
                            return request;
                        })
                        .header("X-Forwarded-For", "6.6.6.6, 198.51.100.77, 10.0.0.2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validReq)))
                .andExpect(status().isOk())
                .andReturn();

        String paymentUrl = objectMapper.readTree(result.getResponse().getContentAsString())
                .path("result").path("paymentUrl").asText();
        assertThat(paymentUrl).contains("vnp_IpAddr=198.51.100.77");
        assertThat(paymentUrl).doesNotContain("6.6.6.6");
    }

    @Test
    @WithMockUser(username = "ip_student@example.com", roles = "STUDENT")
    @DisplayName("Trusted IPv6 reverse proxy resolves IPv6 client IP into VNPay URL")
    void trustedIpv6Proxy_resolvesIpv6ClientIp() throws Exception {
        Order order = createPendingOrder();
        PaymentCreateReq req = PaymentCreateReq.builder()
                .orderId(order.getId())
                .paymentMethod(PaymentMethod.VNPAY)
                .returnUrl("http://localhost:5173/student/checkout/vnpay-return")
                .build();

        MvcResult result = mockMvc.perform(post("/api/v1/payments/create")
                        .with(request -> {
                            request.setRemoteAddr("fd00::1");
                            return request;
                        })
                        .header("X-Forwarded-For", "2001:db8::42")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();

        String paymentUrl = objectMapper.readTree(result.getResponse().getContentAsString())
                .path("result").path("paymentUrl").asText();
        assertThat(paymentUrl).contains("vnp_IpAddr=2001%3Adb8%3A%3A42");
    }

    private Order createPendingOrder() {
        Order order = Order.builder()
                .user(student)
                .orderCode("ORD-IP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .totalAmount(BigDecimal.valueOf(400000))
                .discountAmount(BigDecimal.ZERO)
                .finalAmount(BigDecimal.valueOf(400000))
                .status(OrderStatus.PENDING)
                .build();

        OrderItem item = OrderItem.builder()
                .course(paidCourse)
                .courseTitle(paidCourse.getTitle())
                .price(BigDecimal.valueOf(400000))
                .quantity(1)
                .build();
        order.addItem(item);
        return orderRepository.save(order);
    }
}
