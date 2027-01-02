# Ghi Chép Phỏng Vấn với AI

Tài liệu lưu trữ những câu hỏi, câu trả lời và những insight khi làm việc với AI trong quá trình phát triển dự án.

## Hướng dẫn ghi chép

- **Ghi câu hỏi cụ thể** mà bạn hỏi AI
- **Ghi lại các câu trả lời chính** hoặc những insight quan trọng
- **Ghi context** để hiểu lại sau (task/feature nào được thảo luận)
- **Ghi solution hoặc code snippet** nếu AI cung cấp
- **Đánh giá câu trả lời** (helpful, partially helpful, not helpful)
- **Theo dõi những câu hỏi cần follow-up**

## Template mẫu

```markdown
### [Ngày] - [Chủ đề/Task]

**Context:** Đang làm gì/tình huống gì

**Câu hỏi:**

> Câu hỏi cụ thể hỏi AI

**Câu trả lời chính:**

- Point 1
- Point 2

**Code/Solution được cung cấp:**
\`\`\`java
// Code từ AI
\`\`\`

**Đánh giá:** ⭐⭐⭐⭐⭐ (5/5 hoặc mức độ)

**Follow-up cần hỏi:** Câu hỏi tiếp theo hoặc cần tìm hiểu thêm
```

## Ghi chép

### 12/06/2026 - Setup Spring Boot Project

**Context:** Bắt đầu tạo dự án, cần hỏi về cấu trúc tốt nhất

**Câu hỏi:**

> Cách tổ chức folder structure tốt nhất cho Spring Boot project với Java 21?

**Câu trả lời chính:**

- Sử dụng package by feature
- Tách biệt service, controller, repository, entity
- Tạo config folder cho cấu hình

**Đánh giá:** ⭐⭐⭐⭐⭐

**Follow-up cần hỏi:** Cách setup Spring Security?

---

### 12/06/2026 - VueJS Components

**Context:** Thiết kế UI cho trang dashboard

**Câu hỏi:**

> Cách tổ chức components trong VueJS project lớn?

**Câu trả lời chính:**

- Chia thành Base Components, Feature Components, Layout Components
- Sử dụng composables cho logic tái sử dụng

**Đánh giá:** ⭐⭐⭐⭐

**Follow-up cần hỏi:** Composables vs mixins?

---

## Backend Foundation - Spring Boot

Kiến thức nền tảng về Spring Boot backend foundation - những gì cần biết để xây dựng API server chất lượng.

### 1. Spring Boot Backend Foundation là gì?

**Định nghĩa:** Là quá trình xây dựng nền tảng cơ bản cho backend Spring Boot project, bao gồm:

- Cấu trúc project rõ ràng (controller, service, repository, entity)
- Setup dependencies cần thiết (Web, Data JPA, Swagger)
- Tạo API endpoints đầu tiên (Health Check)
- Cấu hình ứng dụng (application.yml)
- Cài đặt Swagger để document API

**Tại sao quan trọng:**

- Đặt nền tảng tốt từ đầu giúp project dễ scale, maintain về sau
- Không cần refactor lại cấu trúc khi project lớn

---

### 2. Vì sao cần cấu trúc project rõ ràng ngay từ đầu?

**Lợi ích:**

| Lợi ích            | Giải thích                                    |
| ------------------ | --------------------------------------------- |
| **Dễ maintain**    | Mỗi layer có trách nhiệm rõ ràng, dễ tìm code |
| **Dễ test**        | Có thể mock từng layer độc lập                |
| **Dễ scale**       | Thêm feature mới không ảnh hưởng code cũ      |
| **Dễ collaborate** | Team members biết code nằm ở đâu              |
| **Dễ debug**       | Lỗi từ layer nào là rõ ràng                   |

**Ví dụ:**

- Nếu không có cấu trúc rõ ràng: Code bị mix lẫn, khó tìm lỗi, khó thêm feature mới
- Có cấu trúc rõ ràng: API logic ở Controller, Business logic ở Service, Database query ở Repository - rõ ràng và dễ quản lý

---

### 3. ApiResponse dùng để làm gì?

**Mục đích:** Chuẩn hóa format response trả về từ API, để client luôn biết format data nhận được.

**Tại sao cần:**

- Không chuẩn: API này trả `{"user": {...}}`, API khác trả `[{...}]`, client phải xử lý từng cách
- Chuẩn: Tất cả trả về `{"code": 200, "message": "Success", "data": {...}}`, client xử lý 1 cách

**Ví dụ ApiResponse structure:**

```java
{
  "code": 200,
  "message": "Success",
  "data": {
    "id": 1,
    "name": "John",
    "email": "john@example.com"
  },
  "timestamp": "2026-06-12T10:30:00"
}
```

**Lợi ích:**

- Frontend developer biết chính xác structure response
- Dễ log, dễ debug
- Dễ thêm feature (pagination, metadata, etc.)

---

### 4. GlobalExceptionHandler dùng để làm gì?

**Mục đích:** Bắt tất cả lỗi xảy ra trong application và trả về response chuẩn (không bị lỗi 500 lộn xộn).

**Tại sao cần:**

- Không có: Lỗi xảy ra → Stack trace dài → Client nhận 500 lộn xộn
- Có GlobalExceptionHandler: Bắt lỗi → Format chuẩn → Trả về `{"code": 400, "message": "Invalid input"}`

**Ví dụ:**

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ApiResponse> handleUserNotFound(UserNotFoundException ex) {
        return ResponseEntity.status(404)
            .body(ApiResponse.error(404, ex.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse> handleGeneral(Exception ex) {
        return ResponseEntity.status(500)
            .body(ApiResponse.error(500, "Internal server error"));
    }
}
```

**Lợi ích:**

- Tất cả lỗi trả về chuẩn
- Không expose sensitive information
- Dễ log và track lỗi
- Frontend dễ xử lý (biết khi nào retry, khi nào hiện lỗi)

---

### 5. Swagger/OpenAPI dùng để làm gì?

**Mục đích:** Tự động generate documentation cho API, cho phép test API trực tiếp từ browser.

**Tại sao cần:**

- Không có Swagger: Frontend dev phải hỏi Backend dev "endpoint nào?", "param gì?", "response format như nào?"
- Có Swagger: Mở `http://localhost:8080/swagger-ui/index.html` → thấy tất cả endpoints, params, responses

**Lợi ích:**

- API documentation luôn up-to-date (từ code)
- Frontend dev tự khám phá API mà không cần hỏi
- Có thể test API trực tiếp từ UI
- Generate client SDK tự động

**Ví dụ Swagger annotations:**

```java
@GetMapping("/users/{id}")
@Operation(summary = "Get user by ID", description = "Lấy thông tin user theo ID")
@ApiResponse(responseCode = "200", description = "User found")
@ApiResponse(responseCode = "404", description = "User not found")
public ResponseEntity<ApiResponse> getUser(@PathVariable Long id) {
    // ...
}
```

---

### 6. HealthCheck API dùng để làm gì?

**Mục đích:** Kiểm tra xem backend có đang chạy bình thường hay không.

**Tại sao cần:**

- DevOps/Production cần biết server có sống hay chết
- Load balancer dùng để biết route request vào server nào (healthy hoặc failed)
- Monitoring system dùng để alert khi server down

**Ví dụ:**

```java
@GetMapping("/health")
public ResponseEntity<Map<String, Object>> health() {
    return ResponseEntity.ok(Map.of(
        "status", "UP",
        "timestamp", LocalDateTime.now(),
        "database", "CONNECTED"  // có thể kiểm tra database connection
    ));
}
```

**Lợi ích:**

- Xác nhận server đang chạy
- Có thể extend để kiểm tra database connection, cache, etc.
- Dùng cho health checks trong Kubernetes, Docker, Load Balancer

---

### 7. Controller trong Spring Boot có nhiệm vụ gì?

**Nhiệm vụ chính:**

1. **Nhận request từ client** - HTTP GET, POST, PUT, DELETE
2. **Validate input** - Kiểm tra dữ liệu hợp lệ
3. **Gọi Service** - Delegate business logic
4. **Trả về response** - JSON format chuẩn

**Nguyên tắc Controller:**

- ❌ Không viết business logic trong Controller (để cho Service)
- ❌ Không trực tiếp query database (để cho Repository)
- ✅ Chỉ handle HTTP request/response và validation

**Ví dụ:**

```java
@RestController
@RequestMapping("/api/users")
public class UserController {

    @Autowired
    private UserService userService;

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse> getUser(@PathVariable Long id) {
        // Controller: Nhận request, validate, gọi service, trả response
        User user = userService.getUserById(id);
        return ResponseEntity.ok(ApiResponse.success(user));
    }
}
```

---

### 8. Những câu hỏi phỏng vấn có thể gặp từ task này

**Từ Interviewer:**

1. ❓ "Cấu trúc project Spring Boot của bạn thế nào? Tại sao phải chia layer như vậy?"
2. ❓ "Controller, Service, Repository khác nhau ở điểm nào?"
3. ❓ "Tại sao cần ApiResponse wrapper? Không trả về object trực tiếp được?"
4. ❓ "GlobalExceptionHandler làm gì? Nó xử lý lỗi thế nào?"
5. ❓ "API Documentation là gì? Bạn dùng tools gì?"
6. ❓ "HealthCheck endpoint dùng để làm gì trong production?"
7. ❓ "Bạn setup Spring Boot project như thế nào?"
8. ❓ "Swagger annotations quan trọng nhất là gì?"

---

### 9. Câu trả lời mẫu ngắn gọn cho từng câu hỏi

#### 1️⃣ "Cấu trúc project Spring Boot của bạn thế nào?"

**Trả lời:**

> "Mình chia thành 4 layers:
>
> - **Controller layer**: Handle HTTP requests, validation
> - **Service layer**: Business logic (tính toán, quy tắc nghiệp vụ)
> - **Repository layer**: Database queries (CRUD operations)
> - **Entity layer**: Database models
>
> Cách này giúp code dễ test, dễ maintain, và mỗi layer có trách nhiệm rõ ràng."

---

#### 2️⃣ "Controller, Service, Repository khác nhau ở điểm nào?"

**Trả lời:**

> "**Controller**: Nhận HTTP request, validate input, gọi service, trả response
> **Service**: Xử lý business logic, tính toán, gọi repository lấy dữ liệu
> **Repository**: Query database, lưu/lấy/cập nhật/xóa dữ liệu
>
> Ví dụ: Tạo user mới:
>
> - Controller nhận request `/users` + data từ client
> - Service kiểm tra user đã tồn tại chưa, hash password
> - Repository lưu user vào database"

---

#### 3️⃣ "Tại sao cần ApiResponse wrapper?"

**Trả lời:**

> "Để chuẩn hóa response format. Tất cả API trả về cùng structure:
>
> ```json
> {
>   "code": 200,
>   "message": "Success",
>   "data": {...}
> }
> ```
>
> Lợi ích: Frontend biết format chuẩn, dễ xử lý lỗi, dễ log, dễ thêm feature (pagination, metadata)."

---

#### 4️⃣ "GlobalExceptionHandler làm gì?"

**Trả lời:**

> "Bắt tất cả exceptions xảy ra trong application và trả về ApiResponse chuẩn.
>
> Ví dụ:
>
> - Nếu user không tìm thấy → Trả `{code: 404, message: 'User not found'}`
> - Nếu input invalid → Trả `{code: 400, message: 'Invalid input'}`
> - Nếu lỗi khác → Trả `{code: 500, message: 'Internal error'}`
>
> Lợi ích: Không expose sensitive info, dễ log, tất cả lỗi trả về chuẩn."

---

#### 5️⃣ "API Documentation là gì? Bạn dùng tools gì?"

**Trả lời:**

> "API Documentation là tài liệu mô tả tất cả endpoints, parameters, responses của API.
>
> Mình dùng **Swagger/OpenAPI** - tự động generate từ code annotations:
>
> - `@RestController` - đánh dấu REST controller
> - `@GetMapping`, `@PostMapping` - đánh dấu HTTP method
> - `@Operation` - mô tả endpoint
> - `@ApiResponse` - mô tả response
>
> Mở tại `http://localhost:8080/swagger-ui/index.html` để test API."

---

#### 6️⃣ "HealthCheck endpoint dùng để làm gì?"

**Trả lời:**

> "Để kiểm tra xem backend có đang chạy bình thường hay không.
>
> Dùng trong:
>
> - **Load Balancer**: Biết server nào healthy, route request vào đó
> - **Kubernetes/Docker**: Tự động restart container nếu health check fail
> - **Monitoring**: Alert khi server down
>
> Ví dụ: GET `/api/health` → `{status: 'UP', database: 'CONNECTED'}`"

---

#### 7️⃣ "Bạn setup Spring Boot project như thế nào?"

**Trả lời:**

> "Bước 1: Tạo pom.xml với dependencies:
>
> - `spring-boot-starter-web` - REST API
> - `spring-boot-starter-data-jpa` - Database ORM
> - `springdoc-openapi-starter-webmvc-ui` - Swagger
>
> Bước 2: Tạo cấu trúc folder: `controller`, `service`, `repository`, `entity`, `config`
>
> Bước 3: Tạo HealthController endpoint đầu tiên
>
> Bước 4: Cấu hình application.yml (server port, database, logging)
>
> Bước 5: Chạy `mvn spring-boot:run` → kiểm tra Swagger UI"

---

#### 8️⃣ "Swagger annotations quan trọng nhất là gì?"

**Trả lời:**

> "Năm annotations quan trọng:
>
> 1. `@RestController` - Đánh dấu REST controller
> 2. `@GetMapping`, `@PostMapping`, etc. - Đánh dấu HTTP method
> 3. `@Operation` - Mô tả endpoint (summary, description)
> 4. `@ApiResponse` - Mô tả response (responseCode, description)
> 5. `@Parameter` - Mô tả request parameters
>
> Ví dụ:
>
> ````java
> @GetMapping('/{id}')
> @Operation(summary = 'Get user by ID')
> @ApiResponse(responseCode = '200', description = 'User found')
> public User getUser(@Parameter(description = 'User ID') @PathVariable Long id)
> ```"
> ````

---

**💡 Mẹo trả lời:**

- Trả lời ngắn gọn, không quá dài
- Nếu bị hỏi thêm, sẽ giải thích chi tiết hơn
- Dùng ví dụ cụ thể từ dự án của bạn
- Nếu không biết, nói thẳng "Mình chưa bao gặp trường hợp này, nhưng theo hiểu biết thì..."

---

## Auth/User Database Foundation - JPA & Entities

Kiến thức về tạo database entities, repositories, và quan hệ dữ liệu trong Spring Boot + JPA.

### Câu hỏi phỏng vấn có thể gặp

1. ❓ "JPA Entity là gì? Tại sao phải dùng @Entity?"
2. ❓ "ManyToMany relationship khác OneToMany ở điểm nào?"
3. ❓ "Tại sao phải dùng FetchType.LAZY? Nếu không dùng sao?"
4. ❓ "CascadeType.ALL có phải lúc nào cũng dùng được không?"
5. ❓ "Vì sao Infinite Recursion xảy ra khi dùng @Data trên Entity?"
6. ❓ "RefreshToken dùng để làm gì trong authentication?"
7. ❓ "Spring Data JPA Repository là gì? Nó tự động generate queries như thế nào?"
8. ❓ "@JoinTable dùng để làm gì?"
9. ❓ "Enum trong database dùng để làm gì?"
10. ❓ "N+1 Query problem là gì? Làm sao tránh?"

---

### Câu trả lời mẫu ngắn gọn

#### 1️⃣ "JPA Entity là gì? Tại sao phải dùng @Entity?"

**Trả lời:**

> "JPA Entity là Java class đại diện cho 1 table trong database. @Entity annotation bảo cho Hibernate biết class này cần được map với 1 table. Hibernate sẽ tự động:
>
> - Tạo table nếu không tồn tại
> - Map các field của class với các column của table
> - Giúp bạn query/save dữ liệu mà không cần viết SQL"

---

#### 2️⃣ "ManyToMany relationship khác OneToMany ở điểm nào?"

**Trả lời:**

> "**OneToMany**: 1 User có nhiều Orders. 1 table Orders có foreign key user_id pointing đến User.
> **ManyToMany**: Nhiều Users có nhiều Roles, và 1 Role có nhiều Users. Cần 1 join table (user_roles) ở giữa.
>
> Ví dụ User-Role:
>
> - User 1 có Role {ADMIN, TEACHER}
> - User 2 có Role {STUDENT}
> - Role ADMIN có Users {User1, User3}
>
> Cần join table user_roles để map: (user_id, role_id)."

---

#### 3️⃣ "Tại sao phải dùng FetchType.LAZY? Nếu không dùng sao?"

**Trả lời:**

> "**FetchType.LAZY**: Khi query User, Roles không được load. Chỉ load khi gọi `user.getRoles()`.
> **FetchType.EAGER**: Khi query User, Roles luôn được load cùng (dùng JOIN).
>
> Nếu không dùng LAZY:
>
> - Query 100 users → Hibernate thực thi 100 queries để load roles (N+1 problem)
> - Performance rất tệ
>
> Với LAZY:
>
> - Query 100 users → 1 query duy nhất
> - Nếu cần roles, gọi `user.getRoles()` thêm 1 query riêng
> - LAZY tốt hơn vì mỗi lần query ta thường chỉ cần subset columns."

---

#### 4️⃣ "CascadeType.ALL có phải lúc nào cũng dùng được không?"

**Trả lời:**

> "Không. CascadeType.ALL ý là:
>
> - Khi delete User → xóa luôn tất cả Roles của User
> - Điều này rất nguy hiểm cho ManyToMany!
>
> Ví dụ: Bạn xóa 1 User vì user này inactive, Hibernate xóa luôn Role ADMIN trong database → tất cả users khác mất Role ADMIN!
>
> Nên dùng:
>
> - **CascadeType.PERSIST, MERGE** cho ManyToMany (an toàn)
> - **CascadeType.ALL** chỉ cho OneToMany (như User → RefreshTokens, xóa user thì xóa tokens)"

---

#### 5️⃣ "Vì sao Infinite Recursion xảy ra khi dùng @Data trên Entity?"

**Trả lời:**

> "@Data generate `toString()`, `equals()`, `hashCode()` tự động. Vấn đề:
>
> - User có trường `Set<Role> roles`
> - Role có trường `Set<User> users` (inverse side)
> - Khi gọi `user.toString()` → gọi `role.toString()` → gọi `user.toString()` → vòng lặp vô hạn!
>
> Giải pháp:
>
> - Dùng `@Getter`, `@Setter` thay vì `@Data`
> - Hoặc dùng `@ToString(exclude = "roles")` để loại trừ trường gây lặp
> - Hoặc viết toString() tay theo cách an toàn."

---

#### 6️⃣ "RefreshToken dùng để làm gì trong authentication?"

**Trả lời:**

> "Khi user login:
>
> 1. Server sinh AccessToken (ngắn hạn, 15 phút)
> 2. Server sinh RefreshToken (dài hạn, 7 ngày)
> 3. Client lưu cả 2 token
> 4. Khi AccessToken expire, client dùng RefreshToken để request token mới
>
> RefreshToken được lưu trong database để:
>
> - Kiểm tra validity
> - Có thể revoke token (logout) bằng cách xóa RefreshToken từ DB
> - Tính toàn vẹn - prevent token tampering."

---

#### 7️⃣ "Spring Data JPA Repository là gì? Nó tự động generate queries như thế nào?"

**Trả lời:**

> "Spring Data JPA Repository là interface cho phép query database mà không cần viết SQL.
>
> Ví dụ:
>
> ```java
> public interface UserRepository extends JpaRepository<User, Long> {
>     User findByEmail(String email);
>     List<User> findByStatus(UserStatus status);
> }
> ```
>
> Spring tự động:
>
> - Generate implementation class (proxy)
> - Parse tên method: `findByEmail` → SQL `SELECT * FROM users WHERE email = ?`
> - Inject vào @Service
>
> Quy ước tên:
>
> - `findBy*` → WHERE clause
> - `*OrderBy*` → ORDER BY
> - `*And*`, `*Or*` → AND, OR operators."

---

#### 8️⃣ "@JoinTable dùng để làm gì?"

**Trả lời:**

> "@JoinTable định nghĩa join table cho ManyToMany relationship.
>
> ```java
> @JoinTable(
>     name = "user_roles",  // tên join table
>     joinColumns = @JoinColumn(name = "user_id"),  // FK pointing to User
>     inverseJoinColumns = @JoinColumn(name = "role_id")  // FK pointing to Role
> )
> ```
>
> Hibernate tự động:
>
> - Tạo table `user_roles` với columns: user_id, role_id
> - Tạo foreign keys pointing đến users, roles tables
> - Mapping khi save/query."

---

#### 9️⃣ "Enum trong database dùng để làm gì?"

**Trả lời:**

> "Enum ràng buộc các giá trị có thể của 1 field:
>
> ```java
> public enum UserStatus {
>     ACTIVE, INACTIVE, SUSPENDED, DELETED
> }
>
> @Enumerated(EnumType.STRING)  // hoặc ORDINAL
> private UserStatus status;
> ```
>
> Lợi ích:
>
> - Type-safe (không thể gán giá trị random)
> - Database level constraint (MySQL dùng ENUM type)
> - Code dễ hiểu, validation tự động."

---

#### 🔟 "N+1 Query problem là gì? Làm sao tránh?"

**Trả lời:**

> "N+1 problem: Query 1 lần lấy N records, sau đó query N lần để lấy related data.
>
> Ví dụ:
>
> ```java
> // ❌ N+1 problem
> List<User> users = userRepository.findAll();  // 1 query
> users.forEach(u -> System.out.println(u.getRoles()));  // N queries
> ```
>
> Giải pháp:
>
> 1. Dùng FetchType.EAGER (tự động JOIN)
> 2. Dùng @Query với LEFT JOIN FETCH
> 3. Dùng EntityGraph annotation
>
> Ví dụ fix:
>
> ````java
> @Query("SELECT u FROM User u LEFT JOIN FETCH u.roles")
> List<User> findAllWithRoles();
> ```"
> ````

---

**💡 Những điểm cần nhớ khi phỏng vấn:**

- Luôn giải thích **tại sao** không phải chỉ **là cái gì**
- Dùng ví dụ từ User-Role-RefreshToken project của bạn
- Nêu ra performance impact (N+1, Infinite Recursion)
- Biết được best practices (FetchType.LAZY, CascadeType.PERSIST + MERGE)
- Có thể vẽ diagram nếu cần (table structure, relationships)

---

## Login API + JWT Token Generation

### 1. Tóm tắt ngắn gọn

Login API là endpoint `POST /api/auth/login` để xác thực user bằng email/password. Nếu đúng, server sinh 2 JWT tokens: access token (ngắn hạn, 15 phút) để call APIs và refresh token (dài hạn, 7 ngày) để lấy access token mới. Refresh token được lưu database để có thể revoke khi logout.

**Kiến trúc:** Request DTO → Controller → Service → Password verify → JWT generation → Save refresh token → Response DTO

**Công nghệ:** JJWT 0.12.5, PasswordEncoder.matches(), @Transactional, LocalDateTime

### 2. Kiến thức phỏng vấn liên quan

- **JWT (JSON Web Token):** Cấu trúc token, 3 phần (header.payload.signature), stateless authentication
- **Access Token vs Refresh Token:** Tại sao cần 2 loại token? Khi nào dùng cái nào?
- **Token Expiration:** Cách tính expiration time, khi nào throw TOKEN_EXPIRED?
- **Enumerate Attack:** Tại sao lỗi login trả chung "Email hoặc mật khẩu không đúng"?
- **Secret Key Management:** Lưu secret key ở đâu? Độ dài bao nhiêu?
- **JJWT Library:** Sự khác biệt JJWT 0.12.5 vs phiên bản cũ?
- **Password Verification:** BCryptPasswordEncoder.matches() hoạt động thế nào?
- **Last Login Tracking:** Tại sao cập nhật lastLoginAt?
- **Refresh Token Storage:** Lưu database hay stateless?

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: "JWT là gì? Cấu trúc như thế nào?"

**Trả lời:**

> "JWT (JSON Web Token) là một chuỗi kí hiệu dùng để truyền thông tin an toàn giữa client và server.
>
> **Cấu trúc 3 phần (header.payload.signature):**
>
> 1. Header: Định nghĩa loại token (JWT) và thuật toán (HS256)
> 2. Payload: Dữ liệu user (id, email, roles, expiration)
> 3. Signature: Chứng thực token (tính từ header+payload+secret key)
>
> **Ví dụ:**
>
> ```
> eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpZCI6MSwiZW1haWwiOiJ1c2VyQGV4YW1wbGUuY29tIiwicm9sZXMiOlsiU1RVREVOVCRFSI0iLCJleHAiOjE2MjMwNDMyMDB9.signature
> ```
>
> **Decode bằng jwt.io:**
>
> - Header: `{\"alg\": \"HS256\", \"typ\": \"JWT\"}`
> - Payload: `{\"id\": 1, \"email\": \"user@example.com\", \"roles\": [\"STUDENT\"], \"exp\": 1623043200}`
> - Signature: Được server xác thực bằng secret key
>
> **Ưu điểm:** Stateless (không cần lưu database), self-contained (đủ dữ liệu decode), bảo mật (signed)."

#### Câu 2: "Access Token vs Refresh Token - tại sao cần 2 loại?"

**Trả lời:**

> "**Access Token (ngắn hạn - 15 phút):**
>
> - Dùng để xác thực mỗi request (gửi trong header Authorization)
> - Stateless: Server chỉ verify signature, không cần query database
> - Nếu bị leak: Hacker chỉ có 15 phút để dùng trước khi hết hạn
>
> **Refresh Token (dài hạn - 7 ngày):**
>
> - Dùng để lấy access token mới khi hết hạn
> - Lưu database: Server có thể revoke nếu cần (logout, change password)
> - Khi logout: Xóa refresh token khỏi DB, user phải login lại
>
> **Tại sao cần 2:**
>
> - Nếu chỉ 1 token dài hạn → bảo mật tệ (nếu leak, hacker có 7 ngày)
> - Nếu chỉ 1 token ngắn hạn → UX tệ (user phải login lại mỗi 15 phút)
> - 2 tokens = bảo mật + UX: Access token ngắn (bảo mật), Refresh token dài (UX)
>
> **Flow:**
>
> ````
> 1. User login → server trả access token (15p) + refresh token (7 ngày)
> 2. Client gọi API, gửi access token trong Authorization header
> 3. Access token hết hạn → Client dùng refresh token để lấy access token mới
> 4. Refresh token hết hạn → Cần login lại
> ```"
> ````

#### Câu 3: "Enumerate Attack là gì? Tại sao login phải trả lỗi chung?"

**Trả lời:**

> "Enumerate Attack: Hacker thử rất nhiều email để tìm email người dùng hợp lệ.
>
> **❌ Cách sai:**
>
> ```json
> POST /api/auth/login
> {\"email\": \"notexist@example.com\", \"password\": \"anything\"}
>
> Response:
> {\"error\": \"Email không tồn tại\"}  // ← Hacker biết email này không dùng
> ```
>
> → Hacker dùng danh sách email và xác định email nào có người dùng
>
> **✅ Cách đúng:**
>
> ```json
> POST /api/auth/login
> {\"email\": \"notexist@example.com\", \"password\": \"anything\"}
>
> Response:
> {\"error\": \"Email hoặc mật khẩu không đúng\", \"code\": 2002}  // ← Cùng lỗi
> ```
>
> → Hacker không biết là email không tồn tại hay password sai
>
> **Trong code:**
>
> ```java
> User user = userRepository.findByEmail(email)
>     .orElseThrow(() -> new AppException(ErrorCode.LOGIN_FAILED));  // ← Email không tìm thấy
>
> if (!passwordEncoder.matches(password, user.getPasswordHash())) {
>     throw new AppException(ErrorCode.LOGIN_FAILED);  // ← Password sai
> }
> // Cả 2 case throw cùng lỗi 2002
> ```
>
> **Best practice:** Luôn trả lỗi chung để ngăn enumerate attack."

#### Câu 4: "Secret key trong JWT phải độ dài bao nhiêu?"

**Trả lời:**

> "HMAC-SHA256 cần **ít nhất 256 bits (32 bytes)**.
>
> **Vì sao:**
>
> - Signature tạo từ header + payload + secret key
> - Nếu secret key quá ngắn (ví dụ 8 bytes) → Hacker brute-force dễ dàng
> - 256 bits ~ 43 ký tự Base64 → Đủ mạnh
>
> **Ví dụ từ application.yml:**
>
> ```yaml
> jwt:
>   secret:
>     access: \"your-super-secret-key-with-at-least-256-bits-32-bytes-long\"
>     refresh: \"your-different-secret-key-also-256-bits-minimum\"
> ```
>
> **Trong JwtUtil:**
>
> ```java
> byte[] keyBytes = Decoders.BASE64.decode(accessSecret);
> SecretKey signingKey = Keys.hmacShaKeyFor(keyBytes);
> // keyBytes phải >= 32 bytes
> ```
>
> **Best practice:**
>
> - Lưu secret key trong environment variable hoặc secrets manager
> - Không hardcode vào code
> - Khác nhau cho access token và refresh token"

#### Câu 5: "JJWT 0.12.5 khác gì phiên bản cũ?"

**Trả lời:**

> "JJWT 0.12.5 là phiên bản mới, API thay đổi:
>
> **❌ Cách cũ (JJWT 0.11.x):**
>
> ```java
> Claims claims = Jwts.parser()
>     .setSigningKey(secret)
>     .parseClaimsJws(token)
>     .getBody();
> ```
>
> **✅ Cách mới (JJWT 0.12.5+):**
>
> ```java
> Claims claims = Jwts.parser()
>     .verifyWith(secretKey)
>     .build()
>     .parseSignedClaims(token)
>     .getPayload();  // ← Lấy payload từ SignedJws
> ```
>
> **Khác biệt chính:**
>
> 1. `setSigningKey()` → `verifyWith()`
> 2. `parseClaimsJws()` → `parseSignedClaims()`
> 3. `.getBody()` → `.getPayload()`
> 4. Bắt buộc gọi `.build()` trước khi parse
>
> **Dependency mới:**
>
> ````xml
> <dependency>
>     <groupId>io.jsonwebtoken</groupId>
>     <artifactId>jjwt-api</artifactId>
>     <version>0.12.5</version>
> </dependency>
> <dependency>
>     <groupId>io.jsonwebtoken</groupId>
>     <artifactId>jjwt-impl</artifactId>
>     <version>0.12.5</version>
>     <scope>runtime</scope>
> </dependency>
> <dependency>
>     <groupId>io.jsonwebtoken</groupId>
>     <artifactId>jjwt-jackson</artifactId>
>     <version>0.12.5</version>
>     <scope>runtime</scope>
> </dependency>
> ```"
> ````

#### Câu 6: "Token expiration check như thế nào?"

**Trả lời:**

> "JWT payload chứa claim `exp` (expiration time, Unix timestamp in seconds).
>
> **Ví dụ payload:**
>
> ```json
> {
>   \"id\": 1,
>   \"email\": \"user@example.com\",
>   \"exp\": 1623043200,  // ← Unix timestamp (June 7, 2021)
>   \"iat\": 1622956800   // ← Unix timestamp khi token tạo
> }
> ```
>
> **Verify token:**
>
> ```java
> private boolean isAccessTokenExpired(String token) {
>     Date expiration = extractAccessExpiration(token);
>     return expiration.before(new Date());  // ← So sánh với now
> }
>
> private Date extractAccessExpiration(String token) {
>     return extractAccessClaim(token, Claims::getExpiration);
> }
> ```
>
> **Khi verify:**
>
> 1. Parse token (verify signature)
> 2. Extract exp claim
> 3. So sánh `exp` với current time
> 4. Nếu exp < now → TOKEN_EXPIRED
>
> **JJWT tự động verify:**
>
> - JJWT library tự động throw `ExpiredJwtException` nếu token hết hạn
> - Ta chỉ cần catch và throw AppException(ErrorCode.TOKEN_EXPIRED)"

#### Câu 7: "LastLoginAt được dùng để làm gì?"

**Trả lời:**

> "Cập nhật `lastLoginAt` giúp:
>
> 1. **Thống kê sử dụng:** Biết user hoạt động lần cuối khi nào
> 2. **Phát hiện account compromise:** Nếu user không login nhưng lastLoginAt cập nhật → bảo mật issue
> 3. **Cleanup inactive users:** Xóa hoặc disable users không login trong X ngày
> 4. **Audit logging:** Kiểm tra lịch sử truy cập
>
> **Trong code:**
>
> ```java
> @Override
> @Transactional
> public LoginResponse login(LoginRequest request) {
>     // ... verify password ...
>
>     // Cập nhật last login
>     user.setLastLoginAt(LocalDateTime.now());
>     userRepository.save(user);
>
>     // ... generate tokens ...
> }
> ```
>
> **Best practice:**
>
> - Cập nhật khi login thành công (không phải khi password sai)
> - Dùng @Transactional để bảo đảm consistency"

#### Câu 8: "Refresh token phải lưu database hay có thể stateless?"

**Trả lời:**

> "Refresh token **PHẢI lưu database** (stateful), không thể stateless như access token.
>
> **Vì sao:**
>
> - Access token: Stateless OK (ngắn hạn, verify bằng signature)
> - Refresh token: Cần database để revoke (logout, change password)
>
> **Scenario cần revoke:**
>
> 1. User logout → Xóa refresh token từ DB → Refresh token không còn hợp lệ
> 2. User change password → Xóa tất cả refresh token cũ
> 3. Admin block user → Xóa token
>
> **Nếu refresh token stateless (sai):**
>
> ```
> User logout → Xóa token ở client
> Hacker có refresh token cũ → Vẫn có thể lấy access token mới
> ❌ Logout không hiệu quả
> ```
>
> **Nếu refresh token lưu DB (đúng):**
>
> ```
> User logout → Delete refresh token từ DB
> Hacker có refresh token cũ → Query DB check → Not found
> ✅ Logout hiệu quả
> ```
>
> **Trong code:**
>
> ````java
> RefreshToken refreshTokenEntity = RefreshToken.builder()
>     .user(user)
>     .token(refreshTokenString)
>     .expiredAt(LocalDateTime.now().plusDays(7))
>     .build();
> refreshTokenRepository.save(refreshTokenEntity);  // ← Lưu DB
> ```"
> ````

#### Câu 9: "Nếu user login từ 2 device cùng lúc, cần làm gì?"

**Trả lời:**

> "Có 2 cách:
>
> **Cách 1: Multi-device (cho phép nhiều device login cùng lúc)**
>
> - User A login từ desktop → Lưu refresh token vào DB
> - User A login từ mobile → Thêm refresh token mới vào DB
> - Mỗi device có refresh token riêng
> - Logout ở 1 device không ảnh hưởng device khác
>
> **Cách 2: Single-device (chỉ cho phép 1 device login)**
>
> - User A login từ desktop → Lưu refresh token
> - User A login từ mobile → Xóa refresh token cũ, lưu token mới
> - Logout ở mobile → User phải login lại trên desktop
>
> **Implement cách 2 (đơn giản hơn):**
>
> ```java
> public LoginResponse login(LoginRequest request) {
>     User user = userRepository.findByEmail(request.getEmail())
>         .orElseThrow(...);
>
>     // Xóa token cũ
>     refreshTokenRepository.deleteByUserId(user.getId());
>
>     // Lưu token mới
>     RefreshToken token = new RefreshToken(...);
>     refreshTokenRepository.save(token);
>
>     return ...;
> }
> ```
>
> **Best practice:** Implement cách 2 trước (đơn giản). Upgrade sang cách 1 khi cần."

#### Câu 10: "Làm sao verify refresh token khi client request lấy access token mới?"

**Trả lời:**

> "Khi client gửi refresh token (thông qua POST /api/auth/refresh-token):
>
> ```java
> @PostMapping(\"/refresh-token\")
> public ApiResponse<TokenResponse> refreshToken(@RequestBody RefreshTokenRequest request) {
>     // 1. Verify JWT signature (check token không bị tamper)
>     if (!jwtUtil.isRefreshTokenValid(request.getRefreshToken(), ...)) {
>         throw new AppException(ErrorCode.TOKEN_INVALID);
>     }
>
>     // 2. Query DB: token có tồn tại không? (check nó chưa bị revoke)
>     RefreshToken tokenEntity = refreshTokenRepository.findByToken(request.getRefreshToken())
>         .orElseThrow(() -> new AppException(ErrorCode.TOKEN_REVOKED));
>
>     // 3. Check token chưa hết hạn
>     if (tokenEntity.getExpiredAt().isBefore(LocalDateTime.now())) {
>         throw new AppException(ErrorCode.TOKEN_EXPIRED);
>     }
>
>     // 4. Extract user từ token
>     User user = tokenEntity.getUser();
>
>     // 5. Generate access token mới
>     String newAccessToken = jwtUtil.generateAccessToken(user);
>
>     return ApiResponse.success(new TokenResponse(newAccessToken));
> }
> ```
>
> **Verify steps:**
>
> 1. JWT signature verification (JJWT tự động)
> 2. Database lookup (check token chưa bị revoke)
> 3. Expiration check (check ngày hết hạn)
> 4. Generate new access token
>
> **Lợi ích 2 database lookups:**
>
> - JWT signature verify nhanh (stateless)
> - Database lookup bảo đảm token có thể revoke (stateful)
> - Cân bằng bảo mật + performance"

---

## Register API - Xây dựng Endpoint Đăng Ký Tài Khoản

### 1. Tóm tắt ngắn gọn

Register API là endpoint `POST /api/auth/register` cho phép user mới đăng ký tài khoản. API này validate dữ liệu đầu vào, check email trùng, hash password bằng BCrypt, assign role STUDENT mặc định, và trả response chuẩn.

**Kiến trúc:** Request DTO → Controller → Service → Repository → DB → Response DTO

**Công nghệ:** Bean Validation, BCryptPasswordEncoder, @Transactional, ErrorCode chuẩn hóa

### 2. Kiến thức phỏng vấn liên quan

- **DTO (Data Transfer Object):** Tại sao phải tách Controller/Service input-output khỏi Entity?
- **Bean Validation:** Cách Spring tự động validate request dữ liệu mà không cần `if-else` trong Controller?
- **Password Hashing:** Tại sao phải hash password? Sự khác biệt BCrypt vs MD5/SHA256?
- **HTTP Status Code:** Khi nào dùng 400, 409, 500?
- **Exception Handling:** Cách handle multiple exceptions trong một endpoint?
- **@Transactional:** Tại sao cần transaction cho register? Khi nào rollback?
- **Spring Security / PasswordEncoder:** Cách Spring cung cấp bean, dependency injection?

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: "DTO là gì? Tại sao phải tách DTO khỏi Entity khi làm API?"

**Trả lời:**

> "DTO (Data Transfer Object) là class riêng dùng để nhận/trả dữ liệu từ API, không phải Entity database.
>
> **Tại sao phải tách:**
>
> 1. **Security**: Entity có thể chứa `passwordHash`, `createdAt`, `deletedAt` - thông tin nhạy cảm không nên expose ra API.
> 2. **Flexibility**: Frontend và DB schema có thể khác. DTO cho phép ta customize input/output mà không ảnh hưởng DB.
> 3. **Infinite Recursion**: User ↔ Role là ManyToMany, nếu trả Entity trực tiếp → JSON serializer vòng lặp vô hạn.
> 4. **API Versioning**: Có thể tạo nhiều DTO khác nhau cho v1, v2 API mà cùng Entity.
>
> **Ví dụ:**
>
> ````java
> // ❌ Sai - expose Entity trực tiếp
> @PostMapping(\"/register\")
> public User register(@RequestBody User user) {
>     // ...
> }
> // → Response có `passwordHash`, `createdAt`, etc.
>
> // ✅ Đúng - dùng DTO
> @PostMapping(\"/register\")
> public ApiResponse<RegisterResponse> register(@RequestBody RegisterRequest request) {
>     // ...
> }
> // → Response chỉ có `id`, `fullName`, `email`, `roles`
> ```"
> ````

#### Câu 2: "Bean Validation là gì? Cách nó hoạt động?"

**Trả lời:**

> "Bean Validation là chuẩn Java để validate dữ liệu thông qua annotation.
>
> **Cách hoạt động:**
>
> 1. Thêm annotation vào DTO: `@NotBlank`, `@Email`, `@Size`, etc.
> 2. Thêm `@Valid` vào Controller parameter
> 3. Spring tự động kiểm tra trước khi gọi method
> 4. Nếu lỗi → MethodArgumentNotValidException → GlobalExceptionHandler xử lý
>
> **Ví dụ:**
>
> ```java
> @Data
> public class RegisterRequest {
>     @NotBlank(message = \"Email không được trống\")
>     @Email(message = \"Email không đúng định dạng\")
>     private String email;
>
>     @NotBlank
>     @Size(min = 8, message = \"Password ≥ 8 ký tự\")
>     private String password;
> }
>
> @Controller
> public ApiResponse<RegisterResponse> register(
>     @Valid @RequestBody RegisterRequest request  // ← Validation happens here
> ) {
>     // Nếu dữ liệu sai → không chạy đến đây, GlobalExceptionHandler xử lý
> }
> ```
>
> **Ưu điểm:** Không cần `if (request.getEmail() == null)` trong Controller, code sạch hơn."

#### Câu 3: "Tại sao dùng BCrypt để hash password? Sao không dùng MD5?"

**Trả lời:**

> "Lý do dùng BCrypt thay vì MD5:
>
> | Tiêu chí               | BCrypt              | MD5                    |
> | ---------------------- | ------------------- | ---------------------- |
> | **Speed**              | Chậm (intentional)  | Nhanh                  |
> | **Brute-force safety** | ✅ ~1,000 guesses/s | ❌ 1 tỷ guesses/s      |
> | **Salt**               | Tự động random salt | Không                  |
> | **Collisions**         | Hiếm                | Có lỗi MD5 collision   |
> | **Rainbow table**      | Không tồn tại       | Có pre-computed tables |
>
> **Ví dụ:**
>
> - Password: \"Password123\"
> - MD5: `482c811da5d5b4bc6d497ffa98491e38` (nhanh, dễ tấn công)
> - BCrypt: `$2a$10$N9qo8uLOickgx2ZMRZoMye...` (khác mỗi lần mặc dù cùng password, chậm)
>
> **OWASP recommend:** BCrypt, PBKDF2, hoặc Argon2 - không bao giờ MD5/SHA1."

#### Câu 4: "HTTP status code nào dùng cho error register?"

**Trả lời:**

> "**400 Bad Request**: Dữ liệu sai định dạng, validation fail
>
> - Email không đúng format
> - Password xác nhận không khớp
> - Missing required field
>
> **409 Conflict**: Tài nguyên đã tồn tại
>
> - Email đã đăng ký
> - Username trùng (nếu có)
>
> **500 Internal Server Error**: Bug server
>
> - Role STUDENT không tồn tại → SYS error
> - Database connection error
>
> **Ví dụ:**
>
> ````java
> // Email format sai → 400
> throw new AppException(ErrorCode.VALIDATION_ERROR);
>
> // Email đã tồn tại → 409
> throw new AppException(ErrorCode.EMAIL_ALREADY_EXISTS);
>
> // Role không tìm thấy → 500 (bug)
> throw new AppException(ErrorCode.ROLE_NOT_FOUND);
> ```"
> ````

#### Câu 5: "Cách handle multiple exceptions trong một endpoint?"

**Trả lời:**

> "Dùng `GlobalExceptionHandler` để centralize exception handling:
>
> ```java
> @RestControllerAdvice
> @Slf4j
> public class GlobalExceptionHandler {
>
>     // ❌ Validation error (Bean Validation)
>     @ExceptionHandler(MethodArgumentNotValidException.class)
>     public ApiResponse<String> handleValidationException(MethodArgumentNotValidException e) {
>         String message = e.getBindingResult().getFieldError().getDefaultMessage();
>         return ApiResponse.error(VALIDATION_ERROR, message);
>     }
>
>     // ❌ Business logic error (AppException)
>     @ExceptionHandler(AppException.class)
>     public ApiResponse<String> handleAppException(AppException e) {
>         return ApiResponse.error(e.getErrorCode());
>     }
>
>     // ❌ Unexpected error
>     @ExceptionHandler(Exception.class)
>     public ApiResponse<String> handleException(Exception e) {
>         log.error(\"Unexpected error\", e);
>         return ApiResponse.error(UNCATEGORIZED_EXCEPTION);
>     }
> }
> ```
>
> **Ưu điểm:**
>
> - Controller code sạch, chỉ có logic
> - Tất cả lỗi format chuẩn
> - Dễ bảo trì, thêm exception type mới"

#### Câu 6: "@Transactional trong register API - khi nào commit/rollback?"

**Trả lời:**

> "@Transactional đảm bảo atomicity - hoặc tất cả thành công, hoặc tất cả fail.
>
> **Khi commit:**
>
> - Tất cả database operations thành công
> - Method kết thúc bình thường (không exception)
>
> **Khi rollback:**
>
> - Bất kỳ database operation fail
> - Ném exception (checked hoặc unchecked)
> - Tất cả INSERT/UPDATE từ đầu được undo
>
> **Ví dụ:**
>
> ```java
> @Transactional
> public RegisterResponse register(RegisterRequest request) {
>     // Step 1: Check email exists
>     if (userRepository.existsByEmail(...)) {
>         throw new AppException(...);  // ← Rollback, ko lưu gì
>     }
>
>     // Step 2: Get role
>     Role role = roleRepository.findByName(...).orElseThrow(...);
>
>     // Step 3: Create user
>     User user = new User(...);
>     userRepository.save(user);  // ← Commit nếu không có exception ở dưới
>
>     return toResponse(user);
> }
> ```
>
> **Mà không @Transactional:**
>
> - Step 2, 3 có thể save partial data
> - Khó recover khi có lỗi"

#### Câu 7: "RegisterRequest có `@Valid` - điều gì sẽ xảy ra nếu quên @Valid?"

**Trả lời:**

> "Nếu quên `@Valid` trước `@RequestBody`:
>
> ```java
> // ❌ Quên @Valid
> @PostMapping(\"/register\")
> public ApiResponse<RegisterResponse> register(@RequestBody RegisterRequest request) {
>     // request có thể chứa null, blank fields
>     // Không có validation tự động
> }
> ```
>
> **Hậu quả:**
>
> - Email null → userRepository.existsByEmail(null) → Database error
> - Password blank → passwordEncoder.encode(\"\") → Lưu hash của string rỗng
> - Frontend validate không, backend không validate → Rác dữ liệu vào DB
>
> **Nếu có @Valid:**
>
> ```java
> // ✅ Có @Valid
> @PostMapping(\"/register\")
> public ApiResponse<RegisterResponse> register(
>     @Valid @RequestBody RegisterRequest request
> ) {
>     // Spring tự động validate theo annotation
>     // Nếu sai → MethodArgumentNotValidException → GlobalExceptionHandler
> }
> ```
>
> **Best practice:** Luôn thêm `@Valid` khi nhận DTO từ client."

#### Câu 8: "Service là một class, sao Spring có thể autowire được?"

**Trả lời:**

> "Vì AuthService có `@Service` annotation:
>
> ```java
> @Service
> @RequiredArgsConstructor
> public class AuthServiceImpl implements AuthService {
>     private final UserRepository userRepository;
>     private final RoleRepository roleRepository;
>     private final PasswordEncoder passwordEncoder;
> }
> ```
>
> **Cách hoạt động (Dependency Injection):**
>
> 1. Spring scan class có `@Service`, `@Controller`, `@Repository`, etc.
> 2. Spring tạo bean cho những class đó
> 3. Khi constructor có `@RequiredArgsConstructor`:
>    - Lombok tự động tạo constructor với các field `final`
>    - Spring inject beans vào constructor
> 4. Controller inject AuthService:
>
> ```java
> @RestController
> @RequiredArgsConstructor
> public class AuthController {
>     private final AuthService authService;  // Spring inject vào đây
> }
> ```
>
> **Lợi ích:**
>
> - Loose coupling (Controller không cần `new AuthServiceImpl()`)
> - Dễ test (mock AuthService)
> - Spring manage lifecycle của beans"

#### Câu 9: "Tại sao lại dùng interface AuthService thay vì trực tiếp dùng AuthServiceImpl?"

**Trả lời:**

> "**Lý do dùng interface:**
>
> 1. **Loose coupling**: Controller phụ thuộc vào interface, không phụ thuộc implementation
>
> ```java
> // ✅ Tốt - phụ thuộc interface
> @Autowired
> private AuthService authService;  // Có thể swap AuthServiceImpl bằng class khác
>
> // ❌ Tighter - phụ thuộc implementation
> @Autowired
> private AuthServiceImpl authService;  // Khó swap
> ```
>
> 2. **Dễ test**: Mock interface cho unit test
>
> ```java
> @Test
> void testRegister() {
>     AuthService mockService = mock(AuthService.class);  // ← Mock interface
>     mockService.register(...).thenReturn(...);
> }
> ```
>
> 3. **Refactor**: Có thể tạo multiple implementation (vd: AuthServiceImpl, AuthServiceWithLDAPImpl)
> 4. **Future-proof**: Nếu cần thêm behavior (logging, caching), dùng Proxy pattern với interface"

#### Câu 10: "ErrorCode là enum - tại sao không dùng String message trực tiếp?"

**Trả lời:**

> "Enum ErrorCode tập trung lỗi và giúp chuẩn hóa:
>
> ```java
> public enum ErrorCode {
>     EMAIL_ALREADY_EXISTS(2001, HttpStatus.CONFLICT, \"Email đã tồn tại\"),
>     PASSWORD_CONFIRM_NOT_MATCH(2010, HttpStatus.BAD_REQUEST, \"Mật khẩu xác nhận không khớp\"),
>     ROLE_NOT_FOUND(3002, HttpStatus.INTERNAL_SERVER_ERROR, \"Không tìm thấy role\"),
> }
> ```
>
> **Lợi ích:**
>
> 1. **Chuẩn hóa**: Mỗi error có code, message, HTTP status duy nhất
> 2. **Frontend có thể parse code**: Hiển thị khác nhau theo error code, không phải parse message string
> 3. **I18n (Internationalization)**: Code không thay đổi, chỉ message dịch
> 4. **Tránh typo**: IDE autocomplete `ErrorCode.EMAIL_ALREADY_EXISTS`, không phải type string \"EMAIL_ALREADY_EXISTS\"
> 5. **Centralize**: Tất cả error definitions ở một nơi, dễ bảo trì
>
> **Ví dụ API response:**
>
> ```json
> {
>     \"success\": false,
>     \"code\": 2001,
>     \"message\": \"Email đã tồn tại\",
>     \"data\": null
> }
> ```
>
> → Frontend biết code 2001 = email conflict, có thể highlight ô email field"

## Mạch 4: JWT Authentication & System Security (Bảo mật Hệ thống)

### 1. Kiến trúc Bảo mật Tổng thể (Security Architecture)

Trong module này, chúng ta xây dựng hệ thống bảo mật theo mô hình **Stateless JWT Authentication**. Luồng đi của dữ liệu không phụ thuộc vào Server Session, mà dựa vào 2 loại Token:

- **Access Token (Ngắn hạn - 15 phút):** Đóng vai trò như "thẻ ra vào", dùng để chứng minh danh tính khi gọi các Protected API. Không lưu ở Database.
- **Refresh Token (Dài hạn - 7 ngày):** Đóng vai trò như "chìa khóa chính", dùng để cấp lại Access Token mới khi thẻ cũ hết hạn. Được lưu ở Database bảng `refresh_tokens` để phục vụ cơ chế **Revocation** (Thu hồi quyền lực khẩn cấp).

### 2. Các Bài Toán Thực Tế (Scenario-based Interview)

#### Câu 1: "Luồng xử lý khi người dùng Login diễn ra như thế nào ở tầng Backend? Tại sao phải dùng BCrypt?"

**Trả lời:**

> "Khi nhận Request Login, Backend sẽ đi qua 4 bước:
>
> 1. **Định danh (Identification):** Truy vấn Database tìm `User` theo `email`. Nếu không thấy -> Bắn lỗi `AUTH_001` (Sai email/mật khẩu).
> 2. **Xác thực (Authentication):** Sử dụng `PasswordEncoder.matches(rawPassword, hashedPassword)` để đối chiếu. BCrypt sử dụng thuật toán băm một chiều (One-way hash) kết hợp với `Salt` ngẫu nhiên. Nhờ Salt, cùng 1 mật khẩu `123456` nhưng 2 user sẽ có 2 chuỗi Hash hoàn toàn khác nhau, chống lại kiểu tấn công Rainbow Table.
> 3. **Kiểm tra trạng thái (Status Check):** Đảm bảo `User.getStatus() == ACTIVE`. Nếu tài khoản bị khóa -> Từ chối cấp Token.
> 4. **Cấp phát (Issuance):** Sử dụng `JwtUtil` để mã hóa (Sign) Access Token chứa payload (id, email, roles). Đồng thời tạo Refresh Token lưu xuống DB, sau đó trả cả 2 về cho Client thông qua `LoginResponse` DTO. Không bao giờ trả `User Entity` để tránh rò rỉ `passwordHash`."

#### Câu 2: "Tại sao không gia hạn thẳng Access Token mà phải sinh ra Refresh Token? Có phải làm phức tạp hóa hệ thống không?"

**Trả lời:**

> "Đó là sự đánh đổi giữa **Bảo mật** và **Trải nghiệm người dùng (UX)**:
>
> - Nếu Access Token sống quá lâu (VD: 1 tháng): Nếu Hacker lấy cắp được Access Token, chúng có toàn quyền phá hoại hệ thống trong suốt 1 tháng. Vì Token này Stateless (không lưu ở Server) nên Server không thể thu hồi (Revoke) nó ngay lập tức.
> - Nếu Access Token sống quá ngắn (VD: 15 phút): Hệ thống rất an toàn, nhưng UX cực kỳ tệ vì user cứ 15 phút lại bị văng ra yêu cầu nhập lại mật khẩu.
> - **Giải pháp:** Ta sinh ra Refresh Token (sống 7 ngày, lưu ở DB). Khi Access Token 15 phút hết hạn, Client âm thầm mang Refresh Token lên Server để xin Access Token mới. Do Refresh Token nằm ở DB, Server có quyền kiểm tra xem user này có bị khóa tài khoản chưa, hoặc Token này có bị thu hồi (`revoked = true`) hay không trước khi cấp Access Token mới."

#### Câu 3: "Làm thế nào để hệ thống thực hiện chức năng Logout khi Access Token là Stateless (Server không quản lý)?"

**Trả lời:**

> "Vì Access Token không được lưu trong DB, Server không thể ép nó hết hạn ngay lập tức (trừ khi dùng cơ chế Blacklist Redis tốn kém). Giải pháp thông minh nhất trong kiến trúc JWT là **Revoke Refresh Token**:
>
> 1. Khi gọi API Logout, Client gửi kèm Refresh Token hiện tại.
> 2. Backend query DB tìm Token đó và set `revoked = true` hoặc xóa hẳn bản ghi.
> 3. Ở phía Client, Frontend sẽ xóa Access Token khỏi LocalStorage/Cookies.
> 4. **Bảo mật kép:** Nếu kẻ gian vẫn cầm Access Token cũ, chúng chỉ dùng được tối đa vài phút cho đến khi token này tự hết hạn. Khi chúng dùng Refresh Token cũ để xin Token mới, Server sẽ chặn đứng vì trạng thái đã là `revoked`. Đây gọi là kỹ thuật **Graceful Degradation** trong bảo mật."

#### Câu 4: "JwtAuthenticationFilter hoạt động như thế nào trong chuỗi Filter Chain của Spring Security?"

**Trả lời:**

> "Nó đóng vai trò là "Người gác cổng" (Gatekeeper) chạy trước khi request chạm tới Controller. Luồng thực thi:
>
> 1. Trích xuất Header `Authorization: Bearer <Token>`.
> 2. Gọi `JwtUtil.validateToken()` kiểm tra chữ ký (Signature), hạn sử dụng (Expiration).
> 3. Trích xuất `email` từ Payload.
> 4. Gọi `CustomUserDetailsService.loadUserByUsername()` truy xuất Database để tạo đối tượng `CustomUserDetails` (mang theo Role/Authority mới nhất của User).
> 5. Khởi tạo `UsernamePasswordAuthenticationToken` và bơm (Inject) vào `SecurityContextHolder`.
>    Nhờ đó, tại bất kỳ dòng code nào trong Controller/Service, em đều có thể gọi `SecurityContextHolder.getContext().getAuthentication()` để biết ai đang thao tác."

#### Câu 5: "Nếu hệ thống có hàng triệu lượt truy cập, việc Filter liên tục query Database ở bước 4 có làm nghẽn cổ chai (Bottleneck) không?"

**Trả lời:**

> "Đúng, đây là tử huyệt của Stateless JWT nếu implement không khéo. Việc query DB ở mỗi request sẽ triệt tiêu ưu điểm Stateless của JWT.
>
> - **Tối ưu cấp 1 (Stateless thuần):** Lưu thẳng `roles` và `userId` vào trong Payload của JWT. Ở Filter, thay vì gọi DB, ta parse trực tiếp các trường này từ JWT để tạo `UserDetails` giả lập và đưa vào Context.
> - **Nhược điểm của Cấp 1:** Nếu Admin tước quyền của User (từ ADMIN xuống STUDENT), Token cũ vẫn chứa Payload là ADMIN cho đến khi hết hạn.
> - **Tối ưu cấp 2 (Hybrid với Redis):** Cache lại đối tượng `UserDetails` vào Redis với TTL bằng thời hạn của Access Token. Khi phân quyền thay đổi, ta xóa Cache. Filter sẽ đọc từ Redis (1-2ms) thay vì gọi SQL Database, vừa đảm bảo tốc độ cao, vừa đảm bảo tính Consistency của dữ liệu quyền hạn."

#### Câu 6: "Phân biệt HTTP 401 Unauthorized và HTTP 403 Forbidden. Trình bày cách bắt lỗi chúng trong Spring Security."

**Trả lời:**

> - **HTTP 401 (Unauthorized):** Lỗi danh tính. Xảy ra khi Request không có Token, Token hết hạn, hoặc Token giả mạo. Server thông báo: "Tôi không biết bạn là ai".
> - **HTTP 403 (Forbidden):** Lỗi thẩm quyền. Xảy ra khi Request có Token hợp lệ, Server biết user là ai, nhưng user đó KHÔNG ĐỦ QUYỀN (VD: Student cố truy cập API của Admin). Server thông báo: "Tôi biết bạn là ai, nhưng bạn không được phép vào đây".
> - **Cách xử lý:** Em implement 2 interface: `AuthenticationEntryPoint` để bắt lỗi 401, và `AccessDeniedHandler` để bắt lỗi 403. Thay vì trả về HTML Whitelabel báo lỗi mặc định, em cấu hình chúng trả về chuẩn `ApiResponse` JSON để Frontend dễ dàng xử lý (Ví dụ: văng ra trang Login nếu gặp 401, hiển thị Toast cảnh báo nếu gặp 403).

#### Câu 7: "Giải thích cơ chế hoạt động của Annotation @PreAuthorize("hasRole('ADMIN')")?"

**Trả lời:**

> "Nó hoạt động dựa trên cơ chế **AOP (Aspect-Oriented Programming)** và **Dynamic Proxy** của Spring:
> Khi khởi động, Spring tạo ra một lớp Proxy bọc lấy Controller thật. Khi Request đi vào, Proxy sẽ chặn (Intercept) lại trước.
>
> 1. Nó đọc SpEL (Spring Expression Language) `"hasRole('ADMIN')"`.
> 2. Nó móc vào `SecurityContextHolder` lấy ra list `GrantedAuthority` của User.
> 3. Mặc định `hasRole` sẽ tự động nối chuỗi `ROLE_` thành `ROLE_ADMIN` để so sánh với tập Authority.
> 4. Nếu khớp, Proxy cho phép Request chạy tiếp vào hàm thật. Nếu trượt, Proxy ném ra `AccessDeniedException` ngay lập tức để `GlobalExceptionHandler` hoặc `AccessDeniedHandler` xử lý thành mã lỗi HTTP 403."

#### Câu 8: "Vì sao không nên dùng Check-Then-Act cho việc phân quyền bằng code cứng trong Service?"

**Trả lời:**

> "Ví dụ code cứng trong Service: `if (!user.getRole().equals("ADMIN")) throw Exception;`
> Việc này vi phạm nguyên tắc **Separation of Concerns (SoC)**. Business Logic (tính toán, xử lý dữ liệu) bị trói buộc với Security Logic. Khi có yêu cầu thay đổi phân quyền (VD: thêm Role TEACHER cũng được phép), ta phải bới tung các class Service lên để sửa IF-ELSE, dễ gây lỗi hồi quy. Bằng cách dùng Spring Security (`SecurityConfig` hoặc `@PreAuthorize`), ta tách bạch tầng Security ra thành một tấm khiên (Shield) độc lập bảo vệ vòng ngoài, giúp code Service sạch sẽ và chuyên tâm vào nghiệp vụ lõi."

## Course/Lesson Database Foundation

### 1. Tóm tắt ngắn gọn

Task thiết kế cấu trúc Database cho tính năng Khóa học và Bài học bằng JPA/Hibernate. Cấu hình các quan hệ `@OneToMany`, `@ManyToOne`, sử dụng Enum và xử lý các lỗi thường gặp của Lombok khi mapping database.

### 2. Kiến thức phỏng vấn liên quan

Spring Data JPA, Hibernate Mapping, Lombok limitations, Database Constraints, Cascade, Orphan Removal.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Sự khác biệt giữa `@OneToMany` và `@ManyToOne` trong JPA là gì?

Trả lời:

- `@ManyToOne`: Nhiều entity hiện tại thuộc về 1 entity khác (Ví dụ: Nhiều Lesson thuộc về 1 Course). Đây thường là bên giữ khóa ngoại (Foreign Key).
- `@OneToMany`: 1 entity hiện tại chứa nhiều entity khác. Thường đi kèm với thuộc tính `mappedBy` để chỉ định quan hệ 2 chiều (Bidirectional) và không tạo thêm bảng trung gian.

#### Câu 2: Trong JPA, `cascade = CascadeType.ALL` có ý nghĩa gì?

Trả lời:
Nó thiết lập tính lan truyền các thao tác (Persist, Merge, Remove, Refresh, Detach) từ Entity cha sang Entity con. Ví dụ: Khi lưu 1 Course có chứa danh sách Sections, Hibernate sẽ tự động lưu luôn các Sections đó mà không cần gọi `sectionRepository.save()`.

#### Câu 3: Thuộc tính `orphanRemoval = true` khác gì với `CascadeType.REMOVE`?

Trả lời:

- `CascadeType.REMOVE`: Khi xóa entity cha, entity con bị xóa theo.
- `orphanRemoval = true`: Bao gồm cả `CascadeType.REMOVE`, NHƯNG có thêm tính năng: Nếu ta chỉ gỡ 1 entity con ra khỏi collection của entity cha (không xóa entity cha), Hibernate sẽ tự động xóa entity con đó dưới database vì nó đã trở thành "trẻ mồ côi".

#### Câu 4: Tại sao phải dùng `@ToString.Exclude` khi cấu hình quan hệ 2 chiều kết hợp với Lombok?

Trả lời:
Khi Lombok sinh ra hàm `toString()`, nó sẽ gọi `toString()` của các thuộc tính. Entity cha gọi Entity con, Entity con lại gọi lại Entity cha (do mapping 2 chiều), dẫn đến vòng lặp vô hạn (Infinite Recursion) và gây lỗi `StackOverflowError`. Việc exclude sẽ chặn vòng lặp này.

#### Câu 5: Làm sao để lưu Enum vào database dưới dạng chữ (String) thay vì số (Integer)?

Trả lời:
Dùng annotation `@Enumerated(EnumType.STRING)` đặt trên thuộc tính Enum. Nếu không khai báo, mặc định Hibernate sẽ lưu dưới dạng số (ORDINAL), rất dễ gây lỗi sai lệch dữ liệu nếu sau này ta đổi thứ tự các hằng số trong class Enum.

#### Câu 6: Làm thế nào để tạo 1 ràng buộc Unique (Unique Constraint) dựa trên 2 cột trở lên trong JPA?

Trả lời:
Sử dụng annotation `@Table(uniqueConstraints = { @UniqueConstraint(columnNames = {"col1", "col2"}) })` ở đầu class Entity. Ví dụ: Ràng buộc slug của bài học không được trùng trong cùng một khóa học.

#### Câu 7: `FetchType.LAZY` và `FetchType.EAGER` khác nhau như thế nào? Bạn thường dùng cái nào ở `@ManyToOne`?

Trả lời:

- `EAGER`: Tự động join và lấy dữ liệu của bảng liên kết ngay lập tức.
- `LAZY`: Chỉ truy vấn dữ liệu của bảng liên kết khi ta thực sự gọi hàm `get()` đến nó.
  Mặc định `@ManyToOne` là `EAGER`. Trong thực tế, nên đổi tất cả thành `LAZY` để tránh lỗi N+1 Query và tối ưu hiệu suất, chỉ fetch khi cần.

## Admin Course CRUD API

### 1. Tóm tắt ngắn gọn

Xây dựng hệ thống chức năng quản trị khóa học (CRUD) phân quyền đa cấp bậc (Admin/Teacher), bọc dữ liệu chuẩn hóa RESTful API, ứng dụng giải pháp chống N+1 Query trong JPA và áp dụng mô hình cô lập dữ liệu người dùng (Data Isolation).

### 2. Kiến thức phỏng vấn liên quan

Spring Security Context, JPA Fetching (`@EntityGraph`), Business Validation, Data Isolation Layer, Soft Delete vs Hard Delete.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Làm thế nào để bạn lấy được thông tin của User đang đăng nhập hiện tại trong Spring Boot?

Trả lời:
Ta có thể lấy thông tin User thông qua `SecurityContextHolder.getContext().getAuthentication()`. Từ đối tượng `Authentication` này, tùy vào cách cấu hình Custom UserDetails, ta có thể cast phần `getPrincipal()` về class User mong muốn để trích xuất `id` hoặc `username`.

#### Câu 2: Lỗi N+1 Query trong JPA/Hibernate là gì và bạn giải quyết nó như thế nào trong task này?

Trả lời:
Lỗi xảy ra khi ta truy vấn 1 danh sách gồm N phần tử thuộc thực thể Cha, nhưng cấu hình JPA nạp dữ liệu thực thể Liên kết (Con) là `LAZY`. Khi lặp qua danh sách để lấy thông tin thực thể Con, Hibernate sẽ kích hoạt thêm N câu lệnh SELECT riêng lẻ nữa (tổng cộng 1 + N câu lệnh). Trong task này, em xử lý bằng cách dùng annotation `@EntityGraph(attributePaths = {"teacher"})` trên phương thức của Repository để ép Hibernate thực hiện `LEFT JOIN` lấy luôn thông tin Teacher chỉ trong 1 câu lệnh SQL duy nhất.

#### Câu 3: Bạn hiểu như thế nào là "Data Isolation" (Cô lập dữ liệu) trong tầng nghiệp vụ của một hệ thống có nhiều Teacher?

Trả lời:
Data Isolation đảm bảo tài khoản Teacher A không thể vô tình hay cố ý sửa đổi hoặc xóa khóa học thuộc về quyền sở hữu của Teacher B thông qua việc thay đổi ID trên URL. Tại lớp Service, trước khi thực hiện logic chỉnh sửa/xóa, hệ thống bắt buộc phải truy vấn thực thể lên, so sánh `teacher_id` của thực thể đó với `id` của User đang đăng nhập. Nếu không trùng khớp (và user không phải Admin), hệ thống lập tức ném ra lỗi `ForbiddenException` (403).

#### Câu 4: Tại sao trong API xóa khóa học, bạn lại chọn Soft Delete (chuyển trạng thái sang ARCHIVED) thay vì Hard Delete (xóa bản ghi khỏi DB)?

Trả lời:
Khóa học là một thực thể trung tâm (Aggregate Root). Nếu dùng Hard Delete, khi khóa học đó đã có học viên đăng ký hoặc có lịch sử thanh toán, việc xóa bản ghi sẽ làm gãy các ràng buộc khóa ngoại (Foreign Key Constraints) hoặc làm mất dữ liệu báo cáo tài chính. Soft Delete giúp ẩn khóa học khỏi giao diện tìm kiếm của học viên nhưng giữ nguyên dữ liệu lịch sử hệ thống.

#### Câu 5: Sự khác biệt giữa việc đặt điều kiện kiểm tra dữ liệu bằng Annotation (như `@NotBlank`, `@Size`) trong DTO với việc kiểm tra bằng câu lệnh `if-else` trong Service là gì?

Trả lời:

- Dùng Annotation giúp tận dụng thư viện `Jakarta Validation`, kiểm tra dữ liệu ngay tại cửa ngõ Controller (tầng Web), ngăn chặn dữ liệu rác đi sâu vào tầng nghiệp vụ (Service), giúp code gọn gàng, dễ đọc.
- Kiểm tra bằng `if-else` trong Service thường dùng cho các logic nghiệp vụ phức tạp cần tương tác với Database (ví dụ: check trùng email, trùng slug).

#### Câu 6: Làm thế nào để bạn tự động tạo ra một chuỗi Slug (URL-friendly) từ tiêu đề tiếng Việt một cách chính xác?

Trả lời:
Em xây dựng một class tiện ích `SlugUtils`. Class này sử dụng kỹ thuật loại bỏ toàn bộ dấu tiếng Việt (bằng thư viện Normalizer hoặc Regex thay thế ký tự), chuyển toàn bộ chuỗi về chữ thường, loại bỏ các ký tự đặc biệt và thay thế khoảng trắng bằng dấu gạch ngang `-`.

#### Câu 7: Annotation `@PreAuthorize` hoạt động như thế nào trong Spring Security?

Trả lời:
`@PreAuthorize` hoạt động dựa trên cơ chế Spring AOP (Aspect-Oriented Programming). Khi một request gọi vào một hàm Controller có gắn annotation này, một Spring Proxy sẽ can thiệp trước khi hàm thực sự chạy. Nó sẽ thực thi biểu thức SpEL (Spring Expression Language) bên trong annotation (ví dụ: `hasRole('ADMIN')`) để kiểm tra quyền của danh sách `Authorities` trong SecurityContext. Nếu không thỏa mãn, nó chặn cuộc gọi và ném ra `AccessDeniedException`.

## Admin Section CRUD API

### 1. Tóm tắt ngắn gọn

Thiết kế và phát triển các API quản lý cấu trúc cây thư mục (Chương học) thuộc Khóa học, áp dụng kỹ thuật tính toán chỉ số sắp xếp tự động (Auto-increment Ordering), và xây dựng bộ quy tắc kiểm soát ràng buộc thực thể nghiệp vụ (Domain Constraint Rules).

### 2. Kiến thức phỏng vấn liên quan

Ràng buộc dữ liệu ở tầng ứng dụng (Application-level Constraint Validation), Quản lý thứ tự thực thể (Ordering Logic), Phân tích rủi ro Cascade Delete.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Tại sao ở API PUT và DELETE chương học, bạn không yêu cầu truyền `courseId` trên URL, nhưng API POST và GET danh sách thì lại cần?

Trả lời:
Đây là quy chuẩn thiết kế RESTful API dựa trên tính định danh của tài nguyên.

- Khi tạo mới (`POST`) hoặc lấy danh sách (`GET`), thực thể Chương học chưa tồn tại hoặc cần lọc theo phạm vi, do đó ta cần `{courseId}` để xác định nó thuộc về Khóa học nào.
- Khi cập nhật (`PUT`) hoặc xóa (`DELETE`), bản thân ID của Chương học (`{id}`) đã là duy nhất toàn hệ thống (Unique Primary Key). Từ ID này, hệ thống hoàn toàn có thể tự truy vấn ra Khóa học cha liên kết. Việc bắt truyền thêm `courseId` trên URL lúc này là dư thừa và làm tăng rủi ro không đồng nhất dữ liệu nếu Client truyền nhầm ID khóa học khác.

#### Câu 2: Giả sử hệ thống có lượng truy vấn đồng thời (Concurrency) rất cao khi tạo Section, việc dùng câu lệnh tìm `MAX(sort_order)` trong Java Service có thể gặp lỗi gì và cách giải quyết triệt để là gì?

Trả lời:
Nếu hai request tạo mới Section cho cùng một khóa học diễn ra cùng một mili-giây, cả hai câu lệnh SELECT `MAX(sort_order)` có thể trả về cùng một giá trị cũ, dẫn đến việc cả hai Section mới đều có cùng một chỉ số `sortOrder` sau khi cộng 1 (Hiện tượng Race Condition).

- Trong phạm vi MVP hiện tại của dự án LMS, tần suất tạo chương của một giáo viên là rất thấp nên logic này an toàn.
- Để giải quyết triệt để nếu hệ thống mở rộng, ta có thể áp dụng cơ chế **Pessimistic Locking** (Khóa bi quan) bằng `@Lock(LockModeType.PESSIMISTIC_WRITE)` khi select Max, hoặc đẩy logic tự tăng này xuống tầng Database xử lý bằng Trigger/Stored Procedure kết hợp Unique Constraint nhóm `(course_id, sort_order)`.

#### Câu 3: Khác biệt giữa việc đặt khóa ngoại `ON DELETE CASCADE` trong Database với việc viết code Java kiểm tra bài học trước khi xóa Section là gì?

Trả lời:

- `ON DELETE CASCADE` ở DB sẽ tự động quét sạch toàn bộ các Bài học, tài liệu liên quan nằm trong Section đó ngay khi Section bị xóa. Tiện lợi nhưng cực kỳ nguy hiểm nếu người dùng bấm nhầm, làm mất dữ liệu diện rộng và không thể cứu vãn.
- Viết code Java chủ động kiểm tra dữ liệu con trước giúp ta thực thi một **Quy tắc nghiệp vụ an toàn (Safety Business Rule)**. Hệ thống có cơ hội chặn lại, phản hồi lý do chính xác cho người dùng bằng thông báo lỗi trực quan (`SECTION_002`), giúp bảo vệ an toàn toàn vẹn dữ liệu cho hệ thống.

## Admin Lesson CRUD API & Multi-level Data Isolation

### 1. Tóm tắt ngắn gọn

Xây dựng lớp API CRUD quản lý thực thể lá (Bài học - Lesson) cuối cây quan hệ, giải quyết bài toán chống tấn công IDOR bằng kỹ thuật lội ngược dòng quan hệ thực thể xác minh quyền hạn sở hữu (Multi-level Data Ownership Verification) và tối ưu hóa hiệu năng truy vấn liên kết sâu.

### 2. Kiến thức phỏng vấn liên quan

Tấn công IDOR (Insecure Direct Object References), 3-Level Data Isolation Traversal, JPA Lazy Loading Optimization, Slug Scope Management.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Tấn công IDOR là gì? Và bạn đã phòng chống nó như thế nào trong bài toán tạo Bài học thuộc một Chương học?

Trả lời:
IDOR xảy ra khi một hệ thống cung cấp quyền truy cập trực tiếp vào các đối tượng dựa trên ID do người dùng cung cấp, nhưng thiếu bước kiểm tra xem người dùng đó có thực sự sở hữu đối tượng đó hay không.
Trong bài toán tạo Bài học, nếu chỉ kiểm tra xem Chương học (`sectionId`) có tồn tại hay không thì chưa đủ. Kẻ tấn công mang role `TEACHER` có thể lấy một `sectionId` của một giáo viên khác và gửi request tạo bài học vào đó. Em đã phòng chống bằng cách từ `sectionId` truyền lên, lội ngược dòng tìm ra `Course`, lấy ra `teacher_id` của khóa học đó và so sánh đối chiếu trực tiếp với ID của Giáo viên đang đăng nhập hệ thống trong `SecurityContextHolder`. Nếu không trùng, hệ thống lập tức ném lỗi 403 Forbidden.

#### Câu 2: Khi thực hiện logic kiểm tra lội ngược dòng `Lesson -> Section -> Course`, nếu không cẩn thận bạn sẽ làm sụt giảm hiệu năng hệ thống như thế nào? Cách bạn tối ưu là gì?

Trả lời:
Nếu sử dụng cơ chế nạp dữ liệu mặc định là `LAZY`, câu lệnh `sectionRepository.findById(id)` chỉ lấy dữ liệu bảng Section. Khi ta gọi `section.getCourse()`, Hibernate sẽ chạy thêm câu lệnh SELECT thứ 2 để lấy Course. Tiếp tục gọi `course.getTeacher()`, Hibernate lại chạy câu lệnh SELECT thứ 3. Việc này gây ra tình trạng lãng phí tài nguyên mạng và connection.
Em đã tối ưu bằng cách khai báo một phương thức custom có gắn `@EntityGraph(attributePaths = {"course", "course.teacher"})` trong Repository. Khi gọi hàm kiểm tra, Hibernate sẽ sinh duy nhất 1 câu lệnh SQL `LEFT OUTER JOIN` gom cả 3 bảng lại để xử lý, đưa số lượng câu lệnh truy vấn từ 3 về 1.

#### Câu 3: Trường `slug` của bài học có cần phải là duy nhất (Unique) trên toàn bộ Database hệ thống hay không? Tại sao?

Trả lời:
Không nhất thiết phải unique toàn bộ Database, mà chỉ cần unique trong **phạm vi của một Khóa học (Course Scope)**. Bởi vì cấu trúc URL hiển thị phía Học viên thường có dạng: `/courses/{course-slug}/sections/{section-id}/lessons/{lesson-slug}`. Việc ép unique toàn hệ thống sẽ gây khó khăn cho giáo viên khi đặt tên các bài học phổ thông (ví dụ: Bài học "Giới thiệu", "Bài tập 1"). Do đó, câu lệnh kiểm tra trùng slug trong Repository cần truyền kèm cả mã nhận diện khóa học để quét chính xác phạm vi.

## Student Course Public API & Data Masking

### 1. Tóm tắt ngắn gọn

Xây dựng API công khai cho phép người dùng khách (Guest) và học viên (Student) xem thông tin khóa học/bài học, kết hợp kỹ thuật Data Masking (che giấu dữ liệu) ở tầng Service để bảo vệ nội dung trả phí và tối ưu truy vấn nạp dữ liệu đa collection của Hibernate.

### 2. Kiến thức phỏng vấn liên quan

Spring Security `permitAll`, Data Masking (Bảo vệ dữ liệu nhạy cảm), Hibernate `MultipleBagFetchException`, Cartesian Product trong SQL, `Set` vs `List` trong JPA OneToMany, `@EntityGraph` optimization.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Làm sao để một API trong Spring Boot có thể truy cập public mà không cần token xác thực, đồng thời tránh xung đột với các API yêu cầu xác thực?

Trả lời:
Trong class `SecurityConfig`, ta định nghĩa luồng cho phép truy cập công khai bằng `requestMatchers`. Điểm mấu chốt là **thứ tự cấu hình**: Các rules cụ thể và public phải được đặt lên trước rule tổng quát chặn mọi request.
Ví dụ trong dự án: `.requestMatchers(HttpMethod.GET, "/api/v1/courses", "/api/v1/courses/**").permitAll()` được đặt trước `.anyRequest().authenticated()`. Spring Security xử lý filter chain theo thứ tự từ trên xuống, nếu khớp rule trên cùng, nó sẽ bỏ qua các rule bên dưới.

#### Câu 2: Trong API trả về danh sách bài học (`CourseDetailPublicRes`) cho người chưa mua khóa, làm sao bạn bảo vệ được link video (videoUrl) khỏi việc bị lộ qua payload API?

Trả lời:
Em áp dụng kỹ thuật **Data Masking** trực tiếp tại tầng Service trước khi trả DTO về Controller.
Trong `CoursePublicServiceImpl`, khi duyệt qua danh sách Bài học (Lesson) của một Khóa học (Course):

- Code sẽ kiểm tra cờ `isPreview`: `if (Boolean.TRUE.equals(lesson.getIsPreview()))`
- Nếu là bài học học thử (preview = true): DTO sẽ chứa đầy đủ `content` và `videoUrl`.
- Nếu không phải bài học thử: Code chủ động gán `lessonRes.setContent(null);` và `lessonRes.setVideoUrl(null);`.
  Cách tiếp cận này đảm bảo dữ liệu nhạy cảm không bao giờ rời khỏi server. Ngay cả khi người dùng dùng Postman hay DevTools F12 chặn bắt API response, họ cũng chỉ nhận được giá trị `null`, loại bỏ hoàn toàn khả năng bị trích xuất nội dung trái phép.

#### Câu 3: Bạn đã bao giờ gặp lỗi `MultipleBagFetchException` trong Hibernate chưa? Nguyên nhân cốt lõi là gì?

Trả lời:
Em đã xử lý lỗi này trong dự án. Nó xảy ra khi ta cố gắng dùng `FetchType.EAGER` hoặc `@EntityGraph` để nạp cùng lúc hai hoặc nhiều tập hợp (collection) kiểu `java.util.List` từ các quan hệ `@OneToMany`.
Nguyên nhân cốt lõi: Hibernate sử dụng khái niệm `Bag` cho `List` (một collection không có thứ tự và cho phép phần tử trùng lặp). Khi query nhiều `Bag` cùng lúc, SQL engine dưới DB sẽ sinh ra một **Cartesian Product (Tích Đề-các)** khổng lồ (VD: 1 Course x 10 Sections x 5 Lessons = 50 dòng kết quả chứa rất nhiều dữ liệu lặp). Khi map ngược kết quả SQL về lại Java Object, Hibernate không có cách nào an toàn để lọc chính xác các phần tử trùng lặp vào các `List` khác nhau mà không làm sai lệch dữ liệu, do đó nó chủ động ném ra `MultipleBagFetchException` để ép lập trình viên cấu trúc lại.

#### Câu 4: Trong dự án này, bạn khắc phục `MultipleBagFetchException` như thế nào?

Trả lời:
Em giải quyết bằng cách thay đổi kiểu dữ liệu collection trong Entity từ `java.util.List` sang `java.util.Set`, cụ thể là sử dụng `java.util.LinkedHashSet`.

- **Vì sao dùng Set?** `Set` có đặc tính toán học là không cho phép các phần tử trùng lặp. Khi dùng `Set`, Hibernate tự tin biết cách loại bỏ các dòng bị lặp từ kết quả Cartesian Product (bằng cách gọi `.equals()` và `.hashCode()` của Entity).
- **Vì sao dùng LinkedHashSet?** Nếu chỉ dùng `HashSet`, thứ tự các Section hay Lesson trả ra sẽ bị lộn xộn, hiển thị sai lên UI. `LinkedHashSet` vừa thỏa mãn điều kiện của `Set`, vừa bảo toàn được thứ tự chèn (insertion order), kết hợp với field `sortOrder` giúp data hiển thị đúng thứ tự bài học một cách hoàn hảo.

## Free Course Enrollment & Anti-Race Condition

### 1. Tóm tắt ngắn gọn

Triển khai API Ghi danh khóa học miễn phí, áp dụng thiết kế Fail-Fast để bảo vệ Database và thiết lập cấu trúc Composite Unique Key để triệt tiêu hoàn toàn rủi ro Race Condition trong môi trường đồng thời (concurrent environment).

### 2. Kiến thức phỏng vấn liên quan

Race Condition, Check-Then-Act flaw, Database Constraints, Composite Unique Key, Fail-Fast Principle, HTTP 409 Conflict.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Nguyên tắc "Fail-Fast" được thể hiện như thế nào trong hàm `enrollFreeCourse` của `CourseEnrollmentServiceImpl`?

Trả lời:
Nguyên tắc Fail-Fast ưu tiên việc kiểm tra (validate) điều kiện và ném lỗi (throw Exception) sớm nhất có thể để giải phóng luồng xử lý và tránh các bước truy xuất tốn kém.
Trong hàm `enrollFreeCourse`:

1. Đầu tiên, em kiểm tra logic nghiệp vụ thuần túy: Khóa học có ở trạng thái `PUBLISHED` không? Có phải là khóa `FREE` không? Việc kiểm tra này dùng dữ liệu ngay trên object `course` đã fetch trên RAM.
2. Nếu vi phạm, hệ thống ném `AppException` ngay lập tức mà không đi tiếp.
3. Chỉ khi qua các rào cản trên (chi phí rẻ), hệ thống mới gọi Database (chi phí đắt) để kiểm tra xem User đã ghi danh chưa (`existsByUserIdAndCourseId`).
   Thiết kế này giúp chặn đứng các request không hợp lệ từ sớm, tránh hao phí connection DB.

#### Câu 2: Giả sử một người dùng cố tình click nút "Ghi danh" 100 lần trong 1 giây bằng tool tự động, làm sao hệ thống của bạn đảm bảo không tạo ra 100 bản ghi Ghi danh trùng lặp?

Trả lời:
Đây là bài toán **Race Condition** kinh điển dạng _Check-Then-Act_. Nếu chỉ dùng câu lệnh `if (!existsByUserIdAndCourseId)` trong Java, khi 100 request đến cùng lúc, tất cả có thể đều lọt qua lệnh `if` do chưa có bản ghi nào kịp được insert.
Để giải quyết triệt để 100% ở tầng hệ thống, em áp dụng bảo vệ kép ở tầng Database (Data Integrity). Trên Entity `CourseEnrollment`, em định nghĩa:
`@Table(uniqueConstraints = { @UniqueConstraint(columnNames = {"user_id", "course_id"}) })`
Cấu hình này tạo ra một Composite Unique Index dưới DB. Dù Java có lọt bao nhiêu luồng đi chăng nữa, Database cũng chỉ insert thành công duy nhất luồng đầu tiên. Các luồng sau khi gọi lệnh `save()` sẽ bị DB văng ra lỗi `DataIntegrityViolationException`. Ở mức UI, chỉ một lần Ghi danh được ghi nhận thực sự.

#### Câu 3: Tại sao trong API tạo Ghi danh hoặc cập nhật tiến độ, bạn không nhận `userId` từ Frontend truyền lên?

Trả lời:
Truyền `userId` từ Frontend lên (qua Body, Params hoặc URL) là một lỗ hổng bảo mật nghiêm trọng thuộc loại IDOR (Insecure Direct Object References). Một hacker có thể sửa `userId = 5` thành `userId = 1` để đăng ký khóa học, thao tác dữ liệu hoặc xem tiến độ thay cho tài khoản Admin/tài khoản khác.
Trong dự án này, em lấy định danh một cách an toàn thông qua JWT. `SecurityContextHolder.getContext().getAuthentication().getName()` trả về email trích xuất từ ruột của Token đã được filter xác thực. JWT đã bị mã hóa chữ ký (Signature), nên Frontend không thể giả mạo.

## Student Lesson Learning, Upsert & Anti-Downgrade Algorithm

### 1. Tóm tắt ngắn gọn

Triển khai module Học tập (Learning), xây dựng rào chắn nội dung bảo mật dựa trên kết quả Ghi danh, kết hợp mô hình cập nhật tiến độ (Progress) an toàn dùng nguyên lý Upsert và Anti-Downgrade logic.

### 2. Kiến thức phỏng vấn liên quan

Single Responsibility Principle (SRP) trong thiết kế Service, Upsert Pattern, Thuật toán High-water mark (Anti-downgrade), Authorization verification vs Authentication.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Sự khác biệt giữa việc lấy danh sách bài học qua `CoursePublicService` và việc lấy chi tiết bài học qua `LearningService` là gì?

Trả lời:

- `CoursePublicService` là API công khai phục vụ mục đích "Trưng bày" (Showcase). Nó trả về khung sườn của khóa học, danh sách tên bài học nhưng **ẩn (masking)** các nội dung nhạy cảm của các bài học không cho học thử.
- `LearningService` là API bảo mật (yêu cầu role STUDENT) phục vụ mục đích "Học thực tế". Trong service này, khi lấy chi tiết bài học (`getLessonDetail`), em triển khai một rào chắn logic ngặt nghèo: Nếu bài học không phải `isPreview`, em bắt buộc query vào `CourseEnrollmentRepository` để kiểm tra User hiện tại có sở hữu khóa học này không. Nếu không, lập tức ném lỗi `FORBIDDEN_ACCESS`.

#### Câu 2: Thuật toán "Upsert" là gì và bạn ứng dụng nó vào tính năng Lưu Tiến Độ (`updateProgress`) như thế nào?

Trả lời:
Upsert là thao tác gộp giữa Update và Insert (Cập nhật nếu đã có, Thêm mới nếu chưa có).
Trong Spring Data JPA, em hiện thực Upsert bằng cách:

1. Dùng hàm `findByUserIdAndLessonId()` để tìm kiếm bản ghi `LessonProgress`.
2. Dùng `.orElse()` để khởi tạo một Object `LessonProgress` hoàn toàn mới (thuộc tính percent = 0) nếu không tìm thấy.
3. Thay đổi các thuộc tính trên Object đó (percent mới, trạng thái hoàn thành).
4. Gọi `repository.save()`. Nếu là Object lấy từ DB, JPA tự hiểu là UPDATE. Nếu là Object mới do `.orElse()` sinh ra, JPA hiểu là INSERT.

#### Câu 3: Khi học viên đang học video tới 80%, sau đó họ tua lùi lại mức 20% và API cập nhật tiến độ tự động bắn lên server. Làm sao để tiến độ tổng của họ không bị sụt giảm từ 80% về 20%?

Trả lời:
Em sử dụng thuật toán **Anti-Downgrade** (hay còn gọi là High-water mark - giữ lại mức nước cao nhất).
Trong `LearningServiceImpl`, trước khi gán giá trị phần trăm mới, em đặt một lệnh kiểm tra:
`if (req.getWatchedPercent() != null && req.getWatchedPercent() > progress.getWatchedPercent())`
Chỉ khi giá trị Client gửi lên thực sự **lớn hơn** giá trị cao nhất đã được lưu trong DB, em mới gọi lệnh `setWatchedPercent()`. Điều này đảm bảo dữ liệu tiến độ của học viên chỉ có thể tăng lên hoặc đứng im, không bao giờ bị ghi lùi (downgrade) dù họ có tua lại để xem.

## System Security & Data Isolation (Phân lập dữ liệu)

### 1. Tóm tắt ngắn gọn

Triển khai cơ chế phân lập dữ liệu (Data Isolation) để phân quyền thao tác cho từng giảng viên (Teacher) đối với hệ thống, đảm bảo Giảng viên A không thể chỉnh sửa khóa học của Giảng viên B.

### 2. Kiến thức phỏng vấn liên quan

Data Isolation, Role-Based Access Control (RBAC), Authentication Context, IDOR prevention.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Làm sao để đảm bảo Giảng viên A (Teacher A) không thể xóa Bài học của Giảng viên B (Teacher B)?

Trả lời:
Trong `LessonAdminServiceImpl`, tất cả các hàm CRUD (Create, Update, Delete) đều gọi qua một hàm kiểm tra chung là `checkDataIsolation(Course course)`.
Hàm này lấy thông tin User hiện tại từ `SecurityContextHolder`. Nếu User mang role `TEACHER` (không phải ADMIN), hàm sẽ đối chiếu email của User hiện tại với `email` của người tạo khóa học (`course.getTeacher().getEmail()`).
Nếu hai email không khớp, hệ thống chủ động ném ngoại lệ `DATA_ISOLATION_FORBIDDEN`. Cách thiết kế này tạo ra một rào chắn kiên cố, hoàn toàn chống lại lỗ hổng IDOR, khi mà một giảng viên có thể cố tình gọi API xóa với một `id` bài học không thuộc quyền sở hữu của mình.

## Student Dashboard, Data Aggregation & Anti-IDOR

### 1. Tóm tắt ngắn gọn

Triển khai API tổng hợp dữ liệu (Data Aggregation) cho màn hình Student Dashboard, loại bỏ hoàn toàn ID người dùng khỏi Endpoint để ngăn chặn lỗ hổng IDOR.

### 2. Kiến thức phỏng vấn liên quan

BFF (Backend For Frontend), Data Aggregation, IDOR (Insecure Direct Object Reference), JWT Security Context.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Tại sao màn hình Dashboard nên dùng 1 API tổng hợp trả về toàn bộ dữ liệu thay vì Frontend tự gọi 3-4 API lẻ rồi tự ghép lại?

Trả lời:
Đây là việc áp dụng mô hình BFF (Backend For Frontend) / Data Aggregation. Việc gom dữ liệu ở Backend mang lại 3 lợi ích:

1. Giảm thiểu số lượng HTTP Request từ Client lên Server (tránh tình trạng Waterfall requests).
2. Backend có thể query trực tiếp vào Database, JOIN các bảng ở mức độ hệ thống nội bộ với tốc độ cực nhanh, thay vì truyền dữ liệu qua lại trên đường truyền mạng Internet.
3. Đồng nhất logic tính toán cho mọi nền tảng Client (Web, Android, iOS).

#### Câu 2: Lỗ hổng IDOR là gì và bạn phòng chống nó như thế nào trong các API lấy thông tin cá nhân?

Trả lời:
IDOR (Insecure Direct Object Reference) là lỗ hổng xảy ra khi hệ thống cho phép truy cập dữ liệu thông qua ID truyền trên URL hoặc Body (ví dụ: `/api/users/5/courses`) mà không kiểm tra quyền. Hacker có thể đổi số `5` thành `6` để xem trộm dữ liệu người khác.
Để phòng chống, em thiết kế endpoint là `/api/users/me/courses`. Chữ `me` mang ý nghĩa là user hiện tại. Backend sẽ lấy Token JWT từ Header, giải mã để lấy `userId` trực tiếp từ `SecurityContextHolder`. Do Token đã được mã hóa bằng Secret Key của Server, hacker không thể tự tạo hay sửa đổi Token để giả mạo người khác.

## Frontend Foundation (Vue 3, Vite, Axios, Pinia, Router)

### 1. Tóm tắt ngắn gọn

Thiết lập nền tảng frontend cho dự án: cấu trúc thư mục, route, store, API client và môi trường phát triển.

### 2. Kiến thức phỏng vấn liên quan

Vue 3, Vite, SPA routing, Pinia, Axios interceptor, environment variables.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao nên dùng Pinia thay cho Vuex trong Vue 3?

Trả lời:
Pinia nhẹ hơn, dễ dùng hơn với Composition API, và cú pháp đơn giản hơn. Nó cũng tích hợp tốt với TypeScript và giúp state management rõ ràng hơn.

#### Câu 2: Axios interceptor dùng để làm gì?

Trả lời:
Interceptor dùng để gắn access token vào request, bắt lỗi 401, và xử lý refresh/logout ở một nơi tập trung, tránh lặp code ở từng API call.

#### Câu 3: Tại sao cần dùng environment variables cho URL API?

Trả lời:
Để dễ đổi giữa môi trường dev và production, tránh hard-code URL, và giảm rủi ro khi deploy.

## Vue 3 Foundation, Vite Proxy & Axios Interceptors

### 1. Tóm tắt ngắn gọn
Khởi tạo dự án Vue 3 với Vite, thiết lập Pinia để quản lý State, cấu hình Router với các Layout đa tầng và cấu hình Axios Interceptors để tự động chèn token và xử lý luồng refresh token tĩnh (silent refresh).

### 2. Kiến thức phỏng vấn liên quan
CORS, Vite Proxy, Axios Interceptors, JWT Handling in Frontend, Vue Router Navigation Guards.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Tại sao bạn lại cấu hình Proxy trong Vite thay vì cấu hình CORS trên Backend Spring Boot ở môi trường Development?
Trả lời:
Cấu hình CORS trên Backend đôi khi dẫn đến rủi ro bảo mật nếu vô tình đẩy cấu hình `allowedOrigins("*")` lên production. Việc sử dụng Vite Proxy giúp trình duyệt hiểu rằng Frontend và Backend đang chạy trên cùng một domain (localhost), từ đó "đánh lừa" trình duyệt và vượt qua lỗi CORS một cách an toàn mà không cần thay đổi bất kỳ code nào ở Backend.

#### Câu 2: Trong Frontend, bạn xử lý luồng cấp lại Token (Refresh Token) như thế nào để người dùng không bị văng ra trang Login khi đang thao tác?
Trả lời:
Em sử dụng Axios Interceptor (hàm chặn request/response). Tại `response interceptor`, nếu Backend trả về mã lỗi 401 (Unauthorized), em sẽ:
1. Đóng băng request hiện tại.
2. Gọi ngầm API `/api/auth/refresh` bằng Refresh Token lưu trong LocalStorage/Cookies.
3. Nếu lấy được Access Token mới, em cập nhật vào Pinia Store, thay thế header cũ và thực hiện lại (retry) request vừa bị đóng băng. 
Luồng này diễn ra hoàn toàn tĩnh (silent), người dùng sẽ không hề hay biết Token của họ vừa được làm mới.

## Frontend Authentication & Navigation Guards

### 1. Tóm tắt ngắn gọn
Xây dựng giao diện Đăng nhập/Đăng ký sử dụng Vue 3, thực hiện validate form ở phía Client, tích hợp RESTful API với Axios và bảo vệ các route nội bộ bằng Vue Router Guards.

### 2. Kiến thức phỏng vấn liên quan
Client-side Validation vs Server-side Validation, Vue Router Navigation Guards, JWT Storage (LocalStorage vs HttpOnly Cookies), XSS (Cross-Site Scripting).

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Tại sao phải làm Validation ở Frontend (Client-side) trong khi Backend đã validate rất chặt chẽ rồi?
Trả lời: 
Làm validation ở Client-side chủ yếu để tối ưu hóa Trải nghiệm người dùng (UX) và tiết kiệm tài nguyên Server. Khi validate ở Frontend, người dùng nhận được phản hồi ngay lập tức (ví dụ: sai định dạng email, mật khẩu quá ngắn) mà không cần chờ dữ liệu gửi qua mạng. Việc này giúp giảm thiểu các request rác không hợp lệ (Bad Request) bắn lên Server, giúp hệ thống hoạt động hiệu quả hơn. Tuy nhiên, Client-side validation có thể bị bypass (vượt qua), nên Server-side validation vẫn là lớp bảo mật bắt buộc cuối cùng.

#### Câu 2: Navigation Guards trong Vue Router hoạt động như thế nào để bảo vệ ứng dụng?
Trả lời:
Navigation Guards giống như các trạm kiểm soát (checkpoints) trước khi ứng dụng chuyển từ trang này sang trang khác. Em sử dụng `beforeEach` guard để kiểm tra xem một route có yêu cầu xác thực (`requiresAuth`) hay không. Nếu có, guard sẽ kiểm tra xem Token đã tồn tại trong Pinia Store (hoặc LocalStorage) chưa. Nếu chưa có Token, hệ thống sẽ chặn hành động điều hướng và dùng lệnh `router.push()` để đẩy người dùng về trang `/login`. Nó cũng giúp ngăn người dùng đã login truy cập lại vào trang Đăng nhập bằng cách đẩy thẳng họ vào Dashboard.

## Tối ưu thời gian tải trang với Promise.all & Quản lý trạng thái UI

### 1. Tóm tắt ngắn gọn
Tích hợp API thống kê và danh sách khóa học vào Student Dashboard, sử dụng `Promise.all` để fetch dữ liệu song song và quản lý chi tiết các trạng thái hiển thị (Loading, Empty, Data, Error).

### 2. Kiến thức phỏng vấn liên quan
Concurrent API Fetching, Skeleton Loading UI, Vue Component Lifecycle (`onMounted`), Empty States.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Khi trang Dashboard cần gọi 2 API riêng biệt (lấy tiến độ học và lấy danh sách khóa học), bạn sẽ gọi chúng như thế nào để tối ưu hiệu năng?
Trả lời:
Em sử dụng `Promise.all()` để gọi cả 2 API song song thay vì gọi tuần tự (dùng `await` liên tiếp). Nếu API 1 mất 1s, API 2 mất 1.5s, việc gọi tuần tự sẽ tốn tổng cộng 2.5s. Với `Promise.all`, tổng thời gian chờ chỉ bằng thời gian của request lâu nhất là 1.5s. Điều này giúp tối ưu đáng kể tốc độ render lần đầu (First Paint) cho ứng dụng SPA.

#### Câu 2: Trải nghiệm người dùng (UX) sẽ bị ảnh hưởng thế nào nếu ta không xử lý trạng thái Loading và Empty State khi fetch data?
Trả lời:
Nếu không có Loading State, khi mạng chậm, màn hình sẽ trắng tinh hoặc hiển thị vỡ layout trong vài giây khiến người dùng tưởng web bị lỗi. Skeleton Loading hoặc Spinner giúp thông báo trực quan rằng hệ thống đang xử lý.
Nếu không có Empty State (khi mảng dữ liệu rỗng), UI sẽ hiển thị một khoảng trống khó hiểu. Việc có Empty State (ví dụ: "Bạn chưa có khóa học nào, hãy khám phá ngay") đóng vai trò điều hướng và giữ chân người dùng (Call-to-Action) rất hiệu quả.

## Admin Dashboard UI & API Integration

### 1. Tóm tắt ngắn gọn

Xây dựng màn hình Admin Dashboard bằng Vue 3, tách layout admin riêng, bảo vệ route bằng role `ADMIN`/`SUPER_ADMIN`, gọi dữ liệu qua `admin.service.js` và tạm dùng mock data khi backend dashboard API chưa có thật.

### 2. Kiến thức phỏng vấn liên quan

Vue Router Guard, Role-Based Access Control, Pinia auth store, service layer trong frontend, loading/error/empty state, mock API, dashboard data aggregation.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vue Router Guard dùng để làm gì trong task Admin Dashboard?
Trả lời:
Router guard dùng để kiểm tra trước khi chuyển trang. Với `/admin/dashboard`, guard kiểm tra user đã đăng nhập chưa và có role `ADMIN` hoặc `SUPER_ADMIN` không. Nếu không đạt điều kiện thì điều hướng sang trang phù hợp.

#### Câu 2: Vì sao không nên chỉ dựa vào frontend route guard để bảo mật API admin?
Trả lời:
Vì frontend có thể bị bypass bằng Postman, DevTools hoặc gọi API trực tiếp. Route guard chỉ cải thiện trải nghiệm người dùng; backend vẫn phải dùng Spring Security như `@PreAuthorize` hoặc rule `/api/v1/admin/**` để chặn thật.

#### Câu 3: Tại sao role trong frontend nên xử lý như một mảng thay vì một chuỗi?
Trả lời:
Một user có thể có nhiều quyền, ví dụ `["ADMIN", "CONTENT_EDITOR"]`. Dùng mảng và kiểm tra bằng `includes()` giúp hệ thống linh hoạt hơn và tránh lỗi khi backend trả nhiều role.

#### Câu 4: Tại sao nên tách `admin.service.js` thay vì gọi Axios trực tiếp trong `AdminDashboardPage.vue`?
Trả lời:
Tách service giúp page chỉ tập trung render UI và quản lý state. Logic gọi API nằm riêng nên dễ tái sử dụng, dễ sửa endpoint, dễ mock data và dễ test hơn.

#### Câu 5: Mock data trong frontend có lợi ích gì khi backend chưa xong?
Trả lời:
Mock data giúp frontend vẫn hoàn thiện layout, component và trạng thái hiển thị mà không bị chờ backend. Tuy nhiên mock chỉ là tạm thời, sau đó phải có task backend để thay bằng API thật.

#### Câu 6: Loading, error và empty state khác nhau như thế nào?
Trả lời:
Loading hiển thị khi đang gọi API. Error hiển thị khi API lỗi hoặc user không có quyền. Empty state hiển thị khi gọi API thành công nhưng dữ liệu rỗng, ví dụ chưa có user mới hoặc khóa học mới.

#### Câu 7: Admin Dashboard thường nên dùng một API tổng hợp hay nhiều API nhỏ?
Trả lời:
Nên dùng một API tổng hợp cho màn dashboard, ví dụ `GET /api/v1/admin/dashboard`, vì frontend chỉ cần một request để lấy các chỉ số và danh sách mới nhất. Backend sẽ chịu trách nhiệm query nhiều bảng và đóng gói thành DTO.

#### Câu 8: Khi đăng nhập xong, frontend nên điều hướng theo role như thế nào?
Trả lời:
Sau khi login thành công và lấy profile user, frontend đọc `user.roles`. Nếu có `ADMIN` hoặc `SUPER_ADMIN` thì chuyển đến `/admin/dashboard`; nếu là `STUDENT` thì chuyển đến `/student/dashboard`.

## Backend Admin Dashboard API

### 1. Tóm tắt ngắn gọn

Triển khai API `GET /api/v1/admin/dashboard` trong Spring Boot để trả dữ liệu tổng quan cho admin, gồm các chỉ số count và danh sách user/course mới gần đây. API dùng DTO response, service layer riêng và phân quyền bằng `@PreAuthorize`.

### 2. Kiến thức phỏng vấn liên quan

Spring Boot REST API, Controller-Service-Repository, DTO response, Spring Security method-level authorization, Spring Data JPA derived query, `@EntityGraph`, dashboard data aggregation.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao API dashboard nên trả DTO thay vì trả Entity trực tiếp?
Trả lời:
DTO giúp kiểm soát field trả về, tránh lộ dữ liệu nhạy cảm như `passwordHash`, đồng thời giúp response ổn định hơn nếu Entity thay đổi.

#### Câu 2: Controller trong task này nên làm gì và không nên làm gì?
Trả lời:
Controller chỉ nhận request, kiểm tra quyền qua annotation và trả `ApiResponse`. Logic count, query recent data và map DTO phải nằm ở Service.

#### Câu 3: `@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")` dùng để làm gì?
Trả lời:
Annotation này yêu cầu user hiện tại phải có role `ADMIN` hoặc `SUPER_ADMIN` mới được gọi API. Nếu không có quyền, Spring Security sẽ trả 403.

#### Câu 4: Spring Data JPA method `findTop5ByOrderByCreatedAtDesc()` hoạt động như thế nào?
Trả lời:
Spring Data JPA đọc tên method để tự sinh query: lấy tối đa 5 bản ghi và sắp xếp theo `createdAt` giảm dần.

#### Câu 5: `@EntityGraph(attributePaths = {"roles"})` có tác dụng gì khi lấy recent users?
Trả lời:
Nó yêu cầu JPA fetch sẵn quan hệ `roles` cùng user. Nhờ vậy khi map DTO không bị lazy loading bất ngờ và giảm nguy cơ N+1 query.

#### Câu 6: Dashboard API là dạng Data Aggregation như thế nào?
Trả lời:
Backend gom dữ liệu từ nhiều nguồn như user, course, lesson, enrollment rồi trả về một response duy nhất cho frontend. Frontend không cần gọi nhiều API nhỏ.

#### Câu 7: Khi user có nhiều role, tại sao cần xác định primary role?
Trả lời:
Dashboard chỉ cần hiển thị một role chính cho dễ đọc. Service chọn role theo thứ tự ưu tiên như `SUPER_ADMIN`, `ADMIN`, `TEACHER`, `CONTENT_EDITOR`, `STUDENT`.

#### Câu 8: Test bảo mật quan trọng nhất cho API admin dashboard là gì?
Trả lời:
Cần test 3 case: không có token thì 401, token `STUDENT` thì 403, token `ADMIN` hoặc `SUPER_ADMIN` thì gọi thành công.

## Backend Admin User Management API

### 1. Tóm tắt ngắn gọn

Triển khai nhóm API quản lý user cho admin bằng Spring Boot: danh sách user có phân trang/tìm kiếm/lọc, xem chi tiết user, khóa user và mở khóa user. API trả DTO an toàn, fetch roles hợp lý và được bảo vệ bằng `@PreAuthorize`.

### 2. Kiến thức phỏng vấn liên quan

Spring Boot REST API, DTO, Spring Security, `@PreAuthorize`, Spring Data JPA, JPQL, pagination, filtering, ManyToMany roles, account locking.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao API admin user không được trả trực tiếp Entity `User`?
Trả lời:
Vì Entity `User` có field nhạy cảm như `passwordHash`. Trả DTO giúp kiểm soát dữ liệu response và tránh lộ thông tin nội bộ.

#### Câu 2: Phân trang trong API danh sách user có tác dụng gì?
Trả lời:
Phân trang giúp server không trả quá nhiều user trong một lần gọi, giảm tải database, giảm dung lượng response và giúp frontend hiển thị bảng dữ liệu dễ hơn.

#### Câu 3: `Pageable` trong Spring Data JPA dùng để làm gì?
Trả lời:
`Pageable` chứa thông tin `page`, `size`, `sort`. Repository dùng nó để query đúng trang dữ liệu và trả về `Page<T>` có metadata như tổng số phần tử và tổng số trang.

#### Câu 4: Query `(:keyword IS NULL OR ... LIKE ...)` có ý nghĩa gì?
Trả lời:
Đây là cách viết filter động. Nếu `keyword` không truyền lên thì điều kiện đó được bỏ qua; nếu có keyword thì query lọc theo `fullName` hoặc `email`.

#### Câu 5: Vì sao lock user nên đổi status thành `LOCKED` thay vì xóa user?
Trả lời:
Đổi status giúp giữ lại dữ liệu lịch sử, enrollment, progress và audit. Xóa user có thể làm mất dữ liệu liên quan và gây lỗi quan hệ database.

#### Câu 6: Vì sao không cho admin tự khóa tài khoản của chính mình?
Trả lời:
Nếu admin tự khóa mình, họ có thể mất quyền truy cập hệ thống và cần can thiệp database để sửa. Đây là rule bảo vệ vận hành.

#### Câu 7: Vì sao không cho khóa tài khoản `SUPER_ADMIN` trong task này?
Trả lời:
`SUPER_ADMIN` là quyền cao nhất. Nếu admin thường khóa được `SUPER_ADMIN` thì hệ thống có rủi ro mất quyền quản trị cao nhất hoặc bị lạm quyền.

#### Câu 8: `@EntityGraph(attributePaths = {"roles"})` giúp gì khi list user?
Trả lời:
Nó fetch sẵn roles cùng user, giúp map DTO không phát sinh nhiều query nhỏ và giảm nguy cơ N+1 query.

#### Câu 9: Test security cơ bản cho API admin user gồm những case nào?
Trả lời:
Không có token phải bị 401, token `STUDENT` phải bị 403, token `ADMIN` hoặc `SUPER_ADMIN` mới gọi được API.

## Frontend Admin User Management UI & API Integration

### 1. Tóm tắt ngắn gọn

Xây dựng màn hình quản lý user cho admin bằng Vue 3, gồm route `/admin/users`, menu trong Admin Layout, API service, bảng dữ liệu, search/filter/pagination và thao tác khóa/mở khóa user.

### 2. Kiến thức phỏng vấn liên quan

Vue 3 Composition API, Vue Router nested route, API service layer, data table UI, pagination, filtering, loading/error/empty state, confirm action, role-based UI guard.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao nên đặt hàm gọi user API trong `admin.service.js`?
Trả lời:
Vì service gom logic gọi API ở một nơi. Page chỉ tập trung render UI và quản lý state, sau này đổi endpoint hoặc xử lý lỗi cũng dễ hơn.

#### Câu 2: Khi thay đổi filter, vì sao nên reset page về 0?
Trả lời:
Vì dữ liệu sau khi filter có thể ít trang hơn dữ liệu cũ. Nếu giữ page hiện tại, frontend có thể gọi tới một trang không còn dữ liệu.

#### Câu 3: Loading, error và empty state khác nhau thế nào trong bảng user?
Trả lời:
Loading là đang gọi API, error là gọi API thất bại, empty là gọi API thành công nhưng danh sách rỗng. Ba trạng thái này cần tách rõ để UX dễ hiểu.

#### Câu 4: Vì sao lock/unlock user cần confirm trước khi gọi API?
Trả lời:
Vì đây là thao tác ảnh hưởng trực tiếp đến quyền truy cập của user. Confirm giúp tránh admin bấm nhầm.

#### Câu 5: Vì sao frontend vẫn ẩn nút lock/unlock với `SUPER_ADMIN` dù backend đã chặn?
Trả lời:
Ẩn ở frontend giúp UX rõ ràng và tránh thao tác vô ích. Nhưng bảo mật thật vẫn phải nằm ở backend vì frontend có thể bị bypass.

#### Câu 6: Cập nhật row sau khi lock/unlock thành công có lợi ích gì?
Trả lời:
UI phản hồi nhanh hơn vì không cần reload toàn bộ danh sách. Với task này chỉ cần cập nhật `status` của row vừa thao tác.

#### Câu 7: Vì sao table admin cần `overflow-x: auto`?
Trả lời:
Bảng có nhiều cột nên trên màn hình nhỏ dễ tràn layout. `overflow-x: auto` giúp bảng cuộn ngang thay vì vỡ giao diện.

#### Câu 8: Nếu API trả 403 khi vào `/admin/users`, frontend nên làm gì?
Trả lời:
Frontend nên hiển thị thông báo không có quyền hoặc route guard chuyển hướng. Không nên để màn hình trắng hoặc báo lỗi chung chung.

## Backend Admin Course Publish/Hide API

### 1. Tóm tắt ngắn gọn

Hoàn thiện API đổi trạng thái khóa học cho admin/teacher: publish khóa học sang `PUBLISHED` và hide khóa học sang `HIDDEN`. API vẫn giữ phân quyền, data isolation cho teacher và chặn publish khóa học chưa có bài học.

### 2. Kiến thức phỏng vấn liên quan

REST API design, state transition, Spring Security, data isolation, transaction, DTO response, ErrorCode, course publishing workflow.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao publish/hide nên là endpoint riêng thay vì dùng update course chung?
Trả lời:
Vì publish/hide là hành động nghiệp vụ quan trọng. Endpoint riêng giúp backend kiểm soát rule rõ hơn, ví dụ không cho publish khóa học chưa có bài học.

#### Câu 2: Vì sao không cho publish khóa học chưa có bài học?
Trả lời:
Vì khóa học public cần có nội dung tối thiểu để học viên xem/học. Publish khóa rỗng sẽ làm trải nghiệm kém và dữ liệu public thiếu chất lượng.

#### Câu 3: `CourseStatus.PUBLISHED` và `CourseStatus.HIDDEN` khác nhau thế nào?
Trả lời:
`PUBLISHED` là khóa học được hiển thị public. `HIDDEN` là khóa học bị ẩn khỏi public nhưng vẫn giữ dữ liệu trong hệ thống.

#### Câu 4: Vì sao hide course tốt hơn delete trong trường hợp chỉ muốn ẩn khỏi public?
Trả lời:
Hide giữ lại dữ liệu khóa học, bài học, enrollment và lịch sử. Delete/archived có thể ảnh hưởng dữ liệu liên quan.

#### Câu 5: Data isolation cho Teacher trong API publish/hide hoạt động ra sao?
Trả lời:
Service gọi `checkTeacherPermission(course)`. Nếu user là teacher và không phải chủ khóa học, backend ném lỗi `DATA_ISOLATION_FORBIDDEN`.

#### Câu 6: Vì sao API vẫn trả `CourseRes` sau khi publish/hide?
Trả lời:
Frontend cần dữ liệu mới nhất, đặc biệt là `status`, để cập nhật UI ngay sau thao tác mà không phải gọi lại detail.

#### Câu 7: `@Transactional` có vai trò gì trong publish/hide?
Trả lời:
Nó đảm bảo thao tác tìm course, kiểm tra quyền, đổi status và save được xử lý trong một transaction nhất quán.

#### Câu 8: ErrorCode riêng `COURSE_CANNOT_PUBLISH_EMPTY` có lợi ích gì?
Trả lời:
Nó giúp phân biệt lỗi nghiệp vụ với lỗi hệ thống, frontend có thể hiển thị thông báo rõ ràng như "Không thể xuất bản khóa học chưa có bài học nào".

## Frontend Admin Course Management UI & API Integration

### 1. Tóm tắt ngắn gọn

Xây dựng màn hình quản lý khóa học cho admin bằng Vue 3: route `/admin/courses`, menu trong Admin Layout, bảng course có pagination, trạng thái khóa học và các action publish/hide/delete. Phần form create/update được để placeholder và tách sang task riêng.

### 2. Kiến thức phỏng vấn liên quan

Vue 3 Composition API, API service layer, table pagination, backend Page response mapping, state badge, confirm action, optimistic row update, feature scoping.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao frontend phải map `Page<CourseRes>` khác với `PageResponse` custom?
Trả lời:
Vì backend trả Spring `Page` nên dữ liệu nằm trong `result.content`, còn metadata nằm ở `result.number`, `result.totalPages`, `result.totalElements`. Nếu map sai, bảng hoặc pagination sẽ không hiển thị đúng.

#### Câu 2: Vì sao status của course nên hiển thị bằng badge?
Trả lời:
Badge giúp admin scan trạng thái nhanh hơn, ví dụ `PUBLISHED`, `DRAFT`, `HIDDEN`, `ARCHIVED` có màu khác nhau nên dễ phân biệt khi nhìn bảng.

#### Câu 3: Vì sao publish/hide/delete cần confirm?
Trả lời:
Đây là các thao tác ảnh hưởng đến trạng thái public hoặc khả năng quản lý course. Confirm giúp giảm rủi ro admin bấm nhầm.

#### Câu 4: Vì sao create/update course nên tách sang task riêng?
Trả lời:
Form course có nhiều field như title, slug, mô tả, level, type, price, thumbnail. Nếu nhồi chung với task list/action thì task quá lớn, khó test và dễ sinh lỗi.

#### Câu 5: Vì sao nên cập nhật status của row sau khi publish/hide thành công?
Trả lời:
Frontend phản hồi nhanh hơn và không cần reload cả bảng. Vì backend đã trả `CourseRes` mới, UI có thể tin vào `status` mới đó.

#### Câu 6: Khi publish course thất bại vì chưa có bài học, frontend nên hiển thị gì?
Trả lời:
Frontend nên hiển thị message từ backend, ví dụ "Không thể xuất bản khóa học chưa có bài học nào", để admin biết cần thêm lesson trước.

#### Câu 7: Vì sao service layer nên có đủ hàm `getCourses`, `publishCourse`, `hideCourse`, `deleteCourse`?
Trả lời:
Service layer giúp gom API admin course ở một nơi, page không cần biết chi tiết endpoint và code dễ bảo trì hơn.

#### Câu 8: Placeholder "Đang phát triển" có chấp nhận được không?
Trả lời:
Có, nếu task hiện tại chủ động giới hạn phạm vi và task kế tiếp đã được tạo rõ ràng để hoàn thiện form thật. Điều quan trọng là không để người dùng hiểu nhầm chức năng đã xong.

## Frontend Admin Course Create/Update Form Module

### 1. Tóm tắt ngắn gọn

Hoàn thiện form modal tạo/sửa khóa học trong Vue 3. Form dùng chung cho create và update, validate dữ liệu cơ bản, gọi `AdminService.createCourse()` hoặc `AdminService.updateCourse()` và reload danh sách sau khi lưu thành công.

### 2. Kiến thức phỏng vấn liên quan

Vue 3 reusable component, props/emits, form validation, DTO payload mapping, create/update mode, API error handling, enum synchronization.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao nên tách `CourseFormModal.vue` thay vì viết form trực tiếp trong page?
Trả lời:
Tách component giúp page gọn hơn, form dễ tái sử dụng cho cả create và update, và dễ bảo trì khi field khóa học tăng lên.

#### Câu 2: Form create và update khác nhau ở điểm nào?
Trả lời:
Create dùng `CourseCreateReq` và không gửi `status` vì backend mặc định `DRAFT`. Update dùng `CourseUpdateReq` và phải gửi thêm `status`.

#### Câu 3: Vì sao frontend vẫn cần validate dù backend đã validate?
Trả lời:
Frontend validate giúp người dùng thấy lỗi nhanh hơn và giảm request sai lên server. Nhưng backend validation vẫn là lớp kiểm tra bắt buộc vì frontend có thể bị bypass.

#### Câu 4: Vì sao khi chọn course type `FREE` lại set price về 0?
Trả lời:
Vì khóa học miễn phí không nên có giá. Set giá về 0 giúp dữ liệu nhất quán và tránh admin nhập nhầm.

#### Câu 5: `props` và `emit` được dùng thế nào trong form modal?
Trả lời:
`props.editingCourse` cho biết form đang ở create hay update mode. `emit('saved')` báo cho page cha đóng modal và reload danh sách sau khi lưu thành công.

#### Câu 6: Vì sao cần đồng bộ enum frontend với backend?
Trả lời:
Nếu frontend gửi enum không tồn tại trong backend, API sẽ lỗi 400. Vì vậy option như `level`, `courseType`, `status` phải khớp enum Java.

#### Câu 7: Khi API trả lỗi slug trùng, frontend nên xử lý ra sao?
Trả lời:
Frontend nên lấy message backend qua helper như `getApiErrorMessage` và hiển thị inline trong form, để admin biết cần đổi slug.

#### Câu 8: Vì sao sau khi create/update thành công nên reload danh sách course?
Trả lời:
Reload giúp table đồng bộ với dữ liệu backend mới nhất, bao gồm id mới, status mặc định, teacherName và các field backend tự xử lý.

## Frontend Admin Course Structure Management UI & API Integration

### 1. Tóm tắt ngắn gọn

Xây dựng màn hình quản lý cấu trúc khóa học trong Vue 3, gồm nested route `/admin/courses/:id/structure`, danh sách chương học, lazy-load bài học, form tạo/sửa section, form tạo/sửa lesson và action xóa có confirm.

### 2. Kiến thức phỏng vấn liên quan

Vue Router dynamic params, nested admin page, lazy loading child data, parent-child data structure, reusable form modal, section/lesson CRUD, UI state management.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao route cấu trúc khóa học dùng `/admin/courses/:id/structure`?
Trả lời:
Vì màn structure luôn thuộc một course cụ thể. `:id` giúp frontend biết cần gọi API lấy section/lesson của course nào.

#### Câu 2: Lazy-load lessons khi mở section có lợi ích gì?
Trả lời:
Nó giảm số request lúc vào trang. Nếu course có nhiều section, frontend không cần tải toàn bộ lessons ngay từ đầu.

#### Câu 3: Vì sao section và lesson nên có form modal riêng?
Trả lời:
Field của section và lesson khác nhau. Tách modal riêng giúp code dễ đọc, dễ validate và dễ bảo trì.

#### Câu 4: Khi xóa section đang có lesson, frontend nên xử lý thế nào?
Trả lời:
Frontend cần confirm trước, gọi API delete section, nếu backend chặn thì hiển thị message rõ ràng để admin biết cần xóa lesson trước.

#### Câu 5: Vì sao task này chưa làm drag/drop reorder?
Trả lời:
Drag/drop làm task phức tạp hơn và cần rule cập nhật sort order hàng loạt. MVP có thể dùng input `sortOrder` thủ công trước.

#### Câu 6: Vì sao chưa làm upload file/video/audio trong lesson?
Trả lời:
Backend hiện mới hỗ trợ `videoUrl` và content cơ bản trong task này. Upload file cần API storage/resource riêng nên nên tách task sau.

#### Câu 7: Vì sao cần lấy course detail trước khi hiển thị structure?
Trả lời:
Để hiển thị tên khóa học và xác nhận course tồn tại. Nếu course id sai, frontend có thể báo 404 rõ ràng.

#### Câu 8: Sau khi lưu lesson thành công, vì sao chỉ reload lessons của section đó?
Trả lời:
Vì chỉ dữ liệu trong một section thay đổi. Reload riêng section giúp UI nhẹ hơn so với tải lại toàn bộ page.

## Backend Public Course List Search & Filter API

### 1. Tóm tắt ngắn gọn

Hoàn thiện API public `GET /api/v1/courses` để chỉ trả khóa học `PUBLISHED`, hỗ trợ phân trang, search keyword theo title/shortDescription, filter theo level và filter theo course type.

### 2. Kiến thức phỏng vấn liên quan

Spring Boot REST API, query params, enum parsing, dynamic filtering, JPQL, public data protection, pagination, DTO mapping.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao public course API phải luôn lọc `PUBLISHED`?
Trả lời:
Vì khóa học `DRAFT`, `HIDDEN`, `ARCHIVED` không dành cho người dùng public. Backend phải chặn ở query để tránh lộ dữ liệu chưa xuất bản.

#### Câu 2: Vì sao query param `level` và `courseType` cần parse sang enum?
Trả lời:
Backend lưu và xử lý bằng enum Java. Parse enum giúp đảm bảo input hợp lệ và query chính xác theo kiểu dữ liệu.

#### Câu 3: Nếu user truyền `level=INVALID`, backend nên xử lý thế nào?
Trả lời:
Backend nên trả lỗi 400 bằng `AppException(ErrorCode.INVALID_REQUEST)` hoặc validation error rõ ràng, không để lỗi 500.

#### Câu 4: Dynamic filtering trong API này hoạt động ra sao?
Trả lời:
Nếu param null hoặc rỗng thì bỏ qua điều kiện đó. Nếu có `keyword`, `level`, `courseType` thì query áp dụng các filter tương ứng.

#### Câu 5: Vì sao search keyword dùng `LOWER(...) LIKE LOWER(...)`?
Trả lời:
Cách này giúp tìm kiếm không phân biệt chữ hoa/thường, phù hợp cho search đơn giản trong MVP.

#### Câu 6: Vì sao vẫn dùng DTO `CoursePublicRes` thay vì trả Entity `Course`?
Trả lời:
DTO giúp chỉ trả field cần hiển thị public và tránh lộ dữ liệu nội bộ hoặc quan hệ Entity không cần thiết.

#### Câu 7: `@EntityGraph(attributePaths = {"teacher"})` có lợi ích gì trong list course?
Trả lời:
Nó fetch sẵn teacher để service map `teacherName` và `teacherAvatarUrl`, giảm nguy cơ N+1 query.

#### Câu 8: Vì sao nên hoàn thiện backend filter trước khi làm frontend CourseListPage?
Trả lời:
Frontend cần API ổn định để search/filter thật. Nếu backend chưa đủ filter, frontend sẽ phải mock hoặc lọc tạm trên client, dễ sai với dữ liệu phân trang.

## Frontend Public Course List Page & API Integration

### 1. Tóm tắt ngắn gọn

Xây dựng màn `/courses` bằng Vue 3 để hiển thị danh sách khóa học public từ API thật, có search keyword, filter level, filter course type, pagination và các trạng thái loading/error/empty.

### 2. Kiến thức phỏng vấn liên quan

Vue 3 Composition API, Vue Router, Axios service layer, API response mapping, Spring Page response, UI state management, enum synchronization, pagination.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao nên tạo `course.service.js` thay vì gọi Axios trực tiếp trong page?
Trả lời:
Service layer gom API course ở một nơi, giúp page gọn hơn, dễ tái sử dụng và dễ đổi endpoint nếu backend thay đổi.

#### Câu 2: Spring Page response cần map như thế nào ở frontend?
Trả lời:
Danh sách nằm trong `result.content`, còn metadata phân trang nằm trong `result.number`, `result.totalPages`, `result.totalElements` và `result.size`.

#### Câu 3: Vì sao khi đổi filter cần reset page về 0?
Trả lời:
Vì filter mới có thể có ít dữ liệu hơn. Nếu giữ page cũ, frontend có thể gọi tới trang vượt quá `totalPages` và hiển thị rỗng sai.

#### Câu 4: Vì sao frontend không nên gửi option `ALL_LEVELS` nếu backend không có enum này?
Trả lời:
Backend parse query param sang enum. Giá trị không tồn tại sẽ gây lỗi 400, nên "Tất cả" nên gửi chuỗi rỗng hoặc không gửi param.

#### Câu 5: Loading, error, empty state khác nhau thế nào?
Trả lời:
Loading là đang chờ API, error là API lỗi, empty là API thành công nhưng không có dữ liệu. Ba trạng thái này cần tách riêng để UI phản hồi đúng.

#### Câu 6: Vì sao CourseListPage không nên dùng mock data cố định?
Trả lời:
Task này là API integration. Dùng API thật giúp kiểm tra contract backend/frontend và đảm bảo search/filter/pagination hoạt động với dữ liệu thật.

#### Câu 7: Vì sao route `/courses/:slug` nên dùng slug thay vì id ở public URL?
Trả lời:
Slug dễ đọc, thân thiện SEO và phù hợp với trang public. Id vẫn có thể dùng nội bộ, nhưng URL public nên rõ nghĩa cho người dùng.

#### Câu 8: Khi ảnh thumbnail lỗi, frontend nên xử lý thế nào?
Trả lời:
Nên có fallback placeholder hoặc ẩn ảnh lỗi để UI không bị vỡ. Không nên để icon ảnh lỗi mặc định của browser làm xấu card.

## Frontend Public Course Detail Page & API Integration

### 1. Tóm tắt ngắn gọn

Hoàn thiện trang `/courses/:slug` bằng Vue 3 để hiển thị chi tiết khóa học public từ API thật, gồm thông tin khóa học, giảng viên, giá, stats, mô tả, curriculum nếu có và các state loading/error.

### 2. Kiến thức phỏng vấn liên quan

Vue Router dynamic params, Composition API, API integration, conditional rendering, async state, XSS awareness, frontend/backend contract, CTA state.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao CourseDetailPage dùng `slug` thay vì `id` trên URL?
Trả lời:
Slug thân thiện với người dùng và SEO hơn. Public URL như `/courses/n5-can-ban` dễ đọc hơn `/courses/1`.

#### Câu 2: Vì sao cần `watch` route param `slug`?
Trả lời:
Nếu người dùng chuyển từ course này sang course khác nhưng Vue tái sử dụng cùng component, `watch` giúp fetch lại dữ liệu đúng theo slug mới.

#### Câu 3: Vì sao cần tách loading, error và success state?
Trả lời:
Mỗi trạng thái biểu diễn một tình huống khác nhau. Loading là đang tải, error là không lấy được dữ liệu, success là có dữ liệu để render.

#### Câu 4: Vì sao không nên dùng `v-html` cho description nếu chưa cần?
Trả lời:
`v-html` có thể tạo rủi ro XSS nếu dữ liệu chứa HTML/script không được sanitize. Nếu chỉ hiển thị text, dùng interpolation an toàn hơn.

#### Câu 5: CTA ghi danh/mua khóa học chưa làm thật thì nên xử lý thế nào?
Trả lời:
Nên disabled hoặc hiển thị trạng thái đang phát triển rõ ràng, tránh để người dùng bấm nhưng không có nghiệp vụ hoàn chỉnh phía sau.

#### Câu 6: Vì sao frontend phải xử lý field optional/null trong course detail?
Trả lời:
Không phải course nào cũng có thumbnail, teacher avatar, rating hoặc curriculum. UI cần fallback để không bị lỗi runtime hoặc vỡ layout.

#### Câu 7: Nếu backend trả 404 cho slug không tồn tại, frontend nên hiển thị gì?
Trả lời:
Nên hiển thị thông báo không tìm thấy thân thiện, có nút thử lại hoặc link quay về danh sách khóa học.

#### Câu 8: Vì sao CourseDetailPage là bước trước enrollment?
Trả lời:
Người dùng cần xem thông tin khóa học, giá và nội dung trước khi quyết định đăng ký hoặc mua. Detail page là nơi đặt CTA enrollment/payment.

## Frontend Free Course Enrollment Integration

### 1. Tóm tắt ngắn gọn

Tích hợp nút ghi danh khóa học miễn phí trên Course Detail với API `POST /api/v1/courses/{courseId}/enroll`, xử lý trạng thái chưa đăng nhập, đang request, thành công, lỗi và ghi danh trùng.

### 2. Kiến thức phỏng vấn liên quan

Protected action, auth store, role-based UI, Axios service layer, redirect after login, error handling, frontend/backend validation boundary.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao nút enroll trên public page vẫn cần kiểm tra đăng nhập?
Trả lời:
Vì guest có thể xem course detail nhưng enroll là hành động của student đã đăng nhập. Frontend nên redirect guest sang login trước khi gọi API protected.

#### Câu 2: Vì sao backend vẫn phải kiểm tra quyền dù frontend đã check login/role?
Trả lời:
Frontend có thể bị bypass. Backend mới là lớp bảo vệ bắt buộc để kiểm tra token, role, course status, course type và ghi danh trùng.

#### Câu 3: Vì sao course `PAID` không được gọi API enroll free?
Trả lời:
Khóa trả phí cần payment/order flow. Gọi enroll trực tiếp sẽ sai nghiệp vụ và có thể mở khóa học khi chưa thanh toán.

#### Câu 4: Vì sao cần disable nút khi `isEnrolling`?
Trả lời:
Để tránh user bấm nhiều lần tạo request trùng. Backend vẫn chống trùng, nhưng frontend nên giảm request không cần thiết.

#### Câu 5: Redirect sau login cần lưu ý gì?
Trả lời:
Chỉ redirect tới path nội bộ an toàn, ví dụ bắt đầu bằng `/` nhưng không phải `//`, để tránh open redirect.

#### Câu 6: Vì sao phải dùng `authStore.user.roles` thay vì `user.role`?
Trả lời:
Project đang lưu role dưới dạng mảng `roles`. Dùng sai field sẽ làm frontend chặn nhầm hoặc bỏ qua kiểm tra role.

#### Câu 7: Khi backend trả `USER_ALREADY_ENROLLED`, frontend nên làm gì?
Trả lời:
Hiển thị thông báo đã ghi danh và có thể đổi CTA sang trạng thái đã ghi danh hoặc điều hướng về dashboard/my courses.

#### Câu 8: Vì sao không nên chỉ dựa vào message text để detect lỗi nghiệp vụ?
Trả lời:
Message có thể thay đổi theo ngôn ngữ. Tốt hơn là backend trả error code ổn định để frontend xử lý chính xác.

## Frontend Student My Courses Page & Navigation

### 1. Tóm tắt ngắn gọn

Tạo trang `/student/my-courses` để student xem danh sách khóa học đã ghi danh, hiển thị tiến độ học và điều hướng tiếp tục học bằng API `GET /api/users/me/courses`.

### 2. Kiến thức phỏng vấn liên quan

Vue Router nested route, protected student page, service layer, reusable component, props/emits, progress mapping, empty/error/loading state.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao cần MyCoursesPage riêng nếu Dashboard đã có danh sách khóa học?
Trả lời:
Dashboard dùng để tóm tắt nhanh. MyCoursesPage là nơi chuyên xem toàn bộ khóa học đã ghi danh và chuẩn bị cho luồng tiếp tục học.

#### Câu 2: Vì sao `MyCourseCard` nên emit sự kiện `continue` thay vì tự router push?
Trả lời:
Component con nên tập trung hiển thị. Page cha biết context route và quyết định điều hướng, giúp component dễ tái sử dụng hơn.

#### Câu 3: Vì sao nên ưu tiên `progressPercent` từ backend?
Trả lời:
Backend có thể tính progress theo rule nghiệp vụ chính xác hơn. Frontend chỉ fallback khi backend chưa trả field này.

#### Câu 4: Empty state của MyCoursesPage nên có gì?
Trả lời:
Nên giải thích user chưa ghi danh khóa học nào và có link sang `/courses` để bắt đầu khám phá khóa học.

#### Câu 5: Vì sao route `/student/my-courses` phải nằm dưới `StudentLayout`?
Trả lời:
Đây là trang chỉ dành cho student đã đăng nhập, cần dùng layout học viên và route guard role `STUDENT`.

#### Câu 6: Nếu `lastLessonSlug` không có, frontend nên điều hướng thế nào?
Trả lời:
Có thể fallback về course detail `/courses/{slug}` hoặc `/courses` nếu slug cũng không có, tránh tạo URL sai.

#### Câu 7: Vì sao cần kiểm tra contract slug/id trước LearningPage?
Trả lời:
Frontend hiện dùng route lesson theo slug, nhưng backend learning API đang lấy lesson theo id. Nếu không thống nhất, page học bài sẽ gọi sai endpoint.

#### Câu 8: Loading/error/empty state có vai trò gì trong MyCoursesPage?
Trả lời:
Chúng giúp user hiểu chuyện gì đang xảy ra khi API đang tải, thất bại hoặc trả danh sách rỗng, thay vì thấy trang trống khó hiểu.

## Lesson Learning Route/API Contract Alignment

### 1. Tóm tắt ngắn gọn

Thống nhất learning flow dùng lesson id: backend trả `lastLessonId` trong `MyCourseRes`, frontend route đổi sang `/student/lessons/:id` và các nút học tiếp điều hướng theo id.

### 2. Kiến thức phỏng vấn liên quan

API contract, route design, DTO evolution, unique constraint, frontend/backend integration, protected learning API, regression testing.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao cần thống nhất id/slug trước khi làm LearningPage?
Trả lời:
Nếu frontend dùng slug nhưng backend chỉ nhận id, API sẽ bị gọi sai và dễ gây 404. Thống nhất contract trước giúp UI học bài tích hợp ổn định.

#### Câu 2: Vì sao task này chọn lesson id?
Trả lời:
Backend learning API hiện đã dùng `GET /api/v1/lessons/{id}` và progress cũng dùng id. Dùng id là hướng ít thay đổi và ít rủi ro nhất.

#### Câu 3: Vì sao lesson slug đơn lẻ chưa đủ an toàn trong project này?
Trả lời:
Database chỉ unique lesson slug theo `course_id`, nghĩa là hai course khác nhau có thể có cùng lesson slug. Nếu dùng slug public thì cần thêm course slug hoặc course id.

#### Câu 4: Vì sao cần thêm `lastLessonId` vào `MyCourseRes`?
Trả lời:
Frontend cần id để điều hướng đúng tới route học bài và gọi API lesson detail. Nếu DTO thiếu id, frontend phải đoán hoặc dùng field không khớp contract.

#### Câu 5: DTO evolution là gì?
Trả lời:
DTO evolution là việc bổ sung hoặc điều chỉnh DTO khi nhu cầu frontend/backend thay đổi, ví dụ thêm `lastLessonId` mà không phá các field cũ.

#### Câu 6: Vì sao vẫn giữ `lastLessonSlug`?
Trả lời:
Có thể giữ để hiển thị hoặc dùng về sau, đồng thời tránh làm hỏng frontend cũ đang đọc field này. Field điều hướng chính trong task này là `lastLessonId`.

#### Câu 7: Sau khi sửa contract hai phía, cần test gì?
Trả lời:
Cần chạy backend test, frontend build, rồi test manual nút "Học tiếp" từ Dashboard/MyCourses để chắc route và API lesson detail khớp.

#### Câu 8: Vì sao task này chưa làm UI LearningPage đầy đủ?
Trả lời:
Vì đây là task khóa contract. Sau khi route/API đã đúng, task kế tiếp mới nên xây UI học bài và progress để dễ test từng phần.

## Frontend Lesson Learning Page & Progress Integration

### 1. Tóm tắt ngắn gọn

Hoàn thiện `LessonLearningPage.vue` để student xem nội dung bài học từ API thật và cập nhật tiến độ học bằng `POST /api/v1/lessons/{id}/progress`.

### 2. Kiến thức phỏng vấn liên quan

Vue Router params, API service layer, protected learning page, progress update, client-side validation, async states, XSS-safe text rendering.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao LearningPage phải validate route param id?
Trả lời:
Vì route param là input từ URL. Nếu id không hợp lệ, frontend nên báo lỗi sớm thay vì gọi API sai.

#### Câu 2: Vì sao LearningService phải gọi `/v1/lessons/{id}`?
Trả lời:
Backend controller dùng `/api/v1/lessons`. Vì Axios base URL là `/api`, service phải gọi `/v1/lessons/{id}` để ra đúng endpoint.

#### Câu 3: Vì sao không dùng `v-html` cho lesson content?
Trả lời:
Nếu content chứa HTML/script chưa được sanitize, `v-html` có thể gây XSS. Với MVP, render text thường an toàn hơn.

#### Câu 4: Khi user bị 403 ở lesson detail, frontend nên hiểu thế nào?
Trả lời:
Thường là user chưa có quyền học bài, ví dụ chưa enroll khóa học hoặc bài không phải preview. UI nên báo rõ và cho quay về My Courses.

#### Câu 5: Vì sao watchedPercent nên giới hạn 0-100?
Trả lời:
Đây là phần trăm tiến độ nên giá trị ngoài khoảng này không hợp lệ. Frontend validate để UX tốt hơn, backend vẫn phải validate bắt buộc.

#### Câu 6: Vì sao không nên làm giảm progress local sau khi lưu?
Trả lời:
Backend đang dùng rule monotonic, chỉ tăng watchedPercent nếu giá trị mới cao hơn. Frontend nên phản ánh cùng rule để UI không mâu thuẫn.

#### Câu 7: Nút "Đánh dấu hoàn thành" nên gửi payload gì?
Trả lời:
Nên gửi `watchedPercent: 100` và `isCompleted: true` để backend lưu lesson hoàn thành rõ ràng.

#### Câu 8: Vì sao task này chưa làm lesson sidebar/curriculum?
Trả lời:
Task MVP hiện tập trung vào mở một bài học và lưu progress. Sidebar cần API/contract danh sách bài học theo course nên nên tách task sau.

## Backend Course Enrollment Progress Recalculation

### 1. Tóm tắt ngắn gọn

Cập nhật backend để mỗi lần lesson progress thay đổi, hệ thống tính lại `course_enrollments.progress_percent` theo số bài đã hoàn thành trên tổng số bài trong khóa.

### 2. Kiến thức phỏng vấn liên quan

Spring transaction, derived data, repository update query, progress calculation, data consistency, enrollment validation, race condition awareness.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao cần cập nhật `course_enrollments.progress_percent` nếu đã có `lesson_progress`?
Trả lời:
`lesson_progress` lưu chi tiết từng bài, còn enrollment progress là dữ liệu tổng hợp theo khóa. Màn dashboard/my courses đọc tổng hợp sẽ nhanh và đơn giản hơn.

#### Câu 2: Derived data là gì?
Trả lời:
Derived data là dữ liệu được tính từ dữ liệu khác, ví dụ progress khóa học được tính từ số lesson đã hoàn thành.

#### Câu 3: Vì sao update lesson progress và enrollment progress nên nằm cùng transaction?
Trả lời:
Để tránh trường hợp lesson progress đã lưu nhưng enrollment progress chưa cập nhật do lỗi giữa chừng, làm dữ liệu không nhất quán.

#### Câu 4: Vì sao cần fallback count lesson từ repository?
Trả lời:
Nếu `course.totalLessons` chưa được đồng bộ chính xác, repository count giúp tính progress dựa trên dữ liệu lesson thật.

#### Câu 5: Vì sao progress percent cần giới hạn tối đa 100?
Trả lời:
Do dữ liệu hoặc race condition có thể khiến count bất thường. Giới hạn 100 giúp response/DB không lưu giá trị vô lý.

#### Câu 6: Vì sao không được bỏ check enrollment khi update progress?
Trả lời:
Nếu bỏ check, student có thể update tiến độ bài học của khóa chưa ghi danh, gây sai bảo mật và sai dữ liệu.

#### Câu 7: Monotonic watchedPercent có lợi ích gì?
Trả lời:
Nó đảm bảo tiến độ xem bài chỉ tăng hoặc giữ nguyên, tránh việc request thấp hơn làm mất tiến độ đã đạt.

#### Câu 8: Khi nào nên lưu sẵn progress percent thay vì tính động mỗi lần query?
Trả lời:
Khi dữ liệu được đọc thường xuyên như dashboard/my courses. Lưu sẵn giúp query nhanh hơn, nhưng phải cập nhật nhất quán khi dữ liệu nguồn thay đổi.

## Backend Lesson Complete API

### 1. Tóm tắt ngắn gọn

Thêm endpoint `POST /api/v1/lessons/{id}/complete` để student đánh dấu một bài học là đã hoàn thành. Endpoint này reuse logic progress hiện có, set progress bài học về 100%, đánh dấu completed và tính lại progress tổng của course enrollment.

### 2. Kiến thức phỏng vấn liên quan

REST action endpoint, Spring Security method authorization, service layer refactor, idempotent API, JPA upsert pattern, transaction consistency, derived progress data.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao cần endpoint complete riêng nếu đã có API update progress?
Trả lời:
API progress dùng cho cập nhật tiến độ linh hoạt, còn API complete thể hiện nghiệp vụ rõ ràng: người học hoàn thành bài. Frontend gọi dễ hơn và backend kiểm soát rule complete tốt hơn.

#### Câu 2: `POST /lessons/{id}/complete` có phải RESTful không?
Trả lời:
Có thể chấp nhận được vì đây là action thay đổi trạng thái của lesson progress. Với nghiệp vụ rõ ràng, action endpoint giúp API dễ hiểu hơn so với bắt client tự dựng payload phức tạp.

#### Câu 3: Idempotent complete endpoint nghĩa là gì?
Trả lời:
Nghĩa là gọi complete nhiều lần vẫn cho kết quả ổn định. Bài học vẫn ở trạng thái completed, progress vẫn 100% và không tạo duplicate progress.

#### Câu 4: Vì sao complete lesson phải set `watchedPercent = 100`?
Trả lời:
Vì completed nghĩa là bài học đã hoàn tất. Nếu `isCompleted = true` nhưng progress vẫn thấp, dữ liệu sẽ mâu thuẫn và UI khó hiển thị chính xác.

#### Câu 5: Vì sao controller không nên chứa logic complete?
Trả lời:
Controller chỉ nên nhận request, check mapping/security và trả response. Nghiệp vụ như kiểm tra enrollment, upsert progress và tính lại course progress nên nằm trong service để dễ test và tái sử dụng.

#### Câu 6: Vì sao vẫn phải kiểm tra enrollment ở backend?
Trả lời:
Frontend có thể bị bypass bằng Postman hoặc script. Backend là lớp bảo vệ cuối cùng, nên student chưa enroll không được complete lesson non-preview.

#### Câu 7: Vì sao cần tính lại `course_enrollments.progress_percent` sau khi complete?
Trả lời:
Vì dashboard hoặc trang My Courses thường đọc progress tổng từ enrollment. Nếu không tính lại, lesson đã complete nhưng progress khóa học vẫn cũ.

#### Câu 8: Vì sao nên tách helper chung giữa `updateProgress()` và `completeLesson()`?
Trả lời:
Hai flow dùng chung nhiều bước như lấy current user, kiểm tra quyền học, upsert progress và recalculate enrollment. Tách helper giúp giảm duplicate và tránh hai luồng xử lý lệch nhau.

#### Câu 9: `completedAt` nên được cập nhật khi nào?
Trả lời:
Nên set khi bài học chuyển sang completed. Nếu gọi complete lại nhiều lần, tùy rule có thể giữ thời điểm đầu tiên hoặc cập nhật lại, nhưng cần nhất quán và tránh làm mất ý nghĩa dữ liệu.

## Frontend Lesson Complete API Integration

### 1. Tóm tắt ngắn gọn

Cập nhật frontend để nút "Đánh dấu hoàn thành" trong trang học bài gọi endpoint `POST /api/v1/lessons/{id}/complete`. Sau khi complete thành công, UI cập nhật lesson thành completed và progress về 100%.

### 2. Kiến thức phỏng vấn liên quan

Vue 3 Composition API, Axios service layer, async loading state, local state synchronization, REST mutation API, API error handling, production build bằng Vite.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao nên thêm `LearningService.completeLesson(id)` thay vì gọi Axios trực tiếp trong component?
Trả lời:
Service layer gom logic gọi API vào một nơi. Component chỉ tập trung vào UI state, còn URL và HTTP method nằm trong service nên dễ maintain hơn.

#### Câu 2: Vì sao service gọi `/v1/lessons/{id}/complete` chứ không gọi `/api/v1/...`?
Trả lời:
Vì Axios instance đã cấu hình base URL là `/api`. Nếu service thêm `/api` lần nữa thì URL sẽ bị sai thành `/api/api/...`.

#### Câu 3: Vì sao complete API không cần request body?
Trả lời:
Vì endpoint complete đã biểu diễn rõ hành động nghiệp vụ. Backend tự hiểu cần set watched percent về 100 và đánh dấu completed.

#### Câu 4: Sau khi complete thành công, vì sao frontend cần cập nhật local state?
Trả lời:
Để UI phản hồi ngay cho người dùng: nút đổi sang "Đã hoàn thành", progress bar lên 100%, không cần refresh trang.

#### Câu 5: `isSaving` dùng để làm gì?
Trả lời:
`isSaving` là loading state khi đang gửi request. Nó giúp disable nút, tránh user bấm liên tục và tạo nhiều request không cần thiết.

#### Câu 6: Vì sao vẫn giữ `updateProgress()` nếu đã có `completeLesson()`?
Trả lời:
Hai API phục vụ hai nhu cầu khác nhau. `updateProgress()` lưu tiến độ xem bài linh hoạt, còn `completeLesson()` là hành động hoàn thành bài học.

#### Câu 7: Khi API complete lỗi, frontend nên xử lý thế nào?
Trả lời:
Không nên tự set completed. Nên hiển thị message từ `getApiErrorMessage(error)` để user biết lỗi và giữ UI ở trạng thái cũ.

#### Câu 8: Vì sao cần chạy `npm run build` sau task frontend?
Trả lời:
Build giúp kiểm tra code Vue/Vite có compile được ở production mode, phát hiện lỗi import, syntax hoặc template trước khi merge.

#### Câu 9: Khi nào nên fetch lại lesson detail sau khi complete?
Trả lời:
Khi response complete trả về nhiều dữ liệu mới hoặc UI cần dữ liệu chính xác từ backend. Với task này, local update đủ vì trạng thái cần hiển thị rất đơn giản.

## Admin Course Form Modal Contract & UX Hardening

### 1. Tóm tắt ngắn gọn

Hoàn thiện modal tạo/sửa khóa học trong admin để form khớp backend `CourseCreateReq` và `CourseUpdateReq`, có validation rõ ràng, loading state, API error handling và reload danh sách sau khi lưu thành công.

### 2. Kiến thức phỏng vấn liên quan

Vue form handling, DTO contract alignment, create/update mode, client-side validation, API error handling, enum mapping, mutation state synchronization.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao frontend form phải đối chiếu với backend DTO?
Trả lời:
Vì DTO là contract dữ liệu backend nhận. Nếu frontend gửi thiếu hoặc sai field, API có thể trả validation error hoặc lưu dữ liệu không đúng.

#### Câu 2: Vì sao create course không gửi `status`, còn update course có gửi `status`?
Trả lời:
Backend `CourseCreateReq` không yêu cầu `status`, thường tạo course mặc định là `DRAFT`. `CourseUpdateReq` có `status` để admin chỉnh trạng thái course khi cập nhật.

#### Câu 3: Client-side validation có thay thế backend validation không?
Trả lời:
Không. Client-side validation giúp UX tốt hơn, báo lỗi sớm hơn. Backend validation vẫn bắt buộc vì request có thể được gửi ngoài frontend.

#### Câu 4: Vì sao course `FREE` nên tự đưa giá về 0?
Trả lời:
Để dữ liệu nhất quán. Nếu khóa miễn phí nhưng vẫn gửi giá khác 0, UI public hoặc payment flow sau này có thể hiểu sai.

#### Câu 5: Vì sao cần loading state khi submit form?
Trả lời:
Để disable nút submit trong lúc request đang chạy, tránh user bấm nhiều lần làm tạo/cập nhật trùng hoặc gây trạng thái khó kiểm soát.

#### Câu 6: Vì sao API error nên hiển thị ngay trong modal?
Trả lời:
Vì lỗi liên quan trực tiếp tới dữ liệu form. Hiển thị trong modal giúp admin hiểu và sửa input mà không mất ngữ cảnh.

#### Câu 7: Sau khi tạo/sửa course thành công, vì sao reload danh sách là lựa chọn an toàn?
Trả lời:
Vì dữ liệu trả về có thể được backend chuẩn hóa như slug, status, updatedAt. Reload list đảm bảo bảng hiển thị đúng dữ liệu mới nhất.

#### Câu 8: Khi nào nên dùng modal form thay vì route page riêng?
Trả lời:
Khi form không quá lớn và admin cần thao tác nhanh từ danh sách. Nếu form phức tạp nhiều tab, upload file hoặc preview dài, route page riêng sẽ dễ quản lý hơn.

#### Câu 9: Enum mapping trong form cần chú ý gì?
Trả lời:
Giá trị gửi API phải là enum backend hiểu, ví dụ `N5`, `FREE`, `PAID`, `DRAFT`. Label tiếng Việt chỉ dùng để hiển thị cho người dùng.

## Backend Lesson Resource API Foundation

### 1. Tóm tắt ngắn gọn

Thêm backend API cho lesson resources để admin/teacher quản lý tài liệu đính kèm bài học và student xem danh sách tài liệu khi có quyền học lesson.

### 2. Kiến thức phỏng vấn liên quan

Spring Boot REST API, DTO validation, service layer, JPA repository, role-based access control, teacher data isolation, student enrollment access rule, nested resource design.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao cần DTO `ResourceCreateReq`, `ResourceUpdateReq`, `ResourceRes` thay vì dùng entity trực tiếp?
Trả lời:
DTO giúp kiểm soát dữ liệu vào/ra API, tránh expose entity JPA và giúp validation rõ ràng hơn.

#### Câu 2: Vì sao resource API admin nằm dưới `/api/v1/admin`?
Trả lời:
Vì đây là nhóm API quản trị nội dung. Chỉ admin/super admin/teacher có quyền quản lý tài liệu bài học.

#### Câu 3: Vì sao student API lại là `GET /api/v1/lessons/{id}/resources`?
Trả lời:
Vì với student, resource là dữ liệu phục vụ học bài. Endpoint đặt cùng lesson learning API giúp frontend học bài gọi dễ hiểu hơn.

#### Câu 4: Teacher data isolation là gì?
Trả lời:
Là rule đảm bảo teacher chỉ được thao tác dữ liệu thuộc course do mình sở hữu, không được sửa resource của course người khác.

#### Câu 5: Vì sao student xem resource vẫn cần check enrollment?
Trả lời:
Nếu lesson không phải preview, resource là nội dung học tập thuộc khóa học. Student chưa enroll không được xem để tránh lộ nội dung trả phí/riêng tư.

#### Câu 6: Vì sao resource list cần order theo `sortOrder`?
Trả lời:
Để frontend hiển thị tài liệu theo thứ tự admin mong muốn, ví dụ tài liệu đọc trước, audio/video sau.

#### Câu 7: Vì sao không làm upload file thật trong task này?
Trả lời:
Upload file cần xử lý multipart, storage, giới hạn dung lượng và bảo mật file. Task này chỉ làm API metadata/resource URL nền tảng trước.

#### Câu 8: Controller trong task này nên làm gì?
Trả lời:
Controller chỉ nhận request, validate bằng annotation, gọi service và trả `ApiResponse`. Business logic như check quyền và map entity nên nằm ở service.

#### Câu 9: Khi nào cần thêm error code mới?
Trả lời:
Khi lỗi nghiệp vụ chưa có mã phù hợp. Nếu đã có `RESOURCE_NOT_FOUND`, `LESSON_NOT_FOUND`, `FORBIDDEN_ACCESS` thì nên tái sử dụng để tránh phình error code.

## Frontend Lesson Resource Integration

### 1. Tóm tắt ngắn gọn

Tích hợp frontend với lesson resource APIs để admin/teacher quản lý tài liệu đính kèm theo từng lesson và student xem tài liệu trong trang học bài.

### 2. Kiến thức phỏng vấn liên quan

Vue service layer, nested UI state, modal CRUD form, frontend validation, isolated error handling, safe external links, scoped reload after mutation.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao cần thêm resource methods vào `AdminService` và `LearningService` riêng?
Trả lời:
AdminService phục vụ quản trị CRUD resource, còn LearningService phục vụ student đọc resource khi học bài. Tách service theo ngữ cảnh giúp code dễ hiểu hơn.

#### Câu 2: Vì sao chưa làm upload file thật mà chỉ dùng `fileUrl`?
Trả lời:
Upload file cần xử lý multipart, storage, giới hạn dung lượng và bảo mật. Task này chỉ tích hợp metadata URL để hoàn thiện flow nền trước.

#### Câu 3: Vì sao resource error không nên làm hỏng lesson page?
Trả lời:
Tài liệu đính kèm là phần bổ trợ. Nếu load resource lỗi, student vẫn nên xem được nội dung bài học và lưu progress bình thường.

#### Câu 4: Vì sao resource link cần `rel="noopener noreferrer"`?
Trả lời:
Khi mở link ở tab mới bằng `target="_blank"`, `rel="noopener noreferrer"` giúp tránh tab mới truy cập `window.opener`, an toàn hơn.

#### Câu 5: Vì sao admin resource UI nên nằm trong lesson item?
Trả lời:
Resource thuộc lesson cụ thể. Đặt UI trong lesson giúp admin hiểu rõ tài liệu đang gắn với bài học nào.

#### Câu 6: Vì sao sau khi save resource chỉ reload resources của lesson đó?
Trả lời:
Để giảm request và giữ trạng thái UI của các lesson/section khác không bị thay đổi không cần thiết.

#### Câu 7: Resource form cần validate những gì?
Trả lời:
Cần validate title bắt buộc, resourceType bắt buộc, fileUrl bắt buộc, fileSize không âm và sortOrder không âm.

#### Câu 8: Vì sao nên format file size ở UI?
Trả lời:
Backend lưu bytes nhưng user đọc bytes rất khó. Format thành KB/MB giúp UI dễ hiểu hơn.

#### Câu 9: Khi nào nên tách ResourceFormModal thành component riêng?
Trả lời:
Khi form có state, validation, create/edit mode và API error riêng. Tách component giúp page chính bớt phức tạp và dễ tái sử dụng.

## Student Course Learning Navigation & Curriculum Sidebar

### 1. Tóm tắt ngắn gọn

Thêm curriculum sidebar cho trang học bài của student. Backend cung cấp endpoint curriculum theo lesson hiện tại, frontend hiển thị danh sách section/lesson, highlight bài đang học và cho phép chuyển bài trước/bài tiếp theo.

### 2. Kiến thức phỏng vấn liên quan

Spring Boot REST API, DTO phân cấp, service layer, JPA query, access control theo enrollment, Vue component composition, route param watcher, UI state tách biệt, previous/next navigation.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao task này tạo endpoint curriculum riêng thay vì mở rộng lesson detail?
Trả lời:
Vì curriculum là dữ liệu phụ khá lớn và có cấu trúc riêng. Tách endpoint giúp lesson detail vẫn gọn, còn frontend có thể xử lý lỗi curriculum độc lập với nội dung bài học chính.

#### Câu 2: Curriculum trong hệ thống học online là gì?
Trả lời:
Curriculum là cấu trúc chương trình học của khóa học, thường gồm course, các section và các lesson bên trong từng section.

#### Câu 3: Vì sao previous/next lesson nên tính ở backend?
Trả lời:
Backend nắm rõ rule lọc lesson published, sort order và quyền truy cập. Nếu frontend tự tính, rất dễ lệch so với nghiệp vụ thật.

#### Câu 4: Vì sao curriculum chỉ nên trả lesson `PUBLISHED`?
Trả lời:
Vì student chỉ nên thấy nội dung đã được phát hành. Lesson draft/hidden là dữ liệu quản trị, không nên lộ ra giao diện học.

#### Câu 5: Vì sao vẫn cần check enrollment khi lấy curriculum?
Trả lời:
Curriculum có thể làm lộ danh sách bài học của course. Với lesson non-preview, student cần enroll trước khi được xem nội dung học.

#### Câu 6: `LearningCurriculumSidebar.vue` giúp gì cho code frontend?
Trả lời:
Nó tách phần hiển thị cây curriculum khỏi page chính. `LessonLearningPage.vue` tập trung vào load lesson, progress và điều hướng tổng thể.

#### Câu 7: Vì sao cần watch route param `lessonId`?
Trả lời:
Khi user click bài khác, Vue Router đổi param nhưng vẫn có thể giữ cùng component. Watch param giúp component load lại dữ liệu lesson/curriculum đúng bài mới.

#### Câu 8: Vì sao lỗi sidebar không nên làm hỏng toàn bộ trang học?
Trả lời:
Sidebar là phần hỗ trợ điều hướng. Nếu lesson chính vẫn load được, student vẫn nên học tiếp thay vì bị chặn bởi lỗi phụ.

#### Câu 9: Khi hiển thị progress từng lesson trong sidebar, frontend có nên tự tính từ toàn bộ course không?
Trả lời:
Không nên nếu backend đã trả dữ liệu. Backend có dữ liệu chuẩn trong `lesson_progress`, frontend chỉ nên render để tránh sai lệch.

## Student Profile API & Page Foundation

### 1. Tóm tắt ngắn gọn

Thêm API và UI profile cho student: cập nhật thông tin cá nhân qua `PUT /api/users/me`, đổi mật khẩu qua `PUT /api/users/me/change-password`, và thêm trang `/student/profile`.

### 2. Kiến thức phỏng vấn liên quan

Spring Security, SecurityContext, DTO validation, BCrypt PasswordEncoder, REST API current-user pattern, protected fields, Vue form state, frontend error handling.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao dùng endpoint `/api/users/me` thay vì `/api/users/{id}`?
Trả lời:
Vì backend lấy user hiện tại từ token trong SecurityContext. Client không cần gửi userId nên giảm nguy cơ sửa thông tin của người khác.

#### Câu 2: Vì sao user không được tự sửa email trong task này?
Trả lời:
Đổi email thường cần verify email và xử lý đăng nhập/token. Task này chỉ làm profile cơ bản nên giữ email readonly để giảm rủi ro.

#### Câu 3: Vì sao không cho user sửa role hoặc status?
Trả lời:
Role và status là dữ liệu phân quyền/quản trị. Nếu user tự sửa được, họ có thể tự nâng quyền hoặc mở khóa tài khoản trái phép.

#### Câu 4: `PasswordEncoder.matches()` dùng để làm gì?
Trả lời:
Nó so sánh mật khẩu raw người dùng nhập với password hash trong database mà không cần giải mã hash.

#### Câu 5: Vì sao phải encode mật khẩu mới trước khi lưu?
Trả lời:
Không được lưu mật khẩu plain text. Encode bằng BCrypt giúp bảo vệ mật khẩu nếu database bị lộ.

#### Câu 6: Confirm password nên kiểm tra ở frontend hay backend?
Trả lời:
Cả hai. Frontend kiểm tra để UX tốt hơn, backend vẫn bắt buộc kiểm tra vì request có thể được gửi ngoài frontend.

#### Câu 7: Vì sao cần error code riêng `CURRENT_PASSWORD_INCORRECT`?
Trả lời:
Nó giúp frontend hiển thị lỗi rõ ràng hơn khi mật khẩu hiện tại sai, thay vì dùng lỗi login chung chung.

#### Câu 8: Sau khi update profile thành công, vì sao cần refresh auth store?
Trả lời:
Vì header/layout có thể đang hiển thị tên hoặc avatar từ auth store. Refresh giúp UI đồng bộ với dữ liệu mới.

#### Câu 9: Có nên log request đổi mật khẩu để debug không?
Trả lời:
Không nên log password hoặc payload chứa password. Nếu cần debug, chỉ log metadata an toàn như userId hoặc request id.

## MVP P0 End-to-End Demo Smoke Test & Hardening

### 1. Tóm tắt ngắn gọn

Chạy hardening cho luồng demo P0, tập trung vào các lỗi nối luồng nhỏ. Task đã bổ sung hỗ trợ `.env` cho backend và làm curriculum public trên course detail có thể điều hướng tới lesson learning khi phù hợp.

### 2. Kiến thức phỏng vấn liên quan

Smoke test, end-to-end flow, route guard, redirect query, environment variables, secret management, Vue Router navigation, MVP scope control.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Smoke test khác gì unit test?
Trả lời:
Smoke test kiểm tra nhanh các luồng chính có chạy được không. Unit test kiểm tra từng hàm/component nhỏ một cách cô lập.

#### Câu 2: Vì sao cần smoke test trước khi làm quiz?
Trả lời:
Vì quiz là P1. Trước khi mở feature mới, P0 cần demo ổn từ guest, student đến admin để tránh tích lũy lỗi nền.

#### Câu 3: Vì sao public curriculum nên click được vào lesson?
Trả lời:
Vì user xem chi tiết khóa học thường muốn học thử hoặc tiếp tục học. Nếu curriculum chỉ hiển thị tĩnh, flow từ course detail sang learning bị rời rạc.

#### Câu 4: Redirect query sau login dùng để làm gì?
Trả lời:
Nó lưu lại trang user muốn truy cập trước khi bị yêu cầu đăng nhập, để sau login có thể điều hướng về đúng trang đó.

#### Câu 5: Vì sao `.env` không nên commit secret thật?
Trả lời:
Vì `.env` thường chứa password database, JWT secret hoặc API key. Nếu repo public hoặc bị chia sẻ, secret có thể bị lộ.

#### Câu 6: Nên commit `.env` hay `.env.example`?
Trả lời:
Thông thường nên commit `.env.example` với key mẫu, còn `.env` thật nên nằm trong `.gitignore`.

#### Câu 7: Vì sao hardening task không nên mở feature lớn?
Trả lời:
Mục tiêu hardening là ổn định flow hiện có. Nếu vừa audit vừa thêm feature lớn, scope sẽ phình và khó biết lỗi đến từ đâu.

#### Câu 8: Khi nào lỗi phát hiện trong smoke test nên tách task riêng?
Trả lời:
Khi lỗi cần thay đổi schema lớn, thêm module mới, redesign rộng hoặc vượt phạm vi P0 demo.

#### Câu 9: Vì sao cần test theo nhiều role?
Trả lời:
Vì guest, student và admin có quyền khác nhau. Một flow có thể chạy với admin nhưng fail với student do route guard hoặc backend permission.

## Frontend Authenticated User Flow & Enrollment UX Hardening

### 1. Tóm tắt ngắn gọn

Sửa các lỗi UX frontend sau redesign: public header nhận đúng trạng thái đăng nhập, course detail biết trạng thái đã ghi danh, student có đường quay lại khám phá khóa học, và lesson learning dùng layout riêng.

### 2. Kiến thức phỏng vấn liên quan

Auth state hydration, Vue Router layout nesting, route guard, enrollment-driven UI, CTA state, authenticated public navigation, UX regression testing.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao public header phải đọc đúng `authStore.isAuthenticated`?
Trả lời:
Vì header xuất hiện ở public pages. Nếu đọc sai field, user đã login vẫn thấy nút đăng nhập/đăng ký và tưởng phiên đăng nhập bị mất.

#### Câu 2: Vì sao course detail cần kiểm tra enrollment ngay khi load?
Trả lời:
Để CTA chính hiển thị đúng từ đầu. User đã ghi danh phải thấy "Tiếp tục học", không phải bấm đăng ký lại mới biết mình đã enroll.

#### Câu 3: Vì sao không hardcode `isEnrolled = true` ở frontend?
Trả lời:
Vì enrollment là dữ liệu nghiệp vụ thật. Frontend phải dựa vào API hoặc state đáng tin cậy, nếu hardcode sẽ sai với user/course khác.

#### Câu 4: Vì sao user đã login vẫn nên truy cập được trang chủ và danh sách khóa học?
Trả lời:
Vì student vẫn cần khám phá và đăng ký thêm khóa học. Login không nên biến public site thành khu vực bị khóa khỏi dashboard.

#### Câu 5: Vì sao lesson learning nên có layout riêng?
Trả lời:
Trang học cần tập trung vào nội dung, video, tài liệu, progress và curriculum. Dashboard sidebar/bottom nav có thể chiếm diện tích và làm user mất tập trung.

#### Câu 6: Route layout nesting trong Vue Router ảnh hưởng gì tới UX?
Trả lời:
Route nằm dưới layout nào sẽ render trong layout đó. Nếu lesson route nằm dưới `StudentLayout`, nó sẽ luôn có dashboard sidebar dù không phù hợp.

#### Câu 7: CTA state là gì?
Trả lời:
CTA state là trạng thái của nút hành động chính, ví dụ "Đăng ký học", "Đã ghi danh", "Tiếp tục học", "Đang xử lý". CTA sai làm user hiểu sai flow.

#### Câu 8: Vì sao logout phải clear auth store?
Trả lời:
Nếu không clear auth state, UI có thể vẫn nghĩ user đang đăng nhập dù token/session đã bị xóa.

#### Câu 9: UX regression sau redesign thường xuất hiện ở đâu?
Trả lời:
Thường xuất hiện ở state động như logged-in, enrolled, loading, error, empty, mobile layout và route redirect.

## Frontend Visual Redesign from Google Stitch Reference

### 1. Tóm tắt ngắn gọn

Redesign frontend theo reference Google Stitch/BrianJP, thêm Tailwind CSS và cập nhật các public/student pages để giao diện đồng bộ hơn nhưng vẫn giữ logic Vue, route và API integration hiện có.

### 2. Kiến thức phỏng vấn liên quan

Tailwind CSS, design system, design token, Vue component structure, responsive UI, UI state preservation, API-driven rendering, regression testing sau redesign.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao khi redesign không nên copy nguyên HTML mẫu đè vào Vue component?
Trả lời:
Vì Vue component đang chứa logic API, state, event handler và route. Copy nguyên HTML có thể làm mất behavior như loading, error, enroll hoặc complete lesson.

#### Câu 2: Tailwind CSS giúp gì trong redesign?
Trả lời:
Tailwind giúp viết style nhanh bằng utility class và dễ giữ spacing, color, typography nhất quán nếu config token tốt.

#### Câu 3: Design token là gì?
Trả lời:
Design token là các giá trị dùng chung như màu, font size, spacing, border radius. Nó giúp nhiều màn hình cùng theo một visual system.

#### Câu 4: Vì sao redesign xong vẫn phải test lại API flow?
Trả lời:
Vì thay markup hoặc event handler có thể vô tình làm hỏng hành động gọi API, điều hướng hoặc hiển thị state dù giao diện nhìn đẹp.

#### Câu 5: Loading/error/empty state quan trọng thế nào trong UI thật?
Trả lời:
Đó là các trạng thái người dùng gặp khi mạng chậm, API lỗi hoặc chưa có dữ liệu. Nếu redesign chỉ chăm vào happy path thì UX vẫn dễ gãy.

#### Câu 6: Vì sao layout public và layout student cần phân biệt?
Trả lời:
Public layout phục vụ khám phá khóa học, còn student layout phục vụ học tập/quản lý cá nhân. Mỗi layout có navigation và ngữ cảnh sử dụng khác nhau.

#### Câu 7: Responsive UI cần kiểm tra gì sau redesign?
Trả lời:
Cần kiểm tra text không tràn, button không bị che, sidebar không đè nội dung, grid/card co giãn hợp lý trên mobile và desktop.

#### Câu 8: Khi dùng Tailwind, rủi ro thường gặp là gì?
Trả lời:
Nếu dùng utility class tùy hứng, UI dễ thiếu nhất quán. Cần có token/config và pattern component rõ ràng.

#### Câu 9: Vì sao task redesign có thể làm lộ lỗi UX cũ?
Trả lời:
Khi giả lập người dùng thật, ta không chỉ nhìn từng màn hình mà đi qua cả flow. Lúc đó các lỗi như header sai auth state hoặc nút enroll sai trạng thái mới hiện rõ.

## Backend Environment Example & Secret Hygiene Cleanup

### 1. Tóm tắt ngắn gọn

Cập nhật tài liệu setup backend để developer biết copy `.env.example` thành `.env`, giữ secret thật ngoài Git và đảm bảo file mẫu `.env.example` vẫn được track.

### 2. Kiến thức phỏng vấn liên quan

Environment variables, secret management, `.gitignore`, `.env.example`, Twelve-Factor App, local development setup, Git hygiene.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao không nên commit file `.env`?
Trả lời:
Vì `.env` thường chứa secret thật như database password, JWT secret hoặc API key. Nếu commit lên Git, secret có thể bị lộ.

#### Câu 2: Vậy vì sao vẫn nên commit `.env.example`?
Trả lời:
`.env.example` không chứa secret thật, chỉ mô tả các biến cần có để setup project. Nó giúp developer mới biết cần cấu hình gì.

#### Câu 3: `git check-ignore -v` dùng để làm gì?
Trả lời:
Lệnh này cho biết một file có bị ignore không và bị ignore bởi rule nào trong `.gitignore`.

#### Câu 4: Rule `!.env.example` trong `.gitignore` có ý nghĩa gì?
Trả lời:
Đó là rule phủ định, cho phép Git không ignore `.env.example` dù có rule ignore chung như `.env` hoặc `*.env`.

#### Câu 5: Nếu secret thật từng bị commit lên Git thì chỉ xóa file ở commit mới có đủ không?
Trả lời:
Không đủ nếu repo đã public hoặc đã chia sẻ. Secret vẫn có thể nằm trong Git history, nên cần rotate secret và cân nhắc rewrite history.

#### Câu 6: Twelve-Factor App nói gì về config?
Trả lời:
Config nên được lưu trong environment, không hardcode trong source code, để mỗi môi trường dev/staging/prod có cấu hình riêng.

#### Câu 7: Vì sao docs setup local quan trọng?
Trả lời:
Vì project có biến môi trường bắt buộc. Nếu docs không rõ, người khác clone code sẽ không biết cần tạo `.env` như thế nào.

#### Câu 8: `.env.example` nên chứa giá trị thật hay placeholder?
Trả lời:
Nên chứa placeholder hoặc giá trị demo không nhạy cảm, ví dụ `CHANGE_ME`, để tránh lộ secret.

#### Câu 9: Production secret nên lưu ở đâu?
Trả lời:
Nên lưu trong secret manager hoặc biến môi trường của nền tảng deploy, không lưu trong repo.

## Backend Quiz Data Model Foundation

### 1. Tóm tắt ngắn gọn

Tạo nền tảng dữ liệu backend cho module quiz gồm entity, enum, repository và Flyway migration cho quiz, question, answer, quiz attempt và attempt answer.

### 2. Kiến thức phỏng vấn liên quan

JPA entity mapping, Flyway migration, enum mapping, relational database design, foreign key, index, `BigDecimal`, lazy loading, repository query methods.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao cần làm data model trước khi làm API quiz?
Trả lời:
Vì API quiz phụ thuộc vào cấu trúc dữ liệu. Nếu schema chưa ổn, business logic start/submit/result sẽ phải sửa đi sửa lại nhiều lần.

#### Câu 2: Vì sao dùng `BigDecimal` cho điểm quiz?
Trả lời:
Vì điểm số cần chính xác. `double` có thể sinh lỗi sai số nhị phân, còn `BigDecimal` phù hợp hơn cho điểm và số thập phân nghiệp vụ.

#### Câu 3: Vì sao enum nên dùng `EnumType.STRING`?
Trả lời:
Vì database lưu giá trị dễ đọc như `PUBLISHED`, `IN_PROGRESS`. Nếu dùng ordinal, đổi thứ tự enum có thể làm sai dữ liệu cũ.

#### Câu 4: Vì sao dùng `FetchType.LAZY` cho quan hệ quiz?
Trả lời:
Để tránh load course, lesson, user, question hoặc answer khi không cần. Điều này giúp giảm query dư và cải thiện hiệu năng.

#### Câu 5: `QuizAttempt` dùng để làm gì?
Trả lời:
Nó lưu một lần làm quiz của user: bắt đầu lúc nào, nộp lúc nào, điểm số, số câu đúng/sai, passed và trạng thái attempt.

#### Câu 6: `QuizAttemptAnswer` khác gì `Answer`?
Trả lời:
`Answer` là đáp án gốc của câu hỏi. `QuizAttemptAnswer` là câu trả lời user đã chọn/nhập trong một lần làm bài cụ thể.

#### Câu 7: Vì sao cần index như `idx_quiz_attempts_user_quiz`?
Trả lời:
Vì hệ thống thường query lịch sử làm bài theo user và quiz, ví dụ để kiểm tra số lần làm hoặc lấy kết quả gần đây.

#### Câu 8: Vì sao dùng Flyway migration thay vì để Hibernate tự tạo bảng?
Trả lời:
Flyway giúp schema được version hóa rõ ràng, dễ review và an toàn hơn khi deploy. Hibernate chỉ nên validate schema ở môi trường nghiêm túc.

#### Câu 9: Vì sao task này chưa làm API submit quiz?
Trả lời:
Vì submit quiz cần nhiều rule như validate attempt, max attempts, chấm điểm, trạng thái hết hạn. Foundation nên tách riêng để scope nhỏ và chắc.

## Backend Admin Quiz Management API Foundation

### 1. Tóm tắt ngắn gọn

Xây dựng API admin để quản lý quiz, question và answer, gồm CRUD, publish/hide quiz, validation DTO, business rule tối thiểu và teacher data isolation.

### 2. Kiến thức phỏng vấn liên quan

Spring Boot REST API, DTO validation, service layer, role-based access control, data isolation, JPA repository, publish workflow, historical data integrity.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao cần admin quiz API trước student quiz API?
Trả lời:
Student quiz API cần dữ liệu quiz thật để làm bài. Admin API cho phép tạo quiz, câu hỏi và đáp án chuẩn trước khi xây flow student.

#### Câu 2: Vì sao không cho publish quiz chưa có câu hỏi?
Trả lời:
Quiz rỗng không có giá trị học tập và có thể làm student flow bị lỗi khi start/submit.

#### Câu 3: Vì sao cần DTO riêng cho create/update/response?
Trả lời:
DTO giúp kiểm soát dữ liệu vào/ra API, validation rõ ràng và tránh expose entity JPA trực tiếp.

#### Câu 4: Vì sao cần chặn sửa/xóa question khi đã có attempt?
Trả lời:
Nếu câu hỏi đã được dùng trong kết quả làm bài, sửa/xóa nó có thể làm sai lịch sử điểm và đáp án của student.

#### Câu 5: Teacher data isolation trong quiz là gì?
Trả lời:
Teacher chỉ được quản lý quiz thuộc course của mình, không được sửa quiz của teacher khác.

#### Câu 6: Vì sao hide quiz khác delete quiz?
Trả lời:
Hide giữ lại dữ liệu nhưng không hiển thị cho student. Delete có thể ảnh hưởng dữ liệu liên quan như question, answer và attempt.

#### Câu 7: Vì sao publish/hide nên là endpoint riêng?
Trả lời:
Vì đây là hành động nghiệp vụ rõ ràng, có rule riêng như không publish quiz rỗng, nên tách khỏi update thông thường dễ kiểm soát hơn.

#### Câu 8: Vì sao list quiz nên hỗ trợ filter theo course hoặc lesson?
Trả lời:
Admin thường quản lý quiz theo ngữ cảnh khóa học hoặc bài học. Filter giúp UI quản trị tải dữ liệu đúng phạm vi.

#### Câu 9: Nếu muốn cho phép sửa quiz đã có attempt thì cần giải pháp gì?
Trả lời:
Cần versioning hoặc snapshot câu hỏi/đáp án tại thời điểm attempt để lịch sử làm bài không bị thay đổi.

## Backend Student Quiz Taking API Foundation

### 1. Tóm tắt ngắn gọn

Xây dựng API student làm quiz gồm xem quiz đã publish, bắt đầu attempt, submit đáp án, nhận kết quả và xem lịch sử làm bài.

### 2. Kiến thức phỏng vấn liên quan

Spring Boot REST API, role-based access control, server-side scoring, attempt ownership, answer leakage prevention, DTO response shaping, transactional submit flow.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao quiz detail cho student không được trả `isCorrect`?
Trả lời:
Vì nếu trả `isCorrect`, frontend hoặc network response sẽ làm lộ đáp án đúng trước khi student nộp bài.

#### Câu 2: Vì sao chấm điểm quiz nên làm ở backend?
Trả lời:
Vì dữ liệu từ frontend không đáng tin tuyệt đối. Backend mới có quyền đọc đáp án đúng và quyết định điểm hợp lệ.

#### Câu 3: Attempt ownership check dùng để làm gì?
Trả lời:
Nó đảm bảo user chỉ được submit hoặc xem result của attempt thuộc chính mình, tránh truy cập chéo dữ liệu học tập.

#### Câu 4: Vì sao cần trạng thái `IN_PROGRESS` và `SUBMITTED`?
Trả lời:
Trạng thái giúp backend biết attempt còn được phép submit hay không. Khi đã `SUBMITTED`, backend chặn nộp lại để tránh ghi đè kết quả.

#### Câu 5: Vì sao kiểm tra `maxAttempts` ở lúc start attempt?
Trả lời:
Vì start attempt là thời điểm tạo phiên làm bài mới. Nếu đã hết lượt, backend nên chặn trước khi sinh dữ liệu attempt.

#### Câu 6: Vì sao result API có thể trả correct answer sau khi submit?
Trả lời:
Sau khi bài đã nộp, việc trả đáp án đúng và explanation giúp student học lại lỗi sai. Trước submit thì không được trả.

#### Câu 7: Vì sao quiz chưa publish không nên cho student truy cập?
Trả lời:
Quiz draft có thể chưa đủ câu hỏi, đáp án hoặc chưa được kiểm duyệt. Chỉ quiz `PUBLISHED` mới thuộc trải nghiệm học chính thức.

#### Câu 8: Vì sao `FILL_BLANK` chưa nên tự chấm nếu schema chưa có correct text?
Trả lời:
Vì không có nguồn đáp án chuẩn để so sánh. Nếu tự suy đoán sẽ gây điểm sai và làm user mất tin tưởng.

#### Câu 9: Lịch sử quiz attempt giúp frontend làm gì?
Trả lời:
Nó giúp frontend hiển thị các lần làm bài gần đây, điểm số, trạng thái passed và đường dẫn xem lại result.

## Frontend Student Quiz Taking Integration

### 1. Tóm tắt ngắn gọn

Tích hợp frontend để student xem quiz, bắt đầu attempt, chọn đáp án, submit bài làm, xem kết quả và xem lịch sử quiz gần đây.

### 2. Kiến thức phỏng vấn liên quan

Vue Router, Vue Composition API, reactive form state, API service layer, protected routes, frontend error handling, client-server contract, quiz UX.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao nên tách `quiz.service.js` thay vì gọi API trực tiếp trong component?
Trả lời:
Service layer giúp gom API contract vào một nơi, component gọn hơn và dễ thay đổi endpoint hoặc mock khi test.

#### Câu 2: Vì sao frontend phải start attempt trước khi submit quiz?
Trả lời:
Vì backend cần một `attemptId` để đại diện cho phiên làm bài, kiểm tra owner, trạng thái và lưu kết quả.

#### Câu 3: Vì sao quiz page không được phụ thuộc vào `isCorrect`?
Trả lời:
Vì `isCorrect` không nên tồn tại trong response trước submit. Nếu UI cần field đó để render, nghĩa là contract đang leak đáp án.

#### Câu 4: `reactive({})` phù hợp cho `userAnswers` như thế nào?
Trả lời:
Nó cho phép lưu đáp án theo key `questionId`, cập nhật từng câu độc lập và tính progress dựa trên object answer hiện tại.

#### Câu 5: Vì sao result page nên fetch lại kết quả từ backend thay vì dùng dữ liệu submit response?
Trả lời:
Route result có thể được mở lại sau refresh hoặc từ dashboard history. Fetch theo `quizId/attemptId` giúp page độc lập và bền hơn.

#### Câu 6: Vì sao cần hiển thị trạng thái loading/error riêng cho quiz taking?
Trả lời:
Quiz phụ thuộc nhiều API và permission. Loading/error rõ giúp user hiểu đang xảy ra gì thay vì nhìn màn hình trống.

#### Câu 7: Vì sao attempt history trên dashboard hữu ích?
Trả lời:
Nó giúp student quay lại xem kết quả cũ và nhận biết tiến độ học, biến quiz thành một phần của dashboard học tập.

#### Câu 8: Vì sao route trực tiếp bằng `quizId` vẫn chưa đủ cho flow học bài?
Trả lời:
User đang ở lesson page không biết quiz id. Cần backend/frontend có cách discover quiz theo lesson để hiện CTA đúng lúc.

#### Câu 9: Vì sao nên hỗ trợ fallback cho question type chưa làm UI đầy đủ?
Trả lời:
Fallback giúp hệ thống không crash khi gặp dữ liệu mới, đồng thời giữ scope task nhỏ và minh bạch giới hạn hiện tại.

## Backend Lesson Quiz Discovery API

### 1. Tóm tắt ngắn gọn

Bổ sung API để frontend tìm quiz published theo lesson, giúp lesson learning page hiển thị nút làm quiz hoặc xem kết quả đúng ngữ cảnh.

### 2. Kiến thức phỏng vấn liên quan

Discovery API, resource access control, metadata response design, frontend discoverability, attempt summary, route-driven UX, DTO minimization.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Discovery API khác gì detail API?
Trả lời:
Discovery API giúp frontend biết có những tài nguyên nào để hiển thị CTA. Detail API trả dữ liệu đầy đủ hơn để dùng khi user đã chọn tài nguyên cụ thể.

#### Câu 2: Vì sao discovery quiz không nên trả danh sách answer?
Trả lời:
Vì màn hình lesson chỉ cần biết có quiz hay không. Trả answer vừa nặng vừa tăng rủi ro leak đáp án.

#### Câu 3: Vì sao chỉ trả quiz `PUBLISHED`?
Trả lời:
Quiz draft có thể chưa hoàn chỉnh, không nên xuất hiện trong trải nghiệm học chính thức của student.

#### Câu 4: `remainingAttempts` giúp frontend làm gì?
Trả lời:
Nó giúp frontend quyết định hiển thị nút làm lại hay thông báo hết lượt làm bài.

#### Câu 5: Vì sao cần latest attempt summary trong discovery response?
Trả lời:
Nó giúp UI hiển thị trạng thái gần nhất như đã đạt/chưa đạt, điểm số và nút xem lại kết quả.

#### Câu 6: Vì sao route quiz trực tiếp vẫn chưa đủ cho UX?
Trả lời:
Vì user học trong lesson flow không biết quiz id. Cần CTA tự nhiên từ lesson để user tìm thấy quiz.

#### Câu 7: Access rule của discovery API nên giống API làm quiz không?
Trả lời:
Nên giống, vì chỉ biết quiz tồn tại đôi khi cũng là thông tin cần bảo vệ trong khóa học có quyền truy cập.

#### Câu 8: Nếu lesson có nhiều quiz, service cần chú ý gì?
Trả lời:
Cần chú ý hiệu năng, tránh query lặp quá nhiều cho question count và latest attempt nếu số quiz lớn.

#### Câu 9: Vì sao task tiếp theo nên làm admin quiz UI?
Trả lời:
Vì backend admin API đã có, student UI đã có, nhưng admin/teacher vẫn cần UI để tạo quiz thật mà không phải gọi API thủ công.

---

### 27/09/2026 - Migrate Stitch Design System sang Vue Frontend

**Context:** Cần chuyển đổi visual language từ project tham khảo `stitch_nihongo_friendly_learning` (React + Tailwind v4) sang dự án Vue 3 hiện tại (Tailwind v3) mà không phá vỡ code đang hoạt động.

**Câu hỏi:**

> Làm sao migrate design system từ một project React/Tailwind v4 sang Vue 3/Tailwind v3 mà không tạo xung đột với hệ thống màu Material Design hiện có?

**Câu trả lời chính:**

- Không copy trực tiếp `App.tsx`, `index.css` hay bất kỳ React code nào
- Chỉ trích xuất các giá trị thiết kế (design tokens): màu sắc, font, border-radius
- Đặt prefix `stitch-` cho tất cả tokens mới để tránh xung đột namespace với bộ màu Material Design đang dùng (`primary: #8f0020` vs `stitch-primary: #c1184a`)
- Khai báo CSS variables trong `@layer base` (Tailwind v3 syntax) thay vì `@theme inline` (Tailwind v4)
- Extend `tailwind.config.js` để map variables vào Tailwind classes

**Code/Solution được cung cấp:**

```css
/* main.css - Khai báo design tokens */
@layer base {
  :root {
    --stitch-primary: #c1184a;
    --stitch-background: #faf8f5;
    /* ... 12 tokens khác */
  }
}
```

```javascript
// tailwind.config.js - Extend colors
colors: {
  "stitch-primary": "var(--stitch-primary)",
  "stitch-background": "var(--stitch-background)",
}
```

```vue
<!-- Button.vue - Component sử dụng tokens -->
<button :class="classes" :disabled="disabled">
  <slot />
</button>
<!-- Class: bg-stitch-primary text-stitch-primary-foreground -->
```

**Đánh giá:** ⭐⭐⭐⭐⭐

**Các câu hỏi phỏng vấn rút ra:**

#### Câu 1: Tại sao không replace luôn tokens cũ mà phải thêm prefix?
Trả lời:
Vì hàng trăm dòng code trong các page hiện tại đang reference tokens cũ (ví dụ `bg-primary`, `text-on-surface`). Replace hàng loạt sẽ gây regression khó debug. Dùng prefix cho phép coexist và migrate dần.

#### Câu 2: Tailwind v3 và v4 khác nhau cơ bản ở điểm nào?
Trả lời:
v3 dùng `tailwind.config.js` + directives `@tailwind base/components/utilities`. v4 dùng CSS-native config với `@theme inline` + `@import 'tailwindcss'`, không cần config file riêng.

#### Câu 3: Component Button có bao nhiêu variants và tại sao cần nhiều vậy?
Trả lời:
6 variants (default, secondary, outline, ghost, link, danger). Mỗi variant phục vụ mục đích UX khác nhau: primary cho CTA chính, ghost cho action phụ, outline cho nút cancel, danger cho xóa/hủy.

#### Câu 4: Modal dùng Teleport vào body, có rủi ro gì không?
Trả lời:
Có: nếu body có CSS transform hoặc filter, stacking context vẫn bị ảnh hưởng. Ngoài ra cần cleanup event listener khi unmount (Escape key handler) và restore body scroll.

#### Câu 5: defineProps validator trong Vue 3 có chạy ở production không?
Trả lời:
Không. Validator chỉ chạy ở development mode để cảnh báo dev. Ở production build, Vue bỏ qua validation để tối ưu performance. Đây là lý do cần test kỹ ở dev.

**Follow-up cần hỏi:** Tiếp theo nên refactor page nào đầu tiên để dùng UI components mới? `AdminQuizManagementPage.vue` là ứng viên tốt vì đang dùng nhiều inline CSS classes thủ công.

### 29/09/2026 - Migrate Navbar/Footer từ Stitch sang Vue Frontend

**Context:** Tách navigation inline từ nhiều layout files thành shared components `Navbar.vue` và `Footer.vue`, áp dụng Stitch design tokens, xử lý role-based rendering và mobile accessibility.

**Câu hỏi:**

> Khi navigation code bị duplicate giữa nhiều layouts (MainLayout, StudentLayout), cách tiếp cận nào để refactor mà không phá vỡ routing và auth flow hiện tại?

**Câu trả lời chính:**

- Tạo shared components (`Navbar.vue`, `Footer.vue`) trong `src/components/common/`
- Component nhận state từ `auth.store` qua `computed`, không nhận props từ layout → giảm coupling
- Mỗi layout chỉ cần import `<Navbar />` và `<Footer />`, xóa toàn bộ inline navigation
- Giữ nguyên `vue-router` `<router-link>` thay vì button + `onNavigate` callback (như Stitch React dùng local state)
- Không hiển thị link đến routes chưa có API backend (Flashcards, Games, Leaderboard)
- `AuthLayout` giữ nguyên logic `goBack` riêng, chỉ cập nhật visual classes

**Code/Solution được cung cấp:**

```vue
<!-- Navbar.vue - Role-based computed -->
const isAdmin = computed(() => {
  const roles = user.value?.roles || []
  return roles.includes('ADMIN') || roles.includes('SUPER_ADMIN')
})
const dashboardRoute = computed(() => isAdmin.value ? '/admin/dashboard' : '/student/dashboard')
```

```vue
<!-- Mobile menu - Click outside + Escape -->
const handleEscape = (e) => {
  if (e.key === 'Escape' && menuOpen.value) menuOpen.value = false
}
onMounted(() => {
  document.addEventListener('keydown', handleEscape)
  document.addEventListener('click', handleClickOutside)
})
onUnmounted(() => {
  document.removeEventListener('keydown', handleEscape)
  document.removeEventListener('click', handleClickOutside)
})
```

```vue
<!-- MainLayout.vue - Sau refactor -->
<template>
  <div class="min-h-screen flex flex-col bg-stitch-background">
    <Navbar />
    <main class="flex-1 pt-16 flex flex-col">
      <router-view></router-view>
    </main>
    <Footer />
  </div>
</template>
<script setup>
import Navbar from '@/components/common/Navbar.vue'
import Footer from '@/components/common/Footer.vue'
</script>
```

**Đánh giá:** ⭐⭐⭐⭐⭐

**Các câu hỏi phỏng vấn rút ra:**

#### Câu 1: Tại sao Navbar dùng computed từ store thay vì nhận props từ layout?
Trả lời:
Vì Navbar cần auth state ở mọi layout. Nếu nhận props, mỗi layout phải import store và truyền xuống → code duplicate ở caller. Navbar tự đọc store giữ logic tập trung và giảm coupling giữa layout và navbar.

#### Câu 2: Stitch dùng `onNavigate` callback (local page state), tại sao Vue version dùng `<router-link>` thay thế?
Trả lời:
Vì Stitch là single-page prototype không có real routing. Dự án production cần URL-based navigation (deep links, browser back/forward, SEO). `<router-link>` tích hợp với Vue Router, hỗ trợ `active-class`, lazy loading, và navigation guards.

#### Câu 3: Tại sao loại bỏ link Flashcards/Games mà Stitch có?
Trả lời:
Vì backend chưa có API cho Flashcards/Games. Hiển thị link đến tính năng không tồn tại sẽ gây 404 hoặc blank page, làm mất lòng tin của user. Chỉ hiển thị link khi route + API đã sẵn sàng.

#### Câu 4: Event listener cleanup trong onUnmounted quan trọng thế nào?
Trả lời:
Rất quan trọng. Nếu không cleanup, khi user navigate sang layout khác (ví dụ AuthLayout), Navbar bị destroy nhưng listener vẫn còn trên document → handler reference component đã dead → memory leak và có thể gây lỗi runtime.

#### Câu 5: `@click.stop` trên mobile menu container giải quyết vấn đề gì?
Trả lời:
Ngăn click bên trong menu bubble lên document và trigger `handleClickOutside`. Không có `.stop`, user click link trong menu → menu đóng trước khi navigation → UX bị broken (menu flash close nhưng không navigate).

**Follow-up cần hỏi:** Tiếp theo nên refactor `AdminLayout.vue` để cũng dùng Stitch tokens không? Hay giữ nguyên vì admin panel có visual language riêng (dark sidebar)?


### 30/09/2026 - Migrate HomePage & CoursesPage từ Stitch sang Vue Frontend (API Integration)

**Context:** Chuyển đổi visual language của HomePage và CourseListPage sang Stitch design system, đồng thời thay thế hardcoded course data bằng API thực, thêm URL query sync, search/filter/sort/pagination.

**Câu hỏi:**

> Làm sao migrate một trang listing (CoursesPage) từ prototype Stitch (mock data, local state) sang production Vue (real API, URL-based state) mà giữ đúng visual language?

**Câu trả lời chính:**

- Chỉ lấy visual language (layout, colors, typography, component structure) từ Stitch
- Thay toàn bộ `allCourses` hardcoded array bằng `CourseService.getCourses(params)` gọi API thật
- Thay `useState` (React local state) bằng `ref`/`reactive` (Vue) + `route.query` sync (URL state)
- Thay `onNavigate('courseDetail')` callback bằng `<router-link :to="/courses/${c.slug}">` cho SEO
- Thay client-side `filter().sort()` bằng server-side params: `keyword`, `level`, `courseType`, `sort` → Spring Data Pageable xử lý
- Xử lý loading/error/empty states mà Stitch prototype không có

**Code/Solution được cung cấp:**

```javascript
// URL sync: State → URL
const updateUrl = () => {
  const query = {}
  if (filters.keyword) query.keyword = filters.keyword
  if (filters.level) query.level = filters.level
  if (filters.sort !== 'id,desc') query.sort = filters.sort
  if (currentPage.value > 0) query.page = currentPage.value
  router.replace({ query }).catch(() => {})
}

// URL sync: URL → State  
const syncFiltersFromUrl = () => {
  filters.keyword = route.query.keyword || ''
  filters.level = route.query.level || ''
  filters.sort = route.query.sort || 'id,desc'
  currentPage.value = parseInt(route.query.page) || 0
}

// Prevent infinite loop
watch(() => route.query, (newQ, oldQ) => {
  if (JSON.stringify(newQ) !== JSON.stringify(oldQ)) {
    syncFiltersFromUrl()
    fetchCourses()
  }
})
```

```vue
<!-- Sort dropdown gửi đúng format Spring Data Pageable -->
<select v-model="filters.sort" @change="onFilterChange">
  <option value="id,desc">Mới nhất</option>
  <option value="totalStudents,desc">Phổ biến nhất</option>
  <option value="averageRating,desc">Đánh giá cao nhất</option>
  <option value="originalPrice,asc">Giá thấp đến cao</option>
</select>
```

**Đánh giá:** ⭐⭐⭐⭐⭐

**Các câu hỏi phỏng vấn rút ra:**

#### Câu 1: Tại sao dùng `router.replace()` thay vì `router.push()` khi thay đổi filter?
Trả lời:
`replace()` không tạo history entry mới. Nếu dùng `push()`, mỗi lần click filter tạo 1 entry → user phải bấm Back 10 lần chỉ để quay lại trang trước. `replace()` chỉ thay đổi URL hiện tại, Back button vẫn quay về trang thực sự trước đó.

#### Câu 2: Client-side filtering (Stitch) vs Server-side filtering (production) — khi nào dùng cái nào?
Trả lời:
Client-side khi: dataset nhỏ (< 100 items), đã load hết, cần instant response. Server-side khi: dataset lớn (hàng ngàn courses), cần pagination, sort theo DB index. Production app với database luôn nên server-side để tránh load toàn bộ data lên client.

#### Câu 3: Tại sao HomePage fetch 3 courses thay vì dùng hardcoded như Stitch?
Trả lời:
Vì hardcoded data sẽ stale — không phản ánh khóa học mới được publish. Gọi API `size=3` đảm bảo hiển thị khóa học thực tế, cập nhật tự động khi admin thêm/sửa/xóa. Trade-off: thêm 1 API call nhưng data luôn fresh.

#### Câu 4: Watch route.query có thể gây infinite loop như thế nào?
Trả lời:
Flow: filter change → updateUrl() (router.replace) → route.query thay đổi → watch fire → syncFiltersFromUrl() → fetchCourses() → nếu fetchCourses gọi updateUrl() lại → loop. Fix: so sánh JSON.stringify(new, old) hoặc dùng flag `isUpdatingUrl`.

#### Câu 5: `sort=totalStudents,desc` — Spring Boot parse cái này như thế nào?
Trả lời:
Spring Data Web Support có `SortHandlerMethodArgumentResolver` tự parse query param `sort` thành `Sort` object. Format: `sort=property,direction`. Có thể truyền nhiều sort: `sort=level,asc&sort=title,desc`. Tất cả được inject vào `Pageable` parameter trong Controller.

**Follow-up cần hỏi:** Tiếp theo nên migrate `CourseDetailPage.vue` sang Stitch visual language không? Page này hiện đang dùng Material Design tokens và có logic enroll phức tạp.


### 01/10/2026 - Migrate CourseDetailPage từ Stitch sang Vue Frontend (Enrollment Flow + Testing)

**Context:** Chuyển đổi CourseDetailPage sang Stitch visual language, kết nối enrollment API thật, xử lý các edge cases (guest redirect, duplicate request, already enrolled), và viết test cho các trạng thái chính.

**Câu hỏi:**

> Làm sao migrate một trang course detail có enrollment logic phức tạp từ prototype sang production mà không tạo fake data?

**Câu trả lời chính:**

- Lấy visual language (hero banner, enrollment card, accordion) từ Stitch nhưng **loại bỏ mọi mock data** (fake reviews, hardcoded sections, fake enrollment state)
- Giữ nguyên API integration đã có: `CourseService.getCourseBySlug()`, `StudentService.getMyCourses()`, `CourseService.enrollFreeCourse()`
- Enrollment logic phân nhánh rõ: Guest → redirect `/login?redirect=fullPath`, Student chưa enroll → call API, Student đã enroll → "Tiếp tục học"
- Xử lý edge case: `isEnrolling` flag chống duplicate click, error message detection ("đã ghi danh") → auto set enrolled state
- Backend chưa có Review API → **không render fake reviews** — chỉ hiển thị `averageRating` từ course data

**Code/Solution được cung cấp:**

```javascript
// Pinia testing: phải set STATE, không set GETTER
// ❌ Sai:
initialState: { auth: { isAuthenticated: true } }
// ✅ Đúng:
initialState: { auth: { accessToken: 'token', user: { roles: ['STUDENT'] } } }

// flushPromises drain toàn bộ promise chain
import { flushPromises } from '@vue/test-utils'
const wrapper = mount(Component, { global: { plugins: [pinia, router] } })
await flushPromises() // Đợi fetchCourseDetail() + checkEnrollmentStatus()
```

```vue
<!-- Accordion toggle pattern: single ref, chỉ 1 section mở -->
<button @click="toggleSection(i)">
  <span :class="{ 'rotate-90': openSection === i }">▶</span>
</button>
<div v-if="openSection === i">...lessons...</div>

<script setup>
const openSection = ref(0) // Default mở section đầu
const toggleSection = (idx) => {
  openSection.value = openSection.value === idx ? null : idx
}
</script>
```

**Đánh giá:** ⭐⭐⭐⭐⭐

**Các câu hỏi phỏng vấn rút ra:**

#### Câu 1: Tại sao set `isAuthenticated: true` trong Pinia test initialState không hoạt động?
Trả lời:
Vì `isAuthenticated` là getter (computed), không phải state. `createTestingPinia({ initialState })` chỉ hydrate state fields. Getter tự tính từ state: `isAuthenticated: (state) => !!state.accessToken`. Phải set `accessToken: 'token'` để getter evaluate thành `true`.

#### Câu 2: `flushPromises()` khác `nextTick()` như thế nào trong Vue test?
Trả lời:
`nextTick()` chỉ đợi DOM reactive update (microtask từ Vue reactivity). `flushPromises()` drain toàn bộ microtask queue bao gồm cả Promises từ API calls. Khi component `onMounted` gọi API rồi chain thêm API khác, chỉ `flushPromises()` đảm bảo cả chain hoàn thành.

#### Câu 3: Làm sao ngăn user click enroll 2 lần gây duplicate enrollment?
Trả lời:
Frontend: `isEnrolling` ref set `true` trước API call, bind `:disabled="isEnrolling"` vào button, set `false` trong `finally`. Backend: `@Transactional` + unique constraint trên `(student_id, course_id)` trong enrollment table để đảm bảo idempotency ngay cả khi frontend bypass.

#### Câu 4: Tại sao dùng `route.fullPath` thay vì `route.path` cho redirect URL?
Trả lời:
`fullPath` = path + query + hash (`/courses/n5?tab=reviews#section-3`). `path` chỉ có pathname. Dùng `fullPath` giữ nguyên context (filter, tab, scroll position) khi user quay lại sau login, UX tốt hơn nhiều.

#### Câu 5: Khi nào nên loại bỏ UI component từ design prototype thay vì giữ lại với placeholder?
Trả lời:
Loại bỏ khi: (1) Backend API chưa tồn tại và không có timeline rõ ràng, (2) Hiển thị fake data gây nhầm lẫn cho user (fake reviews = đánh lừa), (3) Component phức tạp sẽ tốn effort maintain. Giữ placeholder khi: API sắp có và cần UI skeleton sẵn, hoặc component đơn giản (ví dụ "Coming soon" badge).

**Follow-up cần hỏi:** Backend cần bổ sung Review API (POST/GET reviews cho course) để enable lại review section trên CourseDetailPage không? Hay để phase sau?


#### Câu 6: Làm thế nào frontend bóc tách và hiển thị lỗi validation 422 từ backend?
Trả lời:
Catch `error.response` (để tránh network errors). Backend Spring Boot trả về object chứa `result: { fieldName: errorMessage }`. Frontend duyệt qua keys của object này và gán trực tiếp vào reactive state (`fieldErrors.value[key] = data.result[key]`), sau đó dùng `v-if="fieldErrors[key]"` để render text lỗi ngay bên dưới thẻ `<input>` tương ứng, mang lại UX trực quan nhất thay vì chỉ gộp chung vào 1 alert thông báo lỗi form tổng quát.

#### Câu 7: Axios ném ra object lỗi gì khi bị mất kết nối mạng? Làm sao phân biệt nó với lỗi từ backend?
Trả lời:
Khi mất kết nối, Axios throw một `Error` với property `isAxiosError: true`. Đặc biệt, vì server không trả về response, property `error.response` sẽ bị `undefined`, thay vào đó `error.request` sẽ được gán bằng instance của `XMLHttpRequest` (hoặc ClientRequest trong Node). Ta phân biệt bằng cách check: `if (error.response)` -> lỗi backend, `else if (error.request)` -> lỗi mất mạng/CORS/Server dead.


#### Câu 8: Khi trang Dashboard cần gọi 3 API cùng lúc, nếu 1 API lỗi thì xử lý thế nào để trang vẫn render được?
Trả lời:
Dùng `Promise.all` nhưng wrap các API không critical bằng `.catch(() => null)`. Ví dụ: `QuizService.getMyQuizAttempts().catch(() => null)`. API chính (`getDashboardProgress`, `getMyCourses`) không catch → nếu lỗi sẽ throw ra catch block chung hiển thị error page. API phụ trả về `null` → code kiểm tra `if (result?.data?.code === 1000)` trước khi dùng, widget phụ đơn giản ẩn đi nếu data không có.

#### Câu 9: Khi component Vue dùng Pinia store nhưng test bị lỗi "getActivePinia() was called but there was no active Pinia", nguyên nhân và cách fix?
Trả lời:
Nguyên nhân: `mount()` không cung cấp Pinia plugin. Vue component gọi `useAuthStore()` trong `<script setup>` nhưng không có Pinia instance active. Fix: thêm `createTestingPinia()` vào `global.plugins` khi mount. Nếu cần state ban đầu: `createTestingPinia({ initialState: { auth: { user: { fullName: "Test" }, accessToken: "token" } } })`. Lưu ý: `isAuthenticated` là getter computed từ `!!accessToken`, không set trực tiếp được trong initialState.

#### Câu 10: Khi migrate từ prototype sang production, tiêu chí nào để quyết định loại bỏ một feature UI?
Trả lời:
Ba tiêu chí: (1) Backend API chưa tồn tại và không có timeline rõ ràng → loại bỏ. (2) Dữ liệu hiển thị là mock/fake và có thể gây nhầm lẫn cho user thật → loại bỏ. (3) Feature phức tạp cần maintain code dead dài hạn (charts, badge systems) → loại bỏ, giữ reference trong prototype. Ngược lại, nếu API sắp có trong sprint tiếp theo và UI đơn giản (1 placeholder text), có thể giữ lại với label "Coming soon".


### 06/10/2026 - Migrate Admin Workspace sang Stitch Design (Full Module)

**Context:** Chuyển đổi toàn bộ 6 trang admin + 5 modal form + AdminLayout sang Stitch dark theme. Kết nối AdminService API thật cho Dashboard, User Management, Course CRUD (với cấu trúc 3 cấp), Quiz Management, và Quiz Builder. Backend có Data Isolation pattern bảo vệ Teacher chỉ thao tác trên course mình sở hữu.

**Câu hỏi:**

> Khi migrate admin workspace từ prototype sang production, chiến lược tổ chức service layer và CRUD modal nào hiệu quả nhất?

**Câu trả lời chính:**

- Centralize mọi admin API call vào 1 file `admin.service.js` (~30 methods), chia theo comment section (Dashboard, Users, Courses, Sections, Lessons, Resources, Quizzes, Questions, Answers). Không tách file khi quy mô MVP.
- Mỗi entity dùng 1 modal form component riêng (`CourseFormModal`, `LessonFormModal`...) nhận prop `editingEntity` để phân biệt create vs update mode.
- Dữ liệu cây (Course → Section → Lesson → Resource) dùng lazy-loading: chỉ fetch cấp con khi user expand accordion.
- Status workflow (DRAFT → PUBLISHED → HIDDEN → ARCHIVED) dùng endpoint riêng cho mỗi transition (`PUT /publish`, `PUT /hide`), không cho update status trực tiếp trong PUT body.
- Backend `checkDataIsolation()` đảm bảo TEACHER chỉ thao tác trên course mình sở hữu. Frontend chỉ cần hiển thị error 403 thân thiện.

**Code/Solution được cung cấp:**

```javascript
// Lazy-loading tree: thêm UI state vào API response
sections.value = sectionRes.data.result.map(sec => ({
  ...sec,
  isExpanded: false,
  isLoadingLessons: false,
  lessons: []
}))

// Expand accordion → fetch lần đầu → cache
const toggleSection = async (section) => {
  section.isExpanded = !section.isExpanded
  if (section.isExpanded && section.lessons.length === 0) {
    section.isLoadingLessons = true
    const res = await AdminService.getLessonsBySection(section.id)
    section.lessons = res.data.result || []
    section.isLoadingLessons = false
  }
}
```

```java
// Backend Data Isolation: ADMIN bypass, TEACHER check ownership
private void checkDataIsolation(Course course) {
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    boolean isAdminOrSuperAdmin = auth.getAuthorities().stream()
        .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") 
                    || a.getAuthority().equals("ROLE_SUPER_ADMIN"));
    if (!isAdminOrSuperAdmin) {
        if (!course.getTeacher().getEmail().equals(auth.getName())) {
            throw new AppException(ErrorCode.DATA_ISOLATION_FORBIDDEN);
        }
    }
}
```

```javascript
// Confirmation dialog pattern trước destructive action
const handleDelete = async (quiz) => {
  if (!window.confirm(`CẢNH BÁO: Xóa bài tập "${quiz.title}"?`)) return
  actionError.value = ''
  isProcessingId.value = quiz.id
  try {
    await AdminService.deleteQuiz(quiz.id)
    // Optimistic UI: update local state ngay
    quizzes.value.find(q => q.id === quiz.id).status = 'ARCHIVED'
  } catch (error) {
    actionError.value = getApiErrorMessage(error, 'Không thể xóa.')
  } finally {
    isProcessingId.value = null
  }
}
```

**Đánh giá:** ⭐⭐⭐⭐⭐

**Các câu hỏi phỏng vấn rút ra:**

#### Câu 1: Tại sao backend Data Isolation check không nên dựa vào frontend hide UI?
Trả lời:
Frontend có thể bypass bằng DevTools, Postman, script. Backend phải là single source of truth cho authorization. Frontend ẩn UI chỉ là UX convenience (tránh user nhìn thấy nút không dùng được), không phải security measure. Nguyên tắc: "Never trust the client."

#### Câu 2: Khi admin page có cấu trúc cây Course → Section → Lesson → Resource, tại sao không fetch toàn bộ cây trong 1 API call?
Trả lời:
(1) Payload lớn: 1 course có 10 sections × 10 lessons × 5 resources = 500 objects. (2) Latency cao: user chỉ cần xem 1-2 sections, fetch 500 objects lãng phí. (3) Backend query nặng: JOIN nhiều bảng. Lazy-loading giảm initial load, chỉ fetch khi cần. Trade-off: nhiều HTTP requests hơn, nhưng mỗi request nhỏ và nhanh.

#### Câu 3: Tại sao dùng endpoint riêng `PUT /publish` thay vì cho update status trong `PUT /quizzes/{id}`?
Trả lời:
(1) Business validation riêng: publish cần check quiz có questions, có correct answers. (2) Audit trail rõ ràng: log "user X published quiz Y" vs "user X updated quiz Y (và có thể đã thay status)". (3) Tránh accidental publish: admin sửa title rồi vô tình gửi `status: PUBLISHED` trong body. (4) Idempotency và atomicity: endpoint riêng đảm bảo 1 action, 1 kết quả.

#### Câu 4: Làm sao xử lý inline error cho từng row trong bảng admin khi thao tác CRUD thất bại?
Trả lời:
Dùng pattern `isProcessingId` ref: set ID của entity đang xử lý trước API call, disable button của row đó, hiển thị error banner chung phía trên bảng nếu thất bại (vì inline error cho từng row phức tạp hơn), reset `isProcessingId = null` trong finally block. Pattern này vừa đơn giản vừa ngăn user click nhiều entity cùng lúc.

#### Câu 5: Khi modal form admin cần phân biệt Create vs Update mode, pattern nào tốt nhất?
Trả lời:
Truyền prop `editingEntity` (Object hoặc null). Dùng `computed(() => !!props.editingEntity)` để xác định `isEditMode`. `onMounted()` prefill form nếu `editingEntity` có giá trị. Cùng 1 form, cùng 1 component, submit gọi `createX()` hoặc `updateX()` tuỳ mode. Emit `'saved'` cho parent reload data. Pattern này giảm duplicate code so với tạo 2 modal riêng.

**Follow-up cần hỏi:** Backend cần bổ sung search/filter API cho admin quiz list (theo courseId, status) không? Hiện tại frontend chỉ phân trang mà chưa có filter vì API chưa hỗ trợ.


---

## 07/10/2026 - Frontend Regression Testing & Test Strategy

**Context:** Sau khi migrate toàn bộ admin workspace sang Stitch UI, cần bổ sung regression test coverage. Gặp nhiều test failures do DOM structure thay đổi, mock method names sai, và route param types không khớp.

**Câu hỏi:**

> Khi UI thay đổi (migrate design system), toàn bộ test bị gãy. Làm sao tổ chức test strategy để giảm thiểu tình trạng này?

**Câu trả lời chính:**

- **Tầng 1 — Test behavior, không test structure:** Assert "user click nút → API được gọi đúng" thay vì "DOM có element với class `.btn-complete`". Behavior ít thay đổi hơn class names.
- **Tầng 2 — Dùng text content selectors:** `wrapper.findAll('button').find(b => b.text().includes('Nộp bài'))` bền hơn `.find('.btn-submit')`.
- **Tầng 3 — Stub child components:** Khi test page, stub các child components không liên quan để isolate test scope. `LearningCurriculumSidebar` bị crash → stub nó.
- **Tầng 4 — `flushPromises()` thay vì `setTimeout`:** `flushPromises()` drain tất cả microtask queue, ổn định hơn hardcoded delay.

**Đánh giá:** ⭐⭐⭐⭐⭐

**Các câu hỏi phỏng vấn rút ra:**

#### Câu 1: Vue Router guard `beforeEach` trả về gì khi cho phép navigate?
Trả lời:
Trả về `undefined` (hoặc không return gì). Trả string path = redirect đến path đó. Trả `false` = cancel navigation. Nhiều developer nhầm lẫn trả `true` = allow, nhưng convention của Vue Router là `undefined` = allow.

#### Câu 2: `useRoute().params.id` trả về kiểu gì?
Trả lời:
Luôn trả về `string`, không phải `number`. URL params luôn là string. Nếu backend cần number, frontend phải `parseInt()` hoặc backend tự parse. Test phải match: `toHaveBeenCalledWith('1')` không phải `toHaveBeenCalledWith(1)`.

#### Câu 3: Tại sao dùng `flushPromises()` thay vì `await nextTick()` trong Vue test?
Trả lời:
`nextTick()` chỉ flush 1 DOM update cycle. `flushPromises()` drain toàn bộ Promise/microtask queue, bao gồm async API calls trong `onMounted()`. Khi test component có `onMounted` → fetch data → update ref → re-render, cần `flushPromises()` vì có nhiều async layers.

#### Câu 4: Khi viết mock cho service, điều gì dễ sai nhất?
Trả lời:
(1) Tên method không khớp code thật (mock `getQuizToTake` nhưng code gọi `getQuiz`). (2) Response structure sai (mock `{ id: 999 }` nhưng code đọc `result.attemptId`). (3) Quên mock tất cả methods được gọi trong lifecycle (component gọi 3 API trong `onMounted`, chỉ mock 2). Giải pháp: luôn grep code production để xác nhận method names và response structure trước khi viết mock.

**Follow-up cần hỏi:** Nên dùng `data-testid` attributes để stabilize selectors hay text-based selectors là đủ cho project quy mô MVP?

---

## 08/10/2026 - Web Performance Optimization (Asset, Font, Image)

**Context:** Phân tích production build phát hiện logo.png (728KB cho icon 32×32px), 2 ảnh nền hotlink từ Unsplash, và Material Symbols dùng `display=block` gây FOIT. Tiến hành tối ưu toàn diện mà không thay đổi visual identity.

**Câu hỏi:**

> Khi audit một web app trước production, cần kiểm tra những gì liên quan đến static assets?

**Câu trả lời chính:**

- **Image format & kích thước:** Ảnh PNG lớn (>100KB) nên chuyển sang WebP. Ảnh dùng ở kích thước nhỏ (32×32) không cần file gốc 1024×1024.
- **Hotlinks:** Mọi URL trỏ ra external domain (Unsplash, Imgur, ...) cần được tải về self-host. Rủi ro: die link, thêm DNS lookup, vi phạm license.
- **Lazy loading:** Ảnh below-the-fold cần `loading="lazy"`. Ảnh above-the-fold (hero, logo) KHÔNG lazy load vì ảnh hưởng LCP.
- **Font loading strategy:** `display=swap` cho text fonts, cân nhắc `display=swap` cả cho icon fonts nếu chấp nhận FOUT thay vì FOIT.
- **Build output audit:** Kiểm tra Vite build output để phát hiện file lớn bất thường trong bundle.

**Đánh giá:** ⭐⭐⭐⭐⭐

**Các câu hỏi phỏng vấn rút ra:**

#### Câu 1: Tại sao không nên hotlink ảnh từ Unsplash trong production?
Trả lời:
(1) Unsplash có thể thay đổi URL hoặc xóa ảnh bất cứ lúc nào. (2) Mỗi request thêm DNS lookup (~50-200ms). (3) Không thể tối ưu format/kích thước ảnh theo nhu cầu. (4) Không cache ở build time — Vite hash static assets cho long-term caching, nhưng ảnh hotlink bypass cơ chế này. (5) Vi phạm Unsplash ToS nếu dùng hotlink thay vì download.

#### Câu 2: `loading="lazy"` có nên dùng cho mọi thẻ `<img>` không?
Trả lời:
Không. Chỉ dùng cho ảnh below-the-fold (ảnh không nằm trong viewport ban đầu). Ảnh above-the-fold (hero banner, logo navbar) nếu lazy load sẽ trì hoãn LCP (Largest Contentful Paint) — một Core Web Vital quan trọng. Browser cần biết ảnh nào critical để preload.

#### Câu 3: WebP so với PNG/JPEG có trade-off gì?
Trả lời:
WebP ưu điểm: (1) Nhỏ hơn 25-35% so với PNG, 25-34% so với JPEG ở cùng chất lượng. (2) Hỗ trợ transparency (như PNG) và animation (như GIF). Nhược điểm: (1) Browser cũ (IE11) không hỗ trợ — cần `<picture>` với fallback JPEG/PNG. (2) Chất lượng decode hơi chậm hơn JPEG trên thiết bị yếu. (3) Editing ecosystem (Photoshop plugin) ít hơn. Trong 2026, browser support đã ~97%, trade-off gần như không đáng kể.

#### Câu 4: `font-display: swap` vs `block` — khi nào chọn cái nào?
Trả lời:
`swap`: Text hiện ngay bằng fallback font, swap khi web font ready. Tốt cho content text vì user đọc được nội dung ngay (tốt cho CLS, FCP). `block`: Text ẩn hoàn toàn 3s — nếu font tải chậm, user thấy trang trắng. Từng được prefer cho icon fonts (tránh hiện ký tự fallback vô nghĩa), nhưng thực tế `swap` vẫn tốt hơn vì 3s invisible text tệ hơn 200ms chữ fallback.

**Follow-up cần hỏi:** Nên dùng `<picture>` element với fallback cho browser cũ hay chấp nhận WebP-only ở thời điểm 2026?

---

## 09/10/2026 - Flashcard Module: SRS, Idempotency, Timezone

**Context:** Triển khai hệ thống Flashcard hoàn chỉnh từ database schema đến Vue UI, bao gồm thuật toán Spaced Repetition, cơ chế idempotency cho API review, và timezone-aware scheduling.

**Câu hỏi:**

> Thiết kế API cho hệ thống flashcard SRS cần xử lý những gì ngoài CRUD cơ bản?

**Câu trả lời chính:**

- **SRS State Management:** Mỗi cặp `(user, flashcard)` cần lưu `ease_factor` và `interval_days` riêng biệt (bảng `flashcard_progress`), không phải global hay per-deck. Giá trị thay đổi sau mỗi review dựa trên difficulty.
- **Idempotency:** API `POST /reviews` phải kèm `idempotencyKey` (client-generated UUID + timestamp). Server check key trước khi xử lý — nếu đã tồn tại, return 200 OK mà không tính lại interval. Ngăn double-review khi retry.
- **Timezone:** Client gửi timezone string (ví dụ `"Asia/Ho_Chi_Minh"`). Server convert "đầu ngày local + interval" thành UTC trước khi lưu. Query due cards chỉ cần so sánh `next_review_time <= NOW()` (UTC). Fallback UTC nếu timezone string invalid.
- **Counting Due Cards:** Dùng phương pháp đếm bù `total - notDue` thay vì LEFT JOIN phức tạp.

**Đánh giá:** ⭐⭐⭐⭐⭐

**Các câu hỏi phỏng vấn rút ra:**

#### Câu 1: Tại sao `ease_factor` có lower bound 1.3 trong SRS?
Trả lời:
Nếu `ease_factor` giảm về 1.0 hoặc thấp hơn, `interval * ease_factor` sẽ không tăng (hoặc giảm) → thẻ bị "kẹt" ở cùng interval vĩnh viễn. Lower bound 1.3 đảm bảo interval luôn tăng ít nhất 30% mỗi lần user trả lời EASY, tránh hiện tượng thẻ lặp mãi. Giá trị 1.3 lấy từ thuật toán SM-2 (SuperMemo 2) đã được kiểm chứng qua nghiên cứu về bộ nhớ dài hạn.

#### Câu 2: Idempotency key nên sinh ở client hay server? Tại sao?
Trả lời:
Phải sinh ở CLIENT. Lý do: mục đích của idempotency key là gắn kết 1 hành động user (click "Dễ") với 1 key duy nhất. Nếu server sinh key, thì 2 request retry sẽ có 2 key khác nhau → server xử lý 2 lần → mất idempotency. Client sinh 1 key khi user click, rồi kèm cùng key đó trong mọi retry → server chỉ xử lý lần đầu. Format thường dùng: `${action}_${entityId}_${timestamp}_${random}`.

#### Câu 3: Tại sao lưu thời gian dưới UTC trong DB thay vì local timezone?
Trả lời:
(1) Tránh ambiguity khi DST thay đổi — ví dụ 2:30 AM có thể xảy ra 2 lần trong ngày DST fall back. (2) User có thể di chuyển giữa các timezone — nếu lưu local time, "ngày mai 00:00" bị sai khi user đổi timezone. (3) Query `WHERE next_review_time <= NOW()` hoạt động chính xác với UTC mà không cần biết timezone hiện tại. (4) Chuẩn hóa — toàn bộ thời gian trong DB so sánh được trực tiếp mà không cần convert.

#### Câu 4: `@Builder.Default` trong Lombok khác gì với chỉ gán giá trị mặc định cho field?
Trả lời:
Khi dùng `@Builder` mà không có `@Builder.Default`, Lombok bỏ qua hoàn toàn giá trị khởi tạo của field (`= 2.5`). Gọi `.build()` sẽ cho giá trị `null` (hoặc `0` cho primitive). `@Builder.Default` báo cho Lombok biết: "Nếu field này không được set trong builder, dùng giá trị khởi tạo." Trong project: `easeFactor = 2.5` và `intervalDays = 0` cần `@Builder.Default` vì entity được tạo bằng `.builder()` thay vì constructor.

#### Câu 5: Tại sao getDueCards() dùng Java Stream filter thay vì viết 1 custom SQL query?
Trả lời:
Trade-off giữa simplicity và performance. Với batch size giới hạn (20 cards, deck ~100-500 thẻ), load tất cả + filter trong Java là chấp nhận được và dễ đọc/test hơn. Custom SQL sẽ yêu cầu LEFT JOIN phức tạp (`flashcards LEFT JOIN progress ON ... WHERE progress.id IS NULL OR progress.next_review_time <= :now`). Ở quy mô lớn (10K+ thẻ/deck), nên chuyển sang native query với pagination. Hiện tại `.limit(20)` đảm bảo response nhẹ.

**Follow-up cần hỏi:** Nên cache `getUserDecks()` (tính dueCards) bằng Redis không? Nếu có, invalidation strategy nào phù hợp khi user review xong 1 thẻ?

---

## 10/10/2026 - Leaderboard System: Server-Authoritative Scoring, Time-Range Ranking, Privacy & Caching

**Context:** Thiết kế hệ thống leaderboard hoàn chỉnh cho ứng dụng học tiếng Nhật: XP được tính phía server khi user hoàn thành bài học/quiz/flashcard, bảng xếp hạng dynamic theo tuần/tháng/all-time, privacy opt-out, streak tracking, và pagination.

**Câu hỏi:**

> Thiết kế bảng xếp hạng cho ứng dụng giáo dục với 100K users. Cần xử lý chống gian lận, time-based ranking, privacy, và performance.

**Câu trả lời chính:**

- **Server-Authoritative Scoring:** XP chỉ được cộng bên trong service layer khi action xảy ra thực sự (lesson completed, quiz passed). Không có endpoint nào cho client gửi điểm trực tiếp. Idempotency bằng `(user_id, activity_type, reference_id)` ngăn cộng trùng.
- **Pre-Aggregated Scores:** Lưu tổng XP theo period vào bảng riêng (`user_scores`) thay vì `SUM()` mỗi lần query. Write thêm 3 UPDATE (ALL_TIME, WEEKLY, MONTHLY) nhưng read cực nhanh nhờ composite index `(period_type, period_value, total_xp DESC)`.
- **Time Range Ranking:** Period value dùng ISO-8601 week (`"2026-W41"`) và month (`"2026-10"`). Tự động tạo record mới cho mỗi period khi user hoạt động lần đầu trong tuần/tháng mới.
- **Privacy:** Cột `is_private_leaderboard` trên User. JPQL query JOIN FETCH + filter `u.isPrivateLeaderboard = false` ngay trong DB (không filter Java) → tránh N+1 và load dữ liệu dư thừa. User private vẫn tích XP bình thường.
- **Rank Calculation:** Dùng `COUNT(*) + 1 WHERE totalXp > myXp` cho rank cá nhân (efficient khi chỉ cần 1 user). `ORDER BY + LIMIT + OFFSET` cho danh sách top N.
- **Caching:** `@Cacheable(value = "leaderboard", key = ...)` giảm DB load. Nhưng cần lưu ý `currentUser` logic bên trong cached method gây bug isMe flag.

**Đánh giá:** ⭐⭐⭐⭐⭐

**Các câu hỏi phỏng vấn rút ra:**

#### Câu 1: Tại sao không để client gửi request cộng điểm?
Trả lời:
Bất kỳ HTTP request nào client gửi đều có thể bị giả mạo — dù có JWT auth, user vẫn là chủ hợp lệ của token. Nếu có endpoint `POST /api/scores { xp: 99999 }`, user chỉ cần mở DevTools hoặc cURL để tự cộng. Giải pháp: KHÔNG expose endpoint cộng điểm. XP được cộng bên trong `LearningServiceImpl.upsertLessonProgress()`, `QuizLearningServiceImpl.submitAttempt()`, `FlashcardServiceImpl.reviewCard()` — nơi server đã xác thực rằng hành động thực sự xảy ra.

#### Câu 2: Pre-aggregated score bị sai (do bug hoặc race condition) thì fix như thế nào?
Trả lời:
Bảng `learning_activities` đóng vai trò event log (source of truth). Khi phát hiện score sai, chạy batch job: `UPDATE user_scores SET total_xp = (SELECT SUM(xp_amount) FROM learning_activities WHERE user_id = ... AND created_at trong period)`. Đây là lý do bảng activity phải lưu đầy đủ `activity_type`, `xp_amount`, `created_at` — để reconstruct lại bất kỳ lúc nào. Pattern này gọi là **Event Sourcing Lite**: không full CQRS nhưng giữ event log để recalculate khi cần.

#### Câu 3: Tại sao dùng `IsoFields.WEEK_OF_WEEK_BASED_YEAR` thay vì `ChronoField.ALIGNED_WEEK_OF_YEAR`?
Trả lời:
`ALIGNED_WEEK_OF_YEAR` đếm tuần bắt đầu từ ngày 1/1 (W1 = 1/1-7/1, W2 = 8/1-14/1, ...) — không quan tâm thứ trong tuần, có thể bắt đầu giữa tuần. `WEEK_OF_WEEK_BASED_YEAR` (ISO-8601) đếm tuần bắt đầu từ thứ Hai, tuần 1 phải chứa ≥ 4 ngày của năm mới. ISO-8601 là chuẩn quốc tế (được dùng bởi Google Calendar, MySQL `YEARWEEK()`, Jira sprint, v.v.). Dùng chuẩn ISO đảm bảo consistency khi tích hợp với API/hệ thống khác.

#### Câu 4: Streak logic: nếu user ở timezone UTC+7 hoạt động 23:30 rồi 00:30 (cùng ngày UTC nhưng khác ngày local), xử lý sao?
Trả lời:
Đây là tradeoff. Server dùng UTC → user có thể mất streak dù theo giờ local họ đã hoạt động 2 ngày liên tiếp. Giải pháp: (1) **Nhận timezone từ client** (giống FlashcardService): tính ngày theo timezone user. (2) **Grace period**: cho phép "ngày" kéo dài 26-28 giờ thay vì 24 giờ. (3) **Streak freeze**: cho user 1 lần bỏ qua/tuần. (4) **Chấp nhận UTC**: đơn giản nhất, phù hợp khi user chủ yếu ở cùng 1 timezone (ví dụ app nội bộ Việt Nam). Project hiện chọn UTC cho đơn giản — có thể nâng cấp sau.

#### Câu 5: `@Cacheable` + `getCurrentUser()` trong cùng method gây bug gì?
Trả lời:
`@Cacheable` cache kết quả method dựa trên key. Nếu key là `"ALL_TIME-0-50"` (không chứa userId), user A load leaderboard → cached. User B load → lấy cache của user A → `isMe = true` cho user A thay vì B. Cách fix: (1) Thêm userId vào cache key: `key = "#timeframe + '-' + #page + '-' + #size + '-' + @currentUserService.getId()"` — nhưng mỗi user có cache riêng = waste memory. (2) Tách 2 phần: cache danh sách ranking (public, share giữa users), tính `isMe` riêng bên ngoài cached method. (3) Dùng TTL ngắn (60s) + chấp nhận `isMe` có thể stale (UX trade-off chấp nhận được).

#### Câu 6: Composite index `(period_type, period_value, total_xp DESC)` hoạt động thế nào?
Trả lời:
Index B-tree composite sắp xếp data theo thứ tự: đầu tiên theo `period_type`, sau đó `period_value`, cuối cùng `total_xp` giảm dần. Query `WHERE period_type = 'WEEKLY' AND period_value = '2026-W41' ORDER BY total_xp DESC LIMIT 50` → DB seek thẳng đến node `('WEEKLY', '2026-W41')` rồi scan 50 rows theo thứ tự index (đã sort sẵn) → không cần sort tại runtime. Nếu thiếu index, DB phải full table scan + filesort → chậm gấp 100-1000x ở quy mô lớn. Column order trong composite index QUAN TRỌNG: phải match thứ tự WHERE + ORDER BY.

#### Câu 7: Flyway migration thêm column vào table đã có dữ liệu — rủi ro gì?
Trả lời:
`ALTER TABLE users ADD COLUMN level INT NOT NULL DEFAULT 1` trên bảng có triệu rows: (1) **Lock table**: MySQL/MariaDB < 5.6 sẽ lock toàn bảng trong suốt ALTER. MariaDB ≥ 10.0 hỗ trợ instant ADD COLUMN (không lock). (2) **Disk space**: MySQL cần copy toàn bộ table nếu không hỗ trợ instant DDL. (3) **Default value**: `NOT NULL DEFAULT 1` — tất cả row hiện tại sẽ có `level = 1`. OK. Nhưng nếu quên `DEFAULT` → lỗi NOT NULL constraint cho existing rows. (4) **Rollback**: Flyway migration không tự rollback. Nếu V6 fail giữa chừng, phải tự viết V6.1 sửa.

**Follow-up cần hỏi:** Nên implement `@CacheEvict` ở đâu khi user cộng XP mới? Evict toàn bộ cache "leaderboard" hay evict theo key cụ thể?

## Leaderboard Profile Privacy & Frontend Contract Hardening

### 1. Tóm tắt ngắn gọn

Sửa frontend leaderboard response contract, expose leaderboard privacy settings qua profile API, và thêm UI/test để user tự ẩn khỏi bảng xếp hạng.

### 2. Kiến thức phỏng vấn liên quan

API response wrapper, frontend service contract, privacy-by-design, profile preferences, regression testing, DTO evolution, backward-compatible profile updates.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao frontend service nên unwrap response nhất quán?
Trả lời:
Vì nếu service lúc trả Axios response, lúc trả `ApiResponse`, lúc trả `result`, component sẽ dễ đọc sai shape. Contract rõ giúp test và UI ít bug hơn.

#### Câu 2: Vì sao test mock sai response shape lại nguy hiểm?
Trả lời:
Test có thể pass nhưng production fail. Test phải mô phỏng đúng boundary contract, không tạo một shape đẹp hơn response thật.

#### Câu 3: Vì sao privacy setting cần xuất hiện trong profile UI?
Trả lời:
Backend có field privacy nhưng user không chỉnh được thì chưa phải privacy control hoàn chỉnh. Privacy-by-design cần quyền kiểm soát dễ tìm.

#### Câu 4: Vì sao `country` và `isPrivateLeaderboard` nên đi qua `/users/me`?
Trả lời:
Chúng là preference của user hiện tại, không phải dữ liệu riêng của một leaderboard request. `/users/me` là nơi tự nhiên để đọc/cập nhật profile settings.

#### Câu 5: Vì sao vẫn trả `level/currentStreak` trong current user?
Trả lời:
Đây là dữ liệu cá nhân của user, dùng được ở profile/dashboard mà không cần gọi leaderboard endpoint.

#### Câu 6: Khi thêm field vào DTO update profile cần chú ý gì?
Trả lời:
Cần giữ field optional để update partial không phá client cũ, thêm validation hợp lý, và chỉ update khi request field khác null.

#### Câu 7: Vì sao targeted test tốt cho bug contract?
Trả lời:
Bug contract thường nằm ở một boundary nhỏ như service/page. Targeted test kiểm tra đúng boundary đó nhanh và ít brittle hơn test UI quá rộng.

## Backend Leaderboard Cache Personalization Fix

### 1. Tóm tắt ngắn gọn

Sửa bug cache pollution bằng cách không cache response leaderboard có dữ liệu cá nhân hóa (`isMe`, `currentUserRanking`) bằng key public.

### 2. Kiến thức phỏng vấn liên quan

Spring Cache, cache key design, personalized response, privacy leak, stateless cached method, regression test, reflection test.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao không nên cache response có `isMe` bằng key chung?
Trả lời:
Vì `isMe` phụ thuộc user hiện tại. Nếu cache key chỉ có timeframe/page/size, user sau có thể nhận flag của user trước.

#### Câu 2: Có những cách nào để sửa cache personalization bug?
Trả lời:
Có thể bỏ cache khỏi method personalized, thêm userId vào cache key, hoặc tách public cached rankings khỏi personalization layer. Cách an toàn nhất là bỏ cache nếu performance chưa phải bottleneck.

#### Câu 3: Vì sao thêm userId vào cache key không phải lúc nào cũng tốt?
Trả lời:
Nó tránh leak nhưng tạo cache riêng cho từng user, tốn memory và giảm cache hit rate, đặc biệt với leaderboard nhiều user.

#### Câu 4: Cách thiết kế tốt hơn nếu vẫn muốn cache leaderboard?
Trả lời:
Cache public rankings không chứa `isMe/currentUserRanking`, sau đó personalize ở layer ngoài cho từng user.

#### Câu 5: Vì sao cached method nên stateless?
Trả lời:
Vì cache giả định output chỉ phụ thuộc input/key. Nếu method đọc `SecurityContext` hoặc session mà key không chứa user, output sẽ không ổn định và dễ leak dữ liệu.

#### Câu 6: Reflection test giúp gì trong bug này?
Trả lời:
Nó khóa lại điều kiện quan trọng: method personalized không được gắn `@Cacheable`. Nếu ai đó thêm lại annotation, test sẽ fail.

#### Câu 7: Vì sao cần test User A rồi User B cùng params?
Trả lời:
Đó là kịch bản thật của cache pollution. Nếu User B nhận `isMe` hoặc `currentUserRanking` của User A, test sẽ bắt được.

---

## MVP Full Regression & Demo Readiness Audit

### 1. Tóm tắt ngắn gọn

Thực hiện full regression audit cho toàn bộ hệ thống sau giai đoạn mở rộng tính năng: chạy 121 backend tests trên JDK 21 (100% pass), 47 frontend tests trên Vitest (100% pass), xác minh production build, kiểm toán các user flows (Public, Auth, Student, Admin) và củng cố bảo mật route guards.

### 2. Kiến thức phỏng vấn liên quan

Regression Testing, Demo Readiness Audit, Cross-Module Testing, Flyway Multi-Database Compatibility, Route Guard Hierarchical Resolution trong Vue Router, Server-side vs Client-side Permission Enforcement.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Tại sao trước khi demo sản phẩm cần thực hiện Full Regression Audit thay vì chỉ test tính năng vừa code?
Trả lời:
Khi số lượng module tăng (Auth, Course, Progress, Quiz, Flashcard, Leaderboard), các thay đổi cross-module (như cộng XP khi hoàn thành quiz) dễ tạo ra side effect tiềm ẩn làm vỡ các module cũ mà unit test cục bộ không phát hiện được. Full regression test xác nhận toàn bộ luồng nghiệp vụ end-to-end vẫn ăn khớp.

#### Câu 2: Khi Flyway migration chạy tốt trên MariaDB dev nhưng lại fail trên H2 test database, nguyên nhân thường là gì và cách xử lý?
Trả lời:
Do sử dụng cú pháp đặc thù của database engine (như MySQL multi-column `ALTER TABLE ... ADD COLUMN c1, ADD COLUMN c2` hoặc `UNIQUE KEY`). Cách xử lý tốt nhất là viết migration theo chuẩn ANSI SQL chung: tách thành từng câu lệnh riêng và dùng `CONSTRAINT ... UNIQUE`.

#### Câu 3: Làm thế nào để kiểm tra quyền truy cập phân cấp (hierarchical role-based access) an toàn trong Vue Router?
Trả lời:
Không nên chỉ kiểm tra `to.meta.role` của leaf route vì leaf route thường không khai báo lại role của parent layout/group. Cần duyệt danh sách route records đã match bằng `to.matched?.slice().reverse().find(r => r.meta?.role)?.meta?.role` để kế thừa chính xác role được cấu hình ở bất kỳ cấp cha nào.

#### Câu 4: Khi viết Integration Test với Spring Boot, làm sao tránh lỗi Referential Integrity Constraint Violation khi các service phụ thuộc nhau?
Trả lời:
Khi một service kích hoạt logic sang service khác (ví dụ: quiz service gọi scoring service lưu activity), nếu repository của user bị mock bằng `@MockBean`, entity user không thực sự tồn tại trong DB in-memory. Giải pháp là mock luôn service phụ thuộc (`@MockBean ScoringService`) nếu test đó chỉ tập trung vào workflow của quiz, hoặc seed entity user thật vào DB in-memory nếu muốn test full integration cascade.

---

## Production Deployment Readiness & Configuration Hardening

### 1. Tóm tắt ngắn gọn

Hardening cấu hình production-like cho MVP: chặn commit secret, đóng public DB/Redis port, chuẩn hóa biến môi trường production, làm rõ CORS/cookie, Redis rate limiter, media trusted domains và tài liệu vận hành.

### 2. Kiến thức phỏng vấn liên quan

Production configuration, secret hygiene, Docker Compose security, CORS credential flow, secure refresh-token cookie, Redis-backed rate limiting, fail-open/fail-closed policy, environment-based deployment.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao không được commit file `.env` thật vào git?
Trả lời:
Vì `.env` thường chứa database password, JWT secret, Redis password hoặc API key. Khi secret đã vào git history thì rất khó xóa sạch hoàn toàn. Cách đúng là commit `.env.example` để mô tả biến cần có, còn `.env` thật nằm ngoài git và được inject qua môi trường deploy.

#### Câu 2: Vì sao `docker-compose.prod.yml` không nên expose MariaDB/Redis ra `0.0.0.0`?
Trả lời:
Nếu bind `0.0.0.0`, service có thể bị truy cập từ bên ngoài host nếu firewall hoặc cloud security group cấu hình lỏng. Với app web thông thường, DB/Redis chỉ cần backend truy cập qua Docker network hoặc localhost, nên bind `127.0.0.1` an toàn hơn.

#### Câu 3: Vì sao CORS không nên dùng wildcard khi có credential cookie?
Trả lời:
Browser không cho phép `Access-Control-Allow-Origin: *` đi cùng `Access-Control-Allow-Credentials: true`. Khi dùng refresh-token cookie, backend phải trả đúng origin được whitelist, ví dụ `https://app.example.com`.

#### Câu 4: Vì sao `SameSite=None` bắt buộc đi cùng `Secure=true`?
Trả lời:
Các browser hiện đại chỉ chấp nhận cookie cross-site `SameSite=None` nếu cookie được gửi qua HTTPS với flag `Secure`. Nếu thiếu `Secure`, refresh token cookie có thể bị browser reject, làm flow đăng nhập/refresh lỗi ở production dù chạy local vẫn ổn.

#### Câu 5: Fail-open và fail-closed trong rate limiter khác nhau thế nào?
Trả lời:
Fail-open nghĩa là khi Redis lỗi, request vẫn được cho qua để giữ availability. Fail-closed nghĩa là khi Redis lỗi, request bị chặn để ưu tiên security. Production cần chọn rõ policy theo risk: public auth endpoint nhạy cảm thường nghiêng về fail-closed, hệ thống demo hoặc learning app có thể cân nhắc fail-open nếu downtime tệ hơn abuse risk.

#### Câu 6: Vì sao nên chuẩn hóa cả `fail-open` và `fail_open`?
Trả lời:
YAML thường dùng kebab-case, env var lại hay dùng underscore. Nếu code chỉ nhận một format, production có thể cấu hình đúng ý nhưng app hiểu sai. Normalize input giúp config bền hơn và giảm lỗi vận hành.

#### Câu 7: Vì sao task production hardening nên chạy cả backend verify, frontend test và frontend build?
Trả lời:
Production config thường chạm nhiều tầng: backend security/config, frontend environment/build, docs deploy. Chạy full verify giúp đảm bảo không làm gãy regression cũ; chạy frontend build bắt lỗi import/env/bundle mà unit test có thể không thấy.

---

## CI/CD Pipeline Foundation (GitHub Actions)

### 1. Tóm tắt ngắn gọn

Thiết lập pipeline CI tự động hóa với 3 jobs chạy song song trên GitHub Actions: Backend (Java 21 / Maven verify), Frontend (Node.js 22 / npm ci / Vitest / Vite build), và Docker Config Validation (kiểm tra schema và biến môi trường của docker-compose.prod.yml). Đồng thời xử lý triệt để lỗi xung đột peerDependency giữa `@pinia/testing` và `pinia`.

### 2. Kiến thức phỏng vấn liên quan

Continuous Integration (CI), GitHub Actions workflow syntax, `npm ci` vs `npm install`, deterministic package-lock, Maven verify lifecycle, least privilege workflow permissions, cancel-in-progress concurrency, Docker Compose config dry-run, secret-free pipeline.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Tại sao trong pipeline CI nên dùng `npm ci` thay vì `npm install`?
Trả lời:
`npm ci` (Clean Install) được thiết kế chuyên biệt cho môi trường tự động hóa (CI/CD):
- Bắt buộc phải có file `package-lock.json` và cài đặt chính xác các phiên bản đã được lock, không bao giờ tự ý cập nhật dependency.
- Xóa sạch thư mục `node_modules` trước khi cài để loại bỏ hoàn toàn các artifact sót lại từ các build trước.
- Không bao giờ ghi đè hay thay đổi nội dung file `package.json` hoặc `package-lock.json`.
- Tốc độ thực thi nhanh hơn đáng kể so với `npm install` vì bỏ qua bước phân tích và giải quyết cây phụ thuộc (dependency resolution).

#### Câu 2: Khi nào thì `npm ci` bị lỗi `ERESOLVE could not resolve dependency` và cách giải quyết như thế nào?
Trả lời:
Lỗi này xảy ra khi có sự không tương thích (conflict) về `peerDependencies` giữa các thư viện trong `package.json`. Khi dev cài đặt bằng `npm install` cục bộ có thể đã bỏ qua cảnh báo hoặc npm phiên bản cũ tự ép cài, nhưng `npm ci` ở các phiên bản npm hiện đại mặc định kiểm tra nghiêm ngặt (strict peer dependency resolution). Để giải quyết chuẩn mực, không nên lạm dụng cờ `--force` hay `--legacy-peer-deps` trên CI mà cần tìm đúng phiên bản thư viện tương thích với phiên bản chính của dự án (ví dụ hạ `@pinia/testing` từ `2.0.1` về `1.0.3` để tương thích `pinia 3.x`) rồi commit lại `package-lock.json`.

#### Câu 3: Làm thế nào để kiểm tra tính hợp lệ của file `docker-compose.prod.yml` trong CI mà không cần cung cấp database password hay secret thật của production?
Trả lời:
Sử dụng lệnh `docker compose -f docker-compose.prod.yml config`. Lệnh này đóng vai trò là một trình parser tĩnh: nó đọc file compose, nội suy (interpolate) các biến môi trường và kiểm tra cấu trúc schema hợp lệ mà không thực sự khởi động bất kỳ container nào. Bằng cách nạp tệp mẫu an toàn `.env.prod.example` (vốn chỉ chứa các placeholder giả định), CI có thể phát hiện sớm các lỗi gõ sai tên biến, lỗi thụt đầu dòng YAML hoặc volume/network mapping sai mà không cần secret thật.

#### Câu 4: Mục đích của `concurrency: group: ${{ github.workflow }}-${{ github.ref }}, cancel-in-progress: true` trong GitHub Actions là gì?
Trả lời:
Khi một developer push liên tục nhiều commit lên cùng một branch hoặc PR trong thời gian ngắn, mỗi commit sẽ kích hoạt một run mới. Cấu hình này sẽ tự động hủy (cancel) ngay lập tức các workflow đang chạy dở dang của commit trước đó trên cùng ref để nhường tài nguyên runner cho commit mới nhất. Điều này giúp tiết kiệm phút build của runner và developer nhận kết quả phản hồi nhanh hơn.

#### Câu 5: Vì sao nên khai báo `permissions: contents: read` ở cấp cao nhất của workflow?
Trả lời:
Theo nguyên tắc đặc quyền tối thiểu (Principle of Least Privilege). Mặc định nếu không cấu hình, GitHub Actions token có thể được cấp quyền ghi (read/write) vào repository. Khai báo rõ ràng `permissions: contents: read` đảm bảo pipeline chỉ có quyền đọc mã nguồn để checkout và build, ngăn ngừa nguy cơ bị tấn công supply-chain (ví dụ một dependency độc hại tìm cách push commit ngược lại repo hoặc tạo release trái phép).

---

## Post-MVP Course Search & Filter Enhancement

### 1. Tóm tắt ngắn gọn

Mở rộng public course discovery: lọc nhiều level JLPT cùng lúc, tìm kiếm keyword trong cả course và published lessons, đồng thời cải thiện pagination frontend bằng page buttons có accessibility metadata.

### 2. Kiến thức phỏng vấn liên quan

Spring Data JPA custom query, collection parameter trong JPQL, `EXISTS` subquery, parent-child search, pagination count query, URL-driven filter state, backward-compatible API evolution.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao nên dùng `EXISTS` khi search khóa học theo lesson thay vì `JOIN lessons` trực tiếp?
Trả lời:
Vì một course có thể có nhiều lesson match keyword. Nếu join trực tiếp, cùng một course có thể xuất hiện nhiều row, làm sai pagination hoặc buộc phải xử lý `DISTINCT` nhiều hơn. `EXISTS` chỉ kiểm tra có ít nhất một lesson match, nên giữ course result gọn và đúng intent.

#### Câu 2: Khi query chính dùng `DISTINCT`, vì sao count query cũng nên dùng `COUNT(DISTINCT c)`?
Trả lời:
Pagination của Spring Data dựa vào count query để tính `totalElements` và `totalPages`. Nếu query chính khử trùng lặp course nhưng count query đếm row chưa khử trùng lặp, UI sẽ hiển thị sai tổng số trang.

#### Câu 3: Làm sao mở rộng single filter `level=N5` thành multi filter mà không phá client cũ?
Trả lời:
Giữ nguyên tên query param `level`, nhưng cho phép giá trị comma-separated như `level=N5,N4`. Client cũ gửi `N5` vẫn hoạt động, client mới gửi nhiều level cũng được backend parse.

#### Câu 4: Vì sao không nên truyền collection rỗng vào JPQL `IN :levels`?
Trả lời:
Một số JPA provider hoặc database dialect xử lý `IN ()` không nhất quán, có thể sinh SQL lỗi hoặc kết quả bất ngờ. Cách an toàn là dùng flag `levelsEmpty` và truyền một collection hợp lệ khi không lọc.

#### Câu 5: Vì sao filter state nên đồng bộ với URL?
Trả lời:
URL-driven state giúp user refresh trang, copy link, dùng back/forward mà vẫn giữ search/filter/page hiện tại. Đây là UX quan trọng cho trang discovery/search.

#### Câu 6: Tại sao chỉ search published lessons trong public course search?
Trả lời:
Draft lesson có thể chứa nội dung chưa duyệt hoặc chưa sẵn sàng công khai. Public search chỉ nên phản ánh nội dung published để tránh lộ metadata hoặc làm user thấy course match vì nội dung chưa xuất bản.

---

## Post-MVP Course Detail Enrollment CTA & Discovery Flow Hardening

### 1. Tóm tắt ngắn gọn

Tối ưu hóa hành trình người dùng (User Journey) từ khám phá khóa học đến ghi danh và học bài. Khắc phục tình trạng hiển thị sai nút "Đăng ký khóa học" cho học viên đã ghi danh bằng cách enrich API public với `isEnrolled` và `lastLessonId`, thống nhất trải nghiệm CTA trên mobile và desktop, bổ sung điều hướng rõ ràng giữa Trang chủ, Khóa học và Khóa học của tôi.

### 2. Kiến thức phỏng vấn liên quan

Spring Security `SecurityContextHolder` trong các endpoint public (`permitAll`), API response enrichment, Backend-driven UI state, tối ưu số lượng request (Network Roundtrips), Context-Aware Navigation, Xử lý lỗi idempotent khi ghi danh (`ALREADY_ENROLLED`).

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Làm thế nào để một public endpoint (`permitAll()`) trong Spring Security vẫn nhận biết được người dùng đã đăng nhập?
Trả lời:
Mặc dù URL được cấu hình `permitAll()` trong `SecurityFilterChain`, JwtAuthenticationFilter (hoặc authentication filter tùy biến) vẫn chạy trước và parse JWT token từ header `Authorization: Bearer ...` (nếu có) để nạp `Authentication` vào `SecurityContextHolder`. Trong service layer, ta chỉ cần kiểm tra:
```java
Authentication auth = SecurityContextHolder.getContext().getAuthentication();
if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
    // Người dùng đã đăng nhập hợp lệ
}
```
Nhờ đó, API vẫn phục vụ khách vãng lai bình thường mà vẫn nhận diện được người dùng đã đăng nhập.

#### Câu 2: Ưu điểm của việc backend trả về `isEnrolled` và `lastLessonId` ngay trong Course Detail response so với việc frontend gọi thêm API riêng?
Trả lời:
1. **Tránh hiện tượng giật/nhấp nháy giao diện (Layout Shift / State Flickering):** Nếu để client gọi thêm `getMyCourses()` rồi mới đổi nút từ "Đăng ký" sang "Tiếp tục học", người dùng sẽ thấy nút "Đăng ký" chớp nhoáng trước khi đổi trạng thái.
2. **Tiết kiệm roundtrip mạng (RTT):** Giảm 1 HTTP request độc lập từ client, đặc biệt quan trọng trên thiết bị di động có mạng chập chờn.
3. **Giảm tải cho server:** Backend kiểm tra enrollment trên DB với index trực tiếp `(user_id, course_id)` hiệu quả hơn việc trả về toàn bộ mảng `my-courses` của học viên để client filter.

#### Câu 3: Khi học viên đã ghi danh gửi request ghi danh lần nữa (do race condition hoặc nhấn đúp), hệ thống nên xử lý thế nào?
Trả lời:
- **Tại Backend:** Ném ra `BusinessException` với ErrorCode cụ thể (ở đây là `ErrorCode.ALREADY_ENROLLED` mã `4009`) hoặc xử lý idempotent trả về trạng thái enrollment hiện tại. Backend không bao giờ được tạo bản ghi ghi danh trùng lặp (đảm bảo bằng unique constraint `(user_id, course_id)` trên database).
- **Tại Frontend:** Trong khối `catch (error)`, bắt riêng mã `4009`, cập nhật ngay `isEnrolled = true`, hiển thị thông báo nhẹ nhàng "Bạn đã đăng ký khóa học này rồi" và chuyển hướng học viên đến bài học gần nhất hoặc danh sách khóa học của họ thay vì hiển thị thông báo lỗi nghiêm trọng màu đỏ.

#### Câu 4: Vì sao cần đồng bộ thanh CTA trên cả mobile và desktop thay vì chỉ chú trọng giao diện desktop?
Trả lời:
Trong thiết kế responsive, desktop thường dùng sticky card ở sidebar phải, còn mobile dùng fixed bottom bar. Nếu logic hiển thị trạng thái (như `isEnrolled`) chỉ được gắn vào desktop component hoặc mobile bar bị hardcode nút "Đăng ký ngay", người dùng trên di động sẽ có trải nghiệm sai lệch, bấm vào bị lỗi. Việc đồng bộ hóa đảm bảo tính nhất quán (UI Consistency) trên mọi thiết bị.

#### Câu 5: Khái niệm "Context-Aware CTA" và "Context-Aware Navigation" mang lại giá trị gì cho sản phẩm?
Trả lời:
Context-Aware nghĩa là giao diện tự điều chỉnh nội dung và đích đến dựa trên ngữ cảnh người dùng:
- Nếu là khách vãng lai: Banner trang chủ mời gọi "Đăng ký tài khoản miễn phí" dẫn đến `/register`, Navbar có nút "Đăng nhập / Đăng ký".
- Nếu đã đăng nhập: Banner trang chủ đổi thành "Vào học ngay" dẫn đến `/student/dashboard`, Navbar hiển thị "Khóa học của tôi" và "Trang chủ" để người dùng không cảm thấy bị cô lập trong dashboard và có thể dễ dàng quay lại trang chủ tìm khóa học mới.
Điều này giúp tăng tỷ lệ tương tác (engagement) và loại bỏ cảm giác bối rối (cognitive friction) cho người dùng.

---

## Post-MVP Frontend Navigation, Responsive Shell & Interaction Consistency Hardening

### 1. Tóm tắt ngắn gọn

Làm sạch các vấn đề ngữ nghĩa HTML5, khả năng tiếp cận (a11y), responsive shell và tính nhất quán của hệ thống điều hướng sau MVP. Loại bỏ các phần tử tương tác lồng nhau (nested interactive controls), xây dựng mobile drawer cho admin, đồng bộ 1:1 navigation giữa desktop và mobile, và dọn dẹp toàn bộ liên kết chết.

### 2. Kiến thức phỏng vấn liên quan

HTML5 Interactive Content Model, WCAG 2.1 Accessibility for Card Components, Mobile Drawer State Management, Role-Based UI Rendering vs Route Guards, Dead Links Elimination, Design Token Enforcement.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Tại sao đặt `<button>` bên trong `<router-link>` (hoặc thẻ `<a>`) là vi phạm chuẩn HTML5 và gây ra những vấn đề kỹ thuật gì?
Trả lời:
1. **Vi phạm chuẩn HTML5:** Theo W3C HTML5 Content Model, thẻ `<a>` thuộc loại "Interactive Content" và không được phép chứa các phần tử Interactive Content khác (như `<button>`, `<input>`, `<a>`).
2. **Xung đột sự kiện (Event Bubbling & Double Activation):** Trình duyệt không biết sự kiện click thuộc về thẻ link hay thẻ button. Trên một số trình duyệt (Firefox, Safari), click vào button có thể kích hoạt cả button handler lẫn chuyển hướng của router-link.
3. **Phá vỡ khả năng tiếp cận (Accessibility - a11y):** Screen reader sẽ phát âm hai nút tương tác lồng nhau gây bối rối cho người dùng khiếm thị; bàn phím tab stop cũng bị chia cắt không tự nhiên.
4. **Giải pháp:** Nếu thẻ ngoài đã là `router-link` (chuyển hướng), phần tử CTA bên trong chỉ cần đóng vai trò hiển thị (visual indicator) bằng thẻ `<span class="inline-flex ...">`.

#### Câu 2: Làm thế nào để một thẻ card tổng hợp vừa có thể click toàn bộ vừa đảm bảo khả năng tiếp cận (Accessibility - a11y)?
Trả lời:
Ta chuẩn hóa component thẻ card (ví dụ: `MyCourseCard.vue`):
- Gắn `role="button"` và `tabindex="0"` vào thẻ container ngoài cùng.
- Cung cấp thuộc tính `aria-label` mô tả rõ hành động (ví dụ: `aria-label="Tiếp tục học Tiếng Nhật N5"`).
- Lắng nghe cả sự kiện chuột `@click` lẫn sự kiện bàn phím `@keydown.enter` và `@keydown.space.prevent` (dùng `.prevent` để tránh phím Space cuộn trang xuống).
- Bên trong card, các nút trực quan chỉ là `<span>`, không chứa thêm bất kỳ thẻ `<button>` hay `<a>` nào khác.

#### Câu 3: Route Guard đã bảo vệ các trang admin/student, vậy tại sao Navbar vẫn bắt buộc phải ẩn liên kết theo role người dùng?
Trả lời:
- **Nguyên tắc Defense in Depth (Bảo vệ nhiều lớp):** Route Guard là tầng logic bảo vệ cuối cùng (enforcement layer), còn Navbar là tầng giao diện (presentation layer).
- **Trải nghiệm người dùng (UX):** Nếu admin thấy liên kết "Flashcards" hay "Bảng xếp hạng" của học viên và bấm vào, họ sẽ bị guard đẩy về trang trước hoặc trang dashboard kèm cảm giác giật cục, khiến họ nghĩ rằng hệ thống bị lỗi.
- **Tính chuyên nghiệp:** Giao diện chỉ nên hiển thị những chức năng có ý nghĩa và có thể thực thi đối với vai trò hiện tại của người dùng.

#### Câu 4: Khi xây dựng một Mobile Navigation Drawer tùy biến trong Vue 3, cần xử lý những trạng thái tương tác nào để có trải nghiệm tốt?
Trả lời:
1. **Backdrop làm mờ và đóng khi click ngoài:** Người dùng có thể chạm vào phần nền tối bên ngoài drawer để đóng.
2. **Hỗ trợ phím Escape:** Lắng nghe sự kiện `keydown` trên `document` và dọn dẹp event listener khi `onUnmounted`.
3. **Đóng tự động khi chọn mục menu:** Khi người dùng nhấn vào bất kỳ liên kết điều hướng nào, drawer phải tự động đóng lại (`@click="mobileDrawerOpen = false"`).
4. **Accessibility Metadata:** Gắn `role="dialog"`, `aria-modal="true"`, và nút hamburger có `:aria-expanded="mobileDrawerOpen"`.

#### Câu 5: Tại sao nên tránh dùng các liên kết `href="#"` trong Single Page Application (SPA)?
Trả lời:
1. `href="#"` trong trình duyệt mặc định sẽ cuộn cửa sổ lên đầu trang (jump to top) và làm thay đổi URL hash thành `#`, gây xung đột với cơ chế HTML5 History routing của Vue Router.
2. Người dùng sử dụng bàn phím hoặc thiết bị hỗ trợ có thể bị mất vị trí cuộn hiện tại.
3. Nếu liên kết đó chưa có chức năng (tính năng tương lai), nên dùng thẻ `<span class="opacity-50 cursor-not-allowed">` kèm tooltip hoặc nút `disabled` kèm `aria-disabled="true"`.

---

## 17/10/2026 - Backend Paid Course Order Foundation: Financial Snapshotting, Duplicate Pending Policies & Multi-Layer Security

**Context:** Thiết kế và triển khai nền tảng module `module_order` cho luồng mua khóa học trả phí: Flyway migration V7, snapshotting giá/tên khóa học, chính sách ngăn chặn đơn hàng trùng lặp, bảo mật nhiều lớp với Spring Security và data isolation.

**Câu hỏi:**

> Thiết kế hệ thống Order cho sản phẩm kỹ thuật số (khóa học online). Cần giải quyết những vấn đề gì về tính toàn vẹn dữ liệu tài chính, tính nhất quán trạng thái đơn hàng và bảo mật?

**Câu trả lời chính:**

- **Financial Snapshotting:** Thông tin giá (`price`), tên khóa học (`course_title`), số lượng (`quantity`), tổng tiền (`total_amount`), chiết khấu (`discount_amount`) và tiền thanh toán (`final_amount`) phải được lưu trữ trực tiếp vào `orders` và `order_items`. Tuyệt đối không đọc giá/tên từ bảng `courses` khi xem lịch sử hóa đơn.
- **Client Trust Zero:** Client chỉ được gửi `courseId`. Giá hiệu lực (`effectivePrice = salePrice > 0 ? salePrice : originalPrice`) và thông tin khóa học phải do backend tự query và tính toán.
- **State Validation:** Chỉ cho phép tạo order khi khóa học là `PUBLISHED` và có type `PAID`. Học viên đã ghi danh (`ACTIVE` hoặc `COMPLETED`) bị từ chối với `409 USER_ALREADY_ENROLLED`.
- **Duplicate Pending Policy:** Khóa bằng JPQL query kiểm tra đơn hàng `PENDING` cùng khóa học của user. Trả về `409 ORDER_DUPLICATE_PENDING` để ngăn double-click và race condition.
- **Data Isolation & Defense-in-Depth:** Kết hợp `SecurityConfig` URL pattern matching (`hasRole('STUDENT')`), Controller Method Security (`@PreAuthorize("hasRole('STUDENT')")`) và Service ownership check (`order.user.id == currentUser.id`) ngăn chặn triệt để tấn công IDOR.

**Đánh giá:** ⭐⭐⭐⭐⭐

**Các câu hỏi phỏng vấn rút ra:**

#### Câu 1: Tại sao trong bảng `order_items` cần lưu lại cả `course_title` và `price` dù đã có `course_id`?
Trả lời:
Đây là mẫu thiết kế **Financial Snapshot Pattern**:
1. **Bảo toàn tính toàn vẹn lịch sử (Audit Trail):** Khóa học trong bảng `courses` có thể được giáo viên hoặc admin đổi tên, tăng giá hoặc áp dụng chương trình khuyến mãi mới bất kỳ lúc nào. Nếu chỉ lưu `course_id` và join khi xem đơn hàng, đơn hàng mà học viên mua với giá 350.000đ năm ngoái có thể đột nhiên hiển thị thành 600.000đ nếu khóa học vừa tăng giá.
2. **Tuân thủ quy định kế toán & pháp lý:** Hóa đơn mua hàng là chứng từ pháp lý cam kết giữa nền tảng và người học tại thời điểm giao dịch diễn ra. Dữ liệu này phải là bất biến (immutable).
3. **Hiệu năng truy vấn:** Lấy lịch sử đơn hàng không bị phụ thuộc vào việc join phức tạp hay khóa bản ghi bên bảng catalog.

#### Câu 2: Trong e-commerce, khi học viên gửi request tạo đơn hàng cho khóa học mà họ đã có đơn hàng `PENDING`, nên chọn chính sách nào?
Trả lời:
Có hai cách tiếp cận chính:
1. **Idempotent Reuse (Tái sử dụng đơn hàng cũ):** Tìm và trả về đơn hàng `PENDING` hiện tại nếu chưa hết hạn.
2. **Explicit Rejection (Từ chối với lỗi rõ ràng):** Trả về HTTP `409 Conflict` (ví dụ `5004 ORDER_DUPLICATE_PENDING`).
Trong hệ thống này, ta chọn **Explicit Rejection** vì:
- Tránh rủi ro về giá: Nếu giá khóa học đã thay đổi giữa hai thời điểm, việc âm thầm trả về đơn cũ có thể gây tranh cãi về giá thanh toán.
- Frontend có tín hiệu rõ ràng để hiển thị thông báo: "Bạn đã có đơn hàng đang chờ thanh toán, vui lòng chuyển đến trang thanh toán hoặc hủy đơn hàng cũ".
- Giúp audit log rõ ràng, không nhập nhằng giữa hành động "tạo mới" và "lấy lại".

#### Câu 3: Tại sao cần cả URL matching trong `SecurityConfig` và `@PreAuthorize` trên Controller?
Trả lời:
Đây là nguyên lý **Bảo vệ theo chiều sâu (Defense-in-Depth)**:
1. **Lớp 1 (URL Matching):** Chặn request ngay tại `SecurityFilterChain` trước khi request đi vào Spring MVC DispatcherServlet, tiết kiệm tài nguyên xử lý và bảo vệ toàn bộ namespace `/api/v1/orders/**`.
2. **Lớp 2 (`@PreAuthorize`):** Đảm bảo an toàn độc lập ngay tại controller method. Nếu sau này có lập trình viên thay đổi URL mapping hoặc tái cấu trúc router mà vô tình bỏ sót URL pattern, annotation `@PreAuthorize` vẫn kích hoạt và bảo vệ endpoint.

#### Câu 4: Làm thế nào để ngăn chặn lỗ hổng IDOR (Insecure Direct Object References) khi học viên xem chi tiết đơn hàng?
Trả lời:
1. Không bao giờ tin tưởng rằng một học viên chỉ gọi `GET /api/v1/orders/{id}` với `id` của chính mình.
2. Tại `OrderServiceImpl`, sau khi load `Order` từ DB theo `id`, luôn so sánh:
   ```java
   if (!order.getUser().getId().equals(currentUser.getId())) {
       throw new AppException(ErrorCode.ORDER_ACCESS_DENIED); // 403 Forbidden
   }
   ```
3. Nhờ đó, dù học viên A biết ID đơn hàng của học viên B, hệ thống vẫn lập tức từ chối truy cập và ghi log cảnh báo bảo mật.

---

### Chuyên đề: Bảo mật Authentication Flow & Refresh Token Architecture (18/10/2026)

#### Câu 1: Tại sao nên lưu Refresh Token dưới dạng hash (SHA-256) thay vì lưu plaintext trong database?
Trả lời:
1. **Nguyên tắc Phòng thủ theo chiều sâu (Defense-in-Depth):** Refresh Token có thời hạn sống dài (ví dụ 7 ngày, 30 ngày) và có quyền hạn cấp phát Access Token mới. Nếu database bị rò rỉ (qua SQL Injection, backup snapshot bị lộ, dump leak), việc lưu plaintext sẽ cho phép kẻ tấn công lập tức chiếm đoạt phiên của toàn bộ người dùng mà không cần biết mật khẩu.
2. **Khác biệt với Password Hashing:** Password của người dùng có độ phức tạp thấp (entropy thấp), nên bắt buộc dùng thuật toán băm chậm (BCrypt, Argon2). Còn Refresh Token là chuỗi ngẫu nhiên có độ dài và entropy rất cao (256-bit+), không thể bị tấn công bằng Rainbow table. Ta **phải dùng SHA-256** (hàm băm mật mã tất định) để có thể tạo Unique Index trên cột `token_hash` trong CSDL, tra cứu $O(1)$ tức thì mà không gây nghẽn CPU server.

#### Câu 2: Cơ chế Refresh Token Rotation (RTR) và Token Reuse Detection hoạt động như thế nào?
Trả lời:
1. **Refresh Token Rotation (RTR):** Mỗi khi client gửi Refresh Token cũ lên để đổi Access Token mới, backend ngay lập tức đánh dấu token cũ là `revoked = true`, đồng thời phát hành một cặp Access Token và Refresh Token hoàn toàn mới. Mỗi Refresh Token chỉ có giá trị dùng đúng một lần (single-use).
2. **Reuse Detection (Phát hiện tái sử dụng):** Nếu kẻ tấn công đánh cắp được token cũ và gửi lên sau khi nạn nhân đã dùng, hoặc ngược lại nạn nhân gửi lên sau khi kẻ tấn công đã đổi:
   - Backend kiểm tra thấy token có cờ `revoked == true`.
   - Hệ thống lập tức nhận diện đây là hành vi tái sử dụng token bất hợp pháp (Replay Attack).
   - Cơ chế phòng thủ tự động kích hoạt: gọi `revokeAllByUserId(userId)` để hủy toàn bộ các Refresh Token đang hoạt động của người dùng đó và trả về HTTP 401 (`REFRESH_TOKEN_REVOKED`). Cả kẻ tấn công lẫn nạn nhân đều bị ép đăng xuất, buộc chủ tài khoản phải đăng nhập lại và đổi mật khẩu.

#### Câu 3: Tại sao nên lưu Refresh Token trong HttpOnly Cookie thay vì `localStorage` ở phía Frontend?
Trả lời:
1. **Miễn nhiễm trước tấn công XSS (Cross-Site Scripting):** JavaScript chạy trên trình duyệt (kể cả script độc hại bị tiêm nhiễm qua XSS) hoàn toàn không thể đọc, ghi hay truy cập vào Cookie có gắn cờ `HttpOnly = true`. Nếu lưu trong `localStorage`, chỉ cần một đoạn mã XSS (từ 3rd party package, quảng cáo, hay DOM injection), kẻ tấn công có thể lấy trộm token qua `localStorage.getItem()`.
2. **Kiểm soát phạm vi truyền tải (Least Privilege Transport):** Cookie cho phép đặt `Path=/api/auth`. Trình duyệt sẽ chỉ đính kèm cookie này khi gửi request đến đúng các endpoint xác thực (`/api/auth/refresh-token`, `/api/auth/logout`), các request thông thường như xem khóa học, làm quiz không bị đính kèm token dài hạn này.
3. **Bảo vệ truyền dẫn với `Secure` và `SameSite`:** Cờ `Secure=true` đảm bảo cookie chỉ truyền qua kết nối mã hóa HTTPS. Cờ `SameSite=Lax/Strict` bảo vệ chống lại tấn công CSRF (Cross-Site Request Forgery).

#### Câu 4: Thiết kế chiến lược di chuyển (Migration Strategy) từ Refresh Token plaintext sang Hashed Token trong hệ thống production như thế nào?
Trả lời:
Áp dụng mẫu **Zero-Downtime Lazy Migration (Di cư dữ liệu lười)**:
1. **Giai đoạn 1 (Schema update):** Thêm cột `token_hash VARCHAR(64) NULL`, tạo index trên `token_hash`, và nới lỏng cột `token` plaintext sang `NULL`.
2. **Giai đoạn 2 (Dual-Read & On-the-fly Upgrade trong Service):**
   - Khi client gửi refresh token lên:
     - Tính hash SHA-256 của token.
     - Tìm kiếm trước trong CSDL theo `findByTokenHash(tokenHash)`.
     - Nếu không thấy (bản ghi cũ), fallback tìm kiếm theo plaintext `findByToken(rawToken)`.
     - Nếu tìm thấy bản ghi cũ: tự động gán `tokenHash`, xóa `token` về `null`, lưu xuống CSDL và tiến hành cấp token mới đã băm.
3. **Giai đoạn 3 (Batch Cleanup / Natural Expiration):**
   - Viết migration script băm hàng loạt các token cũ nếu cần (`UPDATE refresh_tokens SET token_hash = LOWER(SHA2(token, 256)), token = NULL`).
   - Do Refresh Token có TTL (ví dụ 7 ngày), những token cũ không hoạt động sẽ tự hết hạn và được job định kỳ xóa sạch, đảm bảo 100% CSDL sạch bóng plaintext mà không cần bất kỳ giây downtime hay ép người dùng logout hàng loạt.

---

## 19/10/2026 - Backend Payment Simulation & Paid Enrollment Completion

### 1. Tóm tắt ngắn gọn

Task này hoàn tất phần backend của checkout khóa học trả phí trong môi trường demo. Học viên chỉ có thể mô phỏng thanh toán đơn `PENDING` của chính mình. Trong một transaction, backend tạo một `Payment` thành công, chuyển `Order` sang `PAID`, kích hoạt `CourseEnrollment` và tăng `Course.totalStudents` đúng một lần. `PESSIMISTIC_WRITE` khóa order để các request đồng thời không tạo side effect trùng lặp; gọi lại sau khi thành công trả về payment cũ.

### 2. Kiến thức phỏng vấn liên quan

- Transaction boundary trong Spring `@Transactional`.
- Pessimistic locking với `SELECT ... FOR UPDATE`.
- Idempotency cho payment callback hoặc request retry.
- Authorization theo role và ownership để chống IDOR.
- Flyway checksum và nguyên tắc migration versioned bất biến.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Vì sao luồng thanh toán và kích hoạt enrollment phải nằm trong cùng một transaction?
Trả lời:
Để bảo đảm all-or-nothing. Nếu đã tạo payment nhưng enrollment thất bại, transaction rollback để order không bị đánh dấu đã thanh toán mà người học lại chưa có quyền học.

#### Câu 2: Idempotent payment endpoint là gì?
Trả lời:
Là endpoint có thể nhận request lặp lại nhưng chỉ tạo hiệu ứng một lần. Trong project, order đã `PAID` sẽ trả lại payment `SUCCESS` đã có, không tạo payment/enrollment mới và không tăng `totalStudents` lần nữa.

#### Câu 3: Tại sao dùng `PESSIMISTIC_WRITE` cho order khi mô phỏng thanh toán?
Trả lời:
Nó khóa dòng order ngay khi đọc trong transaction. Request thứ hai phải chờ request đầu commit, sau đó thấy order đã `PAID` và đi vào nhánh idempotent, nhờ vậy tránh double payment do click liên tục hoặc retry đồng thời.

#### Câu 4: Pessimistic lock có thay thế unique constraint không?
Trả lời:
Không. Lock bảo vệ luồng xử lý của aggregate order; unique constraint vẫn cần cho các dữ liệu bắt buộc duy nhất như `transaction_code`, và database vẫn là lớp bảo vệ cuối cùng cho invariant dữ liệu.

#### Câu 5: Vì sao backend không nhận amount từ frontend khi thanh toán?
Trả lời:
Client không đáng tin cậy. Backend dùng `order.finalAmount` đã snapshot khi tạo order để tránh người dùng sửa payload thành giá thấp hơn.

#### Câu 6: Làm thế nào chống việc học viên A thanh toán order của học viên B?
Trả lời:
Sau khi load order đã khóa, service so sánh `order.user.id` với current user. Nếu khác nhau, trả `ORDER_ACCESS_DENIED` trước khi tạo payment hay thay đổi bất kỳ trạng thái nào.

#### Câu 7: Tại sao không được sửa file Flyway `V8` đã phát hành để bổ sung logic mới?
Trả lời:
Flyway lưu checksum của migration đã chạy. Khi nội dung `V8` đổi, database cũ sẽ fail validation lúc khởi động. Thay đổi schema mới phải được đặt trong migration version mới như `V9`.

#### Câu 8: Tại sao payment simulation phải bị tắt mặc định ở production?
Trả lời:
Nếu endpoint giả lập còn mở ở production, bất kỳ student hợp lệ có thể tự đánh dấu đơn là đã thanh toán. Cờ `app.payment.simulation-enabled` mặc định `false` ở profile production chặn rủi ro này.

---

## 20/10/2026 - Frontend Paid Course Checkout & Enrollment UX

### 1. Tóm tắt ngắn gọn

Task này kết nối UI khóa học trả phí với API Order/Payment đã có. Frontend chỉ gửi `courseId`, hiển thị price snapshot từ backend, đưa học viên tới checkout, phục hồi order `PENDING` thay vì để lỗi 409 trở thành ngõ cụt, và sau payment thành công điều hướng vào luồng học.

### 2. Kiến thức phỏng vấn liên quan

- Service layer ở Vue để tách Axios calls khỏi page component.
- Route guard cho khu vực checkout của học viên.
- Server-authoritative pricing và nguyên tắc không tin client.
- Xử lý HTTP 409 theo business error code để phục hồi UX.
- Loading/submitting state để chống double-click tại frontend.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Tại sao frontend chỉ gửi `courseId` khi tạo order?
Trả lời:
Giá và giảm giá có thể bị sửa nếu lấy từ browser. Backend tự kiểm tra course và snapshot giá, frontend chỉ hiển thị dữ liệu backend trả về.

#### Câu 2: Vì sao vẫn cần disable nút thanh toán khi backend đã idempotent?
Trả lời:
Disable nút giúp UX rõ ràng, giảm request thừa và tránh người dùng nghĩ thao tác bị lỗi. Backend idempotency vẫn là lớp bảo vệ bắt buộc khi client bị bypass hoặc mạng retry.

#### Câu 3: Xử lý `ORDER_DUPLICATE_PENDING` thế nào để không tạo dead-end UX?
Trả lời:
Sau khi nhận code 5004, frontend gọi danh sách order của chính học viên, tìm order `PENDING` chứa course đang xem, rồi điều hướng tới checkout của order đó.

#### Câu 4: Checkout page nên lấy thông tin order từ route state hay gọi API theo `orderId`?
Trả lời:
Nên gọi API theo `orderId`. Route state có thể mất khi refresh và không phải nguồn dữ liệu đáng tin; API cũng thực hiện ownership check cho order.

#### Câu 5: Làm sao xử lý người dùng gõ trực tiếp URL checkout của người khác?
Trả lời:
Route guard yêu cầu đăng nhập và backend trả 403 khi ownership check thất bại. Frontend hiển thị trạng thái không có quyền, không cố suy đoán hay hiển thị dữ liệu order.

#### Câu 6: Vì sao cần tách `order.service.js` và `payment.service.js`?
Trả lời:
Order và payment là hai responsibility khác nhau. Tách service giúp page nhỏ hơn, dễ mock trong test, và dễ thay endpoint simulation bằng provider thật về sau.

#### Câu 7: Sau payment thành công nên điều hướng như thế nào?
Trả lời:
Frontend lấy course trong order, tra danh sách khóa học của tôi để ưu tiên bài học gần nhất. Nếu chưa có lesson phù hợp hoặc request lỗi, quay về My Courses thay vì dẫn đến URL không hợp lệ.

---

## 21/10/2026 - Production Configuration Fail-Fast Validation & Security Hardening

### 1. Tóm tắt ngắn gọn

Task này audit toàn bộ cấu hình production và xây dựng cơ chế fail-fast startup validation. `ProductionSecurityValidator` (`@Profile("prod")`) kiểm tra 8 nhóm quy tắc bảo mật (JWT, Admin, Database, Redis, CORS, Cookie, Rate Limiter, Payment Simulation) tại `@PostConstruct`, gom tất cả vi phạm vào danh sách duy nhất rồi ném `IllegalStateException` nếu có bất kỳ lỗi nào. `application-prod.yml` loại bỏ mọi fallback không an toàn, `.env.prod.example` tự mô tả yêu cầu từng biến, `docker-compose.prod.yml` bind port database/Redis chỉ ra localhost. Development configuration giữ nguyên, không bị ảnh hưởng.

### 2. Kiến thức phỏng vấn liên quan

- Fail-fast principle trong production deployment và tại sao phát hiện lỗi sớm quan trọng hơn fault tolerance ở giai đoạn startup.
- Aggregate error reporting vs fail-on-first: trade-off giữa thông tin đầy đủ và đơn giản hóa code.
- Spring `@Profile` để tách biệt security constraints giữa development và production mà không cần codebase riêng.
- Regex pattern + exact-match blacklist để phát hiện placeholder values và weak passwords.
- Docker port binding `127.0.0.1` vs `0.0.0.0` và Docker iptables bypass vấn đề với ufw.
- `hibernate.ddl-auto: validate` vs `update` trong production.
- FAIL_CLOSED vs FAIL_OPEN failure policy cho rate limiter khi Redis offline.
- Secret masking trong error logging để tránh lộ credential.
- CORS origin validation: tại sao cấm wildcard `*`, localhost, và HTTP scheme trong production.
- Self-documenting `.env` template với inline validation requirements.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Tại sao cần fail-fast validation cho production configuration thay vì để ứng dụng chạy rồi kiểm tra?
Trả lời:
Nếu ứng dụng khởi động với JWT secret 6 bytes, nó hoạt động bình thường nhưng mọi token đã ký đều dễ bị brute-force. Khoảng thời gian từ lúc deploy tới lúc phát hiện (incident) có thể là hàng tuần. Fail-fast (`@PostConstruct` → `throw IllegalStateException`) đảm bảo không có traffic nào được phục vụ với cấu hình không an toàn. Lỗi được phát hiện ở deployment pipeline, không phải qua security audit hay post-mortem.

#### Câu 2: Tại sao gom tất cả lỗi (aggregate) thay vì throw ngay lỗi đầu tiên (fail-on-first)?
Trả lời:
Nếu throw ở lỗi đầu tiên, DevOps phải deploy → fail → fix một biến → deploy → fail → fix biến tiếp lặp đi lặp lại. Với 5 biến thiếu, cần 5 vòng deploy. Aggregate gom tất cả vi phạm vào `List<String>` rồi throw một lần duy nhất: DevOps đọc được toàn bộ thiếu sót cần fix, sửa hết trong một lần, deploy lại thành công. Ngoài ra, `validate()` trả về `List<String>` dễ unit test từng rule riêng lẻ mà không cần try-catch.

#### Câu 3: `@Profile("prod")` hoạt động như thế nào và tại sao không dùng `@ConditionalOnProperty`?
Trả lời:
`@Profile("prod")` gắn bean vào Spring profile, bean chỉ tồn tại khi `SPRING_PROFILES_ACTIVE` chứa `prod`. Developer chạy local không set profile → bean không load → không bị chặn bởi security validation. `@ConditionalOnProperty` cũng hoạt động nhưng cần thêm property riêng (ví dụ `app.security-validation.enabled=true`), tạo thêm một biến nữa có thể bị quên hoặc bị set sai. Profile đã là cơ chế sẵn có trong Spring để phân biệt môi trường, không cần phát minh thêm flag.

#### Câu 4: Tại sao cần cả regex placeholder pattern lẫn blacklist weak passwords?
Trả lời:
Regex `(?i).*(CHANGE_ME|YOUR_STRONG_|SECRET_HERE|...).*` bắt các template placeholder nhưng không bắt `password` hay `admin` vì chúng không chứa substring `CHANGE_ME`. Blacklist `Set.of("password", "admin", "root", "123456", ...)` bắt weak password phổ biến nhưng không cover mọi biến thể placeholder (`CHANGE_ME_NOW_2026`). Hai chiến lược bổ trợ nhau giảm false-negative. Nếu chỉ dùng một, sẽ có lỗ hổng.

#### Câu 5: Docker port mapping mặc định `0.0.0.0` nguy hiểm như thế nào?
Trả lời:
`ports: - "3306:3306"` bind lên tất cả interfaces, bao gồm public IP của VPS. Bất kỳ ai trên internet đều có thể kết nối thẳng tới MariaDB mà không qua backend. Đặc biệt nguy hiểm: Docker tự thêm iptables rules, bypass cả ufw/firewall rules đã thiết lập. Bind `127.0.0.1:3306:3306` giới hạn chỉ host machine truy cập được, container giao tiếp qua Docker internal network.

#### Câu 6: `hibernate.ddl-auto: validate` khác `update` như thế nào ở production?
Trả lời:
`update` cho Hibernate tự động sửa schema: thêm cột thiếu nhưng KHÔNG BAO GIỜ xóa cột cũ, dẫn đến schema drift tích lũy. Không hỗ trợ rollback, rename column, hay data migration phức tạp. `validate` chỉ kiểm tra schema khớp entity — nếu cột thiếu thì fail-fast ngay startup, buộc developer viết Flyway migration trước khi deploy. Flyway migration có checksum, audit trail, và khả năng review qua code review.

#### Câu 7: FAIL_CLOSED vs FAIL_OPEN cho rate limiter — khi nào chọn cái nào?
Trả lời:
FAIL_CLOSED: Redis down → block all → ưu tiên security, hy sinh availability. Phù hợp cho authentication endpoints vì brute-force thành công (account takeover) nghiêm trọng hơn downtime vài phút. FAIL_OPEN: Redis down → allow all → ưu tiên availability, hy sinh rate limiting tạm thời. Phù hợp cho non-critical endpoints (search, browse) nơi downtime gây ảnh hưởng doanh thu nhiều hơn rủi ro abuse tạm thời.

#### Câu 8: Tại sao CORS origin phải bắt buộc HTTPS và cấm localhost ở production?
Trả lời:
HTTP origin cho phép man-in-the-middle đọc và sửa request/response trên đường truyền. Localhost origin chỉ dành cho development; nếu tồn tại trong production, malware trên máy nạn nhân hoặc kẻ tấn công cùng mạng LAN có thể gọi API production. Wildcard `*` vô hiệu hóa Same-Origin Policy hoàn toàn, tạo vector CSRF lý tưởng.

#### Câu 9: Tại sao không nên log toàn bộ secret trong error message?
Trả lời:
Log files được lưu trữ lâu dài, backup, chuyển tới ELK/Datadog/CloudWatch, và nhiều người có quyền đọc (developer, SRE, third-party monitoring). Nếu JWT secret xuất hiện đầy đủ trong log, bất kỳ ai đọc log đều có thể forge token. `maskSecret()` chỉ hiện 4 ký tự đầu + 4 ký tự cuối, đủ để nhận diện biến nào bị lỗi mà không lộ giá trị hoàn chỉnh.

#### Câu 10: `application-prod.yml` dùng `${ENV_VAR}` không có `:defaultValue` — tại sao?
Trả lời:
Nếu có fallback default (ví dụ `${DB_PASSWORD:password}`), ứng dụng sẽ khởi động thành công khi thiếu biến environment, sử dụng mật khẩu `password` cho database production. Không có default buộc Spring resolve fail ngay lập tức nếu biến chưa set, cộng thêm `ProductionSecurityValidator` kiểm tra giá trị thực tế đã cung cấp có đủ mạnh. Chỉ các giá trị non-sensitive mới có default hợp lý: `REDIS_PORT:6379`, `APP_COOKIE_SECURE:true`.

#### Câu 11: Docker Compose `env_file` kết hợp `environment` hoạt động ra sao khi có biến trùng tên?
Trả lời:
`env_file` load trước, `environment` ghi đè (override) nếu trùng tên. Trong `docker-compose.prod.yml`, `env_file: .env.prod` cung cấp giá trị gốc, rồi `environment` section ghi đè lại với chuyển đổi phù hợp cho container (ví dụ `REDIS_HOST=redis` ghi đè bất kỳ giá trị `REDIS_HOST` nào trong `.env.prod` vì bên trong Docker network, host là tên container `redis`, không phải hostname bên ngoài).

#### Câu 12: Tại sao cần kiểm tra JWT access secret và refresh secret phải khác nhau?
Trả lời:
Nếu hai secret giống nhau, access token và refresh token chia sẻ cùng signing key. Kẻ tấn công có được access token (vốn nằm trong memory/JavaScript) có thể dùng cùng key để verify hoặc giả mạo refresh token. Key separation đảm bảo compromise một loại token không ảnh hưởng loại kia. Đây là nguyên tắc least privilege: mỗi mục đích cryptographic dùng key riêng.

---

## 22/10/2026 - Server-Authoritative Quiz Scoring, Normalization & Payload Security Hardening

### 1. Tóm tắt ngắn gọn

Hotfix này giải quyết trọn vẹn bài toán chấm điểm quiz tự động cho các loại câu hỏi xuất bản được (`SINGLE_CHOICE`, `TRUE_FALSE`, `MULTIPLE_CHOICE`), định nghĩa quy tắc chuẩn hóa văn bản và chấm điểm partial-credit với penalty chống gian lận đoán mò. Đồng thời gia cố an ninh dữ liệu nộp bài: ngăn chặn thao túng payload trùng lặp `questionId`, xác thực mọi câu hỏi thuộc phạm vi bài quiz hiện tại, và đảm bảo kết quả điểm số/thưởng XP được tính toán 100% trên server.

### 2. Kiến thức phỏng vấn liên quan

- Server-Authoritative Quiz Scoring Architecture: ranh giới trách nhiệm giữa client và server.
- Multi-Select Scoring Formulas: All-or-Nothing vs Partial Credit with Negative Penalty.
- Text Normalization trong EdTech/Ngôn ngữ học (whitespace collapsing, trimming, case-folding, regex matching).
- Duplicate Payload Attack Vectors và kỹ thuật deduplication guard $O(1)$ bằng `Set.add()`.
- Scope verification & Question ownership enforcement (Defense-in-depth).
- Cạm bẫy Jackson SetterlessProperty với unmodifiable collections (`List.of()`) và vai trò của `@JsonIgnore`.
- Độ chính xác dấu phẩy động trong tài chính và thi cử (`BigDecimal`, `RoundingMode.HALF_UP`).
- Xử lý câu hỏi bỏ trống (unanswered questions): cơ chế ghi nhận `QuizAttemptAnswer` không có đáp án chọn.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Tại sao toàn bộ việc chấm điểm bài thi (quiz scoring) phải là Server-Authoritative?
Trả lời:
Client (trình duyệt, mobile app) là môi trường hoàn toàn không tin cậy. Nếu client tự tính điểm rồi gửi `score: 10` lên, bất kỳ người dùng nào mở DevTools hoặc dùng Postman/cURL đều có thể sửa payload để đạt điểm tuyệt đối và nhận thưởng XP/chứng chỉ gian lận. Server-Authoritative đảm bảo client chỉ gửi ID các lựa chọn hoặc văn bản thô của học sinh (`answerId`, `answerIds`, `userAnswerText`). Server độc quyền tra cứu đáp án đúng từ database, tính điểm, xác định pass/fail, và kích hoạt thưởng XP.

#### Câu 2: Trong câu hỏi MULTIPLE_CHOICE, tại sao cần phạt điểm khi thí sinh chọn đáp án sai (Penalty for Wrong Choices)?
Trả lời:
Nếu áp dụng công thức partial credit đơn giản là $\frac{C_{\text{selected}}}{C_{\text{total}}}$ (chỉ tính số đáp án đúng đã chọn trên tổng số đáp án đúng), một thí sinh không học bài có thể gian lận bằng cách **tích chọn tất cả các đáp án**. Khi đó, $C_{\text{selected}}$ luôn bằng $C_{\text{total}}$ và thí sinh luôn đạt 100% điểm. Bằng cách áp dụng công thức trừ điểm đáp án sai:
$$\text{ratio} = \max\left(0, \frac{C_{\text{selected}} - W_{\text{selected}}}{C_{\text{total}}}\right)$$
Nếu chọn cả đúng lẫn sai hoặc chọn tất cả các ô, số đáp án sai sẽ triệt tiêu số đáp án đúng, đưa điểm về 0. Điều này khuyến khích thí sinh chỉ chọn những đáp án họ thực sự tự tin.

#### Câu 3: Khi nào câu hỏi MULTIPLE_CHOICE được đánh dấu là `isCorrect = true`?
Trả lời:
Trong hệ thống đánh giá nhị phân (`correctCount` / `wrongCount`), một câu hỏi chỉ được tính là hoàn toàn chính xác (`isCorrect = true`) khi và chỉ khi thí sinh đạt trọn vẹn 100% số điểm của câu hỏi đó ($C_{\text{selected}} = C_{\text{total}}$ và $W_{\text{selected}} = 0$). Các trường hợp chỉ đạt một phần điểm (ví dụ 0.5/1.0 điểm) vẫn được cộng dồn vào tổng điểm (`score`) của bài thi, nhưng câu hỏi đó được đánh dấu `isCorrect = false` và tính vào `wrongCount` để thể hiện rằng thí sinh chưa nắm vững hoàn toàn kiến thức của câu đó.

#### Câu 4: Tấn công "Duplicate Payload Manipulation" trong nộp bài thi là gì và phòng ngừa ra sao?
Trả lời:
Kẻ tấn công gửi một mảng answers chứa nhiều object có cùng `questionId`, ví dụ: `[ {questionId: 50, answerId: 1}, {questionId: 50, answerId: 2} ]`. Nếu server xử lý ngây thơ bằng stream hoặc loop, nó có thể ghi đè dữ liệu, gây race condition, hoặc cho phép tích lũy điểm nhiều lần cho cùng một câu hỏi. Phòng ngừa: Sử dụng một `Set<Long> seen = new HashSet<>()` và duyệt qua danh sách payload; nếu `!seen.add(questionId)` trả về `false`, lập tức ném `AppException(ErrorCode.INVALID_REQUEST)` để từ chối toàn bộ request mà không xử lý tiếp.

#### Câu 5: Tại sao phải kiểm tra mọi `questionId` trong payload nộp bài đều thuộc về bài quiz hiện tại?
Trả lời:
Đây là nguyên tắc Question Scope Verification. Nếu không kiểm tra, kẻ tấn công có thể chèn `questionId` của một bài thi khác (ví dụ một câu hỏi dễ từ bài quiz N5 đã biết chắc đáp án) vào payload nộp bài của một bài quiz N1 khó. Nếu server tra cứu câu hỏi theo ID mà không đối chiếu với `quizId`, kẻ tấn công có thể "ăn cắp" điểm từ câu hỏi ngoại lai. Kiểm tra `quizQuestionIds.contains(ansReq.getQuestionId())` đảm bảo mọi câu trả lời được chấm đều nằm trong phạm vi bài thi đang diễn ra.

#### Câu 6: Cạm bẫy Jackson "SetterlessProperty" với Unmodifiable Collection xảy ra như thế nào?
Trả lời:
Khi một class DTO có method getter trả về Collection (ví dụ `public List<Long> getEffectiveAnswerIds()`) nhưng không có setter, Jackson mặc định xem đây là một read-write property dạng "Setterless". Trong quá trình deserialize, Jackson gọi getter đó và cố gắng gọi `.add()` trên collection được trả về để nạp dữ liệu. Nếu getter trả về `List.of(...)` (unmodifiable collection trong Java), JVM sẽ ném `UnsupportedOperationException`, làm request bị lỗi HTTP 500. Cách khắc phục: Đánh dấu `@JsonIgnore` trên mọi helper getter không đại diện cho field dữ liệu JSON thực tế.

#### Câu 7: Chuẩn hóa văn bản (Text Normalization) cho câu hỏi điền từ (`FILL_BLANK`) trong học ngoại ngữ cần tuân thủ những quy tắc nào?
Trả lời:
1. `trim()`: Loại bỏ khoảng trắng ở đầu và cuối chuỗi (tránh việc gõ phím cách vô tình làm sai đáp án).
2. `replaceAll("\\s+", " ")`: Gom các khoảng trắng, tab, xuống dòng liên tiếp ở giữa các từ thành một dấu cách duy nhất.
3. `toLowerCase()`: Chuyển về chữ thường để không phân biệt hoa/thường (trừ khi bài thi yêu cầu nghiêm ngặt về viết hoa tên riêng).
4. Chuẩn hóa ký tự đặc biệt/dấu câu (punctuation normalization): loại bỏ dấu chấm cuối câu hoặc chuẩn hóa dấu câu tiếng Nhật (như `。`, `、`).

#### Câu 8: Hệ thống xử lý câu hỏi không được trả lời (Unanswered Questions) như thế nào?
Trả lời:
Khi học sinh nộp bài mà không trả lời hết tất cả các câu (chỉ nộp 5/10 câu), server vẫn duyệt qua toàn bộ 10 câu hỏi thuộc bài quiz đó. Đối với 5 câu không có trong payload nộp bài, server gán `pointsEarned = 0`, `isCorrect = false`, lưu bản ghi `QuizAttemptAnswer` với `answer = null` và `userAnswerText = null`, đồng thời tăng biến đếm `wrongCount`. Điều này đảm bảo lịch sử bài làm phản ánh trung thực toàn bộ cấu trúc bài thi, và `totalQuestions` luôn khớp với số câu hỏi thực tế của đề thi.

#### Câu 9: Tại sao nên thiết kế DTO hỗ trợ cả `answerId` và `answerIds`?
Trả lời:
Đây là nguyên tắc Backward Compatibility (Tương thích ngược). Các phiên bản ứng dụng di động hoặc web client cũ hơn có thể chỉ gửi `answerId` (dạng số đơn lẻ cho câu hỏi trắc nghiệm một lựa chọn). Bằng cách bổ sung thêm `answerIds` (danh sách số cho nhiều lựa chọn) và cài đặt helper method `getEffectiveAnswerIds()` ưu tiên `answerIds` nếu có, fallback về `answerId` nếu không, server có thể hỗ trợ đồng thời cả client mới và client cũ mà không làm vỡ API contract.

#### Câu 10: Tại sao dùng `BigDecimal` với `RoundingMode.HALF_UP` thay vì `double` hay `float` khi tính điểm quiz?
Trả lời:
Kiểu số thực nguyên thủy `double` và `float` sử dụng chuẩn IEEE 754 biểu diễn dưới dạng nhị phân, dễ dẫn đến sai số làm tròn dấu phẩy động (ví dụ: `0.1 + 0.2 = 0.30000000000000004`). Trong hệ thống chấm điểm học tập và thi cử, sai số này có thể khiến một học sinh đạt 4.9999999999 thay vì 5.0 và bị trượt oan bài kiểm tra. `BigDecimal` với scale 2 và `RoundingMode.HALF_UP` đảm bảo tính toán số học chính xác tuyệt đối, khớp hoàn hảo với kiểu dữ liệu `DECIMAL(6,2)` trong database MariaDB.

---

## Safe Refresh Token Lifecycle Policy, Scheduled Pruning & Session Revocation (#366)

### 1. Tóm tắt ngắn gọn

Hoàn thiện chính sách vòng đời an toàn cho refresh token: truy vấn index hiệu năng cao, dọn dẹp định kỳ không xóa nhầm phiên hoạt động, thu hồi toàn bộ session khi đổi mật khẩu hoặc khóa tài khoản, khắc phục cạm bẫy transaction rollback khi phát hiện token reuse và sinh `jti` chống va chạm hash.

### 2. Kiến thức phỏng vấn liên quan

Refresh Token Rotation, Token Reuse Detection, Session Revocation, Scheduled Pruning, Spring Transaction Rollback Rules (`noRollbackFor`), RFC 7519 `jti` claim, Database Indexing for Session Stores, JPA Cascade Anti-patterns on Many-to-Many Reference Entities.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Tại sao việc thu hồi session (Refresh Token Revocation) là bắt buộc ngay sau khi người dùng đổi mật khẩu hoặc bị quản trị viên khóa tài khoản?
Trả lời:
Mục đích của việc đổi mật khẩu thường là để lấy lại quyền kiểm soát tài khoản khi nghi ngờ mật khẩu cũ bị lộ, hoặc định kỳ tăng cường bảo mật. Nếu chỉ đổi mật khẩu trong database mà không vô hiệu hóa các refresh token đang lưu hành:
- Kẻ tấn công hoặc thiết bị cũ đã có refresh token vẫn có thể âm thầm gọi `/api/v1/auth/refresh-token` để lấy access token mới và tiếp tục truy cập dữ liệu nạn nhân trong nhiều ngày/tuần.
- Tương tự, khi admin khóa tài khoản (do vi phạm chính sách hoặc gian lận), nếu không thu hồi refresh token, user vẫn có thể refresh session và duy trì trạng thái đăng nhập cho đến khi token hết hạn.
Thu hồi session (`authService.revokeUserSessions(userId)`) đảm bảo nguyên tắc Fast Invalidation: mọi phiên làm việc trước thời điểm đổi pass hoặc bị khóa đều bị cắt đứt tức thì.

#### Câu 2: Cạm bẫy Spring `@Transactional` Rollback khi xử lý phòng vệ an ninh (Token Reuse Detection) là gì và giải quyết ra sao?
Trả lời:
Khi một refresh token đã bị thu hồi (`revoked = true`) được gửi lên, hệ thống phát hiện đây là hành vi Token Reuse (tấn công Replay / token bị đánh cắp). Quy trình chuẩn là phải thu hồi toàn bộ token family của user đó và ném lỗi `AppException(ErrorCode.REFRESH_TOKEN_REVOKED)`.
Cạm bẫy xảy ra vì `AppException` là một `RuntimeException`. Theo mặc định của Spring, khi một method `@Transactional` ném `RuntimeException`, Spring Transaction Manager sẽ đánh dấu rollback toàn bộ giao dịch. Kết quả là lệnh `UPDATE refresh_tokens SET revoked = true` vừa chạy bị rollback, và các phiên hoạt động của user vẫn còn nguyên vẹn trong CSDL!
Cách giải quyết:
1. Thêm `noRollbackFor = AppException.class` vào `@Transactional` của method `refreshToken`.
2. Hoặc cấu hình `Propagation.REQUIRES_NEW` trên method `revokeUserSessions` để việc thu hồi phiên được thực thi và commit trong một transaction độc lập, không bị ảnh hưởng bởi exception của caller.

#### Câu 3: Tại sao cần thêm chỉ mục `idx_refresh_tokens_user_revoked (user_id, revoked)` và `idx_refresh_tokens_expired_at (expired_at)` cho bảng `refresh_tokens`?
Trả lời:
1. `(user_id, revoked)`: Phục vụ trực tiếp cho câu lệnh thu hồi phiên `UPDATE refresh_tokens SET revoked = true WHERE user_id = :userId AND revoked = false`. Với một hệ thống có hàng triệu phiên, chỉ mục kép này giúp database định vị chính xác các hàng cần update trong vài mili-giây mà không phải quét toàn bộ bảng (table scan) hay khóa thừa các hàng khác.
2. `(expired_at)` và `(revoked)`: Phục vụ cho scheduled job chạy hàng đêm xóa các token rác `DELETE FROM refresh_tokens WHERE expired_at < :now OR revoked = true`. Không có index trên `expired_at`, câu lệnh bulk delete sẽ thực hiện full-table scan và giữ table-level lock lâu, gây nghẽn các tác vụ login/refresh của người dùng online.

#### Câu 4: Làm thế nào để đảm bảo job scheduled cleanup xóa token định kỳ không bao giờ xóa nhầm các active session?
Trả lời:
1. Ranh giới logic rõ ràng: Phiên hoạt động (active session) luôn thỏa mãn đồng thời hai điều kiện: `revoked = false` và `expired_at >= now`.
2. Câu lệnh dọn dẹp chỉ xóa các bản ghi nằm ngoài tập này: `WHERE expired_at < :now OR revoked = true`.
3. Bổ sung unit tests và integration test kiểm chứng: Tạo dữ liệu mẫu gồm 4 trạng thái (active, expired, revoked, expired & revoked), chạy cleanup và xác minh bằng assertion rằng các token active vẫn nguyên vẹn 100%.
4. Đảm bảo tính lũy thừa (idempotent / repeatable): Chạy lại lần thứ hai liên tiếp phải trả về 0 bản ghi xóa và không gây lỗi.

#### Câu 5: Tại sao claim `jti` (JWT ID) theo RFC 7519 là cần thiết khi lưu refresh token dưới dạng SHA-256 hash tại CSDL?
Trả lời:
Nếu JWT chỉ chứa `userId`, `email`, `iat` (issued-at) và `exp` (expiration):
Khi một người dùng đăng nhập nhanh hoặc token được xoay vòng trong cùng 1 millisecond, tất cả các claims trên đều giống hệt nhau. Hai chuỗi JWT sinh ra sẽ giống hệt nhau từng byte, dẫn đến mã băm SHA-256 giống hệt nhau.
Vì cột `token_hash` trong CSDL có ràng buộc `UNIQUE` để bảo vệ tính toàn vẹn dữ liệu, việc trùng hash sẽ gây lỗi vi phạm khóa duy nhất (`DataIntegrityViolationException: Unique index or primary key violation`), khiến request xoay vòng token bị crash HTTP 500.
Bằng cách thêm claim `jti` với giá trị ngẫu nhiên `UUID.randomUUID().toString()`, mỗi token sinh ra luôn có entropy độc nhất, loại trừ hoàn toàn nguy cơ va chạm hash.

#### Câu 6: Vì sao không nên cấu hình `CascadeType.PERSIST` trên quan hệ `@ManyToMany` giữa `User` và `Role`?
Trả lời:
`Role` là thực thể danh mục tĩnh (reference/lookup entity), đã được tạo sẵn qua Flyway migration hoặc Database Seeder.
Khi cấu hình `cascade = CascadeType.PERSIST` trên `User.roles`, mỗi khi gọi `userRepository.save(user)` cho một user mới, JPA/Hibernate sẽ cố gắng cascade lệnh `persist()` tới từng `Role` trong `user.getRoles()`.
Nếu đối tượng `Role` đó được lấy từ một session trước hoặc nằm ngoài transaction hiện tại, nó đang ở trạng thái detached. Theo đặc tả JPA, gọi `persist()` trên một detached entity là vi phạm và sẽ ném ngay ngoại lệ:
`InvalidDataAccessApiUsageException: detached entity passed to persist: Role`.
Quy tắc vàng: Với quan hệ `@ManyToMany` trỏ tới các bảng danh mục (lookup/reference tables), chỉ nên dùng `CascadeType.MERGE` hoặc không dùng cascade, tuyệt đối không dùng `CascadeType.PERSIST` hay `CascadeType.ALL`.

---

## Production Observability, Structured Logging, Health Probes & Business Metrics (#367)

### 1. Tóm tắt ngắn gọn

Thiết lập hệ thống quan sát toàn diện chuẩn Production: Chuyển đổi sang Structured JSON Logging (Logstash) cho môi trường Prod, che mờ dữ liệu nhạy cảm (passwords, tokens, cookies, auth headers) với cơ chế Fast-path optimization, theo dõi luồng request phân tán qua Correlation ID filter và MDC, phân tách ranh giới Kubernetes Liveness/Readiness probes (DB + Redis) chống sập chéo, giấu kín thông tin nhạy cảm ở public health endpoints, và đo lường sự kiện nghiệp vụ cốt lõi (auth failure, rate limit, quiz submit, orders) qua Micrometer & Prometheus.

### 2. Kiến thức phỏng vấn liên quan

Structured Logging vs Plaintext, Logstash Logback Encoder, Sensitive Data Redaction & Regex Performance, SLF4J MDC (Mapped Diagnostic Context), ThreadLocal Leaks in Servlet Containers, Kubernetes Liveness vs Readiness Probes, Cascading Failures, Information Disclosure Vulnerabilities, Micrometer Registry & Dimensional Metrics, Prometheus Counter vs Gauge, Health Group Aggregation.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Tại sao các hệ thống Cloud-native / Microservices lại chuyển từ log dạng text truyền thống sang Structured JSON Logging?
Trả lời:
1. **Khả năng phân tích cú pháp tự động (Zero-Regex Ingestion):** Log dạng văn bản tự do buộc các log shipper (Filebeat, Fluentbit, Vector) phải dùng các bộ regex phức tạp (Grok patterns) để bóc tách timestamp, level, request path. Điều này vừa chậm, vừa dễ gãy khi lập trình viên đổi format log. JSON log cho phép Elasticsearch/Loki parse trực tiếp thành các field chỉ mục ngay lập tức.
2. **Truy vấn và Lọc đa chiều (Rich Context Querying):** JSON log cho phép lọc chính xác: `level: "ERROR" AND service: "japanese-learning-api" AND correlationId: "abc-123" AND requestMethod: "POST"`.
3. **Chuẩn hóa thông tin hệ thống (Standardization):** Định danh nhất quán các metadata quan trọng như `@timestamp` (ISO-8601 UTC), `environment`, `service_name`, `client_ip` trên toàn bộ các microservices trong hệ thống.

#### Câu 2: Trình bày vòng đời của Correlation ID từ khi request đi vào đến khi trả response. Tại sao việc dọn dẹp MDC trong khối `finally` lại là bắt buộc?
Trả lời:
1. **Tiếp nhận / Sinh mã:** Khi request đến, `CorrelationIdFilter` kiểm tra header `X-Correlation-ID`. Nếu đã có (từ API Gateway hoặc frontend), sử dụng lại; nếu chưa có, sinh mã mới bằng `UUID.randomUUID().toString()`.
2. **Nạp vào MDC:** Đưa Correlation ID vào `MDC.put("correlationId", correlationId)`. MDC lưu trữ dữ liệu này trong `ThreadLocal`, giúp mọi lời gọi logger trong request (kể cả ở tầng Service, Repository sâu bên dưới) tự động in kèm ID này mà không cần truyền biến thủ công.
3. **Gắn vào Response Header:** Thiết lập `response.setHeader("X-Correlation-ID", correlationId)` để client hoặc bên tích hợp có mã đối soát khi gặp lỗi.
4. **Bắt buộc dọn dẹp trong `finally` (`MDC.clear()`):**
   - Các servlet container như Tomcat sử dụng ThreadPool để xử lý request nhằm tối ưu tài nguyên.
   - Khi một request kết thúc, thread không bị hủy mà được trả về pool để phục vụ request tiếp theo.
   - Vì `ThreadLocal` gắn liền với vòng đời của thread, nếu không gọi `MDC.clear()`, giá trị Correlation ID và IP cũ vẫn tồn tại trên thread đó. Request tiếp theo của một user hoàn toàn khác chạy trên cùng thread sẽ kế thừa nhầm ID cũ, gây ô nhiễm dữ liệu audit và khiến việc điều tra sự cố bằng log bị sai lệch hoàn toàn.

#### Câu 3: Sự khác nhau cốt tử giữa Kubernetes Liveness Probe và Readiness Probe là gì? Hậu quả nghiêm trọng nào sẽ xảy ra nếu cấu hình kiểm tra Database connection vào Liveness Probe?
Trả lời:
1. **Liveness Probe (`/actuator/health/liveness`):**
   - Đánh giá xem ứng dụng có đang sống hay bị kẹt (deadlock, infinite loop, OOM).
   - Nếu fail: Kubernetes sẽ **KILL & RESTART** container (pod).
   - Chỉ nên kiểm tra trạng thái nội tại của JVM (`livenessState`).
2. **Readiness Probe (`/actuator/health/readiness`):**
   - Đánh giá xem ứng dụng có sẵn sàng nhận request hay không (các dependencies như Database pool, Redis cache có kết nối được không).
   - Nếu fail: Kubernetes chỉ **LOẠI BỎ POD KHỎI SERVICE ENDPOINTS** (ngừng chuyển traffic tới pod), **tuyệt đối KHÔNG restart**.
3. **Thảm họa Cascading Failure nếu đưa Database vào Liveness:**
   - Giả sử CSDL MariaDB bị nghẽn tải hoặc đạt ngưỡng connection timeout tạm thời trong 30 giây.
   - Nếu Database nằm trong Liveness Probe, tất cả các pod của backend sẽ đồng loạt bị fail liveness.
   - Kubernetes sẽ ra lệnh **restart toàn bộ các container** cùng một lúc.
   - Khi hàng chục container khởi động lại đồng thời, chúng sẽ ồ ạt gửi connection handshake và chạy câu lệnh khởi tạo tới CSDL (thảm họa thundering herd), làm database vốn đang quá tải bị sập hoàn toàn và đẩy toàn bộ hệ thống vào vòng lặp restart vô tận (crash loop backoff).

#### Câu 4: Tại sao việc che mờ (Log Masking) dữ liệu nhạy cảm bằng Regex có thể làm suy giảm hiệu năng nghiêm trọng (CPU spike) và giải pháp khắc phục là gì?
Trả lời:
- **Nguyên nhân:** Regex engine sử dụng thuật toán quay lui (backtracking). Khi log có dung lượng lớn (ví dụ payload JSON nộp bài quiz hoặc nội dung bài học) và hệ thống xử lý hàng nghìn request/giây, việc chạy 5-10 biểu thức chính quy phức tạp trên mỗi dòng log đơn lẻ sẽ ngốn một lượng lớn chu kỳ CPU, gây nghẽn luồng I/O và tăng P99 latency.
- **Giải pháp - Fast-path Substring Check:**
  - Phần lớn (>95%) các log trong hệ thống không chứa dữ liệu nhạy cảm.
  - Sử dụng hàm kiểm tra nhanh `quickCheck()` bằng `String.indexOf()` đối với các từ khóa cốt lõi (`"password"`, `"token"`, `"Bearer"`, `"Cookie"`).
  - Thuật toán tìm kiếm chuỗi con của JVM cực kỳ tối ưu và nhẹ về CPU. Nếu dòng log không chứa bất kỳ từ khóa nào trong danh mục, trả về ngay lập tức mà không kích hoạt bất kỳ regex matcher nào. Chỉ những log thỏa mãn mới đi vào pipeline thay thế regex.

#### Câu 5: Tại sao endpoint `/actuator/health` ở môi trường production phải cấu hình `management.endpoint.health.show-details: never`?
Trả lời:
- Nếu để `show-details: always` hoặc `when_authorized` (nhưng endpoint bị public), endpoint `/actuator/health` sẽ phơi bày toàn bộ kiến trúc hạ tầng:
  - Loại CSDL (MariaDB, MySQL), phiên bản CSDL.
  - Tên schema, trạng thái connection pool HikariCP (active connections, idle connections, max pool size).
  - Địa chỉ host và port của Redis cluster.
  - Dung lượng ổ đĩa còn trống của server hosting (`diskSpace`).
- Đây là lỗ hổng an ninh thuộc danh mục **Information Disclosure (CWE-200)**. Kẻ tấn công có thể lợi dụng các chi tiết này để tìm kiếm CVE tương ứng với phiên bản database, hoặc tính toán thời điểm connection pool bị cạn kiệt để thực hiện tấn công DoS. Cấu hình `never` chỉ trả về mã trạng thái tối giản `{"status":"UP"}`.

#### Câu 6: Khi giám sát ứng dụng bằng Prometheus, tại sao nên dùng Micrometer Counters với Dimensional Tagging thay vì tạo ra nhiều metric riêng biệt?
Trả lời:
- **Dimensional Tagging (Đa chiều):** Gom các sự kiện cùng bản chất nghiệp vụ vào một metric duy nhất (ví dụ: `app_auth_failures_total`) và phân loại bằng nhãn (tags / labels): `reason="invalid_credentials"`, `reason="account_locked"`, `reason="expired_token"`.
- **Lợi ích vượt trội:**
  1. **Truy vấn PromQL linh hoạt:** Dễ dàng tính tổng trên toàn bộ hệ thống bằng `sum(rate(app_auth_failures_total[5m]))`, hoặc nhóm theo nguyên nhân bằng `sum by (reason) (rate(app_auth_failures_total[5m]))`.
  2. **Tối ưu Dashboard Grafana:** Chỉ cần 1 đồ thị duy nhất có thể hiển thị stack line breakdown cho tất cả các nguyên nhân thất bại, không phải vẽ hàng chục panel riêng lẻ.
  3. **Alerting thông minh:** Tạo 1 alert rule chung cho tỉ lệ lỗi đột biến, và alert rule riêng mức critical cho hành vi đặc thù như `reason="account_locked"` (dấu hiệu tấn công brute force tài khoản mục tiêu).

---

## MariaDB Production Backup & Recovery, Redis Persistence Strategy, and Disaster Recovery Drills (#371)

### 1. Tóm tắt ngắn gọn

Thiết lập chiến lược sao lưu và phục hồi thảm họa toàn diện chuẩn Production: Nhận diện phân loại trạng thái bền vững (MariaDB) và tạm thời (Redis), xây dựng pipeline sao lưu online lock-free (`--single-transaction`) kết hợp nén gzip-9 và mã hóa AES-256 PBKDF2 kèm mã băm toàn vẹn SHA-256, triển khai chốt chặn an toàn chống ghi đè dữ liệu, kiểm tra phục hồi độc lập trên ephemeral container mà không ảnh hưởng production, cam kết RPO ≤ 24h (≤ 15m với Binlog), RTO < 30m, và quy trình diễn tập khôi phục hàng quý.

### 2. Kiến thức phỏng vấn liên quan

Database Disaster Recovery, RPO vs RTO, Point-in-Time Recovery (PITR), InnoDB MVCC & Consistent Non-blocking Snapshot, Stateful vs Stateless Services, Redis Ephemeral Cache Architecture, AES-256-CBC PBKDF2 Encryption at Rest, Cryptographic Checksum (SHA-256), Isolated Ephemeral Container Testing, Destructive Overwrite Guard, Disaster Recovery Drills, Flyway Checksum Mechanics.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Trình bày sự khác biệt giữa `--single-transaction` và `--lock-all-tables` khi sao lưu cơ sở dữ liệu MariaDB/MySQL. Tại sao `--single-transaction` chỉ hoạt động với InnoDB?
Trả lời:
- `--lock-all-tables`: Gửi lệnh khóa mức cơ sở dữ liệu (`FLUSH TABLES WITH READ LOCK`). Toàn bộ các câu lệnh `INSERT`, `UPDATE`, `DELETE` từ ứng dụng đều bị treo cho đến khi quá trình dump kết thúc. Trên hệ thống có dung lượng hàng chục GB, điều này gây downtime kéo dài nhiều phút hoặc nhiều giờ.
- `--single-transaction`: Tận dụng cơ chế **MVCC (Multi-Version Concurrency Control)** của InnoDB. Lệnh dump khởi tạo một transaction với mức cô lập `REPEATABLE READ`. Tất cả các thao tác đọc của tiến trình dump chỉ nhìn thấy snapshot dữ liệu tại thời điểm transaction bắt đầu (dựa vào Undo Logs). Các transaction của người dùng vẫn ghi/sửa dữ liệu bình thường mà không bị block.
- Lý do chỉ hoạt động với InnoDB: Vì các engine cũ như MyISAM hoặc Memory không hỗ trợ giao dịch và không có Undo Logs để duy trì đa phiên bản dữ liệu.

#### Câu 2: Khi nào Redis cần cơ chế sao lưu định kỳ (Cold Backup) và khi nào có thể áp dụng chiến lược Zero-Backup? Áp dụng thực tế trong hệ thống này thế nào?
Trả lời:
- **Cần Backup định kỳ:** Khi Redis được dùng làm **Primary Data Store** chứa dữ liệu nghiệp vụ không thể tái tạo (ví dụ: Session người dùng lưu trên server, giỏ hàng thương mại điện tử chưa checkout, hàng đợi tác vụ Task Queue). Mất dữ liệu Redis đồng nghĩa với việc người dùng bị mất phiên hoặc mất đơn hàng.
- **Áp dụng Zero-Backup:** Khi Redis chỉ đóng vai trò **Transient Cache** hoặc **Ephemeral State**. Trong hệ thống này:
  1. Phiên đăng nhập được quản lý bằng stateless JWT và Refresh Token lưu tại bảng MariaDB `refresh_tokens`.
  2. Redis chỉ được dùng để đếm giới hạn tần suất (Rate Limiting) với cửa sổ trượt 15 phút (`RedisRateLimiterService`).
  3. Khi Redis gặp sự cố hoặc restart, bộ đếm 15 phút tự động reset về 0 và tiếp tục phục vụ mà không làm mất mát bất kỳ tài khoản, tiến độ học hay đơn hàng nào. Do đó, việc sao lưu Redis ngoại biên là hoàn toàn không cần thiết.

#### Câu 3: RPO và RTO là gì? Làm thế nào để đạt được RPO < 15 phút trên hệ thống MariaDB mà không cần chạy full dump liên tục?
Trả lời:
- **RPO (Recovery Point Objective):** Khoảng thời gian mất mát dữ liệu tối đa chấp nhận được kể từ thời điểm sự cố quay ngược về quá khứ.
- **RTO (Recovery Time Objective):** Khoảng thời gian downtime tối đa cho phép để đội ngũ kỹ thuật khôi phục hệ thống trở lại trạng thái hoạt động bình thường.
- **Đạt RPO < 15 phút với PITR (Point-in-Time Recovery):**
  - Chạy Full Dump mỗi đêm là không đủ để đạt RPO < 15 phút (vì nếu server sập lúc 23:59, ta mất 22 tiếng dữ liệu).
  - Giải pháp: Bật tính năng **MariaDB Binary Logging (`log_bin=ON`)** và định kỳ đẩy các file binlog lên S3 mỗi 5-10 phút.
  - Khi thảm họa xảy ra: Nạp bản Full Dump gần nhất lúc 02:00 sáng, sau đó dùng công cụ `mariadb-binlog` để replay (phát lại) toàn bộ các transaction từ 02:00 sáng cho đến đúng thời điểm xảy ra sự cố (chính xác đến từng mili-giây).

#### Câu 4: Trình bày kiến trúc bảo mật của pipeline sao lưu: Tại sao phải kết hợp cả nén (gzip), mã hóa (AES-256 PBKDF2) và mã băm toàn vẹn (SHA-256)?
Trả lời:
- **Thứ tự thực hiện chuẩn:** `Dump -> Gzip -> OpenSSL Encrypt -> SHA-256 Checksum`.
- **Lý do nén trước khi mã hóa:**
  1. Thuật toán mã hóa AES tạo ra ciphertext có tính ngẫu nhiên (entropy) tối đa, khiến dữ liệu đã mã hóa không thể nén được nữa. Nén trước giúp giảm 80% dung lượng cần mã hóa và truyền tải.
  2. Nén làm giảm tính quy luật của plaintext, giúp tăng cường độ bảo mật chống lại các dạng tấn công phân tích thống kê (known-plaintext attacks).
- **Lý do dùng AES-256-CBC PBKDF2:** Bảo vệ dữ liệu nhạy cảm (PII học viên, hash mật khẩu) khi lưu trữ tại bên thứ ba (AWS S3, Google Cloud). PBKDF2 với 100,000 iterations và Salt ngẫu nhiên triệt tiêu nguy cơ tấn công brute-force từ điển.
- **Lý do dùng SHA-256 Checksum:** Cho phép kiểm tra tính toàn vẹn (Pre-flight integrity check) ngay trước khi giải mã. Nếu file bị lỗi đường truyền hoặc bị ransomware sửa đổi, hệ thống từ chối ngay lập tức, tránh việc giải mã dữ liệu rác làm hỏng CSDL.

#### Câu 5: Tại sao việc kiểm tra phục hồi (Restore Verification) trên một container cách ly (ephemeral container) lại vượt trội hơn so với việc chỉ kiểm tra tính hợp lệ của file dump bằng lệnh `head/tail`?
Trả lời:
- Kiểm tra bằng `head/tail` chỉ là kiểm tra cú pháp bề nổi (Syntactic check): xác nhận file có bắt đầu bằng `-- MariaDB dump` và kết thúc bằng `-- Dump completed on...`.
- Tuy nhiên, file dump vẫn có thể thất bại khi phục hồi thực tế do:
  1. **Lỗi khóa ngoại (Foreign key constraint violation):** Thứ tự insert bảng không hợp lệ hoặc dữ liệu bị thiếu khóa cha.
  2. **Lỗi dung lượng gói mạng (Packet too large):** Chứa các trường BLOB lớn vượt quá `max_allowed_packet` của server.
  3. **Lỗi cú pháp/phiên bản:** Sử dụng tính năng không tương thích giữa phiên bản MariaDB xuất và phiên bản nạp.
  4. **Lỗi bảng mã (Encoding corruption):** Ký tự tiếng Nhật Kanji/Kana bị biến thành `???` nếu collation bị lệch.
- **Isolated Ephemeral Container:** Khởi tạo container tạm thời trong Docker, nạp dữ liệu thật và chạy câu lệnh `SELECT COUNT(*)` cùng truy vấn mẫu tiếng Nhật là cách duy nhất chứng minh 100% bản backup có thể cứu sống hệ thống khi thảm họa xảy ra mà không gây rủi ro đụng độ dữ liệu thật trên Production.

#### Câu 6: Chốt chặn an toàn (Destructive Overwrite Guard) trong script phục hồi dữ liệu là gì và tại sao nó là yêu cầu bắt buộc đối với SRE?
Trả lời:
- **Định nghĩa:** Script `restore.sh` mặc định sẽ từ chối thực thi và in cảnh báo nếu không có tham số xác nhận rõ ràng `--confirm-destructive-overwrite`.
- **Tầm quan trọng sống còn:**
  - Trong sự cố khẩn cấp (P1 Outage), các kỹ sư vận hành thường chịu áp lực tâm lý rất lớn và dễ copy-paste nhầm câu lệnh terminal.
  - Nếu một script restore chạy thẳng mà không có chốt chặn, một cú gõ nhầm trỏ tới host production sẽ kích hoạt lệnh `DROP TABLE / CREATE TABLE`, xóa sổ toàn bộ dữ liệu đang online của khách hàng.
  - Chốt chặn an toàn buộc kỹ sư phải dừng lại 3 giây, đọc lại dòng lệnh và chủ động xác nhận hành động nguy hiểm.

## Container Runtime Hardening, Least-Privilege DB User & Host Exposure Reduction

### 1. Tóm tắt ngắn gọn

Kiến trúc bảo mật Runtime Hardening toàn diện cho môi trường Production: Tách biệt tài khoản ứng dụng phân quyền tối thiểu (`japanese_learning_user`) khỏi tài khoản quản trị `root`, chạy tiến trình Java trong container dưới quyền non-root (`appuser:appgroup` UID/GID 10001), loại bỏ phơi nhiễm cổng nội bộ (MariaDB 3306, Redis 6379), ràng buộc cổng backend vào localhost (`127.0.0.1:8080`), thiết lập trần tài nguyên (CPU Quotas và Memory Limits), và cấu hình chuỗi phụ thuộc readiness probe trong Docker Compose.

### 2. Kiến thức phỏng vấn liên quan

Principle of Least Privilege (PoLP), Container Breakout & Linux User Namespaces, Defense-in-Depth, Network Attack Surface Reduction, Reverse Proxy Architecture, Cgroups v2 Resource Management, Kubernetes-style Dual Probes (Liveness vs Readiness), Flyway Migration Privileges, Fail-Fast Configuration Validation.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Tại sao việc cấp tài khoản `root` cho ứng dụng Spring Boot kết nối CSDL MariaDB trên Production là một rủi ro bảo mật nghiêm trọng (Critical Vulnerability)?
Trả lời:
- Khi ứng dụng kết nối bằng `root`, nó sở hữu toàn quyền quản trị CSDL cao nhất (`SUPER`, `ALL PRIVILEGES ON *.*`):
  1. **Tấn công SQL Injection mở rộng:** Nếu phát sinh lỗ hổng SQL Injection, kẻ tấn công không chỉ đọc/sửa dữ liệu của bảng bị dính lỗi mà có thể thực thi các hàm quản trị như `LOAD_FILE('/etc/shadow')` để đọc mật khẩu hệ thống, ghi shell lên ổ cứng máy chủ qua `SELECT ... INTO OUTFILE '/var/lib/mysql/shell.php'`, hoặc gọi lệnh `SHUTDOWN` làm sập hoàn toàn máy chủ CSDL.
  2. **Xóa sạch các CSDL khác:** Kẻ tấn công có thể xóa mọi schema khác trên cùng database server, bao gồm database hệ thống `mysql` (chứa bảng phân quyền người dùng).
- **Giải pháp chuẩn:** Tạo tài khoản ứng dụng `japanese_learning_user` chỉ được cấp quyền hạn cục bộ trên `japanese_learning_db.*`: Quyền DML (`SELECT, INSERT, UPDATE, DELETE`) cho nghiệp vụ và quyền DDL (`CREATE, ALTER, INDEX, DROP, REFERENCES`) cho Flyway migration, triệt tiêu hoàn toàn quyền quản trị toàn cục.

#### Câu 2: Khi nào thì ứng dụng cần quyền DDL trên cơ sở dữ liệu? Làm thế nào để cân bằng giữa bảo mật và tính tự động hóa khi sử dụng công cụ Database Migration như Flyway / Liquibase?
Trả lời:
- **Nhu cầu DDL:** Ứng dụng thông thường chỉ cần DML (`SELECT, INSERT, UPDATE, DELETE`). Tuy nhiên, trong quy trình CI/CD hiện đại, công cụ migration (Flyway/Liquibase) chạy tự động khi ứng dụng khởi động để tạo bảng, thêm cột, đánh chỉ mục (index). Do đó, user cần các quyền DDL (`CREATE, ALTER, INDEX, DROP, REFERENCES`).
- **Mô hình cân bằng tối ưu (Separation of Roles):**
  - *Mô hình đơn giản (Doanh nghiệp vừa và nhỏ):* Cấp quyền DML + DDL cục bộ trên schema ứng dụng (`GRANT ... ON app_db.* TO 'app_user'@'%'`), nhưng cấm tuyệt đối quyền trên schema khác và cấm các quyền nguy hiểm (`SUPER`, `FILE`, `GRANT OPTION`). Đây là mô hình dự án áp dụng.
  - *Mô hình nghiêm ngặt (Enterprise / Ngân hàng):* Tách biệt 2 user:
    1. `migration_user`: Có quyền DDL, chỉ được cung cấp qua CI/CD runner trong lúc deploy để chạy lệnh `flyway:migrate`, sau đó thu hồi hoặc ngắt kết nối.
    2. `app_runtime_user`: Chỉ có quyền DML (`SELECT, INSERT, UPDATE, DELETE`), ứng dụng Spring Boot khi phục vụ request khách hàng chỉ chạy với user này.

#### Câu 3: Giải thích cơ chế bảo mật của việc chạy tiến trình Java trong container dưới quyền Non-Root user (UID 10001) thay vì Root (UID 0)?
Trả lời:
- **Nguyên lý:** Container không phải là máy ảo phần cứng mà là các tiến trình chia sẻ chung nhân Linux Kernel của máy chủ host, được cô lập qua Linux Namespaces và Cgroups. Mặc định, tiến trình chạy với UID 0 bên trong container cũng chính là UID 0 (root) trên máy chủ host.
- **Tác dụng bảo vệ:**
  1. **Chống leo thang đặc quyền (Container Breakout Mitigation):** Nếu ứng dụng Java dính lỗi RCE (ví dụ Log4Shell) hoặc lỗ hổng runtime container (runc CVE-2019-5736, CVE-2024-21626), kẻ tấn công thoát khỏi container nhưng chỉ mang danh tính của user UID 10001 không đặc quyền, không thể ghi đè file hệ điều hành máy chủ, không thể mount filesystem, và không thể thao tác các tiến trình khác trên host.
  2. **Triệt tiêu Linux Capabilities:** Chạy non-root ngăn việc sử dụng các capability nguy hiểm như `CAP_SYS_ADMIN`, `CAP_NET_ADMIN`, `CAP_DAC_OVERRIDE` (bỏ qua kiểm tra quyền đọc ghi file).

#### Câu 4: Phân biệt sự khác nhau giữa việc bind cổng `0.0.0.0:8080`, `127.0.0.1:8080` và chỉ dùng `expose: 8080` trong Docker Compose?
Trả lời:
- **`0.0.0.0:8080` (hoặc `ports: - "8080:8080"`):**
  Docker tạo luật iptables mở cổng 8080 trên tất cả các network interface của máy chủ (cả card mạng public và loopback). Bất kỳ ai từ Internet đều có thể gửi trực tiếp request HTTP plain-text vào backend, bỏ qua Reverse Proxy và HTTPS.
- **`127.0.0.1:8080` (hoặc `ports: - "127.0.0.1:8080:8080"`):**
  Cổng 8080 chỉ mở trên loopback interface của máy chủ host. Chỉ các tiến trình đang chạy trực tiếp trên máy chủ đó (ví dụ Nginx cài trực tiếp trên VPS) mới có thể kết nối. Internet bên ngoài bị chặn hoàn toàn.
- **`expose: 8080` (không có ports):**
  Cổng 8080 hoàn toàn **KHÔNG ĐƯỢC MỞ TRÊN MÁY CHỦ HOST**. Chỉ các container khác cùng cắm chung mạng bridge Docker (`app-network-prod`) mới có thể giao tiếp với nhau qua DNS nội bộ (ví dụ `http://backend:8080`). Đây là cấu hình bảo mật lý tưởng nhất cho Database và Redis.

#### Câu 5: Tại sao trong Production Compose cần cấu hình cả `limits` và `reservations`? Điều gì xảy ra nếu container vượt quá từng mức này?
Trả lời:
- **`reservations` (Mức sàn / Requests):** Cam kết phân bổ tối thiểu. Container sẽ không thể khởi động nếu máy chủ không còn đủ dung lượng RAM/CPU đã cam kết. Điều này bảo đảm ứng dụng không bị chết đói tài nguyên khi máy chủ bận rộn.
- **`limits` (Mức trần / Limits):** Ngăn chặn một tiến trình chiếm dụng toàn bộ tài nguyên máy chủ:
  - **Vượt CPU Limit:** Kernel cgroups sẽ bóp chu kỳ CPU (CPU Throttling), làm tiến trình chậm đi nhưng không bị crash.
  - **Vượt Memory Limit:** Linux Kernel OOM Killer lập tức gửi tín hiệu `SIGKILL` tiêu diệt tiến trình bên trong container và ghi nhận trạng thái exit code `137` (OOMKilled). Nhờ có trần bộ nhớ, sự cố rò rỉ RAM (memory leak) của một container được cô lập hoàn toàn, không làm treo máy chủ hoặc kéo sập các dịch vụ quan trọng khác.

#### Câu 6: Tại sao cần cấu hình `depends_on` với `condition: service_healthy` thay vì chỉ dùng `depends_on` thông thường?
Trả lời:
- `depends_on` mặc định của Docker Compose chỉ kiểm tra xem container phụ thuộc đã **bắt đầu chạy (started)** hay chưa, chứ **chưa hề biết dịch vụ bên trong đã sẵn sàng phục vụ (ready)**.
- Ví dụ: MariaDB khi khởi động cần từ 10 đến 30 giây để kiểm tra InnoDB tablespace, replay redo log và mở socket lắng nghe. Nếu backend khởi động ngay khi container MariaDB vừa start, backend sẽ ném ngoại lệ `Communications link failure` và crash ngay lập tức trước khi Flyway kịp chạy.
- Khi sử dụng `condition: service_healthy`, Docker Compose chờ cho đến khi healthcheck script của MariaDB (`healthcheck.sh --connect --innodb_initialized`) và Redis (`redis-cli ping`) trả về thành công liên tục (health status chuyển thành `healthy`) thì mới cho phép container `backend` khởi chạy, triệt tiêu 100% lỗi race-condition lúc startup.

## CI/CD Security Scanning, Real Database Integration Testing & Performance Gates

### 1. Tóm tắt ngắn gọn

Kiến trúc pipeline CI đa tầng (Multi-stage Pipeline) hiện đại trên GitHub Actions: Kết hợp quét mã bí mật (Secret Scanning với Gitleaks), kiểm tra lỗ hổng phụ thuộc phần mềm (SCA với npm audit và Trivy FS), quét ảnh container production (Trivy Container Scan), kiểm thử tích hợp cơ sở dữ liệu thật (MariaDB Service Container với Flyway V1-V10 & UTF8MB4 Japanese collation), kiểm thử khói tự động (API Smoke Tests), và cổng kiểm soát hiệu năng (Controlled Load Testing Gate) dựa trên SLA phân vị độ trễ (p95 ≤ 300ms, p99 ≤ 600ms, 0% lỗi).

### 2. Kiến thức phỏng vấn liên quan

DevSecOps Pipeline, Shift-Left Security, Secret Detection & Git History Immutability, Software Composition Analysis (SCA), Common Vulnerabilities and Exposures (CVE), False Positive & Compensating Controls, GitHub Actions Service Containers vs Testcontainers, H2 vs Real RDBMS Incompatibilities, Database Collation & 4-Byte UTF-8 (utf8mb4), API Smoke Testing & Kubernetes Actuator Probes, Latency Percentiles (p95/p99) vs Average Latency, CI Quality Gates & Zero-Secret-Leaking Logs.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Tại sao việc quét Secret bằng Gitleaks trong CI lại cần một file cấu hình allowlist (`.gitleaks.toml`) có cấu trúc rõ ràng thay vì chỉ dùng cấu hình mặc định?
Trả lời:
- Các công cụ quét secret hoạt động dựa trên biểu thức chính quy (Regex) và phân tích độ hỗn loạn thông tin (Shannon Entropy) để tìm các chuỗi trông giống API Key hoặc Private Key.
- Trong mã nguồn kiểm thử (Unit Test & Integration Test), các kỹ sư thường viết các chuỗi mock để test logic (ví dụ `JWT_SECRET = "dGhpc19pc19hX3Zlcnlfc2VjdXJlXzI1Nl9iaXRfc2VjcmV0X2tleV9mb3JfdGVzdGluZ18xMjM0NQ=="` hoặc test Stripe tokens).
- Nếu dùng cấu hình mặc định, Gitleaks sẽ đánh dấu các chuỗi test này là lỗi rò rỉ (False Positive) và đánh sập pipeline CI vô cớ.
- Cấu hình `.gitleaks.toml` cho phép định nghĩa allowlist cục bộ theo đường dẫn file kiểm thử (`backend/src/test/**`, `frontend/src/**/*.spec.ts`, `docs/**`), giúp loại bỏ 100% báo động giả trong khi vẫn bảo vệ tuyệt đối toàn bộ mã nguồn nghiệp vụ thực tế.

#### Câu 2: Khi chạy công cụ quét lỗ hổng phụ thuộc (SCA) phát hiện một CVE mức độ CRITICAL trong thư viện của bên thứ ba, quy trình xử lý chuyên nghiệp là gì nếu thư viện cha chưa có bản cập nhật?
Trả lời:
- Không bao giờ được phép tắt scanner hoặc giảm mức độ cảnh báo để "vượt qua CI".
- Quy trình xử lý chuẩn DevSecOps:
  1. **Phân tích đường dẫn tấn công (Attack Vector Analysis):** Xem xét mã nguồn của ứng dụng xem có thực sự sử dụng chức năng (Class/Method) bị lỗi của thư viện bên thứ ba hay không.
  2. **Thiết lập Biện pháp Kiểm soát Bù đắp (Compensating Controls):**
     - Ví dụ CVE trong Apache Tomcat Digest Auth: Ứng dụng của chúng ta dùng Stateless JWT filter, Tomcat Digest Auth hoàn toàn không bao giờ được cấu hình hay gọi tới.
     - Ví dụ CVE trong Netty TLS: Netty chỉ được dùng làm client nội bộ cho Redis, không nhận traffic TLS từ bên ngoài.
  3. **Tài liệu hóa ngoại lệ có thời hạn (`.trivyignore`):** Ghi rõ mã CVE, ngày phê duyệt, tài liệu kiến trúc chứng minh lỗ hổng không thể bị khai thác, và tạo ticket theo dõi để nâng cấp thư viện ngay khi upstream framework (Spring Boot) phát hành bản vá chính thức.

#### Câu 3: Tại sao một hệ thống đã có 196 unit tests chạy trên H2 In-Memory Database vẫn bắt buộc phải có bài kiểm thử tích hợp trên MariaDB thật (`RealMariaDbIntegrationIT`) trong CI?
Trả lời:
- H2 in-memory là công cụ tuyệt vời cho unit test vì tốc độ thực thi chỉ vài mili-giây, nhưng H2 không phải là MariaDB:
  1. **Khác biệt về cú pháp Flyway DDL:** Nhiều câu lệnh SQL migration phức tạp (đánh chỉ mục hỗn hợp, sửa đổi ràng buộc khóa ngoại, câu lệnh `ALTER TABLE`) chạy trơn tru trên H2 nhưng lại thất bại trên MariaDB do khác biệt về cú pháp hoặc dung lượng bộ đệm.
  2. **Bảng mã ký tự (Character Encoding & Collation):** Đối với ứng dụng học tiếng Nhật, việc lưu trữ Kanji, Hiragana, Katakana và các biểu tượng đặc biệt (Emoji) đòi hỏi MariaDB phải cấu hình chuẩn `utf8mb4_unicode_ci`. H2 không kiểm tra được lỗi dữ liệu bị biến thành `???` do sai cấu hình JDBC URL hoặc database character set.
  3. **Khác biệt về hành vi Transaction & Locking:** H2 xử lý MVCC và row locking khác hoàn toàn với InnoDB storage engine của MariaDB.
- Kiểm thử trên MariaDB Service Container là chốt chặn cuối cùng chứng minh 10 bản Flyway migrations thực sự chạy thành công trên môi trường tương đồng 100% với Production.

#### Câu 4: Làm thế nào để thiết kế một bài kiểm thử tích hợp cơ sở dữ liệu nặng (`RealMariaDbIntegrationIT`) mà không làm ảnh hưởng đến trải nghiệm phát triển của lập trình viên tại máy local?
Trả lời:
- Khi lập trình viên làm việc trên máy trạm, họ thường chạy lệnh `mvn test` liên tục để kiểm tra logic code nhanh. Nếu bài test tích hợp tự động kết nối vào `localhost:3306`, nó sẽ bị lỗi kết nối (Connection Refused) nếu dev chưa bật Docker container, gây phiền toái lớn.
- Giải pháp: Sử dụng chú thích điều kiện JUnit 5:
  `@EnabledIfEnvironmentVariable(named = "RUN_MARIADB_IT", matches = "true")`.
  - Trên máy local của dev: Biến này không có, bài test sẽ được **bỏ qua an toàn (Skipped)** mà không gây lỗi build.
  - Trong GitHub Actions CI: Job `mariadb-integration` khởi chạy container MariaDB và gán `RUN_MARIADB_IT=true`, kích hoạt bài test chạy đầy đủ.
  - Khi dev muốn chạy thử ở local: Họ chỉ cần bật container và chạy `RUN_MARIADB_IT=true mvn test -Dtest=RealMariaDbIntegrationIT`.

#### Câu 5: Trình bày sự khác biệt giữa API Smoke Test và API Load Test trong quy trình CI/CD?
Trả lời:
- **API Smoke Test (Kiểm thử Khói):**
  - Mục tiêu: Kiểm tra xem các tính năng tối thiểu, sống còn của API có hoạt động bình thường không (Functional Sanity Check).
  - Khối lượng: Chạy tuần tự 5-10 requests kiểm tra các điểm nóng: Spring Boot Actuator Health, Liveness/Readiness probe, Swagger Docs, API Course Listing, và phản hồi lỗi HTTP 401.
  - Thời gian: Vài giây.
- **API Load Test (Kiểm thử Tải Cổng CI):**
  - Mục tiêu: Kiểm tra xem hiệu năng của các endpoint đọc dữ liệu có bị suy thoái (Performance Regression) hay không dưới áp lực đồng thời.
  - Khối lượng: 10 concurrent virtual clients gửi 200 requests liên tục vào các endpoint tần suất cao.
  - Tiêu chí: So sánh với các chỉ số cam kết SLA khắt khe: Tỷ lệ lỗi phải là 0%, thời gian phản hồi p95 ≤ 300ms, p99 ≤ 600ms. Chặn đứng các đoạn mã gây rò rỉ kết nối database (Connection Leak) hoặc N+1 query trước khi merge vào nhánh chính.

#### Câu 6: Làm thế nào để đảm bảo Pipeline CI hoàn toàn không để rò rỉ mã bí mật (Secrets Leaking) ra màn hình nhật ký (Console Logs)?
Trả lời:
- Áp dụng nguyên tắc Không Tin Tưởng (Zero Trust) trong cấu hình CI:
  1. **Không sử dụng mật khẩu thật trong CI:** Đối với database và redis chạy trong service containers của CI, chỉ sử dụng các chuỗi mật khẩu dành riêng cho kiểm thử (ví dụ `it_password`, `it_root_password`), không bao giờ nạp mật khẩu production vào biến môi trường CI test.
  2. **Bảo vệ qua GitHub Secrets:** Các token nhạy cảm (như `GITHUB_TOKEN`, SonarCloud token) phải được lưu trữ trong GitHub Secrets. GitHub Actions runner tự động nhận diện giá trị này và che thành `***` nếu vô tình in ra stdout.
  3. **Không `echo` biến môi trường trong shell scripts:** Các script shell (`smoke_test.sh`, `load_test.mjs`) không bao giờ in các header chứa Authorization Token hoặc Database URL có chứa credentials.
  4. **Kích hoạt cờ Redact cho Scanner:** Khi chạy Gitleaks, luôn bật cờ `--redact` để nếu phát hiện chuỗi secret vi phạm, công cụ sẽ che mờ nội dung secret trước khi in ra log vi phạm.

---

## Database Query Profiling, N+1 Query Elimination & HikariCP Pool Sizing (#382)

### 1. Tóm tắt ngắn gọn

Tối ưu hóa hiệu năng truy vấn cơ sở dữ liệu và tinh chỉnh Connection Pool HikariCP: Khảo sát thực tế các endpoint tần suất cao, phát hiện và xóa bỏ bùng nổ $1 + 3N$ queries trong Quiz module bằng Batch Aggregations (`IN (:quizIds) GROUP BY`) và `@EntityGraph`, tối ưu hóa `@Transactional(readOnly = true)` loại bỏ dirty checking, thiết kế 4 chỉ mục hỗn hợp trong Flyway V11 loại bỏ `Using filesort`, định cỡ HikariCP khoa học theo công thức `(CPU cores * 2) + Spindle` với các cơ chế phòng chống rò rỉ kết nối (`leak-detection-threshold`, `open-in-view: false`), và thiết lập bộ kiểm thử hồi quy hiệu năng tự động.

### 2. Kiến thức phỏng vấn liên quan

JPA/Hibernate N+1 Query Problem, Eager vs Lazy Fetching, `@EntityGraph` vs `JOIN FETCH`, Batch Aggregation Queries (`GROUP BY` with `IN` clause), In-Memory Joining with Java Streams, Database Indexing Internals, B-Tree Index Ordering, Leftmost Prefix Rule, Eliminating `Using filesort`, Database `sort_buffer`, HikariCP Connection Pool Architecture & Sizing Formula, CPU Context Switching Throttling, JDBC Connection Lifecycle (`max-lifetime` vs `wait_timeout`), Connection Leak Detection, `open-in-view: false` Rationale, Hibernate Persistence Context Snapshots & Dirty Checking Overhead, `@Transactional(readOnly = true)` FlushMode.MANUAL & Read-Replica Routing, Performance Regression Testing with Mockito.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Làm thế nào để phát hiện và xử lý triệt để vấn đề N+1 Query trong Spring Data JPA? Phân biệt giữa `@EntityGraph`, `JOIN FETCH`, và Batch Aggregations?
Trả lời:
- **Nhận diện:** N+1 query xuất hiện khi tải danh sách $N$ thực thể cha, sau đó truy cập quan hệ lazy con hoặc lặp vòng lặp gọi hàm repository con, phát sinh thêm $N$ (hoặc bội số của $N$) câu lệnh SQL đơn lẻ. Nhận diện qua Hibernate SQL logs (`show-sql: true` hoặc DataSource-Proxy) hoặc bài kiểm tra tích hợp đếm số lượng câu lệnh SQL.
- **Xử lý bằng `@EntityGraph`:** Khai báo `@EntityGraph(attributePaths = {"child"})` trên repository method. Hibernate tự động sinh câu truy vấn `LEFT OUTER JOIN` để nạp cả cha và con trong 1 round-trip duy nhất. Ưu điểm: Tái sử dụng được các derived query methods có sẵn (`findByUserIdOrderByStartedAtDesc`), linh hoạt cấu hình theo từng use-case mà không phải sửa entity mapping.
- **Xử lý bằng `JOIN FETCH`:** Viết câu lệnh JPQL thủ công `SELECT p FROM Parent p JOIN FETCH p.children`. Mặc định tạo phép `INNER JOIN`. Bất lợi: Dễ gây Cartesian Product nếu fetch nhiều collections, và không hỗ trợ phân trang (`Pagination with fetch join causes in-memory paging warning`).
- **Xử lý bằng Batch Aggregations:** Với các yêu cầu thống kê (như đếm số câu hỏi, đếm số lượt thi của danh sách quiz), fetch toàn bộ thực thể con vào Java memory chỉ để `.size()` là cực kỳ lãng phí. Giải pháp chuẩn là viết câu lệnh gom nhóm ở database: `SELECT c.parentId, COUNT(c) FROM Child c WHERE c.parentId IN :parentIds GROUP BY c.parentId`, sau đó dùng Stream API map vào `Map<Long, Long>` trong Java service. Kỹ thuật này giảm độ phức tạp từ $1 + 3N$ queries về đúng 4 queries $O(1)$.

#### Câu 2: Trong MySQL/MariaDB, tại sao một câu lệnh `SELECT ... WHERE user_id = ? ORDER BY started_at DESC` vẫn có thể bị `Using filesort` dù bảng đã có index trên `user_id`? Cách giải quyết là gì?
Trả lời:
- **Nguyên nhân:** Chỉ mục B-Tree trên `user_id` chỉ sắp xếp các bản ghi theo `user_id`. Khi database dùng index này để tìm các dòng có `user_id = X`, các bản ghi tìm được nằm rải rác và không được sắp xếp theo `started_at`. Động cơ lưu trữ InnoDB buộc phải đọc các dòng này vào bộ nhớ đệm `sort_buffer` và chạy thuật toán sắp xếp (QuickSort/MergeSort), tạo ra trạng thái `Using filesort`. Nếu tập dữ liệu lớn vượt quá `sort_buffer_size`, hệ thống phải ghi file tạm ra đĩa, gây nghẽn Disk I/O và tăng vọt CPU.
- **Cách giải quyết:** Tạo **Chỉ mục hỗn hợp (Composite Index)** đa cột theo thứ tự lọc trước - sắp xếp sau:
  `CREATE INDEX idx_quiz_attempts_user_started ON quiz_attempts(user_id, started_at DESC);`
  Khi đó, với mỗi `user_id`, các nút con trong cây B-Tree đã được sắp xếp sẵn theo chiều giảm dần của `started_at`. Database chỉ cần nhảy tới nhánh `user_id = X` và duyệt tuần tự các nút từ trên xuống dưới (Index Range Scan), trả về kết quả ngay lập tức mà hoàn toàn không cần cấp phát bộ đệm sắp xếp (Zero filesort).

#### Câu 3: Làm thế nào để định cỡ (Sizing) cho Connection Pool HikariCP trong hệ thống production? Tại sao gán pool size thật lớn (ví dụ 100 hay 200 kết nối) lại là phản tác dụng?
Trả lời:
- **Cơ sở định cỡ khoa học:** Áp dụng công thức chuẩn của PostgreSQL & HikariCP:
  $$\text{pool\_size} = (\text{CPU Cores} \times 2) + \text{Effective Spindle Count}$$
  Với container 2 vCPU gắn ổ SSD, kích thước cơ sở là $(2 \times 2) + 1 = 5$ kết nối. Bổ sung dung lượng đệm cho các đợt bùng nổ ghi chép bài thi (write-burst), cấu hình tối ưu là **15 - 20 kết nối** trên mỗi API pod.
- **Tác hại của việc đặt pool size quá lớn (Nghịch lý Connection Pool):**
  - Khi số kết nối vượt quá khả năng xử lý đồng thời của phần cứng CPU và đĩa, hệ điều hành và database engine phải liên tục thực hiện chuyển đổi ngữ cảnh (Context Switching) và tranh chấp khóa hàng đợi (Lock Contention).
  - Thay vì xử lý truy vấn, CPU tiêu hao phần lớn thời gian để quản lý hàng trăm luồng đang chờ tài nguyên. Hậu quả là thông lượng toàn hệ thống bị sụt giảm nghiêm trọng và độ trễ phản hồi tăng vọt.
  - Một pool nhỏ gọn kết hợp với hàng đợi yêu cầu (Connection Queue) giữ cho các lõi CPU luôn làm việc ở hiệu suất cao nhất mà không bị quá tải.

#### Câu 4: `@Transactional(readOnly = true)` mang lại những lợi ích hiệu năng cụ thể nào ở tầng Spring, Hibernate, và JDBC Driver?
Trả lời:
- **Tầng Hibernate (Bỏ qua Dirty Checking):** Trong transaction ghi chép, Hibernate bắt buộc phải tạo bản chụp (Snapshot) của mọi entity nạp vào Persistence Context. Khi transaction kết thúc, Hibernate phải lặp qua toàn bộ snapshot để so sánh xem có trường nào thay đổi không (Dirty Checking). Khi đánh dấu `readOnly = true`, Spring chỉ thị Hibernate chuyển `FlushMode` thành `FlushMode.MANUAL`. Hibernate sẽ **hoàn toàn không lưu snapshot và bỏ qua dirty checking**, tiết kiệm từ 30% - 50% dung lượng Heap và giảm tải CPU rõ rệt cho các truy vấn đọc dữ liệu lớn (Dashboard, Reports).
- **Tầng JDBC Driver:** Spring gọi `connection.setReadOnly(true)`. Driver có thể thông báo cho database engine kích hoạt các đường dẫn tối ưu hóa riêng cho transaction chỉ đọc (không cần cấp phát Transaction ID, không cần ghi Undo/Redo Log).
- **Tầng Phân tuyến Cơ sở Dữ liệu (Read-Replica Routing):** Trong kiến trúc Master-Slave, các framework định tuyến (như `AbstractRoutingDataSource`) kiểm tra trạng thái `isCurrentTransactionReadOnly()`. Nếu là `true`, request sẽ tự động được điều hướng tới các nút Replica, giải tỏa 100% tải đọc cho nút Master.

#### Câu 5: Tại sao nên tắt `spring.jpa.open-in-view` (`OSIV = false`) trong ứng dụng REST API Spring Boot? Rủi ro và cách xử lý `LazyInitializationException` là gì?
Trả lời:
- **Tại sao nên tắt:**
  - Mặc định Spring Boot bật `open-in-view: true`, giữ Hibernate Session và kết nối JDBC mở xuyên suốt từ khi request vào Controller cho tới khi Jackson tuần tự hóa xong JSON trả về client.
  - Nếu client có kết nối mạng chậm hoặc quá trình serialize JSON phức tạp, kết nối DB bị giữ vô ích (Connection Starvation), làm cạn kiệt connection pool nhanh chóng.
  - Tắt `open-in-view: false` ép buộc Hibernate Session đóng ngay khi Service kết thúc transaction, giải phóng kết nối database về pool lập tức.
- **Rủi ro:** Nếu Controller hoặc Jackson Mapper cố tình truy cập vào một trường lazy loading bên ngoài transaction boundary, ứng dụng sẽ ném ngoại lệ `LazyInitializationException: could not initialize proxy - no Session`.
- **Cách xử lý chuẩn:**
  1. Sử dụng DTO chuyên biệt, không trả Managed Entity trực tiếp ra Controller.
  2. Nạp đầy đủ các quan hệ cần thiết ngay trong tầng Service bằng `@EntityGraph` hoặc `JOIN FETCH`.
  3. Sử dụng các batch aggregation query để gom trước dữ liệu cần thiết trước khi map sang DTO.

#### Câu 6: Trong HikariCP, tham số `leak-detection-threshold` hoạt động như thế nào và tại sao cần thiết lập `max-lifetime` nhỏ hơn `wait_timeout` của MariaDB/MySQL?
Trả lời:
- Tại sao `max-lifetime` phải nhỏ hơn `wait_timeout`:
  - MariaDB có tham số `wait_timeout` (mặc định thường là vài trăm giây hoặc vài giờ). Nếu một kết nối không có hoạt động trong khoảng thời gian này, MariaDB server sẽ đơn phương đóng kết nối socket.
  - Nếu `max-lifetime` của HikariCP lớn hơn `wait_timeout`, pool sẽ không biết kết nối đã bị đóng bởi server và vẫn cấp kết nối hỏng đó cho request của người dùng, dẫn tới ngoại lệ `Communications link failure` hoặc `Connection reset by peer`.
  - Thiết lập `max-lifetime` (ví dụ 20 phút) ngắn hơn `wait_timeout` của MariaDB đảm bảo HikariCP chủ động nghỉ hưu (retire) và tái tạo kết nối sạch trước khi database server kịp ngắt.

---

## Frontend Student Order History, Purchase Recovery & Server-Authoritative Pricing (#385)

### 1. Tóm tắt ngắn gọn

Thiết kế và triển khai trang Lịch sử đơn hàng học viên (`/student/orders`) và kiến trúc phục hồi giao dịch mua hàng (Purchase Recovery Flow): Tuân thủ nghiêm ngặt nguyên tắc Server-Authoritative (tất cả giá cả, chiết khấu và trạng thái do Backend quản lý dạng Snapshot, Frontend không tự tính toán), xử lý giao diện trạng thái đầy đủ (Loading, Error & Retry, Empty State, Filter Tabs), xây dựng hành vi phục hồi thông minh theo trạng thái đơn hàng (tiếp tục thanh toán cho `PENDING`, dẫn thẳng vào bài học hoặc danh sách khóa học cho `PAID`, hiển thị thông điệp đóng an toàn cho `CANCELLED/FAILED/EXPIRED/REFUNDED`), phân quyền điều hướng phòng vệ (`v-if="!isAdmin"` trong `Navbar.vue`), phòng thủ xử lý lỗi trong `api-error.js`, và kiểm thử toàn diện với Vitest (85 tests PASS, build production 100%).

### 2. Kiến thức phỏng vấn liên quan

Server-Authoritative E-Commerce Architecture, Price Snapshotting vs Dynamic Calculation, Parameter Tampering Prevention, IEEE 754 Floating-Point Inaccuracies in Financial JS, Purchase Continuity & Checkout Session Recovery, Finite State Machine in Order Lifecycle, Status-Aware Action Rendering, Role-Safe Navigation Guards vs UI Menu Filtering, Defensive Error Handling in Axios Interceptors, Vue 3 Composition API Reactivity (computed filtering, reactive tabs), Component Unit Testing with Vitest & Vue Test Utils (`flushPromises`, `createTestingPinia`, Mock Routers).

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Tại sao trong ứng dụng thương mại điện tử / bán khóa học, giá trị đơn hàng và giảm giá phải tuyệt đối tuân theo Server-Authoritative thay vì tính toán ở Client?
Trả lời:
- **An toàn bảo mật (Chống Price Tampering):** Nếu Client tự tính toán giá (`finalAmount = price - discount`) rồi gửi giá này lên server khi thanh toán, kẻ tấn công có thể dễ dàng can thiệp request qua DevTools, Burp Suite hoặc Postman để sửa số tiền thành 0đ hoặc 1đ. Do đó, Client chỉ được phép gửi định danh sản phẩm (`courseId`), toàn bộ logic định giá, kiểm tra coupon, và tính tổng tiền bắt buộc phải do Backend thực hiện trong database transaction.
- **Tính chính xác số học (Floating-Point Precision):** JavaScript sử dụng chuẩn dấu phẩy động IEEE 754 cho kiểu `Number` (ví dụ `0.1 + 0.2 = 0.30000000000000004`). Nếu Client tự tính toán giảm giá phần trăm hoặc thuế, sự sai lệch làm tròn sẽ dẫn tới việc không khớp từng xu với kiểu `BigDecimal` của Backend, gây lỗi đối soát tài chính khi tích hợp cổng thanh toán thực tế (VNPay, Momo, Stripe).
- **Toàn vẹn dữ liệu lịch sử (Financial Snapshot):** Giá sản phẩm thay đổi theo thời gian. Backend lưu snapshot giá tại thời điểm đặt hàng. Frontend chỉ đọc và định dạng hiển thị (`formatPrice(order.finalAmount)`), tuyệt đối không suy diễn lại giá từ bảng giá hiện tại.

#### Câu 2: Trình bày mô hình Purchase Continuity & Status-Aware Recovery (Phục hồi mua hàng liên tục theo trạng thái) trong SPA?
Trả lời:
- **Bối cảnh:** Trong thương mại điện tử, tỷ lệ người dùng bị gián đoạn khi đang ở trang thanh toán rất cao (mất mạng, hết pin, đổi thiết bị, thẻ ngân hàng lỗi tạm thời). Nếu không có cơ chế phục hồi, người dùng sẽ quay lại bấm "Mua ngay" và tạo ra hàng loạt đơn hàng pending trùng lặp.
- **Cơ chế phục hồi:**
  1. **Nhận diện và nhắc nhở:** Tại trang "Khóa học của tôi" (`MyCoursesPage`), hệ thống hiển thị banner cảnh báo đơn hàng đang chờ thanh toán kèm mã đơn và liên kết "Lịch sử đơn hàng" song song với nút "Hoàn tất thanh toán".
  2. **Trang lịch sử đơn hàng (`/student/orders`):** Cung cấp giao diện tập trung để học viên quản lý tất cả đơn hàng đã tạo.
  3. **Hành vi theo máy trạng thái (State-Aware Actions):**
     - Với `PENDING`: Cung cấp nút CTA "Tiếp tục thanh toán" dẫn thẳng lại `/checkout/:orderId` để tiếp tục giao dịch.
     - Với `PAID`: Đơn hàng đã thành công, cung cấp nút "Vào học ngay" (tự động kiểm tra bài học đang học dở để chuyển hướng thẳng vào phòng học).
     - Với `CANCELLED`, `FAILED`, `EXPIRED`, `REFUNDED`: Đây là các trạng thái đóng (Terminal Statuses). Hệ thống hiển thị huy hiệu và dòng giải thích rõ ràng, chỉ cho phép xem danh mục khóa học (`/courses`), tuyệt đối không hiển thị các nút thao tác hủy đơn hay hoàn tiền nếu backend chưa hỗ trợ.

#### Câu 3: Làm thế nào để đảm bảo tính an toàn phân quyền (Role-Safe Access Control) giữa Student, Admin và Guest trên Navbar và Vue Router?
Trả lời:
- Cần áp dụng nguyên tắc Phòng thủ Chiều sâu (Defense-in-Depth) với 2 lớp:
  1. **Lớp Router Guards (`router.beforeEach`):** Chốt chặn an ninh bắt buộc. Bất kỳ route nào thuộc `/student` đều có metadata `meta: { requiresAuth: true, role: 'STUDENT' }`. Nếu user chưa đăng nhập sẽ bị đẩy về `/login`; nếu user đăng nhập với role `ADMIN` thì bị đẩy về `/admin/dashboard`.
  2. **Lớp UI Navigation (`Navbar.vue`):** Chốt chặn trải nghiệm người dùng. Menu items phải được lọc dựa trên vai trò thực tế:
     - Dùng cờ `isLoggedIn` và `isAdmin`: Mục "Đơn hàng", "Khóa học của tôi", "Flashcards", "Bảng xếp hạng" được bao bọc bởi `v-if="!isAdmin && isLoggedIn"`.
     - Điều này đảm bảo tài khoản Admin không bao giờ thấy các menu cá nhân của học sinh (tránh Visual Clutter), và khách vãng lai (Guest) không nhìn thấy các route cần quyền.

#### Câu 4: Khi kiểm thử một component Vue 3 có nhiều trạng thái giao diện (Loading, Error, Empty, Filtered, Populated) bằng Vitest, bạn tổ chức test suite như thế nào?
Trả lời:
- Sử dụng `@vue/test-utils` kết hợp với Vitest mock:
  1. **Tách biệt và làm sạch Mock (`beforeEach`):** Sử dụng `vi.clearAllMocks()` trước mỗi test case để tránh rò rỉ trạng thái giữa các bài test.
  2. **Kiểm thử Loading State:** Mock API service trả về một Promise chưa resolve (`new Promise(...)`), mount component và kiểm tra sự tồn tại của spinner (`.animate-spin`) và văn bản loading.
  3. **Kiểm thử Error & Retry State:** Mock API với `mockRejectedValueOnce(...)`, kiểm tra hiển thị thông báo lỗi, tìm nút "Thử lại", mô phỏng sự kiện `await retryBtn.trigger('click')`, gọi `await flushPromises()`, và khẳng định API service được gọi lần thứ 2.
  4. **Kiểm thử Empty State:** Mock API trả về mảng rỗng `[]`, kiểm tra các phần tử giao diện đồ họa thông báo và nút CTA dẫn tới `/courses`.
  5. **Kiểm thử Filtering & Action Triggers:** Mock danh sách đơn hàng có đầy đủ các trạng thái (`PENDING`, `PAID`, `CANCELLED`), mô phỏng click vào các nút Tab lọc (`Chờ thanh toán`, `Đã thanh toán`), kiểm tra sự xuất hiện/biến mất của các card đơn hàng, và kiểm tra điều hướng `router.push`.

#### Câu 5: Tại sao việc viết code phòng vệ (Defensive Programming) trong các hàm tiện ích xử lý lỗi như `getApiErrorMessage` lại quan trọng?
Trả lời:
- Trong ứng dụng thực tế và trong môi trường kiểm thử (Testing Environment), đối tượng `error` được bắt trong khối `try/catch` có thể đến từ nhiều nguồn khác nhau: Axios HTTP error, lỗi mạng `NetworkError`, WebSocket error, JavaScript runtime error (`TypeError`), hoặc các mock object giả lập trong unit tests.
- Nếu hàm helper giả định rằng `error.message` luôn là một chuỗi và gọi trực tiếp `error.message.includes('timeout')`, khi gặp đối tượng lỗi không có trường `message` (ví dụ `{ isAxiosError: true, response: { data: ... } }`), JavaScript sẽ văng ra `TypeError: Cannot read properties of undefined (reading 'includes')`.
- Hậu quả là chính hàm xử lý lỗi lại trở thành nguyên nhân làm sụp đổ ứng dụng (Unhandled Rejection). Do đó, hàm tiện ích phải luôn dùng toán tử kiểm tra an toàn: `(error.message && error.message.includes('timeout'))` hoặc Optional Chaining `error.message?.includes(...)`.

#### Câu 6: Làm thế nào để xử lý điều hướng thông minh khi người dùng bấm vào nút "Vào học ngay" từ một đơn hàng đã thanh toán (`PAID`)?
Trả lời:
- Không nên chỉ điều hướng tĩnh về trang chủ hoặc trang khóa học chung. Quy trình xử lý tối ưu:
  1. Lấy định danh khóa học `targetCourseId = order.items?.[0]?.courseId`.
  2. Gọi API `StudentService.getMyCourses()` để lấy danh sách ghi danh của học viên.
  3. Tìm khóa học tương ứng: nếu học viên đã có tiến độ và có trường `lastLessonId`, điều hướng học viên thẳng vào phòng học của bài học gần nhất (`/student/lessons/${enrolled.lastLessonId}`).
  4. Nếu khóa học chưa có bài học nào hoặc gặp sự cố bất ngờ trong quá trình nạp thông tin, fallback an toàn về trang danh sách khóa học của tôi (`/student/my-courses`).

---

## Student Order History Pagination, Deterministic Sorting & JPA Collection Fetching (#388)

### 1. Tóm tắt ngắn gọn

Thay thế truy vấn không giới hạn (Unbounded Query) của lịch sử đơn hàng học viên bằng endpoint phân trang chuẩn `PageResponse<OrderRes>`, kiểm tra nghiêm ngặt kích thước trang (Max Page Size Validation: `page < 0`, `size <= 0`, `size > 100`), sắp xếp tất định có tie-breaker (`createdAt DESC, id DESC`), giải quyết triệt để cảnh báo In-Memory Pagination (`HHH000104`) bằng cách phân trang thuần túy trên `orders` kết hợp `@BatchSize(size = 25)` trên `items`, bổ sung composite index `idx_orders_user_created_id` qua Flyway V12, xây dựng Adapter tương thích ngược trong `OrderService.js`, và viết bộ kiểm thử tích hợp toàn diện trên database kiểm tra phân trang và cô lập đa người dùng (Cross-User Isolation).

### 2. Kiến thức phỏng vấn liên quan

Spring Data JPA Pagination (`Pageable`, `Page`, `PageResponse`), In-Memory Pagination Hazard (`HHH000104`), Hibernate Collection Fetching (`@EntityGraph` vs `@BatchSize`), N+1 Query Resolution, Deterministic Ordering & Tie-Breaker Keys, Database Indexing for Order By (`filesort` elimination), API Defense against DoS (Max Page Size), Backward-Compatible API Evolution (Adapter Pattern in Client SDK), Cross-User Isolation Testing with MockMvc & Spring Data Repositories.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Tại sao không nên dùng `@EntityGraph` hoặc `JOIN FETCH` trên quan hệ `@OneToMany` khi phân trang trong Spring Data JPA?
Trả lời:
- **Cơ chế:** Phép JOIN giữa bảng cha và bảng con nhân số dòng kết quả theo số lượng con (1 đơn hàng có 3 items tạo thành 3 dòng SQL).
- **Vấn đề:** Nếu database áp dụng `LIMIT / OFFSET`, nó sẽ cắt ngang số dòng SQL JOIN thay vì số lượng thực thể cha. Hibernate nhận diện được nguy cơ mất dữ liệu con, nên nó sẽ **vô hiệu hóa LIMIT ở database** và tải toàn bộ bảng vào bộ nhớ JVM rồi tự phân trang trong RAM (`WARN: HHH000104: firstResult/maxResults specified with collection fetch; applying in memory!`).
- **Hậu quả:** Gây tắc nghẽn băng thông mạng DB, tốn bộ nhớ Heap và có nguy cơ cao bị lỗi `OutOfMemoryError` khi hệ thống lớn.
- **Giải pháp tối ưu:** Phân trang bảng cha đơn thuần `Page<Order> findByUserId(Long userId, Pageable pageable)` để SQL chạy `LIMIT / OFFSET` chính xác, kết hợp `@BatchSize(size = 25)` trên collection `items` để nạp gộp bằng `WHERE order_id IN (?, ?, ...)`.

#### Câu 2: `@BatchSize` trong Hibernate hoạt động như thế nào và tại sao nó lại là vũ khí tối ưu cho bài toán phân trang quan hệ 1-N?
Trả lời:
- Mặc định khi quan hệ là `LAZY`, khi ta duyệt qua $N$ đơn hàng trên trang và gọi `order.getItems()`, Hibernate sẽ phát sinh $N$ câu lệnh SELECT đơn lẻ (Vấn đề N+1 query).
- Khi đánh dấu `@BatchSize(size = 25)` trên trường tập hợp: Khi đơn hàng đầu tiên cần nạp items, Hibernate sẽ nhìn vào Persistence Context xem có bao nhiêu đơn hàng chưa được nạp items và gom tối đa 25 ID lại để phát đúng 1 câu truy vấn SQL: `SELECT * FROM order_items WHERE order_id IN (?, ?, ...)`.
- Với kích thước trang tiêu chuẩn là 10 hoặc 20, toàn bộ items của cả trang được nạp trong đúng 1 câu lệnh duy nhất. Tổng số query cho cả trang luôn cố định là 2 (1 query lấy page orders + 1 query nạp batch items), đạt độ phức tạp $O(1)$.

#### Câu 3: Thế nào là "Deterministic Sorting" (Sắp xếp tất định) trong phân trang? Tại sao chỉ `ORDER BY created_at DESC` là chưa đủ?
Trả lời:
- Nếu chỉ sắp xếp theo một trường không duy nhất như `created_at`, khi nhiều bản ghi có cùng timestamp (rất phổ biến khi import hàng loạt hoặc tạo nhanh), chuẩn SQL không đảm bảo thứ tự cố định giữa các bản ghi này.
- Khi người dùng lật từ Trang 1 sang Trang 2, cơ sở dữ liệu có thể đảo vị trí giữa các dòng có cùng `created_at`. Kết quả là người dùng có thể thấy cùng một đơn hàng xuất hiện ở cả 2 trang, hoặc bị sót mất một đơn hàng mà không bao giờ thấy.
- Sắp xếp tất định đòi hỏi phải thêm một cột duy nhất (Unique / Primary Key) làm tie-breaker: `ORDER BY created_at DESC, id DESC`. Cặp giá trị này đảm bảo duy nhất 100%, bảo đảm thứ tự phân trang tuyệt đối không bị xáo trộn.

#### Câu 4: Tại sao cần xác thực `max page size` (ví dụ `size > 100`) trên các endpoint phân trang?
Trả lời:
- **Chống tấn công từ chối dịch vụ (DoS Protection):** Nếu không giới hạn, kẻ tấn công hoặc script tự động có thể gửi request với `?size=1000000`. Database sẽ phải quét, gom nhóm và trả về hàng triệu dòng, làm cạn kiệt pool kết nối, quá tải CPU và khiến toàn bộ hệ thống bị treo.
- **Quy chuẩn kiểm soát:** Luôn đặt `defaultValue` hợp lý (ví dụ `page=0, size=10`), kiểm tra `page < 0`, `size <= 0` và chặn cứng trần trên `size > 100` bằng `AppException(VALIDATION_ERROR)` trả về HTTP 400 Bad Request.

#### Câu 5: Làm thế nào để thay đổi response contract từ `List<T>` sang `PageResponse<T>` mà không làm vỡ các màn hình frontend đang chạy?
Trả lời:
- Áp dụng mẫu thiết kế Adapter tại tầng Client Service (`order.service.js`):
  - Khi API backend trả về `{ code: 1000, result: { currentPage: 0, pageSize: 10, totalPages: 1, totalElements: 5, data: [...] } }`.
  - Thay vì gán đè trực tiếp làm hỏng các component đang mong đợi mảng, Adapter trích xuất mảng `data` và gán các thuộc tính phân trang trực tiếp lên mảng đó (`items.totalPages = pageData.totalPages`).
  - Kết quả: `Array.isArray(res.data.result)` vẫn là `true`, các trang cũ gọi `.filter()`, `.map()`, `.length` tiếp tục chạy bình thường, trong khi các trang mới có thể đọc ngay `res.data.result.totalPages` để hiển thị thanh phân trang.

#### Câu 6: Em đã thiết kế bài kiểm thử cô lập đa người dùng (Cross-User Isolation) trong phân trang như thế nào?
Trả lời:
- Em viết bài kiểm thử tích hợp thực tế trên cơ sở dữ liệu [OrderPaginationAndIsolationIT.java](file:///home/glitchtran/CODETHU/IT/ITWork/b2c_120626_JapaneseLearningWeb/backend/src/test/java/com/japaneselearning/module_order/service/OrderPaginationAndIsolationIT.java):
  1. Tạo 2 tài khoản học sinh độc lập `studentA` (có 3 đơn hàng) và `studentB` (có 2 đơn hàng).
  2. Xác thực dưới danh nghĩa `studentA`: Kiểm tra phân trang `getMyOrders(page=0, size=10)` trả về đúng `totalElements = 3`, danh sách chỉ chứa mã đơn hàng của A, không chứa bất kỳ đơn nào của B. Đồng thời kiểm tra A gọi `getOrderById(orderB.getId())` bị chặn với `ErrorCode.ORDER_ACCESS_DENIED`.
  3. Chuyển phiên xác thực sang `studentB`: Kiểm tra `getMyOrders` trả về `totalElements = 2` chỉ chứa đơn hàng của B, và B gọi `getOrderById(orderA.getId())` cũng bị chặn với `ORDER_ACCESS_DENIED`.
- Bài test khẳng định dữ liệu phân trang luôn được scoped chặt chẽ theo `SecurityContextHolder` của người dùng hiện tại, ngăn ngừa rò rỉ thông tin đa người thuê (Multi-tenant Data Leakage).

---

## Flashcard Study Query Performance, Batch Aggregates & N+1 Elimination (#391)

### 1. Tóm tắt ngắn gọn

Loại bỏ triệt để các truy vấn N+1 trong hệ thống ôn tập Flashcard (`module_flashcard`). Chuyển đổi phương thức `getUserDecks()` từ $2D + 1$ truy vấn thành 3 truy vấn gom nhóm theo lô ($O(1)$ database calls) bằng các câu lệnh `GROUP BY` cấp SQL (`countCardsByDeckIds`, `countNotDueCardsByDeckIds`). Tối ưu hóa `getDueCards(deckId)` từ $C + 1$ truy vấn thành 2 truy vấn cố định bằng kỹ thuật nạp tiến độ theo lô `findByUserIdAndFlashcardIdIn`, kết hợp bổ sung kiểm tra tồn tại của deck (`404 RESOURCE_NOT_FOUND`). Bổ sung 2 chỉ mục tổng hợp bao phủ trong Migration Flyway V13 (`idx_flashcards_deck_id_asc`, `idx_flashcard_progress_user_card_due`), bảo toàn thuật toán Spaced Repetition (SRS/Leitner) với tính toán múi giờ UTC, và xây dựng bộ kiểm thử tích hợp, unit tests, kiểm thử hồi quy hiệu năng 17 test cases PASS 100%.

### 2. Kiến thức phỏng vấn liên quan

Spring Data JPA Performance Optimization, N+1 Query Elimination in Aggregates, Database Batch Aggregation (`GROUP BY` with `IN` clause), Composite Covering Indexing, Spaced Repetition Systems (SRS / SM-2 / Leitner Algorithm), Timezone Idempotency & UTC Normalization, RESTful Error Handling (404 Resource Not Found), Performance Regression Testing with Mockito Verifications & H2 Database Tests.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Em hãy phân biệt N+1 Query thông thường khi nạp quan hệ Entity với N+1 Query trong các phép tính toán thống kê (Aggregate Counts)?
Trả lời:
- **N+1 Query thông thường:** Xảy ra khi ta nạp một Entity cha và truy cập thuộc tính con Lazy (`parent.getChildren()`), Hibernate phát sinh 1 query cho bảng cha và $N$ query cho bảng con. Vấn đề này thường được giải quyết bằng `JOIN FETCH` hoặc `@EntityGraph`.
- **N+1 Query trong Aggregate Counts:** Xảy ra khi màn hình cần hiển thị thông tin cha kèm các con số tổng hợp (ví dụ: Mỗi deck có bao nhiêu thẻ, bao nhiêu thẻ đến hạn ôn). Ta không thể dùng `JOIN FETCH` vì việc JOIN bảng con chỉ để `COUNT` sẽ làm phình to tập dữ liệu chuyển qua mạng (Data Transfer Overhead). Nếu lập trình viên dùng vòng lặp Java và gọi `countByDeckId(id)` trên từng deck, database sẽ nhận hàng chục đến hàng trăm câu lệnh `SELECT COUNT(*)` riêng rẽ ($2N + 1$ queries).
- **Giải pháp tối ưu:** Sử dụng Batch Aggregate Queries: Thu thập danh sách ID của các đối tượng cha và phát 1 câu lệnh SQL duy nhất có `WHERE parent_id IN :ids GROUP BY parent_id`. Database engine thực hiện gom nhóm và đếm cực nhanh, sau đó tầng Service map kết quả vào `Map<Id, Count>` để tra cứu $O(1)$.

#### Câu 2: Tại sao trong `getDueCards()` em lại chọn nạp danh sách Flashcard kèm `JOIN FETCH f.deck` rồi batch nạp `FlashcardProgress` trong Java thay vì viết 1 câu SQL `LEFT JOIN` khổng lồ?
Trả lời:
- **Lý do kiến trúc & bộ nhớ:**
  1. Trong hệ thống học tập, thuật toán tính toán thẻ đến hạn (SRS) có thể phức tạp: một thẻ được coi là đến hạn nếu học viên chưa từng học (progress là null) HOẶC `nextReviewTime <= now`.
  2. Bằng cách tách thành 2 truy vấn rõ ràng:
     - Query 1: `SELECT f FROM Flashcard f JOIN FETCH f.deck WHERE f.deck.id = :deckId ORDER BY f.id ASC` (tận dụng index `idx_flashcards_deck_id_asc`).
     - Query 2: `SELECT fp FROM FlashcardProgress fp WHERE fp.user.id = :userId AND fp.flashcard.id IN :cardIds` (tận dụng covering index `(user_id, flashcard_id, next_review_time)`).
  3. Cả 2 query đều tận dụng tối đa Index Range Scan trên B-Tree, không phát sinh cartesian product.
  4. Số lượng roundtrip tới database luôn là hằng số cố định là 2, dễ debug, dễ kiểm thử đơn vị, và giữ cho logic lọc dữ liệu trong RAM linh hoạt mà không phụ thuộc vào phương ngữ SQL (SQL dialect portability giữa MySQL và H2).

#### Câu 3: Composite Covering Index `idx_flashcard_progress_user_card_due(user_id, flashcard_id, next_review_time)` hoạt động như thế nào trong bài toán tra cứu tiến độ học?
Trả lời:
- Một chỉ mục được gọi là **Covering Index** (Chỉ mục bao phủ) khi nó chứa tất cả các cột mà câu truy vấn cần để lọc (`WHERE`), nối (`JOIN`) và trả về kết quả (`SELECT`).
- Trong bảng `flashcard_progress`, truy vấn tìm kiếm kiểm tra xem thẻ của người dùng đã đến hạn hay chưa:
  `WHERE user_id = :userId AND flashcard_id IN :cardIds AND next_review_time <= :currentTime`.
- Cấu trúc B-Tree của index được sắp xếp theo thứ tự `(user_id, flashcard_id, next_review_time)`:
  1. Cơ sở dữ liệu định vị ngay nhánh cây của `user_id`.
  2. Quét nhanh các `flashcard_id` trong danh sách `IN`.
  3. Đọc trực tiếp giá trị `next_review_time` từ leaf node của index để so sánh.
- Toàn bộ quá trình diễn ra hoàn toàn trong bộ nhớ Index Buffer Pool mà **không cần thực hiện Disk I/O để truy cập vào hàng dữ liệu chính của bảng** (Index-Only Scan). Điều này giúp giảm độ trễ truy vấn từ vài chục mili-giây xuống mức micro-giây.

#### Câu 4: Trong hệ thống Spaced Repetition System (SRS), tại sao việc xử lý múi giờ (Timezone) lại dễ gây lỗi và em giải quyết ra sao?
Trả lời:
- **Vấn đề:** Người dùng học ở nhiều múi giờ khác nhau (ví dụ: Tokyo UTC+9, Hà Nội UTC+7, New York UTC-5). Khi người dùng ôn xong một thẻ, hệ thống SRS thường đặt ngày ôn kế tiếp là "ngày mai" hoặc "sau N ngày". Nếu chỉ cộng đơn thuần $N \times 24$ giờ hoặc lấy giờ server (thường là UTC), mốc ôn tập có thể rơi vào giữa ngày của học viên (ví dụ 3 giờ chiều) thay vì bắt đầu vào đầu ngày mới (00:00:00).
- **Giải pháp xử lý:**
  1. Nhận múi giờ của client (ví dụ: `req.getTimezone()` như `"Asia/Tokyo"` hoặc `"Asia/Ho_Chi_Minh"`), dự phòng về `UTC` nếu không hợp lệ.
  2. Chuyển đổi thời điểm hiện tại từ UTC sang giờ địa phương của học viên.
  3. Cộng số ngày giãn cách `intervalDays` và đặt mốc về đầu ngày địa phương: `localNow.plusDays(interval).withHour(0).withMinute(0).withSecond(0)`.
  4. Chuyển đổi ngược mốc thời gian đó về `UTC` trước khi lưu vào cơ sở dữ liệu (`nextDueUtc`).
  5. Khi truy vấn kiểm tra thẻ đến hạn, server chỉ cần so sánh với `LocalDateTime.now(ZoneOffset.UTC)`, đảm bảo tính nhất quán tuyệt đối trên toàn bộ cụm server và database.

#### Câu 5: Em làm thế nào để viết bài kiểm thử đảm bảo hệ thống không bị hồi quy hiệu năng (Performance Regression Testing) về N+1 Query?
Trả lời:
- Em kết hợp hai phương pháp kiểm thử:
  1. **Kiểm thử đơn vị với Mockito Verifications (`FlashcardPerformanceRegressionTest`):**
     - Mô phỏng trường hợp người dùng sở hữu 1 bộ thẻ so với 100 bộ thẻ.
     - Sử dụng `verify(flashcardRepository, times(1)).countCardsByDeckIds(any())` và `verify(progressRepository, times(1)).countNotDueCardsByDeckIds(any(), any(), any())`.
     - Khẳng định số lần gọi repository luôn là 1 lần duy nhất cho mỗi batch operation bất kể số lượng deck hay card là bao nhiêu, ngăn chặn việc ai đó vô tình đưa `countBy...` trở lại vòng lặp `for`.
  2. **Kiểm thử tích hợp cơ sở dữ liệu (`FlashcardRepositoryTest`):**
     - Chạy trên cơ sở dữ liệu H2 thực tế, kiểm tra câu lệnh JPQL/SQL của `countCardsByDeckIds` và `countNotDueCardsByDeckIds` trả về đúng số dòng và cấu trúc `Object[]` dự kiến khi có nhiều deck và thẻ khác nhau.

---

## Frontend API Service Contract Standardization, Shared Response Utility & Consistent Axios Handling (#394)

### 1. Tóm tắt ngắn gọn

Kiểm toán toàn bộ 9 frontend service modules, phát hiện sự không nhất quán trong cách trả về Axios response (2 service "bóc vỏ" bằng `.then(res => res.data)`, 1 service dùng class pattern, 7 service thiếu default export). Xác lập convention thống nhất: tất cả services trả `Promise<AxiosResponse>` nguyên vẹn. Tái cấu trúc `FlashcardService` và `LeaderboardService`, cập nhật consumer pages và tests. Tạo shared utility `api-response.js` tập trung logic kiểm tra response. Toàn bộ 27 test files (112 tests) pass 100%, production build thành công.

### 2. Kiến thức phỏng vấn liên quan

Frontend Architecture Consistency, Axios Response Contract Design, Service Layer Patterns (Object Literal vs Class), API Client Facade Pattern, Shared Utility Module Design (Single Source of Truth), Premature Response Unwrapping Anti-pattern, Named vs Default Exports in JavaScript Modules, Vue.js Consumer Pattern for API Responses, Unit Testing with Vitest & Mock Axios, Code Audit & Systematic Refactoring.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Tại sao frontend service layer nên trả `Promise<AxiosResponse>` nguyên vẹn thay vì "bóc vỏ" bằng `.then(res => res.data)` trước khi trả cho component?
Trả lời:
- **Bảo toàn metadata HTTP:** Khi service "bóc vỏ" sớm, consumer mất hoàn toàn khả năng truy cập HTTP status code (`res.status`), response headers (`res.headers`), và cấu trúc `AxiosResponse` gốc. Điều này đặc biệt nghiêm trọng khi cần xử lý:
  - HTTP 401 Unauthorized → redirect to login.
  - HTTP 403 Forbidden → hiển thị access denied.
  - HTTP 429 Too Many Requests → hiển thị retry message.
  - HTTP 201 Created vs 200 OK → logic post-creation khác post-update.
- **Nhất quán giữa success path và error path:** Khi service unwrap `.data`, success handler nhận `{ code, result }` nhưng catch handler vẫn nhận `AxiosError` với `error.response.data`. Consumer phải ghi nhớ 2 cấu trúc dữ liệu khác nhau — vi phạm Principle of Least Surprise.
- **Interceptor compatibility:** Axios interceptors hoạt động trên `AxiosResponse`. Nếu service đã bóc vỏ, bất kỳ interceptor nào downstream (ví dụ: logging, analytics, token refresh) không thể truy cập response metadata.
- **Quy tắc thiết kế:** Service layer chỉ đóng vai trò HTTP Client Facade — vận chuyển request/response. Consumer (page/component) mới là nơi quyết định cách xử lý và trích xuất dữ liệu.

#### Câu 2: Em đã phát hiện sự không nhất quán giữa các services như thế nào, và quy trình audit cụ thể ra sao?
Trả lời:
- **Phương pháp kiểm toán có hệ thống:**
  1. Liệt kê toàn bộ 9 service modules (`auth`, `course`, `student`, `learning`, `quiz`, `flashcard`, `leaderboard`, `order`, `payment`).
  2. Với mỗi service, kiểm tra 3 tiêu chí:
     - **Return type**: Có chain `.then(res => res.data)` hay trả raw promise?
     - **Declaration style**: Object literal (`export const XxxService = {}`) hay `class`?
     - **Export pattern**: Có cả named export lẫn default export không?
  3. Kiểm tra consumer pages: Component đang truy cập `res.data.result` hay `res.result`?
  4. Kiểm tra test suites: Mock data theo cấu trúc nào?
- **Kết quả audit:**
  - 2/9 services vi phạm return type (FlashcardService, LeaderboardService dùng `.then(res => res.data)`).
  - 1/9 services dùng class pattern thay vì object literal (LeaderboardService).
  - 7/9 services thiếu default export.

#### Câu 3: Tại sao em lại chọn object literal thay vì class cho service modules trong frontend?
Trả lời:
- **Stateless nature:** Frontend API services thường stateless — mỗi hàm chỉ nhận params, gọi HTTP endpoint, trả response. Không có internal state cần quản lý (không có `this.cache`, `this.connectionPool`).
- **Ưu điểm object literal:**
  - Không cần `new` để khởi tạo instance.
  - Tránh vấn đề `this` binding (khi destructure method: `const { getLeaderboard } = LeaderboardService` — với class, `this` mất context; với object literal, không có `this`).
  - Tree-shakeable: Bundler (Vite/Webpack) dễ dàng loại bỏ unused methods khi phân tích static imports.
  - Đơn giản hơn khi mock trong test: `vi.spyOn(LeaderboardService, 'getLeaderboard')` hoạt động trực tiếp trên object.
- **Ngoại lệ nên dùng class:** Khi service cần giữ state nội bộ (WebSocket connection, in-memory cache, retry queue), cần lifecycle hooks (`connect()`, `disconnect()`), hoặc cần dependency injection.

#### Câu 4: Shared API Response Utility (`api-response.js`) giải quyết vấn đề gì và thiết kế nội bộ ra sao?
Trả lời:
- **Vấn đề:** Khi 20-30 components đều cần kiểm tra `res.data.code === 1000` và trích xuất `res.data.result`, việc lặp lại pattern này ở mọi nơi tạo ra:
  - Rủi ro inconsistency: Component A dùng `===`, component B dùng `==`, component C quên null check.
  - Khó thay đổi: Nếu backend đổi success code, phải rà soát toàn bộ codebase.
- **Thiết kế:**
  - 6 pure functions không side-effect, null-safe, return deterministic:
    - `isApiSuccess(res)` → `Boolean(res && res.data && res.data.code === 1000)`.
    - `getApiResult(res, fallback)` → trả `res.data.result` nếu success, `fallback` nếu không.
    - `getHttpStatus(errOrRes)` → tương thích cả AxiosResponse lẫn AxiosError.
    - `getApiErrorCode(err)` → trích `err.response.data.code`.
    - `getApiErrorPayload(err)` → trả toàn bộ `err.response.data`.
    - `getApiErrorMessage(err)` → re-export từ `api-error.js`.
  - Cung cấp cả named exports lẫn default export.
- **Lợi ích:**
  - **Single Source of Truth**: Sửa 1 file khi contract thay đổi.
  - **Null Safety**: Utility không bao giờ throw, luôn trả giá trị fallback hợp lệ.
  - **Testability**: 1 test suite cho utility, mọi consumer tin tưởng.

#### Câu 5: Khi refactor service return type, làm thế nào để đảm bảo không silently thay đổi business behavior?
Trả lời:
- **Chiến lược "Đuổi Theo Consumer" (Consumer-Driven Refactoring):**
  1. Trước khi sửa service, liệt kê TẤT CẢ consumers (pages, components, tests) import service đó.
  2. Phân tích cách mỗi consumer truy cập response: `response.result` (unwrapped) hay `res.data.result` (raw)?
  3. Sửa service trước (loại bỏ `.then(res => res.data)`).
  4. Sửa từng consumer: `response.result` → `res.data.result`, thêm `res.data.code === 1000` check nếu chưa có.
  5. Sửa test suites: Mock data từ `{ code: 1000, result: [...] }` → `{ data: { code: 1000, result: [...] } }`.
  6. Chạy toàn bộ test suite sau mỗi service refactor để phát hiện regression ngay lập tức.
- **Verification gates:**
  - Unit tests pass 100% (27/27 files, 112/112 tests).
  - Production build pass (kiểm tra tree-shaking, import resolution).
  - Không có `console.error` hoặc runtime warning mới trong test output.










## Frontend Authentication Lifecycle, Axios Default Header Cleanup & Concurrent 401 Queueing (#392)

### 1. Tóm tắt ngắn gọn
- Khắc phục lỗ hổng rò rỉ Stale Bearer Token trong Axios Defaults (`defaults.headers.common['Authorization']`) khi người dùng đăng xuất hoặc khi làm mới phiên thất bại.
- Tất định hóa cơ chế xử lý lỗi 401 đồng thời bằng hàng đợi `failedQueue`, bảo đảm chỉ phát duy nhất 1 request `/auth/refresh-token`, tránh race condition và nguy cơ kích hoạt Token Reuse Revocation của backend.
- Đảm bảo token thay thế được gắn đồng bộ vào Pinia state và Axios defaults, dọn dẹp triệt để header khi unauthenticated, và chuyển hướng `/login` không gây vòng lặp.
- Viết 10 test cases hồi quy trong `api.spec.js` và 5 test cases trong `auth.store.spec.js`, nâng tổng số test lên 99/99 tests PASS.

### 2. Kiến thức phỏng vấn liên quan
- **Vòng đời xác thực JWT trên Frontend:** Phân tách rõ ràng giữa Access Token trong RAM/Pinia và Refresh Token trong HttpOnly Cookie.
- **Rủi ro rò rỉ header toàn cục (Global Header Mutation):** Sự khác biệt giữa State Manager có phạm vi (scoped state) và Axios Defaults có tính toàn cục (singleton mutable state).
- **Mẫu thiết kế Hàng đợi Retry (Queue & Retry Pattern):** Giải quyết bài toán nhiều request cùng gặp 401 khi token hết hạn.
- **Phòng vệ chuyển hướng (Defensive Navigation):** Tránh reload trang không cần thiết khi client đã ở sẵn route `/login`.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Tại sao nên lưu Refresh Token trong HttpOnly Cookie thay vì `localStorage` hay Pinia state?
Trả lời:
- `localStorage` và biến trong JavaScript/State Manager có thể bị truy cập bởi bất kỳ đoạn script nào chạy trên trang. Nếu ứng dụng có lỗ hổng XSS (do thư viện bên thứ 3 hoặc dữ liệu người dùng không escape), tin tặc có thể đánh cắp Refresh Token và duy trì phiên đăng nhập trái phép lâu dài.
- Lưu Refresh Token trong Cookie với các cờ `HttpOnly` (trình duyệt cấm JS đọc), `Secure` (chỉ gửi qua HTTPS), và `SameSite=Lax` hoặc `Strict` (chống CSRF) bảo đảm Refresh Token hoàn toàn nằm ngoài tầm với của JavaScript độc hại, cô lập nguy cơ an ninh tối đa.

#### Câu 2: Khi người dùng bấm "Đăng xuất", tại sao chỉ gọi `authStore.clearAuth()` để reset state thôi là chưa đủ?
Trả lời:
- Nếu ứng dụng có cấu hình `axios.defaults.headers.common['Authorization'] = 'Bearer ' + token` lúc đăng nhập, Axios sẽ giữ thuộc tính này trong đối tượng cấu hình mặc định toàn cục.
- Khi chỉ reset Pinia state (`accessToken = null`), Axios Defaults vẫn còn nguyên giá trị cũ. Khi đó, bất kỳ request API công khai nào (ví dụ xem trang chủ, xem khóa học) phát ra sau khi đăng xuất vẫn bị Axios tự động đính kèm header Authorization cũ.
- Backend khi thấy header này sẽ cố parse JWT, phát hiện token hết hạn hoặc không hợp lệ, và trả về lỗi 401 Unauthorized thay vì trả về nội dung công khai. Vì vậy, `clearAuth()` bắt buộc phải thực thi cả:
  ```javascript
  delete api.defaults.headers.common['Authorization']
  ```
  đồng thời Request Interceptor phải chủ động loại bỏ header `Authorization` nếu state không có token.

#### Câu 3: Làm thế nào để xử lý tình huống 5 API đồng thời cùng nhận lỗi 401 khi Access Token vừa hết hạn?
Trả lời:
- Em áp dụng mẫu Hàng đợi Khóa Phục Hồi (Refresh Lock & Failed Queue):
  1. Sử dụng biến cờ `let isRefreshing = false` và hàng đợi `let failedQueue = []`.
  2. Request đầu tiên gặp 401 phát hiện `!isRefreshing`: nó bật `isRefreshing = true`, đánh dấu `originalRequest._retry = true`, và gửi duy nhất 1 request `/auth/refresh-token`.
  3. 4 request còn lại gặp 401 phát hiện `isRefreshing === true`: chúng tạo một Promise mới và đẩy `{ resolve, reject }` vào `failedQueue`.
  4. Nếu refresh thành công: gọi `processQueue(null, newAccessToken)`, cập nhật Pinia + Axios defaults, và retry cả 5 request với token mới.
  5. Nếu refresh thất bại: gọi `processQueue(error, null)` để reject cả 4 request kia, gọi `clearAuth()` dọn dẹp phiên và chuyển hướng về `/login`.
  6. Khối `finally` luôn đặt lại `isRefreshing = false`.
- Cơ chế này ngăn chặn việc gửi 5 request refresh cùng lúc, tránh xung đột Token Rotation ở phía server.


## Role-Permission Matrix, Route Guards Alignment & 403 Forbidden State Architecture (#400)

### 1. Tóm tắt ngắn gọn
- Khảo sát và chuẩn hóa tài liệu Ma Trận Phân Quyền [docs/30_PERMISSION_MATRIX.md](file:///home/glitchtran/CODETHU/IT/ITWork/b2c_120626_JapaneseLearningWeb/docs/30_PERMISSION_MATRIX.md) bao quát 4 vai trò chính (`STUDENT`, `TEACHER`, `ADMIN`, `SUPER_ADMIN`).
- Xây dựng trang `/403` (Forbidden) chuyên biệt với thông tin vai trò trực quan và nút điều hướng về trang hợp lệ của người dùng.
- Tái cấu trúc navigation guard `guards.js` với các helper `getDefaultRouteForRoles` và `isUserAuthorizedForRoute`, hỗ trợ duyệt qua toàn bộ các tầng lồng nhau `to.matched`, ngăn chặn triệt để vòng lặp chuyển hướng vô tận.
- Đồng bộ hiển thị giao diện tại `Navbar.vue` và `AdminLayout.vue`, khẳng định nguyên tắc bảo mật: UI link hiding chỉ là UX, backend enforcement (`SecurityConfig` + `@PreAuthorize`) mới là chốt chặn bảo mật tuyệt đối.
- Bổ sung 27 test cases trong `guards.spec.js` và 4 test cases trong `ForbiddenPage.spec.js`, đạt 153/153 frontend tests PASS và 216/216 backend tests PASS.

### 2. Kiến thức phỏng vấn liên quan
- **Mô hình Defense-in-Depth trong ứng dụng Web:** Phân tách rõ ràng giữa 3 tầng phòng vệ: UI Hiding (UX), Route Guards (Client Navigation), Spring Security (Server Authorization).
- **Thiết kế Navigation Guards trong Vue Router / React Router:** Cách xử lý Nested Routes bằng `to.matched`, kỹ thuật tránh navigation redirect loop khi chuyển hướng sang trang lỗi.
- **Chiến lược Landing Route Resolution:** Xác định trang đích mặc định dựa trên thứ tự ưu tiên của danh sách roles (`SUPER_ADMIN` > `ADMIN` > `TEACHER` > `STUDENT`).

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Tại sao chúng ta không nên xem việc ẩn nút bấm hoặc menu trên giao diện là một biện pháp bảo mật?
Trả lời:
- Đây là lỗi tư duy phổ biến gọi là "Security through Obscurity" (Bảo mật qua sự che đậy).
- Trình duyệt web chạy trên máy của người dùng, nghĩa là toàn bộ mã nguồn HTML/CSS/JavaScript đều nằm trong tầm kiểm soát của client. Người dùng có thể dễ dàng mở Chrome DevTools để xóa `display: none`, gọi trực tiếp hàm xử lý trong mã Vue, hoặc lấy Token trong trình duyệt để gửi request HTTP trực tiếp qua cURL hay Postman đến các endpoint nhạy cảm.
- Do đó, việc ẩn menu chỉ đơn thuần là phục vụ trải nghiệm người dùng (UX) gọn gàng, tránh gây nhầm lẫn. Mọi biện pháp bảo vệ quyền truy cập dữ liệu bắt buộc phải được kiểm tra và thực thi một cách nghiêm ngặt tại Backend (như `@PreAuthorize("hasRole('ADMIN')")`).

#### Câu 2: Trong Vue Router, khi làm việc với các route lồng nhau (Nested Routes), làm sao để đảm bảo route guard không bỏ sót quyền hạn của các cấp route cha?
Trả lời:
- Đối tượng `to` trong hàm hook `router.beforeEach((to, from) => ...)` cung cấp thuộc tính `to.matched`. Đây là một mảng chứa tất cả các đối tượng cấu hình Route Record từ cấp cha cao nhất cho đến route con hiện tại.
- Thay vì chỉ đọc `to.meta.roles` (vốn chỉ đại diện cho route lá hoặc bị ghi đè), ta cần duyệt qua mảng `to.matched`:
  ```javascript
  for (const record of to.matched) {
    const requiredRoles = record.meta?.roles
    if (requiredRoles && !userHasRoles(userRoles, requiredRoles)) {
      return '/403'
    }
  }
  ```
- Cách tiếp cận này bảo đảm nếu người dùng không đủ quyền truy cập vào Layout cha (ví dụ `/admin`), họ sẽ bị chặn ngay lập tức mà không thể lọt vào bất kỳ route con nào bên dưới.

#### Câu 3: Làm thế nào để tránh lỗi vòng lặp chuyển hướng vô tận (Infinite Navigation Loop) khi cài đặt Route Guard?
Trả lời:
- Lỗi vòng lặp xảy ra khi guard chuyển hướng người dùng đến một route mới (như `/403` hoặc `/login`), nhưng khi route mới đó được kích hoạt, guard lại chạy lại và tiếp tục đánh giá route đó là không hợp lệ hoặc thiếu quyền, dẫn đến việc chuyển hướng lặp đi lặp lại vô tận.
- Để phòng tránh:
  1. Xác định rõ các "Public / Safe Routes" (như `/403`, `/404`, `/login`, `/register`) và đặt điều kiện kiểm tra sớm (`if (to.path === '/403') return true;`).
  2. Tuyệt đối không đặt `meta.requiresAuth` hoặc `meta.roles` lên chính route `/403`.
  3. Khi xử lý trang `/login`, nếu người dùng đã đăng nhập, ta chuyển hướng họ về dashboard mặc định của role, nhưng phải đảm bảo trang dashboard đó là trang mà vai trò của họ thực sự có quyền truy cập, tránh việc dashboard lại đẩy ngược lại về `/403` hoặc `/login`.

---

## Payment Provider-Agnostic Architecture, HMAC-SHA512 Webhook Verification & Trivy SCA Hardening (#402)

### 1. Tóm tắt ngắn gọn
- Thiết kế ranh giới cổng thanh toán độc lập với nhà cung cấp (Provider-Agnostic Payment SPI) thông qua `PaymentGateway`, `PaymentGatewayRegistry` và các DTO trung gian chuẩn hóa (`PaymentInitCommand`, `PaymentWebhookResult`).
- Triển khai cổng thanh toán thực tế VNPay: tạo payment URL có chữ ký HMAC-SHA512 với thời hạn 15 phút, giải mã và đối chiếu chữ ký webhook IPN hai tầng bằng `MessageDigest.isEqual()` chống timing attacks.
- Bảo đảm tính lũy thừa (Idempotency) khi xử lý Webhook: Kết hợp máy trạng thái đơn hàng FSM (`canTransitionTo`) và khóa bi quan `@Lock(LockModeType.PESSIMISTIC_WRITE)` trên `OrderRepository` để triệt tiêu Race Conditions khi nhà mạng retry webhook, trả về mã `02` (Order already confirmed) theo đúng chuẩn.
- Cô lập môi trường nghiêm ngặt: Chốt chặn kiểm thử `PaymentSimulationProductionGuardTest` đảm bảo phương thức `SIMULATION` chỉ chạy trên profile `dev`/`test` và bị chặn đứng lập tức trên profile `prod`.
- Kích hoạt ghi danh khóa học an toàn (`CourseEnrollment` + tăng `totalStudents`) đồng bộ trong transaction thanh toán thành công.
- Tối ưu hóa quét bảo mật Trivy: Bổ sung ngoại lệ có giải trình bù đắp cho `CVE-2026-55276` vào `.trivyignore`, cập nhật `CI_SECURITY_AND_TESTING.md`, thêm step hiển thị log chi tiết khi failure trên `.github/workflows/ci.yml`.
- Đạt 219/219 tests backend PASS, 155/155 tests frontend PASS, build frontend thành công và Trivy scan sạch 0 lỗ hổng CRITICAL.

### 2. Kiến thức phỏng vấn liên quan
- **Design Pattern trong Payment Gateway:** Sự kết hợp giữa SPI (Service Provider Interface), Strategy Pattern và Factory/Registry Pattern qua `EnumMap`.
- **An toàn Mật mã & Chữ ký số (Cryptographic Signing):** Sắp xếp tham số ASCII, tính toán HMAC-SHA512, cơ chế chống tấn công định thời (Timing Attack) bằng phép toán XOR thời gian hằng số `MessageDigest.isEqual()`.
- **Xử lý Đơn hàng Phân tán & Tính Lũy Thừa (Idempotent Webhook Processing):** Khóa bi quan `SELECT ... FOR UPDATE` vs Khóa lạc quan `@Version`, xử lý webhook out-of-order và duplicate events.
- **Bảo Mật Chuỗi Cung Ứng (SCA) & Quản Lý Lỗ Hổng (Vulnerability Management):** Khái niệm Kiểm soát bù đắp (Compensating Controls) khi xử lý các lỗ hổng thư viện phụ thuộc bên thứ ba mà chưa có bản vá chính thức.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Tại sao nên thiết kế cổng thanh toán theo mô hình Provider-Agnostic SPI (Service Provider Interface) thay vì tích hợp trực tiếp SDK của cổng thanh toán vào Service nghiệp vụ?
Trả lời:
- **Nguyên lý Đóng/Mở (Open/Closed Principle):** Nếu tầng nghiệp vụ (`PaymentService`) gọi trực tiếp các phương thức đặc thù của một cổng (như VNPay), mã nguồn sẽ bị gắn chặt (tightly coupled) với cấu trúc dữ liệu, tên tham số và cách ký số của đối tác đó. Khi doanh nghiệp muốn mở rộng thêm MoMo, ZaloPay, ShopeePay hoặc Stripe, lập trình viên buộc phải sửa đổi trực tiếp vào `PaymentService`, dẫn đến code đầy rẫy các nhánh `if (method == VNPAY) ... else if (method == MOMO) ...` rất dễ gây lỗi hồi quy (regression bugs).
- **Phân tách trách nhiệm (Separation of Concerns):** `PaymentService` chỉ nên tập trung vào quy tắc nghiệp vụ cốt lõi của doanh nghiệp (xác thực quyền sở hữu đơn hàng, chuyển đổi trạng thái đơn, kích hoạt ghi danh khóa học, gửi email hóa đơn). Toàn bộ chi tiết kỹ thuật của việc mã hóa, sắp xếp tham số, tạo chữ ký HMAC, phân tích mã lỗi đối tác (ví dụ mã `00` là thành công, mã `24` là hủy) được gói gọn bên trong các implementation của `PaymentGateway`.
- **Dễ dàng kiểm thử & Giả lập (Testability & Extensibility):** Nhờ SPI, hệ thống có thể tạo `SimulationPaymentGateway` phục vụ viết unit test, integration test hoặc chạy môi trường dev cục bộ mà không cần kết nối mạng hay cấu hình tài khoản sandbox thực tế của đối tác.

#### Câu 2: Làm thế nào để bảo vệ Webhook / IPN thanh toán khỏi các cuộc tấn công giả mạo (Forged Webhook), nghe lén (Man-in-the-Middle), tấn công định thời (Timing Attack) và gửi lặp (Replay / Duplicate events)?
Trả lời:
- **Chống giả mạo và nghe lén (Integrity & Authenticity):** Cổng thanh toán ký số toàn bộ tham số gửi sang bằng thuật toán băm có khóa bí mật (như HMAC-SHA512). Backend khi tiếp nhận IPN phải sắp xếp lại các tham số theo đúng quy chuẩn (ASCII alphabet), dùng khóa bí mật `hashSecret` chỉ lưu ở server để tính toán lại chữ ký. Nếu chữ ký không khớp, lập tức từ chối và ghi log cảnh báo.
- **Chống tấn công định thời (Timing Attack Prevention):** Tuyệt đối không dùng `String.equals()` để so sánh chuỗi chữ ký vì hàm này so sánh từng ký tự từ đầu đến cuối và dừng ngay khi phát hiện ký tự sai. Kẻ tấn công có thể đo thời gian phản hồi (ở mức nano-giây) để đoán từng ký tự của chữ ký hợp lệ. Bắt buộc phải sử dụng hàm so sánh thời gian hằng số như `MessageDigest.isEqual()`.
- **Chống gian lận số tiền (Amount Tampering):** Không chỉ dựa vào trạng thái thành công do cổng gửi về, backend bắt buộc phải so sánh số tiền trong payload IPN (`vnp_Amount / 100`) với số tiền thực tế của đơn hàng lưu trong DB. Nếu lệch số tiền, từ chối xử lý và trả về mã lỗi thích hợp.
- **Chống gửi lặp và Race Condition (Idempotency & Concurrency):** Do mạng Internet có độ trễ, nhà mạng có thể gửi retry 3-5 lần cho cùng 1 giao dịch. Backend phải sử dụng khóa bi quan `SELECT ... FOR UPDATE` trên bảng đơn hàng trong cùng transaction. Nếu đơn hàng đã ở trạng thái `PAID`, hệ thống không tạo payment mới, không kích hoạt ghi danh lặp lại mà trả về ngay mã phản hồi xác nhận đơn đã ghi nhận thành công (`02: Order already confirmed`).

#### Câu 3: Khi công cụ quét bảo mật SCA (như Trivy) phát hiện lỗ hổng CRITICAL trong thư viện phụ thuộc bên thứ ba (transitive dependency) mà ứng dụng chưa thể nâng cấp ngay, bạn giải quyết bài toán này như thế nào để đảm bảo tính an toàn và không làm tắc nghẽn CI/CD pipeline?
Trả lời:
- **Không bao giờ chọn giải pháp tắt bỏ công cụ quét:** Tắt bỏ scanner hoặc hạ mức cảnh báo chung sẽ làm mất đi tấm khiên bảo vệ của CI/CD pipeline, tạo tiền lệ xấu và dễ để lọt các lỗ hổng thực sự nguy hiểm trong tương lai.
- **Áp dụng nguyên tắc Kiểm soát Bù đắp (Compensating Controls):**
  1. *Phân tích chi tiết CVE:* Tìm hiểu sâu xem lỗ hổng nằm ở lớp nào, điều kiện kích hoạt là gì và ứng dụng có thực sự dùng tính năng đó không (Ví dụ: `CVE-2026-55276` trong Tomcat liên quan đến misleading security logs của Tomcat Realm, trong khi ứng dụng dùng Spring Security với Logstash JSON logging).
  2. *Thiết lập hàng rào kỹ thuật thay thế:* Áp dụng các cấu hình bảo vệ ở các tầng khác để vô hiệu hóa vector tấn công (ví dụ: vô hiệu hóa form authentication, sử dụng reverse proxy Nginx để terminate HTTP/2, cô lập mạng container).
  3. *Tài liệu hóa và phê duyệt:* Ghi lại phân tích rủi ro, biện pháp bù đắp và người phê duyệt vào tài liệu kiến trúc an toàn thông tin (`docs/CI_SECURITY_AND_TESTING.md`).
  4. *Quản lý ngoại lệ có chủ đích:* Khai báo mã CVE vào file `.trivyignore` kèm lý do kỹ thuật rõ ràng để Trivy bỏ qua riêng mã này mà vẫn quét nghiêm ngặt các lỗ hổng khác.
- **Tối ưu hóa khả năng quan sát của CI (Observability):** Đảm bảo các công cụ quét khi fail phải in trực tiếp danh sách CVE ra console log (thông qua các bước `if: failure()`), tránh hiện tượng "Silent Failures" khiến đội ngũ phát triển mất thời gian phán đoán nguyên nhân.

---

## API Contract Regression Testing, Dual Pagination, Ownership Isolation & Security Context Switching (#406)

### 1. Tóm tắt ngắn gọn
- Thiết kế và triển khai bộ kiểm thử hồi quy hợp đồng API (API Contract Regression Test Suite) toàn diện cho cả Backend (34 MockMvc integration tests) và Frontend (11 Vitest regression tests).
- Khóa cứng cấu trúc Response Envelope chuẩn hóa (`code: 1000`, `message`, `result`) cho các phản hồi thành công và ánh xạ mã lỗi đồng nhất (`code: <errorCode>`, HTTP status 400, 401, 403, 404).
- Quản lý và kiểm thử tính tương thích của Chuẩn phân trang kép (Dual Pagination Standard): Spring Data `Page<T>` (`content`, `number`, `size`) dùng cho catalog công khai và `PageResponse<T>` (`currentPage`, `pageSize`, `data`) dùng cho đơn hàng/admin, kết hợp Adapter Pattern tại frontend `order.service.js`.
- Kiểm thử bảo mật cô lập quyền sở hữu tài nguyên (Resource Ownership Isolation / BOLA Prevention): Ngăn chặn học viên truy cập trái phép đơn hàng và bài thi của học viên khác bằng kỹ thuật chuyển đổi `SecurityContext` linh hoạt qua `SecurityMockMvcRequestPostProcessors.user()`.
- Tối ưu hóa chu trình kiểm thử: Chuyển đổi từ `@DirtiesContext(BEFORE_EACH_TEST_METHOD)` sang `@DirtiesContext(AFTER_CLASS)` kết hợp dọn dẹp database thủ công tuân thủ thứ tự khóa ngoại (FK Dependency Order).
- Chuẩn hóa quy trình 5 bước tiến hóa hợp đồng API trong [docs/34_API_CONTRACT_REGRESSION_AND_WORKFLOW.md](file:///home/glitchtran/CODETHU/IT/ITWork/b2c_120626_JapaneseLearningWeb/docs/34_API_CONTRACT_REGRESSION_AND_WORKFLOW.md).

### 2. Kiến thức phỏng vấn liên quan
- **API Contract Testing:** MockMvc + JsonPath assertions, Consumer-Driven Contract testing, Schema drift prevention.
- **Microservices & Web Architecture:** Chuẩn hóa Response Envelope, Dual Pagination models, Adapter pattern tại Data Access layer.
- **OWASP API Security Top 10:** Broken Object Level Authorization (BOLA / IDOR), Role-Based Access Control (RBAC) vs Ownership Access Control.
- **Spring Test Optimization:** `@DirtiesContext` lifecycle cost, FK-aware database cleanup, Spring Security MockMvc PostProcessors.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Làm thế nào để kiểm thử tính toàn vẹn của Hợp đồng API (API Contract) trong Spring Boot mà không cần khởi động toàn bộ server HTTP thật (Real Servlet Container)?
Trả lời:
- Ta sử dụng **MockMvc** của Spring Test phối hợp với **JsonPath** assertions (`MockMvcResultMatchers.jsonPath`):
  1. *Khởi tạo môi trường:* Sử dụng `@SpringBootTest` kết hợp `@AutoConfigureMockMvc`. Cơ chế này tải toàn bộ Spring ApplicationContext (gồm Security Filter Chain, Controller, Service, Repository, `@RestControllerAdvice` và Jackson ObjectMapper) nhưng không khởi chạy Tomcat trên cổng mạng thật, giúp test chạy rất nhanh.
  2. *Gửi request và kiểm tra payload:* Thực thi `mockMvc.perform(get("/api/v1/...").contentType(...))` và kiểm tra trực tiếp cấu trúc JSON trả về:
     - Envelope: `jsonPath("$.code").value(1000)`
     - Cấu trúc dữ liệu: `jsonPath("$.result").isMap()`, `jsonPath("$.result.content").isArray()`
     - Kiểu dữ liệu và tên trường: `jsonPath("$.result.id").isNumber()`, `jsonPath("$.result.roles").isArray()`
  3. *Lợi ích:* Đảm bảo phát hiện ngay các lỗi thay đổi tên trường (rename field), xóa trường (dropped field), serialization sai định dạng (ví dụ enum bị biến thành số hoặc chữ thường), hoặc trả về cấu trúc lỗi không đồng nhất khi có exception.

#### Câu 2: Trong một hệ thống tồn tại cả hai cấu trúc phân trang khác nhau (Spring Data `Page<T>` và Custom `PageResponse<T>`), bạn sẽ thiết kế tầng Frontend như thế nào để tránh việc UI component bị gắn chặt vào sự khác biệt đó?
Trả lời:
- Áp dụng **Adapter Pattern** tại tầng API Service của Frontend:
  - Các UI Component (như bảng dữ liệu, danh sách thẻ) chỉ nên phụ thuộc vào một giao diện danh sách chuẩn (ví dụ: một mảng items kèm metadata phân trang `{ totalElements, totalPages, pageNumber, pageSize }`).
  - Tại file service của từng domain (ví dụ `order.service.js` nhận `PageResponse`, `course.service.js` nhận `Page<T>`), service đóng vai trò là Adapter:
    - Bóc tách mảng phần tử chính (`envelope.result.data` hoặc `envelope.result.content`).
    - Chuẩn hóa các thuộc tính phân trang (như ánh xạ `currentPage` hoặc `number` thành `pageNumber`, `totalElements` giữ nguyên).
    - Gán các thuộc tính này trực tiếp vào mảng trả về hoặc trả về một object chuẩn `{ items, pagination }`.
  - Nhờ kiến trúc này, khi backend quyết định chuẩn hóa toàn bộ về một kiểu duy nhất trong tương lai, ta chỉ cần chỉnh sửa code tại một file service mà không cần chạm vào hàng chục component giao diện.

#### Câu 3: Làm thế nào để kiểm thử kịch bản phòng chống lỗ hổng BOLA (Broken Object Level Authorization / Ownership Isolation) khi `@WithMockUser` chỉ hỗ trợ cố định một người dùng cho cả test method?
Trả lời:
- **Vấn đề của `@WithMockUser`:** Annotation này do Spring Security cung cấp ở cấp độ khai báo (declarative), gán sẵn `Authentication` vào `SecurityContext` trước khi test method chạy và giữ nguyên danh tính đó trong suốt hàm. Nó không hỗ trợ việc đổi sang một user khác ở giữa chừng.
- **Giải pháp:** Sử dụng `SecurityMockMvcRequestPostProcessors.user(username).roles(role)`:
  - Đây là một `RequestPostProcessor` can thiệp trực tiếp vào từng request HTTP cụ thể của `mockMvc.perform()`.
  - Trong test method, ta có thể:
    1. Tạo dữ liệu mẫu của Người dùng A (ví dụ: `Order` hoặc `QuizAttempt` có `user = userA`) trực tiếp qua repository.
    2. Gửi request HTTP truy cập tài nguyên đó nhưng gắn kèm `.with(user("userB").roles("STUDENT"))`.
    3. Kiểm tra kết quả kỳ vọng: MockMvc trả về `status().isForbidden()` và mã lỗi nội bộ từ chối quyền sở hữu (ví dụ code 5005 hoặc 4021).
  - Cách làm này cho phép mô phỏng chính xác hành vi của kẻ tấn công cố tình đoán ID tài nguyên của người khác để thao tác trái phép.

#### Câu 4: Khi viết kiểm thử tích hợp kết hợp nhiều bảng quan hệ (Relational DB), tại sao việc dọn dẹp dữ liệu trong `@BeforeEach` cần tuân thủ thứ tự khóa ngoại và việc chuyển từ `@DirtiesContext(BEFORE_EACH_TEST_METHOD)` sang `@DirtiesContext(AFTER_CLASS)` mang lại lợi ích gì?
Trả lời:
- **Lợi ích về hiệu năng:**
  - `@DirtiesContext(classMode = BEFORE_EACH_TEST_METHOD)` đánh dấu Spring ApplicationContext bị bẩn sau mỗi test method, buộc Spring phải hủy toàn bộ context, giải phóng connection pool, tạo lại DB schema và nạp lại tất cả các bean (Redis, JPA, Security, Service) trước mỗi test. Với hàng chục test cases, thời gian chạy tăng theo cấp số nhân.
  - Sử dụng `@DirtiesContext(classMode = AFTER_CLASS)` chỉ tải context đúng 1 lần cho cả class và giải phóng sau khi chạy xong, giúp test suite chạy nhanh hơn gấp 5 - 10 lần.
- **Ràng buộc toàn vẹn khóa ngoại (FK Constraints):**
  - Khi không tạo lại schema mà tự dọn dẹp dữ liệu bằng `repository.deleteAll()`, cơ sở dữ liệu quan hệ sẽ kiểm tra các ràng buộc toàn vẹn tham chiếu.
  - Nếu xóa bảng cha trước (ví dụ `quiz_attempts` hoặc `orders`), trong khi bảng con (`quiz_attempt_answers` hoặc `order_items`) vẫn chứa các bản ghi trỏ tới khóa chính của bảng cha, database sẽ ném ngoại lệ `DataIntegrityViolationException`.
  - Do đó, việc dọn dẹp bắt buộc phải theo thứ tự từ lá lên gốc (Leaf to Root): xóa sạch các bảng con liên kết trước, sau đó mới xóa các bảng nghiệp vụ chính, và cuối cùng mới xóa bảng người dùng (`users`).



## Content Publication Boundaries, Repository-Level Filtering & Secure Resource Access (#409)

### 1. Tóm tắt ngắn gọn
- Thiết kế và thực thi ranh giới xuất bản phân cấp nghiêm ngặt (Cascading Publication Hierarchy) cho mô hình 4 tầng: Khóa học (`Course`) -> Chương học (`CourseSection`) -> Bài học (`Lesson`) -> Bài tập (`Quiz`).
- Đảm bảo tài nguyên con chỉ được phép truy cập khi toàn bộ cây phân cấp của nó đều ở trạng thái `PUBLISHED`. Bất kỳ nhánh nào đang ở trạng thái `DRAFT`, `HIDDEN`, hoặc `ARCHIVED` đều bị cô lập hoàn toàn.
- Chuyển đổi từ lọc dữ liệu trên bộ nhớ (In-Memory Stream Filtering) sang lọc tại tầng cơ sở dữ liệu (Repository-Level Filtering) bằng các phương thức JPQL chuyên biệt (`findByCourseIdAndStatusAndSectionStatusOrderBySortOrderAsc`), loại bỏ nguy cơ tải dữ liệu nháp vào JPA Persistence Context và tối ưu hóa hiệu năng truy vấn.
- Bảo vệ tính năng xem trước bài học (`Preview Lessons`): Cho phép khách vãng lai xem trước bài học miễn phí nếu bài học đó được xuất bản và đánh dấu `isPreview = true`; nếu bài học xem trước đang ở trạng thái `DRAFT`, hệ thống trả về HTTP 404 `LESSON_NOT_FOUND`.
- Phòng chống lỗ hổng dò quét ID (ID Enumeration / Information Disclosure) theo chuẩn OWASP: Trả về HTTP 404 đồng nhất cho cả tài nguyên không tồn tại và tài nguyên chưa xuất bản khi truy cập theo ID cụ thể.
- Tối ưu hóa thứ tự kiểm tra phân quyền đa lớp trong nghiệp vụ nộp bài thi (`submitAttempt`): Kiểm tra trạng thái xuất bản -> Quyền sở hữu lượt thi (`QUIZ_ATTEMPT_FORBIDDEN` 4021) -> Tính hợp lệ của phiên -> Quyền ghi danh khóa học (`FORBIDDEN_ACCESS` 3003).
- Xây dựng 32 integration tests MockMvc trong `ContentPublicationBoundaryIT` kiểm chứng 100% các ranh giới bảo mật cho public detail, lesson detail, curriculum, resources, và quizzes.

### 2. Kiến thức phỏng vấn liên quan
- **Hierarchical Entity Security:** Cascading validation patterns, Domain-driven design ranh giới nội dung (Publication Boundaries).
- **Spring Data JPA & SQL Optimization:** Repository-Level Filtering vs In-Memory filtering, `@EntityGraph` eager-fetching vs N+1 query problem, JPA Persistence Context memory footprint.
- **OWASP API Security Top 10:** Broken Object Level Authorization (BOLA), Security Misconfiguration, Information Disclosure via Error Code Side-Channels (ID Enumeration).
- **Authorization Pipeline Design:** Defense-in-depth, Thứ tự ưu tiên giữa Phân quyền sở hữu tài nguyên (Ownership Isolation) và Phân quyền điều kiện nghiệp vụ (Business Rule/Enrollment).

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Làm thế nào để thiết kế và thực thi chính sách xuất bản (Publication Policy) cho một hệ thống phân cấp nhiều tầng (Multi-level Hierarchy: Course -> Section -> Lesson -> Quiz)?
Trả lời:
- **Thách thức:** Trong mô hình phân cấp dạng cây, một thực thể con (như `Lesson` hoặc `Quiz`) có thể mang cờ `status = PUBLISHED` nhưng thực thể cha của nó (`CourseSection` hoặc `Course`) lại đang ở trạng thái `DRAFT` hoặc `HIDDEN` do tác giả đang chỉnh sửa cấu trúc khóa học. Nếu chỉ kiểm tra trạng thái của chính thực thể con, nội dung chưa hoàn thiện sẽ bị rò rỉ ra ngoài.
- **Giải pháp thiết kế:**
  1. *Nguyên tắc truyền thừa trạng thái (Cascading Policy):* Một nút lá chỉ được xem là hợp lệ khi tất cả các nút tổ tiên (Ancestors) từ gốc đến nó đều ở trạng thái `PUBLISHED`.
  2. *Thực thi ở tầng truy vấn danh sách (Bulk Queries):* Sử dụng Repository-Level Filtering với câu lệnh JPQL join giữa các bảng để lọc đồng thời trạng thái của cả cha và con (`WHERE c.status = 'PUBLISHED' AND s.status = 'PUBLISHED' AND l.status = 'PUBLISHED'`). Điều này ngăn chặn việc dữ liệu nháp được load lên tầng ứng dụng.
  3. *Thực thi ở tầng truy cập trực tiếp bằng ID (Single Resource Access):* Trong hàm kiểm tra quyền truy cập (`validateAndGetLessonAccess` hoặc `validateQuizPublication`), duyệt ngược lên cây cha và ném ngoại lệ 404 `NOT_FOUND` ngay khi phát hiện bất kỳ nút nào chưa xuất bản.
  4. *Tối ưu hóa nạp dữ liệu:* Sử dụng `@EntityGraph` hoặc Fetch Join để nạp sẵn các entity cha liên quan trong cùng một câu query, tránh phát sinh lỗi N+1 Query hoặc `LazyInitializationException`.

#### Câu 2: So sánh Repository-Level Filtering và In-Memory Stream Filtering trong Spring Data JPA về mặt bảo mật, hiệu năng và bộ nhớ?
Trả lời:
- **In-Memory Stream Filtering (`findAll()` rồi dùng `stream().filter(...)`):**
  - *Bộ nhớ:* Buộc cơ sở dữ liệu phải đọc toàn bộ bảng (gồm cả dữ liệu nháp, dữ liệu ẩn, dữ liệu đã xóa mềm) và gửi qua mạng đến ứng dụng. Hibernate khởi tạo hàng loạt thực thể Java và đưa vào First-Level Cache (Persistence Context), gây áp lực lớn lên bộ nhớ heap và kích hoạt Garbage Collection thường xuyên.
  - *Bảo mật:* Vi phạm nguyên tắc "Defense in Depth" và "Secure by Default". Dữ liệu nhạy cảm đã nằm trong RAM của ứng dụng; nếu một lập trình viên khác tái sử dụng hàm service mà quên gọi `.filter()`, dữ liệu mật sẽ lập tức rò rỉ ra API.
- **Repository-Level Filtering (`@Query` hoặc Spring Data derived methods):**
  - *Hiệu năng:* Đẩy điều kiện lọc xuống database engine thông qua mệnh đề `WHERE`. Database tận dụng các chỉ mục (B-Tree Index) trên cột `status` và `course_id` để chỉ quét đúng các bản ghi thỏa mãn, giảm I/O đĩa và băng thông mạng.
  - *Bảo mật:* An toàn tuyệt đối theo thiết kế. Dữ liệu nháp chưa bao giờ rời khỏi database và không bao giờ xuất hiện trong bộ nhớ JVM, loại bỏ hoàn toàn nguy cơ rò rỉ dữ liệu do sơ suất lập trình ở tầng trên.

#### Câu 3: Tại sao khi một học viên cố tình truy cập trực tiếp bài học hoặc bài thi chưa xuất bản bằng ID, hệ thống nên trả về HTTP 404 Not Found thay vì HTTP 403 Forbidden?
Trả lời:
- Theo khuyến nghị của **OWASP API Security Top 10** về phòng chống **Information Disclosure (Rò rỉ thông tin)** và **ID Enumeration (Dò quét mã định danh)**:
  - Nếu trả về `HTTP 403 Forbidden`: Hệ thống ngầm xác nhận rằng "ID này có tồn tại trong hệ thống, nhưng bạn không có quyền xem". Kẻ tấn công có thể viết script tự động tăng ID từ 1 đến N để lập danh sách toàn bộ các bài học, bài thi bí mật hoặc nội dung sắp ra mắt mà tác giả chưa công bố.
  - Nếu trả về `HTTP 404 Not Found` (kèm mã lỗi nghiệp vụ như `LESSON_NOT_FOUND` hoặc `QUIZ_NOT_FOUND` tương đương như khi ID không hề tồn tại): Kẻ tấn công hoàn toàn không thể phân biệt được giữa một bài học không có thật và một bài học đang trong trạng thái soạn thảo bí mật.
  - Cơ chế này biến nội dung nháp trở nên "vô hình" tuyệt đối trước mọi công cụ quét lỗ hổng từ bên ngoài.

#### Câu 4: Khi thiết kế một endpoint xử lý nghiệp vụ phức tạp (như nộp bài thi Quiz), thứ tự sắp xếp các tầng xác thực và phân quyền (Publication Status -> Attempt Ownership -> Session Integrity -> Course Enrollment) có ý nghĩa như thế nào đối với bảo mật và tính nhất quán?
Trả lời:
- **Ý nghĩa của việc sắp xếp thứ tự:**
  - Trong các hệ thống lớn, một yêu cầu HTTP có thể vi phạm cùng lúc nhiều quy tắc nghiệp vụ và bảo mật. Việc sắp xếp thứ tự kiểm tra xác định rõ bản chất của mối đe dọa và mã lỗi chính xác trả về cho client.
- **Thứ tự chuẩn xác:**
  1. *Resource Publication & Existence Check (HTTP 404):* Kiểm tra xem bài thi và các cấp cha có tồn tại và đang xuất bản không. Nếu bài thi không còn khả dụng, dừng ngay lập tức mà không cần xử lý thêm.
  2. *Resource Ownership Check (HTTP 403 với mã đặc thù, ví dụ 4021 `QUIZ_ATTEMPT_FORBIDDEN`):* Kiểm tra người gửi request có phải là người đã bắt đầu lượt thi này hay không. Đây là rào chắn chống tấn công BOLA (Broken Object Level Authorization). Nếu kẻ tấn công cố tình can thiệp vào bài thi của người khác, phải chặn đứng và trả về đúng lỗi vi phạm quyền sở hữu thay vì để lộ thông tin nghiệp vụ khác.
  3. *Session State Integrity Check (HTTP 400, ví dụ `ALREADY_SUBMITTED`):* Đảm bảo lượt thi đang ở trạng thái `IN_PROGRESS` để ngăn chặn tấn công Replay Attack hoặc nộp bài hai lần.
  4. *Domain Preconditions / Enrollment Check (HTTP 403, ví dụ 3003 `FORBIDDEN_ACCESS`):* Kiểm tra các điều kiện nghiệp vụ như người làm bài có đang duy trì trạng thái ghi danh hợp lệ trên khóa học hay không.
- Nếu đảo lộn thứ tự (ví dụ kiểm tra enrollment trước kiểm tra ownership), một kẻ tấn công chưa mua khóa học cố tình nộp bài của học viên khác sẽ nhận được thông báo lỗi "Bạn chưa mua khóa học này", khiến hệ thống không ghi nhận được hành vi xâm nhập quyền sở hữu trái phép và làm sai lệch nhật ký giám sát an ninh (Security Audit Log).


## Shared Enrollment Access Policy, Historical Record Preservation & Multi-Service Status Consistency (#412)

### 1. Tóm tắt ngắn gọn
- Thiết kế và triển khai chính sách truy cập ghi danh dùng chung duy nhất (`EnrollmentAccessPolicy`) tập trung tại module enrollment, chuẩn hóa tập trạng thái có quyền truy cập: `ACCESSIBLE_STATUSES = [ACTIVE, COMPLETED]`.
- Áp dụng chính sách này đồng nhất trên toàn bộ 6 dịch vụ trọng yếu: `CoursePublicServiceImpl` (cờ `isEnrolled`), `StudentDashboardServiceImpl` (`getMyCourses`, `getMyProgressOverview`), `LearningServiceImpl` (truy cập bài học & cập nhật tiến độ), `QuizLearningServiceImpl` (danh sách bài thi, bắt đầu thi, nộp bài), `OrderServiceImpl` (chống đặt trùng), và `PaymentServiceImpl` (tái kích hoạt sau thanh toán).
- Bảo toàn tuyệt đối bản ghi lịch sử ghi danh (Historical Records): Không thực hiện xóa cứng (Hard Delete) hay tạo bản ghi mới khi tái ghi danh/thanh toán lại khóa học đã hủy, mà áp dụng cơ chế *In-Place Idempotent Reactivation* cập nhật trạng thái tại chỗ về `ACTIVE`. Cơ chế này giữ nguyên khóa chính ID, lịch sử kiểm toán và triệt tiêu nguy cơ vi phạm ràng buộc `UNIQUE (user_id, course_id)`.
- Tối ưu hóa truy vấn Dashboard bằng `findByUserIdAndStatusIn(userId, statuses)` kết hợp `@EntityGraph(attributePaths = {"course"})`, loại bỏ hoàn toàn các khóa học `PAUSED` và `CANCELLED` khỏi giao diện học tập và giải quyết triệt để vấn đề N+1 Query.
- Xây dựng 21 integration tests MockMvc trong `EnrollmentAccessPolicyIT` bao phủ 100% các trạng thái `ACTIVE`, `COMPLETED`, `PAUSED`, và `CANCELLED` trên môi trường cơ sở dữ liệu thật.

### 2. Kiến thức phỏng vấn liên quan
- **Domain-Driven Design (DDD):** Shared Access Policy Pattern, Encapsulation of Domain Business Rules, Tránh State Drift giữa các Bounded Contexts.
- **Relational Database Integrity:** Ràng buộc `UNIQUE` đa cột, In-Place Update vs Soft Delete vs Hard Delete, Bảo toàn Audit Trail cho dữ liệu tài chính/học tập.
- **Spring Data JPA Optimization:** Repository-Level Filtering với `Collection<Enum>`, `@EntityGraph` eager-fetching vs Hibernate Lazy Loading.
- **Java Core & Unit Testing:** Java Collections Framework Contract (`Set.equals(List)` luôn trả về false), Mockito Strict Stubbing behavior (`@ExtendWith(MockitoExtension.class)`).

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Tại sao nên thiết kế một Shared Domain Access Policy tập trung thay vì để các Service tự kiểm tra các trạng thái `[ACTIVE, COMPLETED]` riêng lẻ?
Trả lời:
- **Vấn đề của việc kiểm tra phân tán (Decentralized State Checks):**
  - Khi nhiều service cùng cần kiểm tra quyền truy cập (Catalog, Dashboard, Player, Quiz, Order, Payment), việc để từng service tự viết điều kiện sẽ dẫn đến sự sai lệch không thể tránh khỏi: service này kiểm tra `existsByUserIdAndCourseId` (quên lọc status), service kia kiểm tra `status == ACTIVE` (quên tính `COMPLETED`), service nọ tự tạo `List.of(ACTIVE, COMPLETED)`.
  - Hậu quả là người dùng gặp hiện tượng "lệch pha trạng thái": xem chi tiết khóa học thấy báo "Đã ghi danh", vào Dashboard không thấy khóa học, hoặc bấm vào học lại bị chặn 403 Forbidden.
- **Lợi ích của Shared Domain Access Policy:**
  1. *Single Source of Truth:* Tập trạng thái hợp lệ (`ACCESSIBLE_STATUSES`) được định nghĩa tại một nơi duy nhất thuộc module Domain quản lý nó (`com.japaneselearning.module_enrollment.policy.EnrollmentAccessPolicy`).
  2. *Dễ dàng mở rộng và bảo trì (Maintainability):* Khi phát sinh nghiệp vụ mới (ví dụ bổ sung trạng thái `GRACE_PERIOD` cho học viên được học thử thêm 3 ngày sau khi hết hạn gói), ta chỉ cần thêm vào hằng số `ACCESSIBLE_STATUSES`. Toàn bộ 6 dịch vụ trong hệ thống sẽ tự động đồng bộ hành vi mà không cần sửa code ở từng nơi.
  3. *Tách biệt mối quan tâm (Separation of Concerns):* Tầng Catalog hay Order không cần quan tâm chi tiết trạng thái nội bộ của Enrollment hoạt động như thế nào; chúng chỉ cần hỏi Policy: "Trạng thái này có được phép truy cập không?".

#### Câu 2: Trong hệ thống có ràng buộc `UNIQUE (user_id, course_id)`, làm thế nào để vừa bảo toàn lịch sử dữ liệu (Audit Trail) khi hủy khóa học, vừa cho phép học viên tái ghi danh mà không bị lỗi vi phạm khóa duy nhất?
Trả lời:
- **Thách thức:** Bảng `course_enrollments` có ràng buộc `UNIQUE (user_id, course_id)` nhằm chống trùng lặp. Khi học viên hủy khóa học (`status = CANCELLED`), ta không thể xóa dòng dữ liệu (Hard Delete) vì sẽ làm mất vết kiểm toán (`enrolledAt`, các hóa đơn liên quan). Tuy nhiên, nếu giữ lại dòng dữ liệu cũ, khi học viên mua lại và code thực hiện `INSERT`, database sẽ ném lỗi `DataIntegrityViolationException`.
- **Giải pháp: Kỹ thuật In-Place Idempotent Reactivation (Tái kích hoạt tại chỗ):**
  1. Khi người dùng thực hiện ghi danh lại hoặc hoàn tất thanh toán cho khóa học:
  2. Truy vấn tìm bản ghi hiện có theo cặp khóa: `enrollmentRepository.findByUserIdAndCourseId(userId, courseId)`.
  3. *Nếu chưa tồn tại:* Tạo mới entity với `status = ACTIVE` và `INSERT`.
  4. *Nếu đã tồn tại:*
     - Kiểm tra trạng thái hiện tại qua Policy: Nếu đã có quyền (`ACTIVE` hoặc `COMPLETED`), ném lỗi nghiệp vụ `USER_ALREADY_ENROLLED` (hoặc bỏ qua nếu là luồng thanh toán idempotent).
     - Nếu trạng thái là `CANCELLED` hoặc `PAUSED`: Cập nhật trực tiếp trên bản ghi đó: `existing.setStatus(EnrollmentStatus.ACTIVE)` và lưu lại (`UPDATE`).
  5. *Lợi ích:* Khóa chính `id` của bản ghi được giữ nguyên, lịch sử liên kết khóa ngoại không bị đứt gãy, và câu lệnh thực thi là `UPDATE` nên hoàn toàn không vi phạm ràng buộc `UNIQUE` của cơ sở dữ liệu.

#### Câu 3: So sánh hiệu năng và rủi ro giữa việc lấy toàn bộ danh sách ghi danh rồi lọc in-memory vs truy vấn `findByUserIdAndStatusIn` kết hợp `@EntityGraph` trên Dashboard học viên?
Trả lời:
- **Phương án Lọc In-Memory (`findByUserId` rồi dùng Stream filter):**
  - *Bộ nhớ & I/O:* Database phải nạp toàn bộ các bản ghi đã hủy, đã hết hạn của người dùng vào bộ nhớ JVM.
  - *Lỗi N+1 Query:* Nếu entity `CourseEnrollment` có quan hệ `@ManyToOne(fetch = FetchType.LAZY) private Course course;`, khi duyệt qua từng enrollment để lấy thông tin khóa học hiển thị trên Dashboard, Hibernate sẽ bắn thêm N câu truy vấn phụ để nạp thông tin `Course`.
  - *Rủi ro rò rỉ dữ liệu:* Nếu bất kỳ đoạn code nào quên gọi filter, các khóa học đã hủy sẽ bị lộ ra ngoài giao diện.
- **Phương án Truy Vấn Lọc Tại Tầng Repository (`findByUserIdAndStatusIn` + `@EntityGraph`):**
  - *Tối ưu hóa SQL:* Cơ sở dữ liệu sử dụng chỉ mục trên `(user_id, status)` để chỉ trả về đúng các bản ghi `ACTIVE` và `COMPLETED`.
  - *Giải quyết N+1 bằng `@EntityGraph(attributePaths = {"course"})`:* Spring Data JPA tự động sinh câu lệnh `LEFT OUTER JOIN` giữa bảng `course_enrollments` và `courses`, nạp toàn bộ dữ liệu chỉ trong **1 câu truy vấn SQL duy nhất**.
  - *An toàn mặc định (Secure by Default):* Dữ liệu không hợp lệ không bao giờ xuất hiện trong bộ nhớ ứng dụng.

#### Câu 4: Trong Java Collections Framework và Mockito, tại sao `Set.of(A, B)` và `List.of(A, B)` không bao giờ equals nhau? Làm thế nào để viết stubbing an toàn cho các tham số kiểu `Collection<T>`?
Trả lời:
- **Nguyên nhân theo đặc tả Java Collections Framework:**
  - Theo hợp đồng của Java (`java.util.Collection`), interface `Set` định nghĩa phương thức `equals(Object o)` như sau: Một đối tượng chỉ có thể bằng một `Set` nếu đối tượng đó cũng là một thể hiện của `Set` (`o instanceof Set`).
  - Tương tự, interface `List` định nghĩa: Một đối tượng chỉ bằng một `List` nếu nó là thể hiện của `List` (`o instanceof List`).
  - Do đó, phép so sánh `Set.of(1, 2).equals(List.of(1, 2))` luôn trả về `false`, bất kể các phần tử bên trong giống hệt nhau.
- **Ảnh hưởng đến Mockito Strict Stubbing:**
  - Khi mock một method nhận tham số `Collection<T>` (ví dụ `existsByUserIdAndCourseIdAndStatusIn(..., Collection<EnrollmentStatus> statuses)`):
  - Nếu test code stub bằng `eq(List.of(ACTIVE, COMPLETED))` nhưng service thật truyền vào `Set.of(ACTIVE, COMPLETED)`, Mockito sẽ so sánh `equals()` giữa hai tham số. Vì kết quả là `false`, Mockito xem đây là lời gọi không khớp stubbing và ném lỗi `PotentialStubbingProblem: Strict stubbing argument mismatch`.
- **Cách khắc phục:**
  1. *Cách 1 (Tốt nhất):* Trong test, truyền đúng hằng số dùng chung của Policy: `eq(EnrollmentAccessPolicy.ACCESSIBLE_STATUSES)`. Cách này đảm bảo tính nhất quán tuyệt đối về kiểu dữ liệu và tham chiếu.
  2. *Cách 2:* Sử dụng matcher linh hoạt: `any()` hoặc `argThat(c -> c.containsAll(expectedList) && c.size() == expectedList.size())` để kiểm tra nội dung tập hợp mà không phụ thuộc vào kiểu cụ thể của Collection.



## Admin Teacher Read Isolation, Oracle Attack Prevention & Null-Safe Ownership Check (#415)

### 1. Tóm tắt ngắn gọn
- Kiểm toán và thực thi cô lập quyền sở hữu giảng viên (Teacher Ownership Isolation) trên toàn bộ 5 admin services: `CourseAdminServiceImpl`, `SectionAdminServiceImpl`, `LessonAdminServiceImpl`, `LessonResourceAdminServiceImpl`, và `QuizAdminServiceImpl`.
- Phát hiện và xử lý lỗ hổng đọc ngang (Horizontal Read Leak) trên `getCourse(Long id)`: Giảng viên có thể đọc chi tiết khóa học của giảng viên khác thông qua API admin do thiếu lời gọi `checkTeacherPermission` trên thao tác đọc.
- Phát hiện và xử lý lỗ hổng Oracle Attack trên `getQuizzes()`: Khi kết quả truy vấn rỗng (course/lesson chưa có quiz), giảng viên ngoại bang nhận 200 OK thay vì 403, cho phép dò quét sự tồn tại và trạng thái nội dung khóa học.
- Thiết kế helper method `resolveCourse(Quiz quiz)` giải phóng parent Course từ Quiz qua 2 đường (`quiz.getCourse()` hoặc `quiz.getLesson().getCourse()`), thống nhất logic truy xuất Course xuyên suốt toàn bộ thao tác CRUD quiz/question/answer.
- Bổ sung null-safe check trong `checkTeacherPermission()` và `checkDataIsolation()` của cả 5 service, ngăn chặn `NullPointerException` khi `course.getTeacher()` trả về null.
- Bảo toàn đặc quyền ADMIN và SUPER_ADMIN: Các vai trò này được phép truy cập toàn bộ tài nguyên trên hệ thống, chỉ TEACHER mới bị giới hạn trong phạm vi khóa học của mình.
- Xây dựng 12 integration tests trong `AdminTeacherIsolationIT` xác minh cô lập xuyên suốt 7 loại tài nguyên admin (course, section, lesson, resource, quiz, question, answer).

### 2. Kiến thức phỏng vấn liên quan
- **OWASP API Security Top 10:** Broken Object Level Authorization (BOLA), Horizontal Privilege Escalation, Information Disclosure via Side-Channel Oracle.
- **Multi-Tenant Security Architecture:** Data Isolation at Service Layer, Read-Write Symmetric Authorization, RBAC Privilege Bypass Preservation.
- **Defensive Programming:** Null-Safe Guard Pattern, NPE Prevention in `@ManyToOne` Relationships, Fail-Closed Authorization (Deny by Default).
- **Design Patterns:** Multi-Path Parent Resolution (`resolveCourse`), Centralized Authorization Guard, Empty-Result Pre-Check Pattern.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Trong hệ thống multi-tenant (nhiều giảng viên chia sẻ cùng platform), làm thế nào để kiểm toán và phát hiện lỗ hổng cô lập dữ liệu (Data Isolation Vulnerabilities) ở tầng Service Layer?
Trả lời:
- **Quy trình kiểm toán 4 bước:**
  1. *Inventory phase — Liệt kê toàn bộ endpoint admin:* Tìm tất cả các phương thức Service mà controller admin delegate tới. Mỗi endpoint nhận tham số ID (hoặc thuộc về một tài nguyên con liên kết đến Course/Lesson) đều là điểm kiểm tra.
  2. *Authorization guard verification — Xác minh sự hiện diện của hàm kiểm tra quyền:* Với mỗi phương thức, xác minh rằng có lời gọi `checkTeacherPermission(course)` hoặc `checkDataIsolation(course)` **trước** khi trả về kết quả hoặc thực thi thay đổi.
  3. *Read-Write symmetry check — Kiểm tra tính đối xứng:* Nếu `updateCourse(id)` có gọi authorization guard nhưng `getCourse(id)` thì không, đó là lỗ hổng đọc ngang (Horizontal Read Leak).
  4. *Empty-result edge case — Kiểm tra trường hợp kết quả rỗng:* Với endpoint listing có filter (`?courseId=X`), xác minh hành vi khi kết quả truy vấn rỗng. Nếu empty result bypass kiểm tra quyền → đó là lỗ hổng Oracle Attack.
- **Kiểm chứng bằng integration test:** Tạo 2 giảng viên A và B. A tạo tài nguyên. B gọi mọi endpoint admin với ID tài nguyên của A. Kết quả phải là 403 `DATA_ISOLATION_FORBIDDEN` cho mọi trường hợp không có ngoại lệ.

#### Câu 2: Giải thích lỗ hổng "Empty-Result Oracle Attack" trên endpoint listing admin và cách phòng chống?
Trả lời:
- **Cơ chế tấn công:**
  - Endpoint `GET /admin/quizzes?courseId={id}` kiểm tra quyền bằng cách lấy quiz đầu tiên từ kết quả truy vấn → resolve Course → kiểm tra ownership.
  - Khi course không có quiz (empty page), không có quiz nào để resolve → hệ thống bỏ qua kiểm tra quyền → trả về 200 OK với danh sách rỗng.
  - Kẻ tấn công quét tuần tự ID: 403 = "có dữ liệu, của người khác", 200 rỗng = "tồn tại nhưng chưa có quiz", 404 = "không tồn tại". Qua đó lập bản đồ cấu trúc nội dung toàn hệ thống.
- **Phòng chống — Parent Entity Pre-Check:**
  - Khi kết quả truy vấn rỗng VÀ người dùng không phải ADMIN/SUPER_ADMIN:
    1. Nạp thực thể cha từ database: `lessonRepository.findById(lessonId)` hoặc `courseRepository.findById(courseId)`.
    2. Tiếp tục thực thi `checkDataIsolation(parentCourse)`.
    3. Giảng viên ngoại bang luôn nhận 403 bất kể có dữ liệu hay không → triệt tiêu kênh bên.
  - Chỉ bypass bước pre-check này cho ADMIN/SUPER_ADMIN (vì họ có quyền truy cập toàn bộ).

#### Câu 3: Khi entity con (Quiz) có thể gắn vào entity cha (Course) qua nhiều đường khác nhau, bạn thiết kế cách xác định parent entity như thế nào để tránh code lặp lại và rủi ro sai lệch?
Trả lời:
- **Vấn đề — Dual Foreign Key Pattern:**
  - Quiz có 2 FK: `quiz.getCourse()` (quiz gắn trực tiếp vào khóa học) và `quiz.getLesson()` (quiz gắn vào bài học). Để xác định Course sở hữu quiz, phải duyệt qua 2 đường.
  - Nếu logic rẽ nhánh này lặp lại trong 15+ phương thức CRUD (createQuiz, updateQuiz, deleteQuiz, createQuestion, ...), code khó bảo trì và dễ bị lỗi khi thay đổi mô hình.
- **Giải pháp — Helper Method `resolveCourse(Quiz quiz)` (Single Resolution Point):**
  ```java
  private Course resolveCourse(Quiz quiz) {
      if (quiz == null) return null;
      if (quiz.getCourse() != null) return quiz.getCourse();
      if (quiz.getLesson() != null) return quiz.getLesson().getCourse();
      return null;
  }
  ```
  - Trả về null an toàn khi cả hai đường đều không có Course (edge case dữ liệu bất thường).
  - Mọi phương thức chỉ cần gọi `checkDataIsolation(resolveCourse(quiz))`.
  - Khi mô hình thay đổi (ví dụ thêm đường thứ 3: quiz gắn vào section), chỉ cần cập nhật `resolveCourse()` tại một nơi duy nhất.

#### Câu 4: Tại sao trong hàm kiểm tra cô lập dữ liệu multi-tenant, khi `course.getTeacher()` trả về null, nên trả về HTTP 403 Forbidden thay vì để NullPointerException lan truyền thành HTTP 500?
Trả lời:
- **Lý do bảo mật:**
  - HTTP 500 Internal Server Error thường đi kèm stack trace (nếu `@RestControllerAdvice` không xử lý đúng), rò rỉ tên package (`com.japaneselearning.module_course.service`), tên class, số dòng code → thông tin hữu ích cho kẻ tấn công.
  - Một Course không có teacher (orphan data) có thể là kết quả của dữ liệu di cư lỗi, script admin chạy thủ công, hoặc cascade delete không hoàn chỉnh. Kẻ tấn công có thể cố tình khai thác edge case này để gây crash hệ thống (Denial of Service).
- **Lý do thiết kế:**
  - Nguyên tắc "Deny by Default" (NIST SP 800-53): Khi không thể xác minh quyền sở hữu → mặc định từ chối truy cập.
  - HTTP 403 với mã lỗi `DATA_ISOLATION_FORBIDDEN` truyền đạt ngữ nghĩa chính xác: "Bạn không có quyền truy cập tài nguyên này" thay vì "Hệ thống gặp lỗi nội bộ".
  - Tuân thủ nguyên tắc "Fail Closed" (an toàn khi lỗi): Khi hàm authorization gặp trạng thái bất thường, luôn chọn kết quả từ chối truy cập thay vì cho phép truy cập.



## Course State Machine, Pricing Invariants & Publication Validation (#418)

### 1. Tóm tắt ngắn gọn

- Phát hiện và xử lý 3 lỗ hổng nghiêm trọng trong business logic quản lý khóa học:
  1. **Update Bypass**: Giảng viên bypass publication validation bằng cách gửi `status=PUBLISHED` qua `updateCourse` thay vì `publishCourse`
  2. **Missing State Machine**: Không có transition rules — khóa học có thể chuyển từ bất kỳ trạng thái nào sang bất kỳ trạng thái nào (DRAFT→HIDDEN, PUBLISHED→DRAFT, ARCHIVED→PUBLISHED)
  3. **Missing Pricing Invariants**: FREE course có giá dương, PAID course có giá zero/null, `salePrice > originalPrice`
- Thiết kế State Machine Pattern trực tiếp trong enum `CourseStatus` với method `canTransitionTo()`
- Implement pricing validation với strategy: **normalize** cho FREE (auto-fix), **reject** cho PAID (require explicit)
- Thêm curriculum publication readiness check: yêu cầu published sections + published lessons trước khi publish course
- 27 unit tests + 12 integration tests, tổng 246 backend + 226 ITs all PASSED

### 2. Kiến thức phỏng vấn liên quan

- **State Machine Pattern**: Encode transition rules vào domain model (enum) thay vì scatter if-else trong service layer. Single Source of Truth cho lifecycle management. Terminal state (ARCHIVED) đảm bảo data integrity.

- **Invariant Enforcement**: Business rules phải đúng tại MỌI thời điểm, không chỉ lúc create. Cross-field validation (courseType vs prices) không thể dùng Bean Validation annotations — phải implement ở service layer.

- **Update Bypass Prevention**: Nguyên tắc "All paths to the same state must go through the same validation gates." Generic update endpoint là attack vector phổ biến khi có dedicated state-change endpoints.

- **Publication Readiness**: Two-level validation (section + lesson). Dùng `EXISTS` subquery thay vì load entity graph để tối ưu performance. Database-level check đảm bảo atomicity.

- **Normalization vs Rejection Strategy**: Normalize khi chỉ có 1 cách fix hợp lệ (FREE → prices = 0), reject khi ambiguous (PAID + no price → error). Kết hợp cả hai tạo ra UX tốt + data integrity mạnh.

- **Layered Validation Architecture**: 3 tầng — DTO annotations (type checks) → Service methods (business logic) → Database constraints (safety net). Mỗi tầng bắt lỗi ở mức khác nhau.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Bạn đã thiết kế vòng đời (lifecycle) của entity Course như thế nào? Tại sao chọn cách encode vào enum thay vì dùng if-else trong service?
Trả lời:
- Tôi thiết kế state machine với 4 trạng thái: DRAFT → PUBLISHED → HIDDEN → ARCHIVED, trong đó ARCHIVED là terminal state
- Encode transition rules trực tiếp vào enum `CourseStatus` bằng method `canTransitionTo()` sử dụng pattern matching (switch expression)
- Lý do chọn enum: (1) **Single Source of Truth** — tất cả service methods dùng chung 1 nơi định nghĩa rules, tránh duplicate và inconsistency, (2) **Testability** — test transition rules độc lập không cần mock, (3) **Discoverability** — developer mới đọc enum là hiểu toàn bộ lifecycle
- Nếu transition rules phụ thuộc runtime context (quyền user, thời gian), sẽ cân nhắc dùng Spring State Machine framework

#### Câu 2: Bạn xử lý tình huống user bypass publication validation qua generic update endpoint như thế nào?
Trả lời:
- Phát hiện lỗ hổng: `updateCourse(PUT)` cho phép gửi `status=PUBLISHED` mà không chạy curriculum/pricing validation, bypass hoàn toàn `publishCourse(POST)`
- Nguyên tắc áp dụng: "Mọi đường dẫn đến cùng một state phải đi qua cùng validation gates"
- Giải pháp: thêm guard clause trong `updateCourse()` — detect status field change, validate state transition, và nếu target = PUBLISHED thì gọi cùng `validatePublicationRequirements()` + `validatePublicationCurriculum()` như `publishCourse()`
- Cân nhắc alternative: loại bỏ `status` khỏi `CourseUpdateReq` (strict hơn nhưng giảm API flexibility) — phù hợp cho public API

#### Câu 3: Giải thích cách bạn validate pricing rules khi courseType và prices có mối quan hệ ràng buộc lẫn nhau?
Trả lời:
- Đây là cross-field validation — không thể dùng Bean Validation annotations (`@NotNull`, `@Min`) vì chúng validate từng field độc lập
- Implement `validatePricing()` method ở service layer với 2 strategy:
  - **FREE course → Normalization**: auto-set `originalPrice = 0, salePrice = 0`. Lý do: chỉ có 1 cách fix hợp lệ, giảm friction cho client
  - **PAID course → Rejection**: throw error nếu `originalPrice <= 0` hoặc `salePrice > originalPrice`. Lý do: nhiều cách fix, cần client chỉ rõ intent
- Gọi `validatePricing()` ở cả `createCourse()` và `updateCourse()` — đảm bảo invariant đúng tại mọi thời điểm, không chỉ lúc create
- 3 error codes riêng (4029, 4030, 4031) để client biết chính xác field nào sai

#### Câu 4: Tại sao bạn dùng custom `@Query` với `EXISTS` subquery cho curriculum validation thay vì load entities rồi filter trong Java?
Trả lời:
- Cần kiểm tra: "Có ít nhất 1 lesson PUBLISHED trong 1 section PUBLISHED thuộc course này không?" — đây là boolean check, không cần dữ liệu chi tiết
- Dùng `EXISTS` subquery: database dừng scan ngay khi tìm thấy 1 matching row → O(1) best case
- Nếu load entities: phải fetch tất cả sections + lessons vào heap → O(N*M) memory + processing, hoàn toàn không cần thiết
- Bonus: query chạy trong 1 transaction, tránh race condition giữa load và check (ví dụ: lesson bị unpublish giữa lúc load section và check lesson)
- Trade-off: custom query khó maintain hơn khi schema thay đổi — nhưng cho readiness check kiểu này, performance benefit vượt trội

#### Câu 5: Làm thế nào để đảm bảo các thay đổi mới (state machine, pricing) không phá vỡ teacher ownership isolation đã có?
Trả lời:
- Thiết kế test theo **layered approach**: tách unit tests và integration tests thành nested classes riêng biệt
- Trong mỗi test class mới (`CourseAdminServiceImplTest`, `CoursePublishValidationIT`), có nested class `TeacherIsolationTest` riêng — verify rằng teacher A không thể publish/update/hide course của teacher B
- Các validation methods (`validatePricing`, `validatePublicationCurriculum`) chỉ được gọi SAU `getCourseWithOwnershipCheck()` — ownership check là gate đầu tiên
- Chạy full test suite (246 unit + 226 IT) sau mỗi thay đổi để detect regression sớm
- Nguyên tắc: thêm validation mới phải **stack lên** ownership check, không thay thế nó


---

## Idempotent Order Creation, Pessimistic Locking & Concurrency Protection (#421)

### 1. Tóm tắt ngắn gọn

- Phát hiện và xử lý 2 lỗ hổng trong flow tạo đơn hàng:
  1. **Race Condition**: 2 concurrent requests từ cùng user cho cùng course đều pass `existsByUserIdAndCourseIdAndStatus` check → duplicate PENDING orders (TOCTOU vulnerability)
  2. **Thiếu Idempotency**: Network retry, double-click tạo duplicate orders — không phân biệt được retry vs request mới
- Implement **Pessimistic Lock** (`SELECT FOR UPDATE` trên user row) để serialize concurrent order creation per user
- Implement **Idempotency Key Pattern** scoped theo `(user_id, idempotency_key)` với unique constraint
- **Defense in Depth**: `saveAndFlush()` + catch `DataIntegrityViolationException` làm safety net
- Server-owned price snapshot preserved — client không ảnh hưởng pricing
- 248 backend + 168 frontend tests ALL PASSED, 6 concurrency/idempotency integration tests mới

### 2. Kiến thức phỏng vấn liên quan

- **Idempotency Key Pattern**: Client-provided key scoped theo user, lưu trong database với unique constraint. Retry detection: same key + same context = return existing; same key + different context = 409 Conflict. Industry standard cho payment APIs (Stripe, PayPal).

- **Pessimistic vs Optimistic Locking**: Pessimistic (`SELECT FOR UPDATE`) — blocking, simple, no retry logic needed. Optimistic (`@Version` + retry) — non-blocking, complex, cần retry at caller. Chọn pessimistic khi: write contention thấp, business logic phức tạp sau lock, retry cost cao.

- **TOCTOU (Time-of-Check to Time-of-Use)**: Race condition khi check + act không atomic. Default `READ_COMMITTED` isolation cho phép concurrent reads trước bất kỳ write nào committed. Giải pháp: serialize (lock), hoặc detect-and-recover (constraint + re-check).

- **Defense in Depth**: Application lock (primary) + database constraint (safety net) + graceful degradation (catch + re-check). `saveAndFlush()` force immediate INSERT để catch `DataIntegrityViolationException` trong method scope.

- **Lock Target Selection**: Lock trên entity chưa tồn tại → lock parent entity (user). Business rule scoped theo user → user row là natural lock target. Trade-off: serialize toàn bộ order creation per user (acceptable vì hold time ~50ms).

- **Server-Owned Price Snapshot**: Authoritative pricing từ server (Course entity), không từ client request. Immutable trong order — thay đổi giá sau khi tạo order không ảnh hưởng order đã tạo.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Bạn giải quyết race condition khi 2 concurrent requests tạo đơn hàng từ cùng user cho cùng course như thế nào?
Trả lời:
- **Vấn đề**: `existsByUserIdAndCourseIdAndStatus` check chạy trong `READ_COMMITTED` isolation — 2 transactions cùng đọc "chưa có PENDING order" → cả 2 tạo duplicate
- **Giải pháp**: `SELECT ... FOR UPDATE` trên user row — serialize toàn bộ order creation per user. Thread đầu tiên giành lock → check + create + commit → release lock → thread tiếp theo check → thấy existing order → rejected
- **Lý do lock user row**: Order chưa tồn tại tại thời điểm cần lock, nhưng user row luôn tồn tại. Business rule "one pending order per course per user" scoped theo user → user là natural lock granularity
- **Trade-off**: Blocking threads, nhưng hold time ngắn (~50ms per order creation). Nếu scale ra multi-database, sẽ cần distributed lock (Redis SETNX)

#### Câu 2: Idempotency key của bạn scoped như thế nào? Tại sao không dùng global unique key?
Trả lời:
- Scope theo `(user_id, idempotency_key)` — unique constraint trên cặp này
- **Tại sao không global**: User A và User B hoàn toàn independent — nếu cả 2 dùng cùng UUID (xác suất gần 0, nhưng vẫn possible), global unique sẽ reject 1 trong 2 → false conflict
- **Per-user scope**: Mỗi user có "namespace" riêng cho keys. Key chỉ cần unique trong scope của 1 user — đủ để detect retry (same user, same key, same intent)
- **NULL handling**: `idempotencyKey = NULL` là opt-out — request luôn tạo order mới, backward compatible với clients chưa implement idempotency

#### Câu 3: Phân biệt giữa idempotent retry và key reuse conflict — khi nào trả về existing order, khi nào throw error?
Trả lời:
- **Idempotent retry** (same key + same courseId): Client retry cùng purchase intent → return existing order với cùng price snapshot, order items, status. HTTP 200 OK — client không cần phân biệt giữa "tạo mới" và "retry thành công"
- **Key reuse conflict** (same key + different courseId): Client cố reuse key đã dùng cho course khác → HTTP 409 Conflict với error code `ORDER_IDEMPOTENCY_KEY_CONFLICT`. Đây là application-level error, không phải server error
- **Lý do phân biệt**: Nếu chỉ check key mà không check context, key reuse sẽ trả về order cũ cho course cũ — client nghĩ đang mua course B nhưng nhận order cho course A. Kiểm tra cả key VÀ context đảm bảo semantic correctness

#### Câu 4: Tại sao bạn dùng `saveAndFlush()` thay vì `save()`? Giải thích vai trò của `DataIntegrityViolationException` trong flow này.
Trả lời:
- `save()` defer INSERT đến transaction commit → `DataIntegrityViolationException` throw ở commit time, **ngoài method scope** → không thể catch gracefully
- `saveAndFlush()` force INSERT ngay tại dòng gọi → exception throw tại chỗ → catch, re-query database, xác nhận duplicate, trả response phù hợp
- **Vai trò trong flow**: Pessimistic lock là primary protection (99% cases), database constraint là safety net. Nếu lock bị bypass (timeout, distributed setup), constraint vẫn prevent duplicate. Catch + re-check = graceful degradation — user không thấy 500 error
- **Cost**: Thêm 1 `SELECT` query khi hit constraint — xảy ra cực hiếm (~0.01% requests), acceptable cho data integrity

#### Câu 5: Concurrency test strategy của bạn — bạn verify serialization behavior bằng cách nào trong integration test?
Trả lời:
- **Test pattern**: `CountDownLatch` (barrier đồng bộ) + `ExecutorService` (10 threads) + `AtomicInteger` (atomic counters)
- **Flow**: 10 threads cùng đợi tại `CountDownLatch.await()` → `countDown()` → tất cả start gần như đồng thời → mỗi thread gọi `createOrder()` → collect results (success/failure)
- **Assertion cho different keys**: Exactly 1 success (thread đầu tiên pass one-pending-order check), 9 failures (PENDING order đã tồn tại). Verify bằng `AtomicInteger` counters
- **Assertion cho same key**: All successes return same orderId (idempotent response). Verify bằng `Set<Long>` — size = 1
- **Quan trọng**: Test chạy trên real database (H2/TestContainers) với real transaction management — mock không thể test concurrency behavior


---

## Immediate Access-Token Revocation, Token Versioning & Bounded-Time Invalidation (#424)

### 1. Tóm tắt ngắn gọn

- **Vấn đề**: JWT access token không bị revoke khi account bị lock, deleted, password change, hoặc role change — user vẫn có quyền truy cập trong suốt TTL còn lại (15 phút)
- **Giải pháp**: Triển khai hệ thống revocation kép:
  - **Status-based**: Check `user.status != ACTIVE` → reject ngay (account lock/delete)
  - **Version-based**: Increment `token_version` → token cũ bị reject trong bounded time (password/role change)
- **Performance**: Multi-tier cache 3 lớp (L1 local in-memory 60s TTL → L2 Redis → L3 DB fallback) — không query DB on hot path
- **Root cause bug**: `@Modifying` không có `clearAutomatically = true` → Hibernate dirty-checking overwrite `token_version` tăng về lại 1 sau commit
- **Test isolation bug**: `SecurityContextHolder` thread-local leak giữa direct service call và MockMvc HTTP call → JwtFilter skip toàn bộ
- **Kết quả**: 254 backend tests PASS, 5 security integration tests xác nhận revocation ngay lập tức

### 2. Kiến thức phỏng vấn liên quan

- **Token Versioning vs Blacklist**: Versioning không query external store on hot path (L1 cache), nhưng bounded-time (not immediate). Blacklist immediate nhưng cần Redis/DB query mỗi request — triệt tiêu stateless benefit.
- **Multi-Tier Cache Hierarchy**: L1 in-process ConcurrentHashMap (fastest, per-node) → L2 Redis (cross-node) → L3 DB (source of truth). Invalidation pattern: evict L1+L2 khi state thay đổi → next miss reload from L3.
- **`@Modifying` JPA Pitfall**: JPQL UPDATE bypass entity lifecycle → JPA cache stale → dirty-checking overwrite. Fix: `clearAutomatically = true, flushAutomatically = true`.
- **SecurityContextHolder Thread-Local Leak**: MockMvc cùng thread → leaked authentication → JwtFilter skip. Fix: `clearSecurityContext()` trước mỗi MockMvc call.

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Làm thế nào bạn revoke JWT access token mà không phải query database trên mỗi request? So sánh với token blacklist approach.
Trả lời:
- **Chọn token versioning**: Nhúng `tokenVersion` vào JWT claim. DB lưu `token_version` cho mỗi user. Khi cần revoke: increment version trong DB, evict cache.
- **Filter check**: `isTokenActive(userId, tokenVersion, email)` → lookup `CachedSecurityState{tokenVersion, status}` qua L1 (60s TTL) → L2 Redis (optional) → L3 DB chỉ khi miss
- **vs Blacklist**: Blacklist lưu JTI của revoked tokens, check mỗi request → phải query Redis/DB on hot path → triệt tiêu stateless benefit. Token versioning không query on hot path, nhưng bounded-time (window = cache TTL). **Trade-off**: Nếu cần immediate revocation với token TTL dài → blacklist. Nếu bounded-time acceptable và performance quan trọng → versioning.
- **Revocation dual strategy**: Với lock/delete → check `status != ACTIVE` (immediate sau cache eviction + L3 reload). Với password/role → increment version (bounded time ≤ TTL).

#### Câu 2: Explain bug khi `@Modifying` JPQL UPDATE không có `clearAutomatically = true` trong cùng transaction.
Trả lời:
- **Flow**: Transaction T load `User{tokenVersion=1}` vào JPA persistence context (L1 cache). `@Modifying` JPQL UPDATE: DB `token_version = 2`. Nhưng entity trong memory vẫn `{tokenVersion=1}`.
- **Commit time**: Hibernate dirty-checking phát hiện entity `user` có thay đổi khác (status=DELETED) → flush toàn bộ dirty entity → generate `UPDATE users SET status='DELETED', token_version=1` → **overwrite token_version từ 2 về 1!**
- **Fix**: `@Modifying(clearAutomatically = true)` → clear persistence context sau JPQL → entity phải reload từ DB nếu cần tiếp tục dùng → consistent với DB state
- **`flushAutomatically = true`**: Flush pending changes trước JPQL → tránh pending state interfere với JPQL execution
- **Generalized rule**: Bất cứ khi nào dùng `@Modifying` JPQL UPDATE trong transaction đang quản lý entity liên quan, phải có `clearAutomatically = true` để tránh stale cache overwrite

#### Câu 3: Mô tả kiến trúc 3-tier security cache trong `TokenRevocationService`. Trade-off của từng layer là gì?
Trả lời:
- **L1 — Local In-Memory** (`ConcurrentHashMap<Long, CachedSecurityState>`):
  - TTL: 60s, per-node, không sharing
  - Ưu: Sub-millisecond lookup, no network, no serialization
  - Nhược: Per-node stale window (mỗi node evict độc lập), tốn heap memory, không survive restart
- **L2 — Redis** (optional/failover-safe):
  - TTL: 2x local TTL, cross-node
  - Ưu: Consistency across horizontal scaling, survive app restart
  - Nhược: Network latency (~1ms), Redis down = fallback to L3, serialization overhead
- **L3 — Database Fallback** (`userRepository.findById()`):
  - Source of truth, only on cache miss
  - Ưu: Always correct, no stale data
  - Nhược: Highest latency, connection pool pressure nếu miss rate cao
- **Invalidation**: `revokeUserTokens(userId)` evict L1 + L2 → next request misses → L3 reload → warm L1+L2 với fresh state

#### Câu 4: Tại sao test `accountDeletion_ImmediatelyRevokesAccessToken` nhận được 403 Forbidden thay vì 401 Unauthorized? Root cause là gì?
Trả lời:
- **Symptom**: MockMvc GET `/api/users/me` với JWT token sau khi `adminUserService.deleteUser()` trả về 403 (code 3003 `FORBIDDEN_ACCESS`) thay vì 401 (code 2012 `ACCESS_TOKEN_REVOKED`)
- **Root cause**: Test dùng `SecurityContextHolder.getContext().setAuthentication(adminAuth)` để call `deleteUser()`. Sau đó call `clearContext()`. Nhưng **MockMvc chạy trong cùng thread** — nếu `clearContext()` không gọi đúng, hoặc có issue với `TestSecurityContextHolder`, JwtAuthenticationFilter thấy `getAuthentication() != null` → **skip toàn bộ if-block** → không validate JWT, không check revocation → filterChain.doFilter() tiếp tục → `AnonymousAuthenticationFilter` không set anonymous (vì authentication không null) → endpoint nhận authentication từ leak → Spring Security throw `AccessDeniedException` → `CustomAccessDeniedHandler` → 403
- **Fix**: Clear cả `SecurityContextHolder.clearContext()` và `TestSecurityContextHolder.clearContext()` trong `@BeforeEach` và sau mỗi direct service call

#### Câu 5: Làm thế nào bạn handle trường hợp Redis không available trong `TokenRevocationService`? Hệ thống vẫn hoạt động đúng không?
Trả lời:
- **Redis failover strategy**: Mọi Redis operation được wrap trong try/catch. Nếu throw exception → `log.warn` → fall through to L3 (DB)
- **Read path**: L1 miss → try L2 Redis (IOException → warn) → L3 DB → warm L1 (không thể warm L2) → return state
- **Write path (invalidation)**: `evictUserSecurityState()` → L1 `remove` (always success) → try L2 `delete` (IOException → warn, skip) → tiếp tục
- **Hệ thống vẫn đúng**: Token revocation vẫn work — L1 evict ngay lập tức, L3 DB query trả về state mới. Nhưng **performance degraded**: mỗi request phải query DB thay vì Redis cho đến khi L1 warm lại (60s TTL)
- **Tradeoff**: Nếu Redis down, mỗi node query DB khi L1 miss → higher DB load. Chấp nhận được vì Redis down là exception, không phải norm. Redis recovery → automatic warm qua bình thường
- **Test verification**: `AccessTokenRevocationSecurityIT` chạy không có Redis (warning `Unable to connect to Redis`) nhưng vẫn PASS 5/5 — xác nhận graceful degradation


---

## API Payload Limits, Jakarta Validation Constraints & Quiz Structural Protection (#427)

### 1. Tóm tắt ngắn gọn

- **Audit & Constraint 25 Request DTOs**: Thêm `@Size`, `@Pattern` cho toàn bộ các trường chuỗi, mảng và danh sách (List/Set) trên 9 modules; ngăn chặn payload khổng lồ gây DoS / OOM.
- **Bảo toàn nội dung tiếng Nhật**: Cân chỉnh giới hạn hợp lý dựa trên đặc thù ký tự UTF-16/UTF-8 của tiếng Nhật (100K ký tự cho nội dung bài học, 50K cho mô tả khóa học, 5K cho câu hỏi và giải thích).
- **Quiz Structural Protection**: Kiểm soát cấu trúc bài thi ở Service layer — chặn nộp số câu trả lời vượt số câu hỏi đề thi, chặn nộp nhiều đáp án trên câu `SINGLE_CHOICE`/`TRUE_FALSE`, chặn chọn số đáp án vượt quá số phương án trên câu `MULTIPLE_CHOICE`.
- **Thứ tự Validation (Validation Precedence)**: Kiểm tra trùng lặp câu hỏi (`seenQuestionIds`) trước khi kiểm tra tổng số lượng (`answers.size > questions.size`) nhằm giữ đúng hợp đồng lỗi và không phá vỡ existing regression tests.
- **Chuẩn hóa GlobalExceptionHandler**: Bổ sung handlers cho `HttpMessageNotReadableException`, `MethodArgumentTypeMismatchException`, `MissingServletRequestParameterException`, `HandlerMethodValidationException`, và `MaxUploadSizeExceededException` — đảm bảo 100% response trả về định dạng `ApiResponse` chuẩn.
- **Production Server Limits**: Cấu hình `max-http-request-header-size` (16KB), `max-http-form-post-size` (2MB), và `max-swallow-size` (2MB) trong `application.yml`.
- **Kiểm thử toàn diện**: Viết mới `PayloadBoundaryIT` với 16 test cases covering boundaries, malformed JSON, abuse payloads, và Japanese character compatibility. Đạt 254 unit tests + 255 integration tests PASS.

### 2. Kiến thức phỏng vấn liên quan

- **Defense-in-Depth Validation**: Kết hợp Transport layer (Tomcat limits), Presentation/DTO layer (Jakarta Bean Validation `@Size`, `@Pattern`), và Domain/Service layer (Business structure integrity).
- **Character Encoding & Payload Sizing**: `String.length()` trong Java đếm UTF-16 code units. Ký tự CJK/tiếng Nhật chiếm 3 bytes trong UTF-8. Thiết kế payload size phải tính toán cân bằng giữa bảo mật và độ dài thực tế của tài liệu học thuật.
- **Pigeonhole Principle in Quiz Security**: Không thể chọn $K$ câu hỏi phân biệt từ tập $N$ câu hỏi nếu $K > N$ trừ khi có câu hỏi lặp lại hoặc câu hỏi ngoại lai. Do đó duplicate check và foreign ID check phải đi trước size comparison.
- **Exception Mapping in Spring 6 / Boot 3**: Xử lý thống nhất giữa `MethodArgumentNotValidException` (Spring MVC `@RequestBody`), `HandlerMethodValidationException` (Spring 6.1+ method params), và `HttpMessageNotReadableException` (Jackson parse failure).

### 3. Câu hỏi phỏng vấn có thể gặp

#### Câu 1: Tại sao phải validate kích thước payload ở cả 3 tầng (Web Server, DTO Bean Validation, Service Domain)? Chỉ dùng Bean Validation ở DTO có đủ không?
Trả lời:
- **Chỉ dùng DTO là không đủ**:
  - DTO chỉ validate tĩnh (syntax): `@Size(max = 200)` ngăn gửi 1,000 items, nhưng không biết bài thi cụ thể chỉ có 5 câu hỏi. Client vẫn có thể gửi 100 items (hợp lệ với DTO nhưng phá vỡ nghiệp vụ).
  - Headers không đi qua DTO: Ví dụ `Idempotency-Key` header nếu không validate riêng trong Controller sẽ bypass DTO validation.
- **Chỉ dùng Web Server (Tomcat) là không đủ**:
  - Giới hạn Tomcat áp dụng chung cho toàn bộ request bytes, không thể phân biệt: endpoint upload file tài liệu cần 100MB, còn endpoint login hay submit quiz chỉ cần vài KB.
- **Vai trò của từng tầng (Defense-in-Depth)**:
  1. *Web Server (Tomcat)*: Chặn sớm request khổng lồ (vượt quá 2MB form post hoặc 16KB header) từ tầng socket trước khi tốn RAM cấp phát cho JVM.
  2. *DTO Validation (Jakarta `@Size`, `@Pattern`)*: Chặn các trường chuỗi hoặc collection unbounded ngay khi deserialize, trả về 400 `VALIDATION_ERROR` kèm chi tiết field vi phạm.
  3. *Service Domain Validation*: Enforce tính toàn vẹn nghiệp vụ dựa trên dữ liệu thật từ DB (số câu hỏi, loại câu hỏi, quan hệ ownership).

#### Câu 2: Làm sao để bảo vệ hệ thống trước tấn công DoS qua JSON payload mà không ảnh hưởng đến dữ liệu tiếng Nhật phong phú (Kanji/Kana, Rich Lesson HTML)?
Trả lời:
- **Đặc thù ký tự tiếng Nhật**: Trong Java, `String.length()` đếm số `char` (UTF-16 code units). Một ký tự Kanji thông dụng (như 「私」, 「学」, 「生」) hay Hiragana/Katakana có length là 1, nhưng khi lưu DB hoặc truyền qua mạng dạng UTF-8 sẽ tốn 3 bytes.
- **Chiến lược cân chỉnh boundaries**:
  - Đối với các trường định danh/meta: giữ giới hạn vừa đủ (`title` max 255, `shortDescription` max 1,000, `note` max 1,000, `idempotencyKey` max 255).
  - Đối với nội dung bài học phong phú (`LessonCreateReq.content`): DB dùng kiểu `LONGTEXT`, cho phép tối đa 100,000 ký tự. Con số này tương đương ~300KB UTF-8, thừa sức chứa bài giảng ngữ pháp tiếng Nhật kèm markup HTML chi tiết, nhưng chặn đứng kẻ xấu gửi payload 50MB-100MB.
  - Đối với mô tả khóa học (`CourseCreateReq.description`): Giới hạn 50,000 ký tự.
- **Xác minh qua kiểm thử**: Viết test case `courseCreate_ValidJapaneseContent_PassesValidation` và `lessonCreate_ValidJapaneseRichContent_PassesValidation` trong `PayloadBoundaryIT` để chứng minh hệ thống chấp nhận mượt mà chuỗi tiếng Nhật có Kanji, Kana, và thẻ HTML định dạng mà không gặp lỗi validation.

#### Câu 3: Kể về một bài học thực tế về "Validation Ordering / Error Precedence" khi bạn thêm validation mới vào codebase có sẵn hàng trăm test cases.
Trả lời:
- **Bối cảnh**: Trong `QuizLearningServiceImpl.submitAttempt()`, chúng tôi thêm kiểm tra cấu trúc đề thi: `req.getAnswers().size() > questions.size()` ("Số lượng câu trả lời vượt quá số lượng câu hỏi...").
- **Vấn đề phát sinh**: Ngay khi chạy full test suite, test case `submitAttempt_DuplicateQuestionId_ThrowsInvalidRequest` bị FAIL. Trong test đó, đề thi có 1 câu hỏi, và request gửi lên 2 câu trả lời có cùng `questionId = 11`.
- **Nguyên nhân**: Vì overflow check được đặt trước duplicate check, khi request gửi lên 2 câu trả lời cho đề thi 1 câu hỏi, `answers.size()` (2) > `questions.size()` (1) kích hoạt trước, trả về lỗi "vượt quá số lượng" thay vì "chứa câu hỏi trùng lặp" mà test case đang assert.
- **Bài học rút ra**:
  - *Quy tắc ưu tiên*: Kiểm tra vi phạm cụ thể (Specific checks - như duplicate ID, foreign ID) phải được thực hiện trước kiểm tra tổng quát (General checks - như so sánh tổng số lượng).
  - *Quy trình phát triển an toàn*: Không bao giờ chỉ chạy test của class mình vừa viết. Luôn chạy toàn bộ regression suite (`mvn test`) để phát hiện các thay đổi ngầm định về error contract đối với các use cases hiện hữu.

#### Câu 4: Khi client gửi JSON sai định dạng (malformed JSON) hoặc sai kiểu dữ liệu query param, làm thế nào để đảm bảo hệ thống không bị lộ stack trace và luôn trả về chuẩn `ApiResponse`?
Trả lời:
- **Bắt `HttpMessageNotReadableException`**:
  - Khi client gửi JSON bị cắt cụt (truncated JSON) hoặc cú pháp hỏng, Jackson parser ném ra exception này trước khi request chạm tới Controller method.
  - Nếu không bắt, Spring Boot mặc định sẽ trả về response body chứa trace message nội bộ của Jackson (lộ cấu trúc code và package).
  - Fix: Thêm `@ExceptionHandler(HttpMessageNotReadableException.class)` trong `GlobalExceptionHandler`, log warning nội bộ và trả về `ApiResponse.error(ErrorCode.INVALID_REQUEST.getCode(), "Dữ liệu yêu cầu không hợp lệ hoặc sai định dạng JSON")`.
- **Bắt `MethodArgumentTypeMismatchException`**:
  - Xảy ra khi path variable hoặc query param sai kiểu (ví dụ `/quizzes/abc` thay vì `/quizzes/123`).
  - Trả về `400 BAD_REQUEST` với message thân thiện: `"Tham số 'id' có giá trị không hợp lệ"`.
- **Bắt `MaxUploadSizeExceededException`**:
  - Khi upload file vượt quá dung lượng cấu hình `100MB`, Spring ném exception này.
  - Bắt và map về HTTP 413 `PAYLOAD_TOO_LARGE` kèm message: `"Kích thước tệp tải lên vượt quá giới hạn cho phép"`.

#### Câu 5: Khi nhận request nộp bài thi (Quiz Submit), bạn thiết kế validation như thế nào để ngăn chặn gian lận cấu trúc đề thi (Structural Manipulation)?
Trả lời:
- **Kiểm tra 4 lớp tại Service**:
  1. *Null/Empty check*: Danh sách answers không được rỗng.
  2. *Duplicate check*: Duyệt qua tập `seenQuestionIds` bằng `HashSet.add()`. Nếu duplicate → reject ngay để ngăn client gửi nhiều câu trả lời cho cùng một câu hỏi hòng bypass logic tính điểm.
  3. *Membership check*: Mọi `questionId` trong payload phải nằm trong tập `quizQuestionIds` của quiz hiện tại. Chặn việc nhúng câu hỏi của quiz khác vào.
  4. *Overflow check*: Số lượng phần tử `answers` không được lớn hơn tổng số câu hỏi `questions.size()`.
- **Kiểm tra theo QuestionType (Cardinality check)**:
  - Với câu hỏi `SINGLE_CHOICE` hoặc `TRUE_FALSE`: Client chỉ được phép nộp tối đa 1 đáp án (`effectiveAnswerIds.size() <= 1`). Nếu client gửi mảng nhiều đáp án → reject với lỗi `"Câu hỏi lựa chọn đơn không được chọn nhiều đáp án"`.
  - Với câu hỏi `MULTIPLE_CHOICE`: Số lượng đáp án đã chọn không được vượt quá số phương án thực tế của câu hỏi (`effectiveAnswerIds.size() <= questionAnswers.size()`).
  - Với câu hỏi tự luận ngắn: `userAnswerText` không được vượt quá 1,000 ký tự.

---

## Append-Only Audit Trail, Tamper-Resistant Security Architecture & Sensitive Data Redaction (#430)

#### Câu 1: Tại sao hệ thống cần một cơ chế Audit Trail có cấu trúc lưu vào database riêng biệt thay vì chỉ dùng log thông thường qua Logback / SLF4J?
Trả lời:
- **Khác biệt về mục đích sử dụng**:
  - *Application Logs (Logback/SLF4J)*: Phục vụ kỹ sư phần mềm gỡ lỗi (debugging), theo dõi hiệu năng hệ thống (APM), và cảnh báo lỗi hệ thống. Log này thường bị xoay vòng (log rotation) sau vài ngày và có thể bị xóa theo chu kỳ.
  - *Audit Trail*: Phục vụ mục đích pháp lý, điều tra số (Forensics), tuân thủ kiểm toán (SOC 2, ISO 27001, PCI-DSS) và phát hiện gian lận nội bộ. Dữ liệu này phải được lưu trữ tối thiểu từ 1 đến 7 năm (đối với giao dịch tài chính).
- **Khác biệt về khả năng truy vấn và báo cáo**:
  - Audit Trail được cấu trúc hóa thành bảng quan hệ (`audit_logs`) với các chỉ mục quan trọng: `actor_id`, `action`, `target_type/target_id`, `correlation_id`, `created_at`.
  - Quản trị viên và bộ phận an ninh có thể lọc chính xác: "User X đã thực hiện những thao tác gì trong khoảng thời gian Y?", hoặc "Đơn hàng Z đã trải qua những trạng thái nào và ai can thiệp?" thông qua API quản trị `GET /api/v1/admin/audit-logs`.
- **Non-repudiation (Tính không thể chối bỏ)**:
  - Bản ghi audit lưu lại actor ID, vai trò, IP người gọi, User-Agent, kết quả (SUCCESS/FAILURE) và correlation ID tương ứng với HTTP trace header `X-Correlation-ID`.

#### Câu 2: Em thiết kế kiến trúc bảo vệ tính bất biến (Append-Only) và chống sửa/xóa audit log như thế nào?
Trả lời:
Hệ thống triển khai mô hình bảo vệ 4 lớp (Defense in Depth):
1. **Lớp JPA Entity (`@Immutable`)**:
   - Thực thể `AuditLog` được đánh dấu annotation `@org.hibernate.annotations.Immutable`.
   - Hibernate loại bỏ hoàn toàn cơ chế dirty-checking đối với thực thể này và từ chối phát sinh câu lệnh SQL `UPDATE`.
2. **Lớp Spring Data Repository (`AuditLogRepository`)**:
   - Ghi đè toàn bộ các phương thức xóa (`delete()`, `deleteById()`, `deleteAll()`, `deleteAllById()`).
   - Ném trực tiếp `UnsupportedOperationException("Audit logs are append-only...")` ngay khi có code cố tình gọi các method này.
3. **Lớp Controller & API Contract**:
   - Controller quản trị (`AdminAuditLogController`) chỉ duy nhất cung cấp phương thức `GET /api/v1/admin/audit-logs`.
   - Tuyệt đối không expose bất kỳ endpoint nào nhận `PUT`, `PATCH` hoặc `DELETE`. Endpoint được bảo vệ bằng `@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")`.
4. **Lớp Database User Privileges (Production Hardening)**:
   - User database mà ứng dụng backend sử dụng để kết nối chỉ được cấp quyền `INSERT` và `SELECT` trên bảng `audit_logs` (thu hồi `UPDATE` và `DELETE`).
   - Định kỳ, dữ liệu audit cũ được snapshot sang kho lưu trữ bất biến (WORM Storage / S3 Object Lock) để lưu trữ theo chính sách lưu trữ (Retention Policy).

#### Câu 3: Khi nào dùng ghi Audit đồng bộ (`REQUIRES_NEW`) và khi nào dùng ghi bất đồng bộ (`@Async`)? Em xử lý trường hợp Thread Pool bị đầy hoặc server shutdown ra sao?
Trả lời:
- **Ghi đồng bộ (`REQUIRES_NEW`)**:
  - Dành cho các hành động có mức độ nhạy cảm cao về bảo mật, tài chính và danh mục: đổi mật khẩu (`PASSWORD_CHANGE`), khóa tài khoản (`USER_LOCK`), phân quyền Admin (`USER_ROLE_UPDATE`), xóa khóa học (`COURSE_DELETE`), xuất bản khóa học (`COURSE_PUBLISH`), xử lý IPN thanh toán (`PAYMENT_IPN_PROCESSED`), kích hoạt quyền học (`ENROLLMENT_ACTIVATE`).
  - Dùng `REQUIRES_NEW` để đảm bảo ngay cả khi transaction cha bị ném exception và rollback (ví dụ đổi mật khẩu sai), bản ghi audit ghi nhận nỗ lực thất bại vẫn được commit độc lập vào cơ sở dữ liệu.
- **Ghi bất đồng bộ (`@Async("auditExecutor")`)**:
  - Dành cho các sự kiện tần suất cao hoặc không ảnh hưởng trực tiếp đến trạng thái bảo mật của hệ thống: đăng nhập (`AUTH_LOGIN`), làm mới token (`AUTH_REFRESH_TOKEN`), đăng xuất (`AUTH_LOGOUT`), tạo đơn hàng nháp (`ORDER_CREATE`).
  - Tách luồng giúp giảm thời gian phản hồi (latency) của request xuống mức tối đa.
- **Xử lý quá tải Thread Pool**:
  - Thread pool `auditExecutor` được cấu hình `CallerRunsPolicy()`. Khi hàng đợi (queue capacity = 1000) và số worker threads (max = 16) bị bão hòa, nhiệm vụ ghi audit sẽ do chính Tomcat worker thread đang gọi tự thực thi.
  - Cơ chế này tạo ra Backpressure tự nhiên giúp làm chậm client gửi request mà **không bao giờ làm rớt (drop) bất kỳ bản ghi audit nào**.
- **Xử lý Graceful Shutdown**:
  - Cấu hình `setWaitForTasksToCompleteOnShutdown(true)` và `setAwaitTerminationSeconds(30)` để đảm bảo khi ứng dụng nhận tín hiệu `SIGTERM`, server sẽ chờ tối đa 30 giây để hoàn tất các tác vụ audit đang xếp hàng trước khi tắt JVM.

#### Câu 4: Làm thế nào để loại bỏ dữ liệu nhạy cảm (mật khẩu, token JWT, số thẻ thanh toán) trước khi ghi vào nhật ký kiểm toán?
Trả lời:
- **Rủi ro rò rỉ**: Nếu metadata lưu JSON thô của request, kẻ xấu có thể trích xuất mật khẩu của người dùng hoặc token xác thực từ chính bảng audit.
- **Giải pháp `AuditDataRedactor`**:
  - *Recursive Key Traversal*: Duyệt đệ quy qua các cấu trúc Map, List, Object. Nếu key trùng với danh sách từ khóa nhạy cảm (`password`, `secret`, `token`, `cookie`, `cvv`, `card`, `credential`) → thay thế giá trị bằng `"[REDACTED]"`.
  - *Regex Token Detection*: Sử dụng Regular Expression quét chuỗi giá trị. Nếu chuỗi có định dạng JWT (`Bearer eyJ...` hoặc `eyJ...`) → thay thế bằng `"[REDACTED_JWT]"`.
  - *Regex Card Detection*: Quét các chuỗi số từ 13 đến 19 chữ số tương ứng với thẻ tín dụng/ghi nợ → thay thế bằng `"[REDACTED_CARD]"`.
  - *Safe Serialization Fallback*: Bọc quá trình serialize Jackson trong `try-catch`, nếu gặp lỗi chuyển đổi object phức tạp sẽ fallback về `{"redaction_error": "failed_to_serialize"}` thay vì ném exception làm gãy luồng xử lý.

#### Câu 5: Kể về một lỗi kỹ thuật phức tạp bạn gặp phải khi tích hợp Audit Trail vào hệ thống và cách giải quyết?
Trả lời:
- **Lỗi 1: Xung đột Transaction lồng nhau trong `OrderServiceImpl` (H2 Concurrency Deadlock)**:
  - *Hiện tượng*: Khi chạy integration test đa luồng tạo đơn hàng trùng Idempotency Key, transaction cha cố gắng rollback khi chạm `DataIntegrityViolationException`, nhưng JDBC ném lỗi `JpaSystemException: Unable to rollback against JDBC Connection - Connection is closed`.
  - *Nguyên nhân*: Lệnh `auditService.record()` đồng bộ (`REQUIRES_NEW`) được đặt bên trong khối `try` ngay sau `saveAndFlush()`. Việc mở một transaction/connection con độc lập trong khi connection cha đang giữ lock chưa commit gây xung đột trạng thái kết nối trên H2.
  - *Giải pháp*: Tách việc ghi audit ra ngoài khối `try-catch` kiểm tra xung đột đơn hàng và chuyển sang gọi `auditService.recordAsync()`. Đơn hàng được commit/idempotent xong mới dispatch audit event bất đồng bộ.
- **Lỗi 2: `LazyInitializationException` khi phát hiện Token Reuse**:
  - *Hiện tượng*: Khi phát hiện refresh token bị sử dụng lại, hệ thống gọi `revokeUserSessions(userId)` rồi cố gắng lấy email của user qua `refreshToken.getUser().getEmail()` để ghi audit → văng `LazyInitializationException: could not initialize proxy - no Session`.
  - *Nguyên nhân*: Method `revokeUserSessions()` sử dụng `@Modifying(clearAutomatically = true)` trong repository, làm xóa sạch Session Hibernate. Proxy `User` chưa nạp sẵn trường email bị mất session liên kết.
  - *Giải pháp*: Trích xuất `userId` nguyên thủy trước khi revoke sessions. Không cố truy cập lazy getter `.getUser().getEmail()`, mà để `AuditServiceImpl.enrichEventContext()` tự truy vấn thông tin user độc lập qua `userRepository.findById(userId)`.


---

## Gamification Concurrency, Idempotent XP Rewards & Pessimistic Lock Serialization (#433)

#### Câu 1: Tại sao pattern Read-Modify-Write lại nguy hiểm cho việc cộng điểm (score accumulation) trong hệ thống gamification?

Trả lời:
- **Read-Modify-Write** gồm 3 bước: (1) đọc giá trị hiện tại từ DB, (2) tính toán giá trị mới trong ứng dụng, (3) ghi lại. Khi hai thread thực hiện đồng thời:
  - Thread A đọc `totalXp = 100`, tính `100 + 50 = 150`.
  - Thread B cũng đọc `totalXp = 100` (chưa thấy update của A), tính `100 + 50 = 150`.
  - Cả hai ghi `150` → **mất 50 XP** (Lost Update).
- **Giải pháp trong project**:
  - *Pessimistic Lock trên User row*: `userRepository.findByIdForUpdate(userId)` ở đầu `addXp()` serialize mọi thao tác per-user. Thread B phải chờ Thread A commit xong mới được vào.
  - *Pessimistic Lock trên UserScore*: `findByUserIdAndPeriodTypeAndPeriodValueForUpdate()` với `@Lock(PESSIMISTIC_WRITE)` đảm bảo mỗi thread đọc giá trị `totalXp` mới nhất.
  - *Kết quả*: Test `testConcurrentAddXp_NoLostUpdates` chạy 20 threads đồng thời, tổng XP cuối cùng luôn chính xác 100%.

#### Câu 2: Giải thích pattern Pessimistic Row Lock Serialization. Tại sao lock bản ghi User thay vì lock từng bảng con (activities, scores, streak)?

Trả lời:
- **Ancestor Row Lock**: Thay vì lock N bảng con riêng lẻ (learning_activities, user_scores cho 3 period types, streak field), ta lock 1 bản ghi User ở đầu transaction. Mọi thread cùng userId phải serialize qua cổng này.
- **Lý do chọn lock User**:
  - *Đơn giản hóa*: 1 lock thay vì N locks → code dễ hiểu, dễ maintain.
  - *Loại bỏ deadlock*: Khi có nhiều locks, thứ tự acquire khác nhau giữa các code paths có thể gây deadlock. 1 lock = 0 deadlock risk.
  - *Phạm vi bảo vệ toàn diện*: Bao phủ cả idempotency check, activity insert, score update, streak, và level — tất cả trong 1 critical section.
- **Throughput không bị ảnh hưởng**: Mỗi user có lock riêng. User A cộng XP không block User B. Chỉ concurrent requests cho cùng userId mới serialize.
- **Pattern tái sử dụng**: Đây là cùng pattern đã dùng trong `OrderServiceImpl` cho idempotent order creation. Khi codebase đã có pattern này, áp dụng lại cho gamification giảm cognitive load cho team.

#### Câu 3: Two-Tier Idempotency Defense là gì? Tại sao cần cả application check lẫn database constraint?

Trả lời:
- **Tầng 1 — Application Check (Fast Path)**:
  - `existsByUserIdAndActivityTypeAndReferenceId()` kiểm tra nhanh xem activity đã tồn tại chưa.
  - Xử lý 99.9% trường hợp (request đơn lẻ, user click 1 lần).
  - Ưu điểm: Nhanh, không cần exception handling.
- **Tầng 2 — Database Constraint (Safety Net)**:
  - `UNIQUE (user_id, activity_type, reference_id)` trên bảng `learning_activities`.
  - Bắt 0.1% trường hợp khi hai request vượt qua tầng 1 cùng lúc (TOCTOU race condition).
  - Application bắt `DataIntegrityViolationException` → skip gracefully, không crash.
- **Tại sao cần cả hai?**:
  - Chỉ tầng 1 → race condition (TOCTOU): hai thread cùng đọc "không tồn tại", cùng insert.
  - Chỉ tầng 2 → mọi duplicate request đều gây exception + rollback → tốn tài nguyên database, log đầy cảnh báo.
  - Cả hai tầng → tối ưu hiệu năng (tầng 1) + đảm bảo an toàn tuyệt đối (tầng 2).
- **Lưu ý kỹ thuật**: Bắt buộc dùng `saveAndFlush()` thay vì `save()` để exception xảy ra trong phạm vi `try-catch`. `save()` chỉ đưa vào persistence context, violation chỉ xảy ra khi transaction commit — ngoài `try-catch`.

#### Câu 4: Giải thích NULL semantics trong SQL unique constraints. Tại sao FLASHCARD_REVIEWED với referenceId = null được phép lặp lại?

Trả lời:
- **ANSI SQL quy định**: `NULL` biểu diễn "không xác định" (unknown). Bất kỳ phép so sánh nào với NULL đều trả về UNKNOWN (không phải TRUE, không phải FALSE). Do đó `NULL != NULL` → unique constraint không thể xác định hai hàng có cùng giá trị NULL "trùng nhau".
- **Ứng dụng trong gamification**:
  - `(1, 'LESSON_COMPLETED', 42)` + `(1, 'LESSON_COMPLETED', 42)` → **chặn** (cả 3 cột đều non-NULL, so sánh bằng → duplicate).
  - `(1, 'FLASHCARD_REVIEWED', NULL)` + `(1, 'FLASHCARD_REVIEWED', NULL)` → **cho phép** (cột referenceId là NULL → không thể so sánh → không xác định là duplicate).
- **Đây là hành vi đúng**: User được phép ôn flashcard nhiều lần mỗi ngày và nhận XP mỗi lần. Lesson/quiz chỉ cộng XP 1 lần.
- **Kiểm chứng**: `GamificationMigrationH2IT` test cả hai trường hợp trên H2 database. MySQL InnoDB (production) cũng tuân thủ ANSI SQL NULL semantics cho unique indexes.
- **Cảnh báo về PostgreSQL**: PostgreSQL cho phép thay đổi hành vi NULL trong unique index với `NULLS NOT DISTINCT` (PG 15+). Nếu migrate sang PostgreSQL trong tương lai, cần kiểm tra lại.

#### Câu 5: Làm thế nào để viết integration test phát hiện và chứng minh race condition trong gamification?

Trả lời:
- **Chiến lược test concurrency**: Sử dụng `CountDownLatch` + `ExecutorService` để đảm bảo N threads bắt đầu gần như đồng thời:
  ```java
  CountDownLatch startLatch = new CountDownLatch(1);
  ExecutorService executor = Executors.newFixedThreadPool(N);
  for (int i = 0; i < N; i++) {
      executor.submit(() -> {
          startLatch.await(); // tất cả threads chờ tại đây
          scoringService.addXp(userId, activityType, xp, referenceId, ...);
      });
  }
  startLatch.countDown(); // mở cổng → N threads chạy đồng thời
  executor.shutdown();
  executor.awaitTermination(30, TimeUnit.SECONDS);
  ```
- **Assertion cho idempotency**: Sau khi N threads chạy xong, kiểm tra `COUNT(*)` trên `learning_activities` chỉ = 1 cho reference-based activity.
- **Assertion cho no-lost-updates**: Kiểm tra `totalXp` cuối cùng = `N * xpPerActivity` (nếu mỗi thread cộng activity khác nhau) hoặc = `1 * xpPerActivity` (nếu cùng activity).
- **Assertion cho streak**: Kiểm tra streak chỉ tăng 1, không phải N.
- **Tại sao không dùng unit test cho concurrency?**: Unit test với mock không thể phát hiện race condition thực sự vì mock không có database lock, transaction isolation, hay network latency. Integration test chạy trên database thật (H2 in-memory) mới reproduce được timing-dependent bugs.

---

## Bounded Pagination, Deterministic Ordering & Safe Limit Validation (#436)

#### Câu 1: Tại sao việc trả về danh sách không giới hạn (unbounded collections) như `List<T>` trong các API người dùng lại bị coi là anti-pattern và rủi ro bảo mật?

Trả lời:
- **Nguy cơ cạn kiệt tài nguyên (OutOfMemory / Resource Exhaustion)**: Khi dữ liệu của một thực thể (ví dụ: lịch sử bài kiểm tra, lịch sử giao dịch) tăng dần theo thời gian, một câu lệnh `SELECT * WHERE user_id = ?` nạp toàn bộ thực thể vào bộ nhớ Hibernate Session và biến thành payload JSON khổng lồ. Kẻ xấu có thể cố tình tạo ra lượng lớn bản ghi để ép máy chủ backend crash vì `OutOfMemoryError`.
- **Độ trễ khó đoán định (Unpredictable Latency)**: Thời gian truy vấn cơ sở dữ liệu và thời gian truyền tải qua mạng tỷ lệ thuận với số lượng bản ghi. Một API lúc đầu chạy mất 20ms nhưng sau vài tháng có thể mất 3-5 giây nếu không phân trang.
- **Tiêu tốn pin và tài nguyên thiết bị di động**: Client di động phải parse những chuỗi JSON hàng chục Megabytes trong khi người dùng thực tế chỉ xem lướt qua một vài bản ghi đầu tiên.
- **Giải pháp chuẩn**: Luôn chuyển đổi sang Bounded Pagination (`PageResponse<T>`) với các giá trị mặc định hợp lý (`size=10` hoặc `size=20`) và áp đặt trần tối đa (`max size = 100`) được kiểm tra nghiêm ngặt bằng validation.

#### Câu 2: Pagination Jitter là gì? Tại sao khi phân trang cơ sở dữ liệu quan hệ, việc chỉ định mệnh đề `ORDER BY` theo một trường không duy nhất (như `totalXp` hay `startedAt`) lại gây lỗi hiển thị?

Trả lời:
- **Hiện tượng Pagination Jitter**: Là tình trạng dữ liệu bị nhảy dòng, một bản ghi xuất hiện ở nhiều trang khác nhau hoặc bị "rơi rớt" biến mất hoàn toàn khi người dùng bấm chuyển trang từ trang 1 sang trang 2.
- **Nguyên nhân cốt lõi**:
  - Chuẩn SQL quy định: nếu mệnh đề `ORDER BY` không chỉ định một tập hợp cột xác định tính duy nhất (Unique), thứ tự của các hàng có cùng giá trị sort là **không xác định (non-deterministic)**.
  - Khi thực hiện truy vấn trang 1 (`LIMIT 10 OFFSET 0`) và trang 2 (`LIMIT 10 OFFSET 10`), Database Engine có thể chọn kế hoạch quét (scan plan) khác nhau hoặc thứ tự đọc từ đĩa/bộ nhớ đệm khác nhau đối với các hàng đồng điểm. Kết quả là hàng có cùng giá trị có thể tráo đổi vị trí giữa 2 lần query.
- **Giải pháp Tie-Breaker**:
  - Luôn thêm khóa chính `id` làm tiêu chí sắp xếp phụ cuối cùng:
    - Quiz attempts: `Sort.by(Sort.Order.desc("startedAt"), Sort.Order.desc("id"))`.
    - Leaderboard: `ORDER BY us.totalXp DESC, us.id ASC`.
  - Khóa phụ này bảo đảm thứ tự của toàn bộ tập kết quả là hoàn toàn bất biến và tất định qua mọi trang.

#### Câu 3: Làm thế nào để refactor một endpoint trả về mảng sang phân trang dạng `PageResponse` mà không làm hỏng giao diện frontend hiện hành (Backward Compatibility)?

Trả lời:
- **Thách thức**: Nhiều component UI cũ gọi API và xử lý kết quả dưới dạng mảng JavaScript (`res.data.result.length`, `res.data.result.slice(0, 5)`, `res.data.result.map(...)`). Nếu backend đổi sang trả về object `{ currentPage: 0, pageSize: 10, data: [...] }`, toàn bộ các lệnh trên sẽ văng lỗi `TypeError: slice is not a function`.
- **Giải pháp Dual Schema Adaptation**:
  - Áp dụng mẫu tiếp hợp dữ liệu tại API Client service phía frontend (ví dụ: `quiz.service.js`):
    ```javascript
    if (res?.data?.result && !Array.isArray(res.data.result) && Array.isArray(res.data.result.data)) {
      const pageData = res.data.result;
      const items = [...pageData.data]; // Mảng sao chép các phần tử
      items.currentPage = pageData.currentPage;
      items.pageSize = pageData.pageSize;
      items.totalPages = pageData.totalPages;
      items.totalElements = pageData.totalElements;
      res.data.result = items; // Gán lại mảng đã gắn metadata
    }
    ```
  - Nhờ tính linh hoạt của JavaScript (Array bản chất là một Object có prototype là `Array.prototype`), `res.data.result` vừa là một `Array` chuẩn (vượt qua `Array.isArray()`, hỗ trợ `.length`, `.slice`, `.map`), vừa chứa các trường metadata phân trang để các component mới hiển thị thanh chuyển trang.

#### Câu 4: Khi sử dụng Spring Data JPA `@Query` với `Page<T>` và `JOIN FETCH`, tại sao cần chú ý đến `countQuery`?

Trả lời:
- **Vấn đề với `JOIN FETCH` trong phân trang**:
  - Phân trang `Page<T>` yêu cầu Spring Data JPA thực hiện 2 câu lệnh SQL: một câu `SELECT ... LIMIT ... OFFSET ...` để lấy dữ liệu trang hiện tại, và một câu `SELECT COUNT(...)` để tính tổng số dòng và tổng số trang.
  - Khi câu truy vấn chính có chứa `JOIN FETCH` (ví dụ: `SELECT us FROM UserScore us JOIN FETCH us.user u`), nếu không khai báo `countQuery`, Spring Data JPA sẽ cố gắng tự động sinh câu count bằng cách bao đóng câu lệnh gốc. Trong nhiều trường hợp hoặc phiên bản Hibernate cũ, việc có `JOIN FETCH` trong câu `COUNT` sẽ sinh cảnh báo in-memory pagination hoặc gây ra lỗi phân tích cú pháp `QueryException`.
- **Cách xử lý tối ưu**:
  - Khai báo tường minh thuộc tính `countQuery` trong `@Query`:
    ```java
    @Query(value = "SELECT us FROM UserScore us JOIN FETCH us.user u WHERE ... ORDER BY us.totalXp DESC, us.id ASC",
           countQuery = "SELECT COUNT(us) FROM UserScore us JOIN us.user u WHERE ...")
    Page<UserScore> findTopByPeriod(...);
    ```
  - Trong `countQuery`, ta bỏ từ khóa `FETCH` (chỉ dùng `JOIN us.user u` thông thường) vì câu lệnh đếm số lượng không cần nạp dữ liệu chi tiết của bảng liên kết vào bộ nhớ, giúp câu lệnh count thực thi nhanh hơn rất nhiều.

#### Câu 5: Làm sao để viết integration test chứng minh tính đúng đắn của việc phân trang, tie-breaker và tính cách ly dữ liệu giữa các học viên?

Trả lời:
- **Cấu trúc kiểm thử chuẩn (`QuizAttemptPaginationAndIsolationIT`)**:
  1. *Kiểm tra phân trang qua nhiều trang (Multi-page test)*:
     - Tạo 5 attempt với các mốc thời gian tăng dần.
     - Lần lượt truy vấn `page=0, size=2`, `page=1, size=2`, `page=2, size=2`.
     - Kiểm tra `totalPages = 3`, `totalElements = 5`, kích thước từng trang và thu thập toàn bộ ID vào một `Set<Long>` để chứng minh không có ID nào bị trùng lặp giữa các trang (`assertThat(collectedIds).hasSize(5)`).
  2. *Kiểm tra sắp xếp tất định (Tie-breaker test)*:
     - Tạo 3 attempt có cùng chính xác giá trị `startedAt` (ví dụ: cùng mốc `2026-11-10 14:00:00`).
     - Truy vấn `page=0, size=2` và `page=1, size=2`.
     - Xác nhận thứ tự trả về phân định dứt khoát theo `id DESC`: trang 0 chứa attempt 3 và 2; trang 1 chứa attempt 1.
  3. *Kiểm tra cách ly dữ liệu người dùng (Cross-user isolation test)*:
     - Tạo 2 attempt cho Student A và 2 attempt cho Student B.
     - Đăng nhập với quyền Student A: xác nhận chỉ thấy 2 attempt của A, không chứa bất kỳ attempt nào của B.
     - Đổi đăng nhập sang Student B: xác nhận chỉ thấy 2 attempt của B.

---

## Server-Owned Quiz Attempt Expiration & Multi-Instance Reaper Scheduler (#439)

#### Câu 1: Tại sao việc quét toàn bộ bản ghi `IN_PROGRESS` vào bộ nhớ để lọc hết hạn (In-Memory Expiration Filtering) trong `@Scheduled` lại là một anti-pattern nghiêm trọng?

Trả lời:
- **Áp lực bộ nhớ Heap & Garbage Collection**:
  - Khi hệ thống mở rộng, số lượng học viên làm bài đồng thời có thể lên tới hàng chục nghìn.
  - Câu query cũ `JOIN FETCH qa.quiz WHERE qa.status = 'IN_PROGRESS' AND qa.quiz.timeLimitMinutes IS NOT NULL` nạp toàn bộ thực thể vào Hibernate Persistence Context.
  - Sau đó JVM phải duyệt vòng lặp Java để tính toán `deadline` và lọc. Hàng chục ngàn thực thể nạp vào rồi vứt bỏ gây áp lực GC cực kỳ lớn, làm stop-the-world pauses kéo dài và dễ dẫn tới `OutOfMemoryError`.
- **Lãng phí I/O cơ sở dữ liệu**:
  - Việc join hai bảng lớn `quiz_attempts` và `quizzes` khi không có chỉ mục phù hợp buộc MySQL/MariaDB phải thực hiện Full Table Scan hoặc Temporary Table trên đĩa.
- **Giải pháp tối ưu**:
  - Lưu trực tiếp mốc thời gian hết hạn do server tính toán (`expires_at`) vào bảng `quiz_attempts`.
  - Đánh composite index `(status, expires_at)`.
  - Đẩy toàn bộ điều kiện lọc xuống database: `WHERE qa.status = 'IN_PROGRESS' AND qa.expiresAt <= :cutoff`. Cơ sở dữ liệu sử dụng Index Range Scan trong $O(\log N + K)$ và chỉ trả về danh sách ID cần xử lý.

#### Câu 2: Tại sao trường `expiresAt` phải do Server làm chủ hoàn toàn (Server-Owned State) mà không nhận từ Client?

Trả lời:
- **Nguyên tắc "Never Trust the Client"**:
  - Trong các bài thi trực tuyến tính điểm hoặc giới hạn thời gian (như JLPT mock tests), hạn nộp bài ảnh hưởng trực tiếp tới tính công bằng và kết quả xếp hạng.
  - Nếu client gửi lên `expiresAt` hoặc server dựa vào `startedAt` do client gửi: Kẻ gian có thể chỉnh lùi đồng hồ máy tính cá nhân hoặc chặn bắt request HTTP qua Burp Suite để kéo dài thời gian làm bài vô tận.
- **Cách triển khai Server-Owned State**:
  - Tại `startAttempt`: Server lấy `LocalDateTime.now()` của hệ thống máy chủ, tra cứu `quiz.getTimeLimitMinutes()`, và tính toán `expiresAt = startedAt.plusMinutes(...)`.
  - Lưu trực tiếp `expiresAt` vào cơ sở dữ liệu.
  - Client chỉ nhận `expiresAt` qua DTO trả về để chạy đồng hồ đếm ngược trên UI (Countdown Timer).
  - Khi học viên nộp bài (`submitAttempt`), Server kiểm tra độc lập `LocalDateTime.now().isAfter(attempt.getExpiresAt().plusSeconds(30))` mà không quan tâm đồng hồ của client là bao nhiêu.

#### Câu 3: Làm thế nào để giải quyết bài toán xung đột đồng thời (Race Condition) khi cron scheduler chạy trên nhiều instance/node mà không cần dùng Distributed Lock?

Trả lời:
- **Vấn đề**:
  - Khi ứng dụng được scale ngang (Kubernetes nhiều Pods), cron job `@Scheduled` trên các Pods sẽ cùng kích hoạt tại một thời điểm. Cả hai Pods cùng đọc thấy các attempt quá hạn giống nhau.
  - Nếu dùng ORM `saveAll()` thông thường, hai Pods sẽ cùng cập nhật, gây xung đột khóa dòng hoặc lãng phí CPU.
- **Giải pháp: Cập nhật nguyên tử có điều kiện bảo vệ (Conditional Atomic Update)**:
  - Repository định nghĩa:
    ```sql
    UPDATE QuizAttempt qa SET qa.status = 'EXPIRED'
    WHERE qa.id IN :ids AND qa.status = 'IN_PROGRESS'
    ```
  - **Cơ chế hoạt động**:
    - Khi Pod A và Pod B cùng gửi lệnh update cho tập ID `[1, 2, 3]`:
    - InnoDB Row-Level Lock sẽ cấp quyền cho một Pod chạy trước (ví dụ Pod A). Pod A cập nhật trạng thái từ `IN_PROGRESS` sang `EXPIRED` và nhận về `updatedCount = 3`.
    - Sau khi Pod A nhả lock, Pod B thực thi câu lệnh. Do trạng thái của các hàng đã là `EXPIRED`, điều kiện `qa.status = 'IN_PROGRESS'` không còn khớp với bất kỳ hàng nào, Pod B nhận về `updatedCount = 0` và tiếp tục hoạt động bình thường mà không bị crash hay văng lỗi.
  - **Lợi ích so với Distributed Lock**:
    - Không cần cài thêm thư viện (như Redisson, ShedLock) hay duy trì hạ tầng Redis/Zookeeper bên ngoài.
    - Không có rủi ro chết job khi redis connection bị đứt hoặc lock lease timeout.
    - Hoàn toàn dựa trên tính chất ACID của RDBMS.

#### Câu 4: Tại sao hệ thống lại cần thiết kế hai khoảng thời gian ân hạn khác nhau (Dual Grace Period) thay vì một mốc thời gian duy nhất?

Trả lời:
- **Khoảng ân hạn 1: Network Submission Grace (30 giây)**:
  - *Áp dụng tại*: `QuizLearningServiceImpl.submitAttempt`.
  - *Mục đích*: Bù đắp độ trễ mạng và thời gian serialize payload khi học viên nhấn nút "Nộp bài" vào những giây cuối cùng.
  - *Nguyên tắc*: Nếu bài thi 15 phút, học viên được phép gửi request nộp bài hợp lệ trong khoảng `expiresAt + 30s`. Nếu quá 30 giây này, server mới chuyển trạng thái `EXPIRED` và ném `QUIZ_ATTEMPT_EXPIRED`.
- **Khoảng ân hạn 2: Background Reaper Grace (5 phút)**:
  - *Áp dụng tại*: `QuizAttemptScheduler.expireStaleQuizAttempts`.
  - *Mục đích*: Dọn dẹp các bài thi đã bị học viên bỏ dở (abandoned sessions - tắt tab, mất điện, mất mạng).
  - *Nguyên tắc*: Scheduler chỉ quét và thu hồi các attempt có `expiresAt <= now - 5 phút`.
- **Lý do tách biệt**:
  - Nếu scheduler quét và đóng bài ngay khi vừa hết 15 phút, học viên bấm nộp bài lúc 15:01 (đang trong ân hạn 30s mạng) sẽ bị scheduler "cướp" mất bài thi trước khi kịp nộp.
  - Khoảng cách an toàn 5 phút bảo đảm scheduler không bao giờ tranh chấp với một học viên đang chủ động thao tác nộp bài trên giao diện.

#### Câu 5: Làm sao để viết integration test chứng minh scheduler xử lý an toàn đa luồng/đa phiên bản (Multi-Instance Concurrency Safety)?

Trả lời:
- **Kỹ thuật mô phỏng Concurrency trong `QuizExpirationIT`**:
  - Chuẩn bị dữ liệu: Tạo 10 attempt quá hạn với trạng thái `IN_PROGRESS`.
  - Sử dụng `ExecutorService` với 4 threads và `CyclicBarrier(4)` để ép cả 4 luồng cùng đứng chờ và đồng loạt kích hoạt hàm `scheduler.expireStaleQuizAttempts()` tại cùng một mili-giây chính xác.
  - Mỗi thread ghi nhận số lượng attempt mà chính thread đó cập nhật thành công vào một `AtomicInteger`.
- **Kiểm chứng tính đúng đắn (Assertions)**:
  - `totalExpiredByAllThreads.get() == 10`: Tổng số bản ghi được cập nhật bởi 4 luồng cạnh tranh nhau đúng bằng 10. Không có bản ghi nào bị cập nhật 2 lần (double-processed).
  - Kiểm tra lại toàn bộ DB: Cả 10 attempt đều có trạng thái `EXPIRED`.
  - Gọi lại scheduler lần thứ hai: Trả về `0` (tính chất Idempotent).

---

### Chuyên đề: Bảo mật Thanh toán, Làm sạch Dữ liệu Nhạy cảm & Chính sách Lưu trữ (PCI-DSS & Data Retention)

#### Câu 1: Tại sao trong cổng thanh toán (Payment Gateway), kỹ thuật Whitelist bắt buộc phải được ưu tiên hơn Blacklist khi lưu trữ webhook payload?

Trả lời:
- **Nguy cơ của mô hình Blacklist (Danh sách cấm)**:
  - Blacklist dựa trên việc nhận diện các trường nhạy cảm đã biết trước (ví dụ: `password`, `hash`, `token`, `ip`).
  - Trong thanh toán tích hợp với bên thứ ba (VNPay, Momo, Stripe), nhà cung cấp có thể cập nhật API và bổ sung thêm các trường mới mang thông tin cá nhân của người dùng (ví dụ: `vnp_PayerEmail`, `vnp_PayerPhone`, `vnp_DeviceFingerprint`).
  - Khi hệ thống dùng Blacklist, các trường mới này sẽ không bị chặn và tự động bị lưu vào database hoặc log, gây vi phạm nghiêm trọng tiêu chuẩn bảo vệ dữ liệu (GDPR, PCI-DSS).
- **Ưu việt của mô hình Whitelist (Danh sách cho phép)**:
  - Whitelist tuân thủ nguyên tắc **"Mặc định từ chối" (Default Deny)** và **"Tối thiểu hóa dữ liệu" (Data Minimization)**: Chỉ duy nhất các trường được liệt kê tường minh phục vụ đối soát (reconciliation) và tra cứu khiếu nại khách hàng mới được phép đi qua.
  - Cụ thể tại dự án, `PaymentPayloadSanitizer` chỉ chấp nhận đúng 10 trường: `vnp_TxnRef`, `vnp_TransactionNo`, `vnp_Amount`, `vnp_ResponseCode`, `vnp_TransactionStatus`, `vnp_BankCode`, `vnp_BankTranNo`, `vnp_CardType`, `vnp_PayDate`, `vnp_OrderInfo`.
  - Mọi trường khác (đặc biệt là chữ ký số `vnp_SecureHash`, loại băm `vnp_SecureHashType`, mã đại lý `vnp_TmnCode`, địa chỉ IP `vnp_IpAddr`) đều tự động bị loại bỏ trước khi lưu vào cột `Payment.rawResponse`.

#### Câu 2: Trong VNPay hoặc các cổng thanh toán dùng HMAC chữ ký số, nếu ta redact dữ liệu trước khi verify chữ ký thì điều gì xảy ra? Thứ tự thực thi chuẩn là gì?

Trả lời:
- **Hậu quả nếu redact trước**:
  - Chữ ký điện tử HMAC-SHA512 được tính toán bằng cách ghép toàn bộ các cặp `key=value` theo thứ tự alphabet với secret key của merchant.
  - Nếu ta xóa hoặc redact các trường nhạy cảm (như `vnp_IpAddr` hay `vnp_TmnCode`) trước khi kiểm tra chữ ký, chuỗi dữ liệu đầu vào của hàm băm sẽ bị biến đổi so với chuỗi mà VNPay đã ký.
  - Mã hash tính lại trên server sẽ sai lệch hoàn toàn với `vnp_SecureHash` gửi đến.
  - **Hệ quả**: 100% các thanh toán hợp lệ của khách hàng sẽ bị từ chối với lỗi Checksum (mã `97`), gây tê liệt toàn bộ luồng thanh toán.
- **Thứ tự thực thi chuẩn (Invariable Pipeline Order)**:
  1. **Bước 1 - Verify Signature trên dữ liệu GỐC (Unredacted)**: Đảm bảo tính toàn vẹn và tính xác thực của gói tin từ nhà cung cấp.
  2. **Bước 2 - Sanitize Payload**: Đưa dữ liệu qua `PaymentPayloadSanitizer` để loại bỏ toàn bộ hash, IP, credentials và chỉ giữ lại whitelist đối soát.
  3. **Bước 3 - Persistence & Audit**: Lưu chuỗi JSON đã sanitize vào `Payment.rawResponse` và chuyển metadata qua `AuditDataRedactor` trước khi ghi audit log.
  4. **Bước 4 - Log an toàn**: Tuyệt đối không log toàn bộ map tham số request, chỉ log mã đơn hàng `orderCode` an toàn.

#### Câu 3: Làm thế nào để thiết kế Data Retention Policy cho hệ thống thanh toán vừa tuân thủ quy định tài chính kế toán, vừa tuân thủ quyền riêng tư dữ liệu (Privacy Laws)?

Trả lời:
- **Mâu thuẫn giữa hai đạo luật**:
  - *Luật Kế toán & Thuế*: Bắt buộc doanh nghiệp phải lưu trữ chứng từ giao dịch thanh toán tài chính tối thiểu 5 - 7 năm để phục vụ thanh tra, kiểm toán.
  - *Luật An toàn thông tin & Quyền riêng tư (GDPR, PDPA)*: Bắt buộc không được lưu trữ dữ liệu cá nhân, thông tin định danh mạng vượt quá thời gian cần thiết cho mục đích ban đầu (Right to be Forgotten & Storage Limitation).
- **Giải pháp: Dual-Horizon Data Retention (Lưu trữ hai tầng thời gian)**:
  - **Tầng 1 - Bản ghi tài chính pháp lý (Bảo lưu 7 năm)**:
    - Bảng `payments` giữ nguyên các cột: `id`, `order_id`, `amount`, `status`, `transaction_code`, `paid_at`.
    - Đây là dữ liệu sổ cái kế toán chứng minh đơn hàng đã thanh toán thành công, số tiền bao nhiêu, mã tham chiếu ngân hàng là gì. Dữ liệu này không bị xóa.
  - **Tầng 2 - Payload kỹ thuật vận hành (Bảo lưu 90 ngày)**:
    - Cột `raw_response` (chứa chi tiết phản hồi từ webhook đối tác) chỉ có giá trị kỹ thuật trong thời gian đối soát tra soát khiếu nại (thường là 30 - 90 ngày).
    - Sau 90 ngày, một tiến trình nền (`PaymentRetentionScheduler`) chạy định kỳ hàng ngày quét các bản ghi có `created_at < now - 90 days` và cập nhật `raw_response = '[PURGED_BY_RETENTION_POLICY]'`.
    - Kỹ thuật này vừa giải phóng dung lượng đĩa, vừa triệt tiêu rủi ro rò rỉ dữ liệu kỹ thuật cũ, trong khi báo cáo doanh thu tài chính vẫn chính xác 100%.

#### Câu 4: Giải thích cách kiểm thử log sanitization và data purge trong Spring Boot Integration Tests mà không làm sai lệch đồng hồ hệ thống.

Trả lời:
1. **Kiểm thử Log Sanitization bằng Logback `ListAppender`**:
   - Để chứng minh logs không chứa sensitive hashes hay IP khách hàng mà không phụ thuộc vào việc đọc file log trên đĩa:
   - Gắn một `ListAppender<ILoggingEvent>` trực tiếp vào Logger của `PaymentServiceImpl` và `VnPayPaymentGateway`.
   - Kích hoạt webhook IPN với dữ liệu giả mạo (`fakeHash = "BADC0DE..."`, `rawClientIp = "192.168.100.45"`).
   - Duyệt qua toàn bộ danh sách `event.getFormattedMessage()` và assert:
     - `assertThat(msg).doesNotContain(fakeHash)`
     - `assertThat(msg).doesNotContain(rawClientIp)`
     - `assertThat(msg).doesNotContain("vnp_SecureHash=")`
2. **Kiểm thử Data Purge với `@CreationTimestamp` bằng `JdbcTemplate`**:
   - Entity `Payment` có thuộc tính `createdAt` được chú thích `@CreationTimestamp` và `updatable = false`. Khi dùng `paymentRepository.saveAndFlush()`, Hibernate luôn ghi đè thời gian hiện tại (`now()`).
   - Nếu dùng `save()` để tạo bản ghi 100 ngày trước, `createdAt` trong database vẫn là `now()`, khiến lệnh purge 90 ngày không quét trúng.
   - **Giải pháp**: Tạo bản ghi bình thường qua JPA, sau đó dùng `JdbcTemplate.update("UPDATE payments SET created_at = ? WHERE id = ?", LocalDateTime.now().minusDays(100), paymentId)` để cập nhật thời gian quá khứ trực tiếp trong database, vượt qua tầng can thiệp của Hibernate lifecycle.
   - Sau đó gọi `paymentService.purgeExpiredPaymentPayloads(90)` và assert số lượng bản ghi bị xóa $\ge 1$, kiểm tra cột `raw_response` chuyển thành `[PURGED_BY_RETENTION_POLICY]`, trong khi `amount` và `transactionCode` vẫn nguyên vẹn.


---

### Kiến Trúc Xử Lý Thời Gian: Injectable Clock, Chuẩn Hóa Canonical UTC, Timezone Cổng Thanh Toán & Kiểm Thử Ranh Giới Xác Định (Deterministic Time Testing)

#### Câu 1: Tại sao việc gọi trực tiếp `LocalDateTime.now()` hoặc `System.currentTimeMillis()` trong tầng Service lại bị coi là một anti-pattern trong Clean Architecture?

Trả lời:
- **Vi phạm tính độc lập với môi trường (Environmental Coupling)**: Khi gọi `LocalDateTime.now()`, class đó đang ngầm phụ thuộc vào trạng thái vật lý của máy chủ tại tích tắc câu lệnh được thực thi. Method không còn là một hàm xác định (deterministic) vì cùng một tham số truyền vào ở hai thời điểm khác nhau sẽ cho ra hai kết quả khác nhau mà người kiểm thử không thể kiểm soát.
- **Lệch múi giờ môi trường (Timezone Drift)**: `LocalDateTime.now()` không nhận tham số múi giờ sẽ ngầm sử dụng múi giờ của máy chủ (`ZoneId.systemDefault()`). Nếu máy tính lập trình viên ở Việt Nam (GMT+7) trong khi máy chủ CI/CD hoặc production đặt ở châu Âu/Mỹ (UTC), logic nghiệp vụ sẽ bị lệch tới 7 tiếng đồng hồ, dẫn đến các bug âm thầm và cực kỳ khó tái hiện.
- **Giải pháp**: Áp dụng **Time Inversion of Control (Clock IoC)** bằng cách inject `java.time.Clock` vào service. Mọi thao tác lấy giờ đều thông qua `LocalDateTime.now(clock)` hoặc `clock.instant()`.

#### Câu 2: Làm thế nào để xử lý việc cổng thanh toán bên thứ ba (như VNPay) yêu cầu định dạng ngày giờ theo múi giờ địa phương (GMT+7) mà không phá vỡ nguyên tắc Canonical UTC của hệ thống?

Trả lời:
- **Nguyên tắc Phân vùng Timezone Hai Tầng (Dual Timezone Architecture)**:
  - **Tầng cốt lõi nội bộ (Internal Core)**: Luôn kiên định với **Canonical UTC**. Toàn bộ cơ sở dữ liệu (`created_at`, `updated_at`, `paid_at`, `expires_at`), token JWT, audit trails, và các tác vụ ngầm scheduler đều chạy trên nền tảng UTC (`ZoneOffset.UTC`).
  - **Tầng thích ứng ranh giới (Boundary Adapter Layer)**: Khi giao tiếp với cổng thanh toán bên thứ ba đòi hỏi múi giờ địa phương (như VNPay yêu cầu `Asia/Ho_Chi_Minh`), adapter chỉ thực hiện chuyển đổi múi giờ cục bộ ngay tại thời điểm tạo payload gửi đi:
    ```java
    ZonedDateTime nowVn = clock.instant().atZone(VNPAY_ZONE);
    String createDate = VNP_DATE_FORMAT.format(nowVn);
    String expireDate = VNP_DATE_FORMAT.format(nowVn.plusMinutes(15));
    ```
- **Tuyệt đối không dùng `TimeZone.setDefault()`**: Không bao giờ thay đổi múi giờ mặc định của cả máy ảo JVM vì sẽ gây side-effect toàn cục làm sai lệch toàn bộ connection pool, logging, và các module khác.

#### Câu 3: Làm thế nào để viết Unit Test và Integration Test cho các logic nhạy cảm về thời gian (như Grace Period, Token Expiration) mà không dùng `Thread.sleep()`?

Trả lời:
- **Vấn đề của `Thread.sleep()`**:
  - Gây chậm tiến trình build: Nếu test 10 ca kiểm thử hết hạn, mỗi ca sleep 5-30 giây, test suite sẽ tốn hàng chục phút để hoàn thành.
  - Flaky test: Trên các máy CI/CD có tải CPU cao, `sleep(5000)` có thể bị trôi thành 5200ms hoặc hệ điều hành context switch không kịp thời, dẫn đến kết quả test không ổn định.
- **Giải pháp: Sử dụng `Clock.fixed(Instant, ZoneId)`**:
  - Java 8+ cung cấp sẵn phương thức tĩnh `Clock.fixed(instant, zone)` trả về một đồng hồ "đóng băng" tại một tích tắc cố định vĩnh viễn.
  - Ví dụ kiểm thử grace period 30 giây của bài thi quiz:
    - Bước 1: Khởi tạo attempt có `expiresAt = 10:15:00Z`.
    - Bước 2: Khởi tạo service với `Clock.fixed(10:15:29Z, ZoneOffset.UTC)` $\rightarrow$ gọi `submitAttempt` $\rightarrow$ assert thành công.
    - Bước 3: Khởi tạo service với `Clock.fixed(10:15:31Z, ZoneOffset.UTC)` $\rightarrow$ gọi `submitAttempt` $\rightarrow$ assert ném ngoại lệ `QUIZ_ATTEMPT_EXPIRED` và attempt chuyển sang `EXPIRED`.
  - Toàn bộ quá trình chạy mất chưa đầy **5 mili-giây** và chính xác 100% đến từng mili-giây.

#### Câu 4: Giải thích cách hiện tượng Daylight Saving Time (DST) có thể làm sai lệch logic phần mềm nếu dùng Local Timezone và cách Canonical UTC giải quyết vấn đề này.

Trả lời:
- **Sự cố khi dùng Local Timezone**:
  - Ở các quốc gia có áp dụng giờ mùa hè (như Mỹ hay Châu Âu), vào ngày "Spring Forward" (chuyển sang giờ mùa hè), đồng hồ nhảy thẳng từ 01:59:59 lên 03:00:00 (mất hẳn 1 giờ, ngày chỉ có 23 giờ). Ngược lại vào ngày "Fall Back", khoảng thời gian từ 01:00 đến 02:00 bị lặp lại 2 lần (ngày kéo dài 25 giờ).
  - Nếu hệ thống lưu trữ bằng múi giờ địa phương và tính toán `start.plusDays(1)` hoặc kiểm tra `duration.between(t1, t2)`, phép tính sẽ bị sai lệch 1 giờ vật lý, gây ra các lỗi như trừ trùng giao dịch định kỳ, scheduler kích hoạt 2 lần, hoặc hạn dùng bị ngắn lại.
- **Cách Canonical UTC giải quyết**:
  - Trục thời gian UTC là liên tục và đơn điệu tuyệt đối (strictly monotonic), hoàn toàn không có khái niệm đổi giờ mùa hè.
  - Mỗi ngày UTC luôn có đúng 86,400 giây vật lý. Khoảng cách giữa 2 `Instant` luôn luôn chính xác về mặt vật lý bất kể người dùng hay máy chủ đang nằm ở múi giờ nào.

#### Câu 5: Khi thêm phụ thuộc `Clock` vào hàng loạt Service đang chạy, làm thế nào để duy trì tính tương thích ngược (Backward Compatibility) cho các bài test cũ?

Trả lời:
- Áp dụng kỹ thuật **Constructor Overloading with Delegation**:
  - Service khai báo một Constructor chính (Canonical Constructor) nhận đầy đủ tham số bao gồm `Clock clock` và được gắn `@Autowired` để Spring Boot tự động tiêm bean `Clock` vào lúc khởi động:
    ```java
    @Autowired
    public QuizLearningServiceImpl(..., Clock clock) {
        // ...
        this.clock = clock != null ? clock : Clock.systemUTC();
    }
    ```
  - Đồng thời khai báo thêm một Constructor phụ (Overloaded Constructor) không nhận `Clock`, ủy quyền sang constructor chính với `Clock.systemUTC()`:
    ```java
    public QuizLearningServiceImpl(...) {
        this(..., Clock.systemUTC());
    }
    ```
  - **Lợi ích**: Hàng trăm bài unit test cũ sử dụng toán tử `new ServiceImpl(...)` hoặc các cấu hình kiểm thử không khai báo `Clock` vẫn tiếp tục biên dịch và chạy bình thường mà không cần sửa đổi mã nguồn.


---

### Kiến Trúc Phân Trang Hoạt Động Học Tập, Sắp Xếp Xác Định Đa Cột, Cô Lập Người Dùng & Chính Sách Lưu Trữ Bảo Toàn Bất Biến Gamification

#### Câu 1: Tại sao việc phân trang chỉ sắp xếp theo một cột thời gian (ví dụ: `ORDER BY created_at DESC`) lại là một rủi ro và làm thế nào để đảm bảo tính xác định (Deterministic Pagination)?

Trả lời:
- **Nguyên nhân rủi ro (Tie-breaking Problem)**:
  - Cột thời gian `created_at` thường có độ phân giải theo giây hoặc mili-giây. Trong hệ thống học trực tuyến, khi người học hoàn thành bài quiz, hệ thống có thể tạo đồng thời nhiều bản ghi hoạt động trong cùng một mili-giây (`QUIZ_PASSED`, `DAILY_STREAK`, `LEVEL_UP`).
  - Khi hai hoặc nhiều bản ghi có cùng giá trị `created_at`, cơ sở dữ liệu quan hệ không đảm bảo thứ tự trả về giữa các bản ghi này. Nếu một bản ghi nằm ngay tại ranh giới trang (ví dụ phần tử thứ 10 của trang 1), khi người dùng sang trang 2, do tối ưu hóa nội bộ hoặc buffer cache thay đổi, cơ sở dữ liệu có thể tráo đổi vị trí của các bản ghi này.
  - Kết quả là học viên có thể thấy cùng một hoạt động xuất hiện ở cả trang 1 và trang 2, hoặc bị sót mất một hoạt động.
- **Giải pháp kỹ thuật**:
  - Luôn sử dụng **Composite Ordering với Tie-Breaker duy nhất**: Kết hợp cột thời gian với một cột có tính chất tăng dần và độc nhất tuyệt đối (surrogate primary key `id`).
  - Sắp xếp chuẩn: `ORDER BY created_at DESC, id DESC`. Cặp giá trị `(created_at, id)` đảm bảo thứ tự toàn phần (total order), loại bỏ 100% tình trạng trùng lặp hoặc mất phần tử giữa các trang.
  - Đi kèm với composite index `(user_id, created_at DESC, id DESC)` để truy vấn phân trang không phải chạy bước sort trên bộ nhớ.

#### Câu 2: Khi thiết kế API lịch sử hoạt động cá nhân, làm sao để đảm bảo tính cô lập người dùng (User Isolation) và phòng chống lỗ hổng IDOR (Insecure Direct Object Reference)?

Trả lời:
- **Lỗ hổng IDOR khi nhận `userId` từ Client**:
  - Nếu endpoint nhận `userId` dạng `@RequestParam Long userId` hoặc `@PathVariable Long userId`, kẻ tấn công có thể thay đổi `userId=123` thành `userId=456` để xem toàn bộ lịch sử học tập, thời gian hoạt động và điểm số của học viên khác.
- **Giải pháp: Implicit Resource Scoping qua Security Context**:
  - Không để client truyền `userId` lên API. Endpoint thiết kế dạng RESTful chuẩn đại diện cho người dùng hiện tại: `GET /api/v1/leaderboards/activities` hoặc `GET /api/users/me/activities`.
  - Service layer trích xuất email của chủ sở hữu token JWT từ `SecurityContextHolder.getContext().getAuthentication().getName()`.
  - Tra cứu thực thể người dùng từ cơ sở dữ liệu để lấy `currentUser.getId()`.
  - Toàn bộ truy vấn repository đều được ghim cứng với `currentUser.getId()`: `activityRepository.findByUserId(currentUser.getId(), pageable)`.
  - Nhờ cơ chế này, người dùng chỉ có thể đọc dữ liệu của chính mình, loại bỏ hoàn toàn khả năng can thiệp IDOR.

#### Câu 3: Khi triển khai Retention Policy xóa dữ liệu hoạt động cũ (ví dụ cũ hơn 180 ngày), làm thế nào để đảm bảo điểm tích lũy (Total XP), cấp độ (Level) và chuỗi ngày học (Streak) của người dùng không bị giảm sút?

Trả lời:
- **Áp dụng nguyên lý Tách Rời Sổ Cái (Decoupled Ledger Invariant)**:
  - Cần phân định rành mạch giữa **Nhật ký sự kiện (Event Log)** và **Sổ cái cộng dồn (Cumulative Ledger)**:
    - Bảng `learning_activities`: Là Event Log ghi lại hành trình chi tiết (ai làm gì, vào lúc nào, nhận bao nhiêu XP). Bảng này được áp dụng retention policy để xóa các bản ghi cũ hơn 180 ngày nhằm giải phóng dung lượng đĩa và duy trì hiệu năng index.
    - Bảng `user_scores` và cột `users.level`, `users.current_streak`: Là Cumulative Ledger lưu trữ điểm số tích lũy vĩnh viễn. Khi có hoạt động mới, `ScoringService` tăng trực tiếp `total_xp` và cập nhật level.
  - **Quy tắc bất biến**: Tổng XP của người dùng **không bao giờ được phụ thuộc vào phép cộng lại từ bảng `learning_activities`**.
  - Phương thức `getTotalXpForUser(Long userId)` luôn đọc trực tiếp từ `user_scores` ($O(1)$ lookup). Do đó, dù toàn bộ các dòng chi tiết cũ hơn 180 ngày trong `learning_activities` bị xóa sạch, điểm số, cấp độ và huy hiệu của người dùng vẫn được bảo toàn nguyên vẹn 100%.

#### Câu 4: Vì sao việc tính tổng XP bằng cách load toàn bộ `LearningActivity` vào Java Heap (`findByUserId(userId).stream().mapToLong(...).sum()`) lại là một bad practice nghiêm trọng và cách khắc phục là gì?

Trả lời:
- **Các tác hại nghiêm trọng**:
  1. **Memory Bloat & OOM**: Khi học viên tích cực có hàng nghìn hoạt động, việc load toàn bộ thực thể JPA vào JVM heap làm tốn dung lượng bộ nhớ lớn, sinh rác liên tục khiến Garbage Collector phải chạy thường xuyên (Stop-the-world pauses).
  2. **N+1 hoặc Overhead ORM**: Hibernate phải parse ResultSet, khởi tạo các entity Java, quản lý Persistence Context (First-level cache), gây lãng phí CPU không cần thiết.
  3. **Sai lệch dữ liệu sau Retention Purge**: Nếu tính tổng bằng cách quét bảng lịch sử, khi retention scheduler dọn dẹp các sự kiện cũ hơn 180 ngày, tổng XP của học viên sẽ bị tụt giảm đột ngột, gây khiếu nại nghiêm trọng.
- **Cách khắc phục**:
  - Ưu tiên đọc từ `user_scores` ($O(1)$ single-row lookup).
  - Nếu cần tính toán lại trong trường hợp dữ liệu chưa khởi tạo, sử dụng câu truy vấn aggregate SQL thuần:
    ```java
    @Query("SELECT COALESCE(SUM(la.xpAmount), 0) FROM LearningActivity la WHERE la.user.id = :userId")
    Long sumXpByUserId(@Param("userId") Long userId);
    ```
    Câu lệnh này được thực thi hoàn toàn trong database engine, chỉ trả về duy nhất một con số kiểu `Long` qua mạng, không nạp bất kỳ entity nào vào heap.

#### Câu 5: Trong unit test của Spring Boot, tại sao việc mock `SecurityContextHolder` mà không dọn dẹp sau bài test (`@AfterEach clearContext()`) lại có thể làm hỏng các bài test khác trong cùng test suite?

Trả lời:
- **Cơ chế ThreadLocal của Spring Security**:
  - Mặc định, `SecurityContextHolder` lưu trữ `SecurityContext` trong một biến `ThreadLocal`.
  - Trong quá trình chạy test bằng Maven Surefire hoặc Gradle, các test class được thực thi trên một nhóm thread worker tái sử dụng (thread pool).
- **Hiện tượng State Pollution (Nhiễm bẩn trạng thái)**:
  - Nếu Test Class A mock `SecurityContext` và gọi `SecurityContextHolder.setContext(mockContext)`, đối tượng mock này sẽ bám chặt vào thread đang chạy.
  - Khi Test Class B chạy tiếp theo trên cùng thread đó, nếu Test Class B cố gắng gọi `SecurityContextHolder.getContext().setAuthentication(newAuth)`, nhưng do `getContext()` đang trỏ tới đối tượng Mockito `mock(SecurityContext.class)` của Test A, lệnh `setAuthentication` không làm thay đổi trạng thái thực tế.
  - Khi code nghiệp vụ gọi `SecurityContextHolder.getContext().getAuthentication().getName()`, nó sẽ nhận được danh tính người dùng giả lập của Test A (ví dụ `"student@test.com"`) thay vì người dùng của Test B (ví dụ `"test@example.com"`).
  - Điều này dẫn đến lỗi `PotentialStubbingProblem` trong Mockito do đối số gọi hàm không khớp với stubbing đã định nghĩa.
- **Biện pháp phòng ngừa chuẩn mực**:
  - Luôn sử dụng `@AfterEach void tearDown() { SecurityContextHolder.clearContext(); }` trong tất cả các test class có can thiệp vào authentication.
  - Sử dụng `SecurityContextHolder.createEmptyContext()` để khởi tạo context mới thay vì gọi `getContext()` trên context hiện tại có thể bị nhiễm bẩn.


---

### Kiến Trúc Quan Sát Hệ Thống: Triệt Tiêu Nhãn High-Cardinality, Chuẩn Hóa Route Template URI & Bảo Vệ Prometheus Timeseries (#451)

#### Câu 1: Tại sao việc sử dụng Entity ID (quiz_id, user_id, order_id) làm tag/label trong metric Prometheus là một anti-pattern nghiêm trọng (High-Cardinality Explosion)?

Trả lời:
- **Cơ chế lưu trữ của Prometheus TSDB**:
  - Trong Prometheus, mỗi tổ hợp duy nhất của `metric_name` và các cặp `label_name=label_value` tạo thành một **chuỗi thời gian (time series)** độc lập.
  - Prometheus lưu trữ mỗi chuỗi thời gian trong một cấu trúc dữ liệu trong bộ nhớ RAM gọi là **Head Chunk** và duy trì một inverted index (bảng chỉ mục đảo ngược) để ánh xạ nhãn với chuỗi thời gian.
- **Tác hại của High-Cardinality**:
  1. **Bùng nổ bộ nhớ (Memory Exhaustion / OOM-Kill)**: Nếu hệ thống có $10,000$ bài quiz, mỗi bài có $2$ trạng thái (`passed=true|false`), một metric duy nhất sẽ sinh ra $20,000$ time series. Nếu kết hợp thêm `user_id` ($100,000$ users), số lượng chuỗi thời gian sẽ là $10,000 \times 100,000 \times 2 = 2 \times 10^9$ series! Prometheus server sẽ ngay lập tức bị tràn RAM và sập.
  2. **Suy giảm hiệu năng truy vấn (Query Latency)**: Các truy vấn tổng hợp trên Grafana như `sum(rate(quiz_submissions_total[5m]))` phải quét và gộp hàng triệu chuỗi thời gian, dẫn đến timeout hoặc CPU spike 100%.
  3. **Chi phí lưu trữ đĩa và mạng tăng vọt**: Dung lượng WAL (Write-Ahead Log) và kích thước block lưu trữ trên đĩa phình to theo cấp số nhân.
- **Nguyên tắc phân định công cụ quan sát**:
  - **Metrics (Prometheus)**: Dùng để phát hiện bất thường diện rộng, cảnh báo SLA/SLO $\rightarrow$ nhãn bắt buộc phải có miền giá trị hữu hạn và nhỏ ($|V| \le 10-50$, ví dụ HTTP method, status class, boolean outcome).
  - **Logs (ELK/Loki) & Distributed Traces (Jaeger/Zipkin)**: Là nơi chứa các định danh chi tiết (`userId`, `quizId`, `orderCode`, `traceId`) để điều tra sâu (debugging).

#### Câu 2: Làm thế nào để thiết kế bộ chuẩn hóa URI (Route Template Normalization) hiệu quả và bảo mật cho HTTP metrics trong Spring Boot?

Trả lời:
- **Vấn đề với Raw URI**:
  - Các request HTTP chứa path variables như `/api/v1/courses/101`, `/api/v1/quizzes/55/submit`, hoặc `/api/v1/orders/ORD-20261121-ABCD` nếu đưa trực tiếp vào tag `uri` sẽ tạo ra vô hạn chuỗi thời gian ($O(\infty)$).
- **Thiết kế Regex Normalization Pipeline**:
  - Áp dụng kỹ thuật xử lý tuần tự (Regex Pipeline) theo độ ưu tiên từ cụ thể đến tổng quát:
    1. **Loại bỏ Query Strings & Fragments**: Cắt bỏ toàn bộ phần sau dấu `?` và `#` bằng regex `\\?.*$|#.*$`.
    2. **Thu gọn dấu gạch chéo kép**: `/{2,}` $\rightarrow$ `/`.
    3. **Nhận diện UUID chuẩn**: Regex RFC 4122 `[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-...` $\rightarrow$ `{uuid}`.
    4. **Nhận diện Token băm**: Chuỗi Hex dài 32–64 ký tự `\\b[0-9a-fA-F]{32,64}\\b` $\rightarrow$ `{token}`.
    5. **Nhận diện Mã đơn hàng nghiệp vụ**: `ORD-[0-9]{8}-[A-Za-z0-9_-]+` $\rightarrow$ `{orderCode}`.
    6. **Nhận diện ID số nguyên**: `/[0-9]+(?=/|$)` $\rightarrow$ `/{id}`.
    7. **Nhận diện Slug văn bản**: Chỉ chuẩn hóa slug trong ngữ cảnh path cụ thể (ví dụ `/courses/[a-z0-9]+(?:-[a-z0-9]+)+` $\rightarrow$ `/courses/{slug}`) để không vô tình làm biến dạng các endpoint tĩnh như `/courses/search` hay `/courses/categories`.
- **Đảm bảo tính Fallback & An toàn**:
  - Nếu URI truyền vào là `null` hoặc rỗng, trả về template an toàn `"UNKNOWN"`.
  - Luôn kiểm tra và đảm bảo URI kết quả bắt đầu bằng dấu gạch chéo `/`.

#### Câu 3: Sự khác biệt về hiệu năng và an toàn bộ nhớ giữa Counter Pre-registration và Dynamic Counter Registration trong Micrometer là gì?

Trả lời:
- **Dynamic Counter Registration (`meterRegistry.counter(name, tags).increment()`)**:
  - **Cơ chế**: Mỗi lần gọi, Micrometer phải tính hash code của `Meter.Id` (gồm tên metric và mảng tags), sau đó tra cứu trong bảng `ConcurrentHashMap` nội bộ của `MeterRegistry`. Nếu chưa có, nó sẽ cấp phát đối tượng `Meter.Id` mới và `Counter` mới.
  - **Nhược điểm**:
    - Gây áp lực cấp phát bộ nhớ lên Garbage Collector (GC Allocation) trên đường dẫn xử lý chính (hot path).
    - Có nguy cơ tranh chấp khóa (hash map contention) khi có hàng nghìn request đồng thời.
    - Nguy hiểm nếu tags truyền vào vô tình chứa tham số động.
- **Counter Pre-registration (Khởi tạo sẵn trong Bean Constructor)**:
  - **Cơ chế**: Khởi tạo toàn bộ các biến thể của metric ngay khi ứng dụng khởi động và lưu trữ vào các biến `private final Counter`.
  - **Ưu điểm**:
    1. **Hiệu năng cực cao**: Ghi nhận metric chỉ là một thao tác dereference biến thành viên và gọi `counter.increment()`, thực hiện tăng giá trị bằng Atomic/CAS không khóa (lock-free), $0$ cấp phát bộ nhớ heap.
    2. **Bảo vệ tuyệt đối khỏi rò rỉ bộ nhớ (Memory Leak Proof)**: Số lượng counter trong hệ thống là hữu hạn và cố định, không thể phình to dù lưu lượng traffic lớn đến đâu.
    3. **Khởi tạo dữ liệu sẵn sàng cho Prometheus**: Toàn bộ chuỗi thời gian đều có giá trị ban đầu là `0.0`, tránh lỗi `NaN` hoặc missing time series trên Grafana khi ứng dụng vừa mới deploy.

#### Câu 4: Khi refactor xóa bỏ một tag cardinality cao (như `quiz_id`) khỏi metric đang hoạt động trên production, làm sao để đảm bảo backward compatibility cho các caller hiện hữu?

Trả lời:
- **Chiến lược Deprecation & Method Overloading**:
  - Không xóa đột ngột signature phương thức cũ, vì điều này sẽ gây lỗi biên dịch (breaking change) cho tất cả các service đang gọi phương thức này trên toàn bộ codebase.
  - Áp dụng kỹ thuật **Overload & Delegate**:
    ```java
    // Phương thức mới: Chuẩn hóa, không chứa quizId
    public void recordQuizSubmission(boolean passed) {
        if (passed) {
            quizPassedCounter.increment();
        } else {
            quizFailedCounter.increment();
        }
    }

    // Phương thức cũ (Backward-compatible): Nhận quizId nhưng ngầm bỏ qua trong metric tag
    public void recordQuizSubmission(Long quizId, boolean passed) {
        // Có thể log debug hoặc audit nếu cần, nhưng tuyệt đối không đưa vào metric tag
        recordQuizSubmission(passed);
    }
    ```
- **Lợi ích**:
  - Cho phép refactor mã nguồn caller theo từng đợt (incremental migration) mà không làm gián đoạn build hoặc runtime.
  - Ngay cả khi một caller nào đó chưa kịp cập nhật và vẫn gọi phương thức cũ, Prometheus vẫn được bảo vệ 100% vì nhãn `quiz_id` đã bị loại bỏ ở tầng triển khai metric.

#### Câu 5: Tại sao việc sanitize các nhãn định danh người dùng trong metrics là yêu cầu bắt buộc về bảo mật và tuân thủ dữ liệu (GDPR/PII)?

Trả lời:
- **Rò rỉ Thông tin Định danh Cá nhân (PII Leakage)**:
  - Metric Prometheus thường được scrape qua HTTP endpoint `/actuator/prometheus` dưới dạng văn bản thuần (plain text). Endpoint này thường được cấp quyền truy cập rộng rãi cho các hệ thống giám sát (Prometheus, Grafana, Datadog), đôi khi không qua mã hóa nghiêm ngặt hoặc kiểm soát quyền chặt chẽ như cơ sở dữ liệu chính.
  - Nếu metric chứa các nhãn như `email="student@example.com"`, `username="john_doe"`, hoặc token bảo mật, dữ liệu này sẽ bị phân tán ra các hệ thống lưu trữ ngoài (TSDB) mà không thể thực hiện quyền "Right to be Forgotten" (Xóa dữ liệu theo yêu cầu GDPR).
- **Sanitization & Masking bắt buộc**:
  - Các nhãn liên quan đến định danh người dùng hoặc dữ liệu nhạy cảm phải được loại bỏ hoàn toàn khỏi metrics.
  - Thay vào đó, chỉ lưu trữ các danh mục phân loại chung (categorical labels) như `role="STUDENT"`, `status="ACTIVE"`, hoặc `auth_type="BEARER"`.


---

### Kiến Trúc Bảo Mật Actuator & Giám Sát Production: Thu Hẹp Bề Mặt Phơi Nhiễm, Xác Thực Kênh Đôi & Quản Lý Thứ Tự Filter (#454)

#### Câu 1: Tại sao việc mở công khai endpoint `/actuator/prometheus` hoặc `/actuator/metrics` ra Internet là một lỗ hổng an ninh nghiêm trọng, và làm sao để harden theo chuẩn production?

Trả lời:
- **Nguy cơ rò rỉ thông tin hạ tầng (Information Disclosure)**:
  - Khi không được bảo vệ, `/actuator/prometheus` và `/actuator/metrics` cho phép bất kỳ ai bên ngoài internet thu thập dữ liệu nội bộ cực kỳ nhạy cảm:
    - Danh sách toàn bộ các route API nội bộ (kể cả các endpoint ẩn hoặc admin URL).
    - Cấu hình dung lượng bộ nhớ JVM, active threads, GC pauses, cấu hình HikariCP connection pool.
    - Lưu lượng request theo thời gian thực và tỉ lệ lỗi HTTP 5xx, giúp kẻ tấn công xác định chính xác endpoint nào đang quá tải hoặc dễ bị tấn công Denial-of-Service (DDoS).
    - Tên bảng cơ sở dữ liệu, các key Redis đang hoạt động.
- **Biện pháp Hardening chuẩn Production**:
  1. **Chỉ công khai duy nhất Health Probes**: `/actuator/health`, `/actuator/health/liveness`, `/actuator/health/readiness` với cấu hình `management.endpoint.health.show-details: never` (chỉ trả về `{"status":"UP"}` cho Ingress/Load Balancer).
  2. **Bảo vệ toàn bộ các endpoint còn lại qua Spring Security**: Yêu cầu quyền truy cập đặc quyền (`ROLE_MONITORING`, `ROLE_ADMIN`, `ROLE_SUPER_ADMIN`) cho `/actuator/prometheus`, `/actuator/metrics`, `/actuator/info`.
  3. **Lớp phòng thủ biên (Edge Reverse Proxy)**: Cấu hình Nginx/Caddy hoặc API Gateway chặn toàn bộ các request có prefix `/actuator/**` từ mạng ngoài, chỉ cho phép Prometheus scraper nội bộ tiếp cận.

#### Câu 2: Trong Spring Security 6, tại sao lệnh `http.addFilterBefore(customFilterA, customFilterB.class)` lại gây lỗi `BeanCreationException`, và cách giải quyết chuẩn kiến trúc là gì?

Trả lời:
- **Nguyên nhân cốt lõi**:
  - `HttpSecurity.addFilterBefore(filter, targetClass)` và `addFilterAfter` dựa vào đối tượng nội bộ `FilterOrderRegistration` để tra cứu vị trí thứ tự số nguyên của `targetClass`.
  - Bảng `FilterOrderRegistration` chỉ duy trì danh mục các Filter tiêu chuẩn của Spring Security (`LogoutFilter`, `CsrfFilter`, `UsernamePasswordAuthenticationFilter`, `BasicAuthenticationFilter`, v.v.).
  - Khi truyền một custom filter class vào làm `targetClass`, `filterOrderRegistration.getOrder(targetClass)` trả về `null` và ném `IllegalArgumentException("The Filter class ... does not have a registered order")`, làm sập quá trình khởi tạo bean `securityFilterChain`.
- **Cách giải quyết chuẩn mực**:
  - Luôn sử dụng một **Filter tiêu chuẩn của Spring Security làm mỏ neo (anchor)**.
  - Ví dụ: Để `MonitoringAuthenticationFilter` chạy trước `JwtAuthenticationFilter`, ta neo `MonitoringAuthenticationFilter` ngay sau `LogoutFilter.class` (thứ tự ~1100 + 1), và neo `JwtAuthenticationFilter` ngay trước `UsernamePasswordAuthenticationFilter.class` (thứ tự ~1900 - 1):
    ```java
    http
        .addFilterAfter(monitoringAuthenticationFilter, LogoutFilter.class)
        .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
    ```
  - Cách này đảm bảo thứ tự thực thi tuyệt đối mà không vi phạm quy tắc đăng ký thứ tự của Spring Security.

#### Câu 3: Trình bày cơ chế "Dual-Channel Authentication" cho các endpoint giám sát Prometheus. Tại sao không nên bắt Prometheus phải login OAuth2/JWT như người dùng thông thường?

Trả lời:
- **Tại sao không dùng JWT Login thông thường cho Prometheus?**:
  - Prometheus Server là một daemon nền độc lập, chạy scraper định kỳ (15s–30s một lần).
  - Nếu bắt Prometheus phải gọi API `/api/auth/login` để lấy access token:
    - Tạo ra lượng lớn request rác vào DB (bảng users, audit_logs) và làm nghẽn login rate limiter.
    - Token JWT có thời hạn ngắn (15 phút), đòi hỏi Prometheus phải cài thêm script phức tạp để refresh token liên tục.
    - Phụ thuộc vào tài khoản người dùng trong database; nếu tài khoản đó bị khóa hoặc đổi mật khẩu, toàn bộ hệ thống giám sát sẽ bị "mù".
- **Kiến trúc Dual-Channel**:
  1. **Kênh Tự động (M2M Channel)**: Sử dụng secret token cố định được mã hóa qua biến môi trường (`APP_MONITORING_SECRET`). Prometheus truyền token này qua header `Authorization: Bearer <secret>` hoặc `X-Monitoring-Secret: <secret>`. Filter xác thực nhanh trong bộ nhớ, gán quyền `ROLE_MONITORING` mà không cần chạm vào DB.
  2. **Kênh Quản trị viên (Human RBAC Channel)**: Các kỹ sư DevOps hoặc Admin khi cần debug trực tiếp có thể sử dụng JWT token của tài khoản quản trị (`ROLE_ADMIN` hoặc `ROLE_SUPER_ADMIN`).
  3. Cả hai kênh đều thỏa mãn quy tắc phân quyền Spring Security:
     `.requestMatchers("/actuator", "/actuator/**").hasAnyRole("ADMIN", "SUPER_ADMIN", "MONITORING")`.

#### Câu 4: Tại sao khi so sánh secret token giám sát nội bộ bắt buộc phải sử dụng `MessageDigest.isEqual` thay vì phương thức `String.equals()` thông thường?

Trả lời:
- **Tấn công Kênh kề Dựa trên Thời gian (Timing Attack)**:
  - Hàm `String.equals()` so sánh chuỗi ký tự theo thứ tự từ trái sang phải và trả về `false` ngay ở ký tự đầu tiên không trùng khớp (Early Exit).
  - Giả sử secret thực tế là `"S3cur3M0n1t0r1ngK3y"`. Nếu attacker gửi token bắt đầu bằng `"A..."`, hàm `equals()` dừng lại sau 1 phép so sánh. Nhưng nếu attacker gửi `"S..."`, hàm dừng lại sau 2 phép so sánh.
  - Bằng cách đo thời gian phản hồi ở mức nano-giây qua hàng triệu lượt gửi, attacker có thể lần lượt giải mã từng ký tự của secret mà không cần vét cạn toàn bộ không gian khóa.
- **Cơ chế Bảo vệ của `MessageDigest.isEqual`**:
  - Hàm này duyệt qua toàn bộ mảng byte với độ dài cố định, sử dụng toán tử bitwise XOR (`result |= a[i] ^ b[i]`) trên mọi phần tử.
  - Thời gian thực thi luôn là hằng số $O(N)$, bất kể chuỗi khớp hoàn toàn hay sai ngay từ ký tự đầu tiên. Do đó, attacker hoàn toàn không thể thu thập được bất kỳ thông tin nào từ độ trễ phản hồi.

#### Câu 5: Trong kiểm thử tích hợp Spring Boot Test với Actuator, tại sao endpoint `/actuator/health` có thể trả về HTTP 503 khi chạy trên môi trường test local và cách khắc phục là gì?

Trả lời:
- **Hiện tượng**:
  - Mặc dù JVM và cơ sở dữ liệu H2 in-memory đang hoạt động bình thường, gọi `GET /actuator/health` vẫn trả về HTTP 503 Service Unavailable.
- **Nguyên nhân**:
  - Endpoint `/actuator/health` mặc định tổng hợp (aggregate) kết quả từ **tất cả** các bean triển khai `HealthIndicator` trong context.
  - Khi dự án có khai báo `spring-boot-starter-data-redis`, Spring Boot sẽ tự động đăng ký `RedisHealthIndicator`.
  - Trong môi trường kiểm thử unit/integration test local, Redis server thường không được bật. Khi `RedisHealthIndicator` cố gắng kết nối tới Redis thất bại, trạng thái của Redis bị đánh dấu là `DOWN`.
  - Theo cơ chế tổng hợp sức khỏe của Actuator: nếu có **bất kỳ một thành phần nào bị `DOWN`**, toàn bộ trạng thái hệ thống sẽ chuyển thành `DOWN` hoặc `OUT_OF_SERVICE` và trả về mã HTTP 503.
- **Cách khắc phục**:
  1. Trong file cấu hình test (`application-test.yml` hoặc `test/resources/application.yml`), tắt bộ kiểm tra sức khỏe của Redis:
     ```yaml
     management:
       health:
         redis:
           enabled: false
     ```
  2. Sử dụng các nhóm probe chuyên biệt (Health Probe Groups) như `/actuator/health/liveness` (chỉ kiểm tra trạng thái sống của JVM mà không phụ thuộc vào Redis).


---

### Quản Lý Vòng Đời Kết Nối Redis trong Health Indicator & Resource Leak Prevention (#457)

#### Câu 1: Tại sao đoạn mã `redisTemplate.getConnectionFactory().getConnection().ping()` gây rò rỉ kết nối Redis, và cách phát hiện lỗi này khi code review?

Trả lời:
- **Phân tích vấn đề**:
  - Lệnh method chaining `.getConnection().ping()` tạo ra một đối tượng `RedisConnection` tạm thời (temporary reference) chỉ tồn tại trên evaluation stack của JVM.
  - Sau khi `ping()` hoàn thành và trả về kết quả, temporary reference tới `RedisConnection` bị loại khỏi stack. Từ thời điểm này, không có biến nào giữ tham chiếu tới đối tượng connection → không thể gọi `connection.close()`.
  - `RedisConnection` giữ native TCP socket resource (Lettuce `StatefulRedisConnection` hoặc Jedis socket). Java Garbage Collector **không gọi close()** trên native resources vì `Object.finalize()` đã bị deprecated từ Java 9.
  - Kết quả: Mỗi lần health check được gọi, 1 kết nối Redis bị "mồ côi" (orphaned connection) — Redis server vẫn thấy client kết nối active nhưng ứng dụng Java không còn tham chiếu để quản lý.
- **Dấu hiệu phát hiện khi code review (Red Flags)**:
  1. **Method chaining trên factory/pool method**: Bất kỳ pattern nào dạng `pool.acquire().doWork()` mà không lưu kết quả `acquire()` vào biến.
  2. **Vắng mặt `try-with-resources` hoặc `try-finally`**: Khi thấy code truy cập resource cấp thấp (`getConnection()`, `getResource()`, `openStream()`) mà không có cú pháp `try (...)` bao quanh.
  3. **Không có unit test verify `close()`**: Resource management code phải có test dùng `verify(resource).close()` để xác minh release path.

#### Câu 2: Giải thích cơ chế `try-with-resources` trong Java hoạt động thế nào khi resource là `null` hoặc khi cả body và `close()` đều ném exception?

Trả lời:
- **Resource là `null` (JLS §14.20.3)**:
  - Compiler sinh code kiểm tra `if (resource != null)` trước khi gọi `close()` trong khối finally. Nếu resource là `null`, `close()` **không được gọi** và không ném `NullPointerException`.
  - Ví dụ thực tế: `factory.getConnection()` trả về `null` → `try-with-resources` bỏ qua close an toàn → code trong body kiểm tra `connection == null` và trả về `Health.down()`.
- **Body ném exception (primary) + `close()` cũng ném exception (suppressed)**:
  - Exception từ body (`primary`) được ném ra ngoài.
  - Exception từ `close()` được thêm vào danh sách suppressed của primary: `primary.addSuppressed(closeException)`.
  - Caller có thể lấy suppressed exceptions qua `Throwable.getSuppressed()`.
  - Thiết kế này đảm bảo exception nghiệp vụ (body) luôn được ưu tiên, trong khi exception cleanup (close) không bị mất hoàn toàn.
- **Body return bình thường + `close()` ném exception**:
  - Exception từ `close()` được ném ra ngoài vì không có primary exception để suppress vào.
  - Đây là lý do cần `catch (Exception e)` bên ngoài `try-with-resources` để xử lý exception từ close gracefully (trả về `Health.down()` thay vì để exception thoát ra tới caller).

#### Câu 3: Trong context của Kubernetes readiness probe, tại sao connection leak trong health check lại nguy hiểm hơn so với connection leak trong endpoint nghiệp vụ bình thường?

Trả lời:
- **Health check được gọi liên tục và vô điều kiện**:
  - Kubernetes kubelet gọi readiness probe định kỳ (cấu hình `periodSeconds`, thường 10–15 giây) **24/7**, bất kể có traffic thực tế hay không.
  - Endpoint nghiệp vụ chỉ nhận request khi có user activity. Vào nửa đêm hoặc off-peak, nghiệp vụ idle nhưng health check vẫn chạy đều.
- **Tốc độ tích lũy leak cao và ổn định**:
  - Với `periodSeconds=10`: 6 lần/phút × 60 phút × 24 giờ = **8,640 kết nối rò rỉ mỗi ngày** chỉ từ một Pod duy nhất.
  - Với 3 replicas: 25,920 kết nối rò rỉ/ngày, vượt `maxclients` (10,000) chỉ trong vài giờ.
- **Lỗi "vô hình" trong thời gian dài**:
  - Health check vẫn trả về `UP` vì mỗi lần probe đều mở được connection mới. Không có lỗi nào xuất hiện cho đến khi pool cạn kiệt hoàn toàn.
  - Khi pool cạn, hệ thống sập đồng loạt (cascading failure) và rất khó debug vì root cause là code health check — nơi cuối cùng mà developer nghi ngờ.
- **Hệ quả kép (Double Failure Mode)**:
  - Khi Redis connection pool cạn kiệt, chính health check cũng thất bại → readiness = DOWN → Kubernetes ngừng route traffic tới Pod → toàn bộ service outage.
  - Nghịch lý: Health check chính là **nguyên nhân** khiến hệ thống DOWN, nhưng Kubernetes sẽ thấy hệ thống DOWN và cố restart Pod, tạo vòng lặp restart liên tục (CrashLoopBackOff).

#### Câu 4: Khi viết unit test cho resource management code (như `RedisHealthIndicator`), tại sao phải sử dụng Mockito `verify(connection, times(1)).close()` thay vì chỉ kiểm tra kết quả trả về?

Trả lời:
- **Kiểm tra kết quả trả về chỉ xác minh hành vi bên ngoài (Black-box Testing)**:
  - Chỉ assert `health.getStatus() == DOWN` cho biết kết quả cuối cùng đúng, nhưng **không xác minh** rằng resource đã được giải phóng.
  - Code có thể trả về đúng status DOWN nhưng vẫn rò rỉ connection — đây chính xác là bug gốc trước khi fix.
- **`verify(connection).close()` kiểm tra hành vi nội bộ quan trọng (White-box Testing cho Side Effects)**:
  - Resource management thuộc loại **side effect quan trọng**: nếu thiếu, hệ thống chạy đúng trong ngắn hạn nhưng sập trong dài hạn.
  - Mockito verify xác minh rằng implementation thực sự gọi `close()` đúng số lần trong đúng execution path:
    ```java
    // Success path: connection được close SAU khi ping() thành công
    verify(connection, times(1)).close();

    // Factory exception: connection KHÔNG BAO GIỜ được tạo nên KHÔNG close
    verifyNoInteractions(connection);
    ```
- **Phát hiện regression sớm**:
  - Nếu developer tương lai refactor code và vô tình bỏ mất `try-with-resources`, test sẽ fail ngay tại `verify(connection, times(1)).close()` thay vì phải chờ production sập sau 2 ngày mới phát hiện.



---

### Triển Khai Production An Toàn: Quản Lý Secret Khởi Động, Phân Cấp Interpolation Docker Compose & Chính Sách TLS Cơ Sở Dữ Liệu (#460)

#### Câu 1: Tại sao việc cấu hình fallback `MARIADB_ROOT_PASSWORD: "${DB_ROOT_PASSWORD:-${DB_PASSWORD}}"` trong Docker Compose là một anti-pattern bảo mật nghiêm trọng, và cách giải quyết chuẩn là gì?

Trả lời:
- **Nguy cơ vi phạm nguyên tắc tách biệt đặc quyền tối thiểu (Least Privilege Violation)**:
  - Tài khoản `root` của MariaDB có toàn quyền quản trị tối cao trên toàn bộ máy chủ CSDL (`SUPER`, `GRANT OPTION`, `SHUTDOWN`, truy cập hệ thống `mysql`, `information_schema`, đọc ghi tệp hệ thống qua `LOAD DATA INFILE`).
  - Tài khoản ứng dụng `japanese_learning_user` (`DB_PASSWORD`) chỉ được phép thao tác DML/DDL trên schema `japanese_learning_db`. Mật khẩu này được nạp vào biến môi trường của container backend, có mặt trong connection pool HikariCP, và có thể xuất hiện trong process environment của ứng dụng.
  - Khi cho phép fallback ngầm định: nếu người triển khai không đặt `DB_ROOT_PASSWORD`, tài khoản `root` sẽ ngẫu nhiên nhận cùng một mật khẩu với tài khoản ứng dụng. Khi đó, bất kỳ sự cố rò rỉ nào đối với mật khẩu ứng dụng (ví dụ SSRF, memory dump, debug endpoint rò rỉ) đều đồng nghĩa với việc kẻ tấn công chiếm toàn quyền kiểm soát cấp cao nhất trên toàn bộ máy chủ database.
- **Giải pháp chuẩn hóa**:
  - Tách biệt hoàn toàn hai biến trong `.env.prod.example`.
  - Sử dụng cú pháp fail-fast parameter expansion của Docker Compose:
    `MARIADB_ROOT_PASSWORD: "${DB_ROOT_PASSWORD:?DB_ROOT_PASSWORD is required and must not be empty}"`
  - Nếu `DB_ROOT_PASSWORD` bị thiếu hoặc rỗng, `docker compose` sẽ từ chối khởi chạy ngay lập tức, ngăn ngừa hoàn toàn tình trạng vô tình chia sẻ mật khẩu giữa root và application user.

#### Câu 2: Trong Docker Compose, tại sao việc khai báo `env_file: [.env.prod]` bên trong một service không giải quyết được các biến nội suy `${VAR}` trong compose file, và khi nào bắt buộc phải dùng cờ `--env-file`?

Trả lời:
- **Phân biệt hai giai đoạn xử lý biến môi trường trong Docker Compose**:
  1. **Compose Parse Time (Giai đoạn Nội suy Client-Side)**:
     - Khi chạy lệnh `docker compose -f docker-compose.prod.yml config` hoặc `up`, CLI trên máy chủ cần đọc file YAML và thay thế toàn bộ các biểu thức dạng `${VAR}` thành giá trị chuỗi cụ thể trước khi gửi cấu hình hoàn chỉnh tới Docker Daemon.
     - Ở giai đoạn này, Docker Compose CLI **chỉ tìm kiếm biến từ**: (a) Environment của shell hiện tại, (b) File `.env` mặc định trong thư mục hiện hành, hoặc (c) File được chỉ định qua cờ `--env-file <path>`.
  2. **Container Runtime (Giai đoạn Khởi chạy Container Daemon-Side)**:
     - Thuộc tính `env_file:` bên trong một service (`services.backend.env_file`) là một chỉ thị dành cho Docker Daemon khi tạo container: Daemon sẽ đọc file đó và truyền các cặp key-value vào môi trường của tiến trình con bên trong container.
     - Thuộc tính này **hoàn toàn không được dùng** để nội suy các biểu thức `${VAR}` trong chính tệp `docker-compose.prod.yml`.
- **Hệ quả và Lý do bắt buộc dùng `--env-file`**:
  - Nếu dự án đặt tên file cấu hình là `.env.prod` (thay vì `.env`), Docker Compose CLI ở bước Parse Time sẽ không tìm thấy file `.env` mặc định.
  - Nếu compose file có các guard fail-fast như `${REDIS_PASSWORD:?err}`, lệnh sẽ lập tức crash với lỗi `required variable REDIS_PASSWORD is missing a value`.
  - Do đó, mọi lệnh `docker compose` làm việc với tệp môi trường tùy chỉnh bắt buộc phải truyền cờ:
    `docker compose --env-file .env.prod -f docker-compose.prod.yml <command>`.

#### Câu 3: Tại sao trong kiến trúc triển khai container, kết nối CSDL cục bộ qua mạng bridge Docker có thể cho phép `useSSL=false` trong khi kết nối tới Remote Database bắt buộc phải bật TLS?

Trả lời:
- **Mạng Bridge Cục bộ Docker (`app-network-prod`)**:
  - Các container `backend` và `db` giao tiếp qua một virtual bridge interface được tạo bởi Docker trên kernel của cùng một máy chủ vật lý.
  - Các gói tin TCP từ backend tới MariaDB chỉ đi qua Linux virtual ethernet pair (`veth`) và bridge driver trong bộ nhớ kernel, hoàn toàn không đi qua card mạng vật lý (NIC) hay bất kỳ thiết bị switch/router/cáp mạng nào ra ngoài internet.
  - Cổng 3306 của MariaDB chỉ sử dụng `expose:` mà không ánh xạ ra host port (`ports:`), ngăn chặn việc truy cập từ mạng ngoài.
  - Trong điều kiện này, việc dùng `useSSL=false` là an toàn, đồng thời loại bỏ chi phí quản lý chứng chỉ số nội bộ (TLS cert renewal) và giảm độ trễ CPU bắt tay mã hóa TLS trên cùng một host.
- **Kết nối Cơ sở Dữ liệu Từ xa (Remote Database / Cloud DB)**:
  - Khi ứng dụng kết nối tới database ngoài container (AWS RDS, Google Cloud SQL, hoặc máy chủ DB riêng biệt qua mạng LAN/VPC/Internet), các gói tin TCP phải đi qua router, switch mạng và có nguy cơ bị nghe lén (sniffing), tấn công Man-In-The-Middle (MITM) hoặc rò rỉ trên các điểm trung chuyển.
  - Nếu tắt TLS (`useSSL=false`), toàn bộ thông tin đăng nhập (`username`, `password`) và dữ liệu nhạy cảm của người dùng (thông tin cá nhân, kết quả học tập, đơn hàng) được truyền dạng văn bản thuần (plain text).
  - Do đó, `ProductionSecurityValidator` thiết lập quy tắc bắt buộc: Cho phép `useSSL=false` duy nhất khi host thuộc danh sách cục bộ (`db`, `localhost`, `127.0.0.1`, `host.docker.internal`), và chặn đứng ngay lập tức nếu kết nối tới remote host mà tắt TLS.

#### Câu 4: Tại sao kỹ thuật Partial Masking (ví dụ: `abcd...1234`) khi ghi log lỗi cấu hình vẫn tiềm ẩn rủi ro an ninh, và nguyên tắc thiết kế log an toàn cho secret là gì?

Trả lời:
- **Rủi ro giảm độ hỗn loạn (Entropy Reduction)**:
  - Che giấu một phần secret (giữ lại 4 ký tự đầu và 4 ký tự cuối) tưởng chừng như vô hại vì "không lộ toàn bộ", nhưng thực tế nó làm suy yếu nghiêm trọng khả năng chống tấn công vét cạn.
  - Ví dụ: Một API key 16 ký tự có độ phức tạp tìm kiếm là $62^{16} \approx 4.7 \times 10^{28}$. Khi kẻ tấn công biết được 4 ký tự đầu và 4 ký tự cuối từ log file, không gian tìm kiếm giảm xuống chỉ còn $62^8 \approx 2.18 \times 10^{14}$ — một con số hoàn toàn khả thi để giải mã trong vài giờ bằng phần cứng hiện đại.
- **Nguyên tắc Thiết kế Log An Toàn Tuyệt Đối (Zero Secret Exposure)**:
  1. **Không in bất kỳ phần nào của giá trị**: Khi phát hiện cấu hình không hợp lệ (placeholder, mật khẩu yếu, token sai định dạng), log chỉ ghi tên thuộc tính cấu hình (`property name`) và lý do vi phạm (`reason`).
     - ❌ `[JWT] 'jwt.secret.access' contains placeholder: 'CHAN...32'"`
     - ✅ `[JWT] 'jwt.secret.access' contains a forbidden placeholder value."`
  2. **Bắt và lọc thông báo ngoại lệ từ thư viện**: Khi decode Base64 hoặc parse URL, không nối trực tiếp `e.getMessage()` nếu exception message có thể chứa nội dung chuỗi đầu vào bị lỗi.
  3. **Bảo vệ ranh giới Observability**: Đảm bảo log an toàn khi được chuyển tiếp tới hệ sinh thái giám sát tập trung (ELK, Datadog, CloudWatch, Sentry) nơi có nhiều người có quyền đọc hơn so với máy chủ lưu trữ `.env.prod`.

#### Câu 5: Làm thế nào để thiết kế bộ kiểm thử tự động (Unit Test & Integration Test) kiểm tra toàn diện chính sách TLS CSDL và việc không rò rỉ secret trong Spring Boot?

Trả lời:
- **Kiểm thử Đơn vị Tách biệt (Unit Testing với `ProductionSecurityValidatorTest`)**:
  - **Kiểm thử Ma trận TLS CSDL**: Khởi tạo validator và truyền các biến thể URL JDBC khác nhau để xác minh:
    - URL cục bộ `jdbc:mariadb://db:3306/db?useSSL=false` $\rightarrow$ hợp lệ (không có lỗi `[Database]`).
    - URL từ xa `jdbc:mariadb://db.prod.internal:3306/db?useSSL=true` $\rightarrow$ hợp lệ.
    - URL từ xa với `sslMode=verify-full`, `verify-ca`, `trust` $\rightarrow$ hợp lệ.
    - URL từ xa với `useSSL=false` hoặc `sslMode=disable` $\rightarrow$ bắt buộc xuất hiện lỗi vi phạm `Disabling TLS ... on remote database host ... is strictly prohibited`.
    - URL thiếu tham số TLS `jdbc:mariadb://db:3306/db` $\rightarrow$ bắt buộc xuất hiện lỗi `must define an explicit TLS policy`.
  - **Kiểm thử Không Rò Rỉ Secret (`SecretMaskingAndLoggingSafetyTests`)**:
    - Truyền vào các chuỗi secret giả lập chứa từ khóa nhạy cảm độc nhất (ví dụ: `CHANGE_ME_very_secret_key_1234567890`, password `weakpass123`).
    - Thực thi hàm `validator.validate()` và duyệt qua toàn bộ danh sách `List<String> errors`.
    - Sử dụng `assertFalse(error.contains("very_secret_key"))` và `assertFalse(error.contains("weakpass123"))` để đảm bảo không một phần tử nào trong danh sách lỗi chứa chuỗi con của secret.
- **Kiểm thử Tích hợp Khởi động Sớm (Integration Testing với `ApplicationContextRunner`)**:
  - Sử dụng `ApplicationContextRunner.withUserConfiguration(ProductionSecurityValidator.class)`.
  - Kích hoạt `spring.profiles.active=prod` cùng các cấu hình vi phạm để xác minh `context.getStartupFailure()` ném đúng `IllegalStateException` khi khởi động Spring context thực tế.

---

### Kiến Trúc Xác Thực Đa Tab: Khóa Tuần Tự Hóa Refresh Token, Chống Token Reuse & Đồng Bộ Hóa Phiên Làm Việc (#464)

#### Câu 1: Trình bày chi tiết cơ chế Token Reuse Detection tại backend (Spring Boot) và giải thích tại sao hiện tượng "Multi-Tab Refresh Race Condition" trong SPA lại dẫn đến việc toàn bộ phiên của người dùng bị thu hồi bất ngờ?

Trả lời:
- **Cơ chế Token Reuse Detection phía Backend (RFC 6749 & RFC 6819 BCP)**:
  - Khi triển khai Refresh Token Rotation (RTR), mỗi refresh token chỉ được phép sử dụng **duy nhất một lần**.
  - Khi client gửi request `POST /api/auth/refresh-token` với cookie chứa `token_1`:
    1. Backend tìm entity `RefreshToken` tương ứng trong CSDL.
    2. Nếu `token_1.getRevoked() == true`: Backend coi đây là dấu hiệu của một vụ tấn công chiếm đoạt token (Token Theft) — kẻ tấn công đang cố sử dụng một token đã qua sử dụng mà client hợp pháp đã xoay vòng trước đó.
    3. Phản ứng phòng vệ tự động (`AuthServiceImpl.java:251`):
       - Ghi audit log cảnh báo an ninh `TOKEN_REUSE_DETECTED`.
       - Lập tức thu hồi **tất cả** các refresh token thuộc về `userId` đó trong bảng `refresh_tokens` (`refreshTokenRepository.revokeAllByUserId(userId)`).
       - Ném ngoại lệ `AppException(ErrorCode.REFRESH_TOKEN_REVOKED)` (HTTP 401).
- **Hiện tượng Multi-Tab Refresh Race Condition trong SPA**:
  - Giả sử người dùng mở Tab A và Tab B song song. Khi Access Token (in-memory) hết hạn hoặc khi mở lại trình duyệt:
    - Cả 2 tab đều bắt gặp lỗi 401 hoặc cùng chạy `initAuth()`.
    - Do biến `isRefreshing` chỉ nằm trong bộ nhớ riêng của từng tiến trình tab, cả Tab A và Tab B đều thấy "chưa có ai refresh" và cùng lúc gửi request `POST /api/auth/refresh-token`.
    - Trình duyệt đính kèm cùng một cookie `token_1` cho cả 2 request.
    - Request của Tab A tới server nhanh hơn $10\text{ms}$: Server xoay vòng `token_1` $\rightarrow$ `token_2`, đánh dấu `token_1.revoked = true`, và trả về `token_2` cho Tab A.
    - Request của Tab B tới server ngay sau đó, mang theo `token_1`. Server kiểm tra thấy `token_1.revoked == true`!
    - Server kích hoạt quy trình chống Token Reuse, hủy luôn cả `token_2` của Tab A và toàn bộ phiên khác của người dùng!
  - Kết quả: Người dùng đang sử dụng bình thường thì đột ngột bị đăng xuất cưỡng bức khỏi toàn bộ hệ thống.

#### Câu 2: Tại sao giải pháp lưu Access Token vào `localStorage` để các tab dùng chung lại bị coi là một Anti-Pattern bảo mật nghiêm trọng trong ứng dụng tài chính/doanh nghiệp? Mô hình "Zero Access-Token Persistence" giải quyết bài toán này ra sao?

Trả lời:
- **Nguy cơ chí mạng khi lưu Access Token vào `localStorage`**:
  1. **Không có cơ chế kiểm soát truy cập (Zero Access Boundary)**: Mọi đoạn mã JavaScript chạy trên trang (bao gồm code bên thứ ba, thư viện CDN, tracking script, analytics, hoặc mã độc chèn qua lỗ hổng XSS) đều có quyền đọc toàn bộ dữ liệu trong `localStorage` thông qua `window.localStorage.getItem(...)`.
  2. **Thời gian tồn tại không xác định (Persistence Vulnerability)**: `localStorage` không tự động hết hạn và không biến mất khi đóng tab/trình duyệt, làm tăng diện tích tấn công (attack surface) trên các thiết bị dùng chung (shared workstation/kiosk).
  3. **Không hỗ trợ cờ HttpOnly**: Trái ngược với Cookie, không có cách nào ngăn JavaScript truy cập `localStorage`.
- **Mô hình "Zero Access-Token Persistence" (Kiến trúc Không Lưu Trữ Bền Vững)**:
  - **Access Token (JWT ngắn hạn 15–30 phút)**: Duy trì **duy nhất trong bộ nhớ (In-Memory)** của Vue Pinia store và Axios request headers. Khi đóng tab hoặc F5, token này tự động biến mất khỏi RAM, ngăn chặn hoàn toàn việc đánh cắp token qua XSS Storage Exfiltration.
  - **Refresh Token (Dài hạn)**: Được quản lý trong **HttpOnly, Secure, SameSite Cookie** bởi trình duyệt. JavaScript hoàn toàn không thể đọc hay ghi cookie này.
  - **Đồng bộ đa tab không dùng Token Persistence**: Thay vì chia sẻ access token qua storage, các tab chỉ gửi các **tín hiệu phiên làm việc (Session Signals)** trừu tượng (`AUTH_REFRESH_START`, `AUTH_REFRESH_SUCCESS`, `AUTH_LOGOUT`). Access Token không bao giờ rời khỏi bộ nhớ RAM của từng tab.

#### Câu 3: Làm thế nào để thiết kế một khóa Mutex phân tán giữa các tab trình duyệt (Cross-Tab Distributed Mutex Lock) an toàn, chống Deadlock và có cơ chế đánh thức phản ứng (Reactive Wakeup)?

Trả lời:
- **Trạng thái khóa phân tán (Distributed State) trong `localStorage`**:
  - `localStorage` là kho lưu trữ đồng bộ (synchronous) duy nhất chia sẻ giữa các tab cùng origin.
  - Khi Tab A muốn thực thi refresh, nó kiểm tra khóa `_auth_refresh_lock_`. Nếu khóa trống hoặc đã hết hạn, Tab A ghi:
    ```json
    { "tabId": "tab_A", "timestamp": 1732500000000, "expiresAt": 1732500005000 }
    ```
- **Cơ chế chống Deadlock bằng TTL (Time-To-Live)**:
  - Nếu Tab A bị crash, mất kết nối, hoặc user tắt tab khi đang giữ khóa, khóa sẽ không bị khóa chết mãi mãi.
  - Tab B kiểm tra `now >= lock.expiresAt` (mặc định 5000ms). Nếu quá hạn, Tab B được quyền ghi đè (Stale Lock Stealing) và chiếm quyền thực thi.
- **Cơ chế Đánh thức Phản ứng (Reactive Wakeup) qua `BroadcastChannel`**:
  - Nếu chỉ dùng `setInterval` để kiểm tra khóa (polling), các tab phải chịu độ trễ hoặc hao phí CPU.
  - Tab B lắng nghe kênh `BroadcastChannel('japanese_learning_auth_channel')`.
  - Khi Tab A refresh thành công, Tab A xóa khóa trong `localStorage` và phát tín hiệu `AUTH_REFRESH_SUCCESS`.
  - Tab B nhận tín hiệu qua event listener, lập tức kích hoạt `wakeUpWaiter()` để kiểm tra lại khóa và chiếm khóa ngay trong microtask tiếp theo mà không cần chờ hết chu kỳ polling.
- **Hủy chờ sớm khi phiên bị lỗi (Failure Fast-Abort)**:
  - Nếu Tab A gặp lỗi 401 khi refresh, Tab A giải phóng khóa và phát `AUTH_REFRESH_FAILURE`.
  - Tab B nhận tín hiệu thất bại sẽ **không** cố gắng chiếm khóa để gọi lại `/auth/refresh-token` (tránh tạo bão request lỗi), mà lập tức hủy hàng đợi chờ, dọn dẹp state và chuyển hướng trang.

#### Câu 4: Phân tích chi tiết chuỗi tương tác (Sequence of Interaction) giữa Tab A, Tab B và Backend khi cả hai tab cùng gặp lỗi HTTP 401 vào cùng một thời điểm?

Trả lời:
- **Bước 1 (Tranh chấp khóa)**:
  - Tại $t = 0\text{ms}$, Tab A và Tab B cùng nhận HTTP 401 từ backend.
  - Cả hai tab cùng gọi `authCoordinator.runWithRefreshLock(...)`.
  - Tab A nhanh hơn một vài micro giây, ghi thành công khóa `_auth_refresh_lock_` với `tabId: "tab_A"`.
  - Tab B đọc thấy khóa đang do `tab_A` nắm giữ. Tab B chuyển sang trạng thái chờ, lắng nghe `BroadcastChannel`.
- **Bước 2 (Tab A thực thi refresh)**:
  - Tab A gửi request `POST /api/auth/refresh-token`.
  - Trình duyệt đính kèm cookie `refreshToken = R1`.
  - Backend xác thực R1 hợp lệ, xoay vòng thành R2.
  - Backend trả về cho Tab A:
    - Header: `Set-Cookie: refreshToken=R2; HttpOnly; SameSite=Lax`.
    - Body: `{ code: 1000, result: { accessToken: "token_A" } }`.
  - Trình duyệt tự động cập nhật Cookie Jar của Origin thành `refreshToken = R2`.
- **Bước 3 (Tab A hoàn tất & Giải phóng khóa)**:
  - Tab A nạp `token_A` vào Pinia state và Axios headers của Tab A.
  - Tab A retry lại request ban đầu thành công.
  - Tab A gọi `releaseRefreshLock(true)`: Xóa khóa trong `localStorage` và phát tín hiệu `AUTH_REFRESH_SUCCESS`.
- **Bước 4 (Tab B thức dậy & Thực thi tuần tự)**:
  - Tab B nhận `AUTH_REFRESH_SUCCESS` từ Tab A qua `BroadcastChannel`.
  - Tab B thức dậy, kiểm tra thấy khóa đã tự do, lập tức ghi khóa với `tabId: "tab_B"`.
  - Tab B gửi request `POST /api/auth/refresh-token`.
  - **Điểm mấu chốt**: Trình duyệt lúc này đính kèm cookie mới `refreshToken = R2` (đã được cập nhật từ response của Tab A ở Bước 2)!
  - Backend nhận R2 (hoàn toàn hợp lệ, không bị revoked), xoay vòng thành R3, và cấp `accessToken = "token_B"` cho Tab B.
  - Tab B nạp `token_B` vào Pinia của Tab B, retry request ban đầu thành công, và giải phóng khóa.
- **Kết luận**: Cả hai tab đều hoàn thành nhiệm vụ mà không có bất kỳ xung đột nào, và backend không phát hiện bất kỳ dấu hiệu Token Reuse nào!

#### Câu 5: Làm thế nào để viết Unit Test xác định (Deterministic Testing) cho hệ thống điều phối xác thực đa tab trong môi trường Single-Process như Vitest và JSDOM?

Trả lời:
- **Thách thức của môi trường Unit Test**:
  - Trong trình duyệt thật, mỗi tab là một tiến trình/global window riêng biệt.
  - Trong Vitest / JSDOM, toàn bộ file test chạy trong một process Node.js đơn lẻ. Nếu module chỉ xuất ra một biến singleton `currentTabId`, việc giả lập Tab A và Tab B sẽ bị ghi đè lẫn nhau (self-message filtering sẽ coi thông điệp từ tab khác là từ chính mình).
- **Giải pháp Kiến trúc: Thiết kế `AuthCoordinator` Class đa thực thể**:
  - Tách module thành `class AuthCoordinator` có thể khởi tạo nhiều thực thể độc lập (`new AuthCoordinator({ tabId: 'tab-1' })`, `new AuthCoordinator({ tabId: 'tab-2' })`).
  - Xuất bản đồng thời instance mặc định `defaultCoordinator` cho production code.
- **Kỹ thuật Kiểm thử Xác định**:
  1. **Khởi tạo hai instance Tab 1 và Tab 2 trong cùng một test case**: Cả hai cùng lắng nghe chung `BroadcastChannel` và `window.localStorage` của JSDOM.
  2. **Kiểm thử Mutual Exclusion**: Tab 1 chiếm khóa $\rightarrow$ Tab 2 gọi `acquireRefreshLock()` $\rightarrow$ Verify Tab 2 chưa thể lấy được khóa $\rightarrow$ Tab 1 giải phóng khóa $\rightarrow$ Verify Tab 2 lấy được khóa thành công.
  3. **Kiểm thử Abort on Failure**: Tab 1 chiếm khóa $\rightarrow$ Tab 2 chờ $\rightarrow$ Tab 1 gọi `release(false, { reason: 'Revoked' })` $\rightarrow$ Verify Promise của Tab 2 lập tức reject với đúng message lỗi mà không tiếp tục chờ timeout.
  4. **Kiểm thử Triệt tiêu Unhandled Promise Rejection**: Khi kiểm thử nhiều request đồng thời bị reject cùng lúc, sử dụng `await Promise.all([expect(p1).rejects..., expect(p2).rejects...])` để đảm bảo tất cả các handler được gắn đồng thời trong cùng tick microtask, tránh warning unhandled rejection của Node.js.
  5. **Kiểm thử Bảo mật Dữ liệu**: Xác minh hàm `sendSignal` chủ động ném lỗi nếu ai đó cố tình đưa `accessToken`, `refreshToken`, `token` hoặc `password` vào payload.


---

## GitHub Actions Supply Chain Hardening & Action Pinning

#### Câu 1: Tại sao việc sử dụng tag (như `@v4`) hoặc branch (như `@master`) trong GitHub Actions lại bị coi là rủi ro an ninh chuỗi cung ứng nghiêm trọng (Supply Chain Vulnerability)? Giải pháp triệt để là gì?

Trả lời:
- **Bản chất của Git Tag và Branch là Mutable Reference (Tham chiếu Khả Biến)**:
  - Trong Git, branch là một con trỏ trôi (floating pointer) luôn dịch chuyển tới commit mới nhất. Việc dùng `@master` (ví dụ `aquasecurity/trivy-action@master`) đồng nghĩa với việc mỗi lần CI chạy, pipeline sẽ tự động tải mã nguồn mới nhất trên nhánh master mà không có bất kỳ bước kiểm duyệt (review) hay kiểm thử nào.
  - Ngay cả Git Tag (`@v4`, `@v2.3.8`) cũng không đảm bảo tính bất biến. Bất kỳ ai có quyền push lên repository upstream (hoặc kẻ tấn công đánh cắp được token của tác giả) đều có thể chạy lệnh `git tag -d v4` rồi tạo lại tag `v4` trỏ vào một commit chứa mã độc (Tag Tampering).
- **Hậu quả tiềm tàng**:
  - Khi action độc hại chạy trong môi trường CI runner, nó có quyền truy cập vào biến môi trường, secrets, mã nguồn, và `GITHUB_TOKEN`. Kẻ tấn công có thể trích xuất bí mật ra máy chủ bên ngoài hoặc tiêm mã độc vào artifact/docker image xuất xưởng.
- **Giải pháp triệt để**:
  - **Ghim cứng toàn bộ third-party actions vào Full Commit SHA (40 ký tự hex)**.
  - Mã SHA-1 được sinh ra từ nội dung mật mã của commit; bất kỳ thay đổi nào dù chỉ 1 ký tự trong mã nguồn cũng sẽ thay đổi hoàn toàn mã SHA, triệt tiêu mọi khả năng bị tấn công qua sửa đổi tag ngầm.

#### Câu 2: Khi ghim action vào commit SHA 40 ký tự bất biến, làm thế nào để duy trì tính dễ đọc (readability) cho con người và hỗ trợ các công cụ quản lý phụ thuộc tự động như Dependabot / Renovate?

Trả lời:
- **Thách thức của Commit SHA thuần túy**:
  - Một chuỗi SHA dài 40 ký tự như `11bd71901bbe5b1630ceea73d27597364c9af683` hoàn toàn không có ý nghĩa ngữ cảnh đối với lập trình viên đọc code workflow (không biết đây là v3, v4, hay v4.2.2).
- **Giải pháp chuẩn hóa: Inline Version Comment**:
  - Đặt comment phiên bản dạng `# vX.Y.Z` ngay sau tham chiếu action trên cùng một dòng:
    ```yaml
    - uses: actions/checkout@11bd71901bbe5b1630ceea73d27597364c9af683 # v4.2.2
    - uses: actions/setup-node@1d0ff469b7ec7b3cb9d8673fde0c81c44821de2a # v4.2.0
    ```
- **Lợi ích**:
  1. **Tính dễ đọc cho con người**: Reviewer lập tức nhận biết phiên bản logic mà workflow đang hướng tới.
  2. **Tương thích tự động hóa**: Các công cụ như GitHub Dependabot và Renovate Bot hiểu cú pháp chú thích này. Khi phát hiện phiên bản mới, bot sẽ tự động mở Pull Request cập nhật cả chuỗi commit SHA mới lẫn comment phiên bản tương ứng.

#### Câu 3: Làm thế nào để xây dựng một cơ chế tự động (CI Gatekeeper) từ chối mọi thay đổi nếu lập trình viên vô tình đưa mutable tag hoặc branch vào workflow?

Trả lời:
- **Xây dựng Script thẩm định chuỗi cung ứng (`validate_action_pins.sh`)**:
  - Script duyệt qua tất cả các file cấu hình YAML trong thư mục `.github/workflows`.
  - Phân tích từng dòng chứa chỉ thị `uses:`.
  - Bỏ qua các action cục bộ nội bộ repository (bắt đầu bằng `./`).
  - Đối với third-party actions, tách phần tham chiếu sau ký tự `@` và kiểm tra khớp với biểu thức chính quy 40 ký tự hex:
    ```bash
    SHA_REGEX='^[0-9a-fA-F]{40}$'
    ```
  - Kiểm tra thêm sự tồn tại của version comment qua `COMMENT_REGEX='#[[:space:]]*v?[0-9a-zA-Z._-]+'`.
  - Nếu phát hiện bất kỳ tag dạng `@v...` hay `@master`/`@main` hoặc short SHA (7 ký tự), script lập tức in cảnh báo chi tiết và thoát với mã lỗi `exit 1`.
- **Tích hợp vào Pipeline CI**:
  - Đặt bước thẩm định này ở vị trí đầu tiên ngay sau bước `actions/checkout` trong job quét bảo mật (`security-scans`).
  - Nếu bất kỳ commit nào vi phạm chính sách ghim SHA, pipeline sẽ fail-fast ngay lập tức trước khi tải hoặc thực thi bất kỳ phụ thuộc nào khác.

#### Câu 4: Nguyên nhân nào dẫn đến lỗi `Unable to resolve action ..., unable to find version <commit-sha>` trên GitHub Actions runner và quy trình chuẩn để xác thực tính tồn tại của commit SHA là gì?

Trả lời:
- **Nguyên nhân cốt lõi**:
  - GitHub Actions runner tải action bằng cách truy vấn Git commit trực tiếp từ repository của action đó. Nếu chuỗi commit SHA 40 ký tự bị sai lệch dù chỉ 1 ký tự (do copy-paste sai từ blog/snippet trên mạng, hoặc trích xuất nhầm tree-hash/blob-hash thay vì commit-hash), GitHub Runner sẽ không tìm thấy commit object tương ứng và báo lỗi:
    `Unable to resolve action ..., unable to find version <commit-sha>`.
- **Quy trình chuẩn hóa xác thực SHA qua `git ls-remote`**:
  - Không bao giờ dựa vào nguồn tài liệu thứ cấp không chính thống.
  - Sử dụng lệnh Git truy vấn trực tiếp Git Remote Upstream của action:
    ```bash
    git ls-remote --tags https://github.com/actions/setup-node.git refs/tags/v4.2.0
    ```
  - Lệnh này trả về chính xác commit SHA gắn liền với tag phát hành trên GitHub servers, đảm bảo 100% runner giải mã và tải thành công.

#### Câu 5: Phân tích nguyên tắc Quyền Tối Thiểu (Least Privilege) trong GitHub Actions: Khác biệt giữa Workflow-level Permissions và Job-level Permissions, và tại sao cần áp dụng phòng thủ theo chiều sâu (Defense-in-Depth)?

Trả lời:
- **Mặc định nguy hiểm của `GITHUB_TOKEN`**:
  - Theo mặc định của nhiều tổ chức GitHub, `GITHUB_TOKEN` được cấp quyền đọc và ghi (Read/Write) vào repository (code, issues, pull requests, packages). Nếu một action của bên thứ ba bị nhiễm mã độc, nó có thể tự động tạo commit, push mã độc, hoặc trích xuất artifact bí mật.
- **Workflow-level Permissions**:
  - Khai báo ở mức cao nhất của file YAML:
    ```yaml
    permissions:
      contents: read
    ```
  - Thu hồi toàn bộ quyền ghi mặc định, chỉ cấp quyền đọc mã nguồn cho toàn bộ pipeline.
- **Job-level Permissions (Phòng thủ theo chiều sâu - Defense-in-Depth)**:
  - Khai báo rõ ràng khối `permissions:` trong từng job đơn lẻ:
    ```yaml
    jobs:
      frontend:
        runs-on: ubuntu-latest
        permissions:
          contents: read
    ```
  - **Lý do cần cả hai cấp độ**:
    1. Giảm thiểu rủi ro con người (Human Error): Nếu trong tương lai có lập trình viên vô tình xóa hoặc chỉnh sửa quyền ở cấp workflow để phục vụ một job cụ thể, các job còn lại vẫn được bảo vệ nguyên vẹn bởi ranh giới quyền của chính job đó.
    2. Độc lập hóa ngữ cảnh bảo mật: Cho phép mở rộng quyền chỉ riêng cho job thực sự cần (ví dụ job release cần `contents: write`), trong khi tất cả các job kiểm thử/build thông thường chỉ có quyền đọc.


---

## Flashcard Review Idempotency & Concurrency

#### Câu 1: Tại sao việc đặt `UNIQUE` trực tiếp trên cột `idempotency_key` (global uniqueness) lại là một lỗi thiết kế nghiêm trọng trong API đa người dùng?

Trả lời:
- **Va chạm và DoS chéo giữa các user (Cross-User Collision)**:
  - Nếu User A gửi `idempotencyKey = "card-101-1"`, bản ghi được lưu toàn cục. Khi User B gửi cùng chuỗi khóa đó, truy vấn `findByIdempotencyKey` sẽ trả về bản ghi của User A, khiến hệ thống hiểu nhầm là request của User B đã xử lý rồi và bỏ qua việc cập nhật tiến độ + cộng XP cho User B.
  - Nếu bỏ qua tầng service, tầng DB cũng sẽ ném lỗi `DataIntegrityViolationException` làm User B gặp lỗi 500 dù chưa từng gửi request đó.
- **Cách khắc phục**:
  - Ràng buộc duy nhất ở DB phải là cặp `(user_id, idempotency_key)` (`uk_flashcard_review_user_idempotency`), và tầng repository chỉ cung cấp phương thức truy vấn theo user (`findByUserIdAndIdempotencyKey(userId, key)`).

#### Câu 2: Trong `FlashcardServiceImpl.reviewCard`, tại sao cần gọi `findByEmailForUpdate` thay vì gọi `findByEmail` rồi mới gọi `findByIdForUpdate`?

Trả lời:
- **Liên quan đến MVCC Snapshot trong MariaDB InnoDB (`REPEATABLE READ`)**:
  - Trong `REPEATABLE READ`, snapshot đọc nhất quán (consistent read snapshot) được thiết lập ở câu lệnh `SELECT` không khóa đầu tiên trong transaction.
  - Nếu chạy `findByEmail` trước, snapshot đã bị đóng băng trước khi lấy khóa. Khi Thread 2 đợi Thread 1 commit rồi mới chạy `SELECT` kiểm tra `FlashcardReviewLog`, Thread 2 vẫn có thể không thấy bản ghi vừa commit của Thread 1.
  - Khi đặt `findByEmailForUpdate` (`SELECT ... FOR UPDATE`) làm truy vấn đầu tiên, Thread 2 bị chặn ngay từ đầu transaction trước khi bất kỳ snapshot nào được mở, đảm bảo sau khi nhận khóa sẽ nhìn thấy toàn bộ dữ liệu đã commit của Thread 1.

#### Câu 3: Tại sao phải `saveAndFlush` `FlashcardReviewLog` trước khi cập nhật `FlashcardProgress` và gọi `ScoringService.addXp`?

Trả lời:
- `ScoringService.addXp` được gọi với `referenceId = null` cho `FLASHCARD_REVIEWED` (vì người dùng có thể ôn lại cùng một thẻ nhiều lần hợp lệ với các `idempotencyKey` khác nhau). Do đó `ScoringService` không tự loại bỏ trùng lặp theo `referenceId`.
- Nếu cập nhật `FlashcardProgress` hoặc gọi `addXp` trước, và chỉ để `FlashcardReviewLog` flush lúc cuối transaction:
  - Khi xảy ra trùng lặp bất ngờ ở DB, các thao tác trước đã chạy qua `ScoringService` (thậm chí khóa và tính lại streak/level) trước khi lỗi nổ ra ở bước commit.
- Việc `saveAndFlush(reviewLog)` ngay sau bước validate đảm bảo ràng buộc `uk_flashcard_review_user_idempotency` được kiểm tra tức thì trước mọi thay đổi tiến độ SRS và điểm XP.

#### Câu 4: Làm thế nào để viết Flyway migration xóa một ràng buộc `UNIQUE` không có tên tường minh mà chạy được trên cả MariaDB và H2 (`MODE=MySQL`)?

Trả lời:
- Inline `UNIQUE` ở `V4` tạo tên index/constraint khác nhau trên MariaDB (`idempotency_key`) và H2 (`CONSTRAINT_...`), nên `ALTER TABLE ... DROP INDEX idempotency_key` sẽ bị lỗi trên H2.
- Giải pháp portable là **Column Swap**:
  1. Thêm cột tạm `idempotency_key_tmp VARCHAR(255) NULL`.
  2. `UPDATE` sao chép dữ liệu sang cột tạm để không mất dữ liệu cũ.
  3. `DROP COLUMN idempotency_key` (cả MariaDB và H2 đều tự động gỡ constraint/index gắn với cột bị xóa).
  4. `CHANGE COLUMN idempotency_key_tmp idempotency_key VARCHAR(255) NOT NULL`.
  5. `ADD CONSTRAINT uk_flashcard_review_user_idempotency UNIQUE (user_id, idempotency_key)`.

---

## Flashcard Due Card Query Optimization

#### Câu 1: Tại sao mô hình "load toàn bộ thẻ của deck rồi lọc trên Java Stream" lại gây vấn đề khi hệ thống mở rộng?

Trả lời:
- **Lãng phí băng thông và RAM**: Nếu một deck có 2.000 thẻ nhưng người dùng chỉ cần lấy 20 thẻ đến hạn cho một phiên ôn tập, việc gọi `findByDeckId` rồi `findByUserIdAndFlashcardIdIn` sẽ kéo toàn bộ 2.000 entity `Flashcard` và tối đa 2.000 entity `FlashcardProgress` qua mạng vào JVM Heap rồi mới bỏ đi 99% số lượng đó.
- **Áp lực GC (Garbage Collection) và độ trễ**: Dưới tải đồng thời nhiều người dùng mở deck cùng lúc, lượng object ngắn hạn tăng đột biến, gây tăng GC pause và độ trễ P95/P99.
- **Giải pháp**: Đẩy điều kiện lọc, sắp xếp `ORDER BY f.id ASC` và `Pageable` (`PageRequest.of(0, 20)`) xuống tầng CSDL để DB chỉ đọc và trả về đúng 20 bản ghi cần thiết.

#### Câu 2: Trong câu JPQL `LEFT JOIN FlashcardProgress fp ON fp.flashcard.id = f.id AND fp.user.id = :userId`, điều gì xảy ra nếu ta chuyển `fp.user.id = :userId` xuống mệnh đề `WHERE`?

Trả lời:
- Nếu đưa `fp.user.id = :userId` xuống `WHERE` (ví dụ `WHERE f.deck.id = :deckId AND fp.user.id = :userId`), thì với những thẻ **chưa từng được user học** (không có dòng nào trong `flashcard_progress`), `fp.user.id` sẽ mang giá trị `NULL`.
- Phép so sánh `NULL = :userId` cho kết quả `UNKNOWN` (bị loại bởi `WHERE`), vô tình biến `LEFT JOIN` thành `INNER JOIN` và làm biến mất toàn bộ thẻ mới của user.
- Đặt `fp.user.id = :userId` trong mệnh đề `ON` đảm bảo phép join chỉ ghép bản ghi progress của đúng user đó, còn nếu không có thì vẫn giữ lại dòng `Flashcard` với `fp.id IS NULL`.

#### Câu 3: Các index hiện có hỗ trợ truy vấn `findDueCardsByDeckId` như thế nào và làm sao kiểm chứng?

Trả lời:
- Bảng `flashcards` có index `(deck_id, id)` (`idx_flashcards_deck_id_asc`), giúp lọc theo `deck_id` và duyệt sẵn theo thứ tự `id ASC` nên có thể dừng sớm ngay khi gom đủ 20 thẻ (`LIMIT 20`).
- Bảng `flashcard_progress` có composite index `(user_id, flashcard_id, next_review_time)` (`idx_flashcard_progress_user_card_due`), khớp đúng thứ tự các cột join (`user_id`, `flashcard_id`) và cột lọc điều kiện (`next_review_time <= :currentTime`).
- Trong dự án, ta kiểm chứng bằng integration test [`FlashcardDueCardIndexMigrationH2IT`](file:///home/glitchtran/CODETHU/IT/ITWork/b2c_120626_JapaneseLearningWeb/backend/src/test/java/com/japaneselearning/FlashcardDueCardIndexMigrationH2IT.java) thông qua `INFORMATION_SCHEMA` và chạy `EXPLAIN` plan để đảm bảo trình tối ưu hóa không rơi vào full table scan trên `flashcards`.

#### Câu 4: Tại sao nên tiêm `java.time.Clock` vào Service thay vì gọi trực tiếp `LocalDateTime.now(ZoneOffset.UTC)`?

Trả lời:
- Gọi trực tiếp `LocalDateTime.now(...)` làm logic phụ thuộc vào đồng hồ hệ thống thực tế, khiến unit test khó kiểm tra chính xác các trường hợp biên như `nextReviewTime == currentUtc` (phải được tính là đến hạn `<=`) hoặc `nextReviewTime == currentUtc + 1s` (chưa đến hạn).
- Khi tiêm `Clock` qua constructor (mặc định `Clock.systemUTC()` trong production), unit test có thể truyền `Clock.fixed(...)` để kiểm soát tuyệt đối mốc thời gian mà không cần `Thread.sleep` hay mock static.

---

## Student Dashboard Optimization & Backward-Compatible Pagination

#### Câu 1: Tại sao việc truyền `List<Long> courseIds` vào `IN (:courseIds)` trong `getMyProgressOverview()` lại có rủi ro khi user ghi danh nhiều khóa học?

Trả lời:
- **Giới hạn tham số và hiệu năng query plan**: Khi user có hàng trăm/nghìn enrollment, câu SQL với `IN (?, ?, ..., ?)` rất dài khiến DB khó tái sử dụng execution plan cache và có thể chạm giới hạn số bind parameters ở một số hệ quản trị CSDL.
- **Lãng phí bộ nhớ trước đó**: Để có được `courseIds`, ứng dụng phải tải toàn bộ `CourseEnrollment` và `Course` entity lên JVM Heap chỉ để gọi `getId()` và `getTotalLessons()`.
- **Giải pháp**: Dùng SQL scalar projection `COUNT(e.id)` + `SUM(c.totalLessons)` trên `CourseEnrollment`, và `JOIN CourseEnrollment e ON e.course.id = lp.lesson.course.id` trong `LessonProgressRepository` để lọc trực tiếp theo `e.user.id = :userId AND e.status IN :statuses` mà không cần danh sách `IN`.

#### Câu 2: Làm thế nào để giới hạn/phân trang API `My Courses` mà không làm vỡ các client hiện tại?

Trả lời:
- Nếu đổi thẳng kiểu trả về của `GET /api/users/me/courses` từ JSON array (`List<MyCourseRes>`) sang object `PageResponse`, các client cũ hoặc integration test đọc `$.result[0]` sẽ bị lỗi ngay lập tức.
- Cách tiếp cận an toàn (backward-compatible):
  1. Giữ nguyên `GET /api/users/me/courses` trả về `List<MyCourseRes>`, nhưng bên trong service chỉ lấy tối đa 50 bản ghi đầu tiên (`PageRequest.of(0, 50)`) bằng SQL projection để bảo vệ bộ nhớ/DB.
  2. Mở endpoint `GET /api/users/me/courses/paged` trả về `PageResponse<MyCourseRes>` cho nhu cầu phân trang đầy đủ (`page >= 0`, `1 <= size <= 100`).
  3. Ở frontend [`StudentService.getMyCourses(params)`](file:///home/glitchtran/CODETHU/IT/ITWork/b2c_120626_JapaneseLearningWeb/frontend/src/services/student.service.js#L16-L48), dùng Adapter pattern để gắn metadata phân trang lên mảng trả về khi gọi `/paged`.

#### Câu 3: Tại sao cần tách `countQuery` và thêm tie-breaker `e.id DESC` trong `findAccessibleEnrolledCourses`?

Trả lời:
- **Tách `countQuery`**: Trong câu query chính ta `JOIN e.course c` để lấy thông tin khóa học (`title`, `slug`, `thumbnailUrl`), nhưng với câu đếm tổng số bản ghi (`COUNT(e.id)`), vì `course_id` là `NOT NULL` nên `countQuery` không cần `JOIN courses`, giúp DB thực hiện `COUNT` nhanh hơn trên index của `course_enrollments`.
- **Tie-breaker `e.id DESC`**: Nhiều enrollment có thể có cùng giá trị `enrolledAt` (đặc biệt khi import hàng loạt hoặc trong test). Nếu chỉ `ORDER BY e.enrolledAt DESC`, thứ tự giữa các trang có thể bị xáo trộn (pagination jitter) dẫn đến trùng hoặc sót khóa học khi chuyển trang. Thêm `e.id DESC` đảm bảo thứ tự xác định 100%.

#### Câu 4: Làm thế nào để kiểm chứng tự động rằng dashboard thực sự chạy $O(1)$ câu SQL khi dữ liệu lớn?

Trả lời:
- Trong [`StudentDashboardPerformanceAndCorrectnessIT`](file:///home/glitchtran/CODETHU/IT/ITWork/b2c_120626_JapaneseLearningWeb/backend/src/test/java/com/japaneselearning/module_user/service/StudentDashboardPerformanceAndCorrectnessIT.java), ta bật `spring.jpa.properties.hibernate.generate_statistics=true`, tạo 120 accessible enrollments + 25 paused/cancelled enrollments + dữ liệu của user khác, sau đó dùng Hibernate `Statistics.getPrepareStatementCount()` để assert:
  - `getMyProgressOverview()` thực thi `<= 3` câu SQL.
  - `getMyCourses()` và mỗi trang của `getMyCourses(Pageable)` thực thi `<= 5` câu SQL, đồng thời duyệt qua toàn bộ các trang để kiểm tra không có `courseId` nào bị trùng hoặc thiếu.

---

## Public Course Search Optimization (MariaDB FULLTEXT & Multilingual)

#### Câu 1: Tại sao `LOWER(col) LIKE LOWER(CONCAT('%', :keyword, '%'))` lại chậm và không tận dụng được B-Tree index?

Trả lời:
- **Leading wildcard (`%keyword%`)**: B-Tree index lưu trữ theo thứ tự từ điển từ trái sang phải; chỉ `LIKE 'prefix%'` mới dùng được index range scan, còn `%keyword%` buộc engine phải duyệt toàn bộ các dòng.
- **Function wrapper (`LOWER(col)`)**: Bọc cột trong hàm `LOWER(...)` làm vô hiệu hóa index trên cột đó (non-sargable predicate) và tốn CPU chuyển đổi chuỗi trên từng dòng (đặc biệt nặng với cột `LONGTEXT` như `courses.description` và `lessons.content`).
- **Giải pháp**: Dùng B-Tree composite index cho luồng duyệt catalog (`keyword == null`) và dùng MariaDB `FULLTEXT` index (`MATCH ... AGAINST`) cho luồng tìm kiếm từ khóa.

#### Câu 2: Tại sao không thể chỉ dùng thuần `MATCH ... AGAINST` trên MariaDB 10.11 cho nền tảng học tiếng Nhật?

Trả lời:
- **Hai giới hạn kỹ thuật của MariaDB 10.11 InnoDB FULLTEXT**:
  1. `innodb_ft_min_token_size` mặc định là `3`: mọi từ khóa ngắn như `"N5"`, `"N4"`, `"N3"` bị bỏ qua khỏi `FULLTEXT` index và trả về 0 kết quả.
  2. Tiếng Nhật (Kanji/Hiragana/Katakana) viết liền không có khoảng trắng và MariaDB 10.11 không tích hợp sẵn `ngram` parser như MySQL, nên một cụm như `"日本語能力試験N5・文法"` bị coi là một token khổng lồ, tìm `"文法"` bằng `MATCH ... AGAINST` sẽ không khớp.
- **Giải pháp Hybrid ([`CourseSearchQueryHelper`](file:///home/glitchtran/CODETHU/IT/ITWork/b2c_120626_JapaneseLearningWeb/backend/src/main/java/com/japaneselearning/module_course/repository/CourseSearchQueryHelper.java))**: Dùng `MATCH ... AGAINST` cho các từ Latin/tiếng Việt `>= 3` ký tự (kèm sanitize toán tử boolean), còn token ngắn/CJK dùng điều kiện `LIKE` (không bọc `LOWER` vì `utf8mb4_unicode_ci` đã case-insensitive) trên tập ứng viên đã được thu hẹp.

#### Câu 3: Lưu ý gì khi dùng `MATCH ... AGAINST('+word1* +word2*' IN BOOLEAN MODE)` trên cả bảng `courses` và bảng `lessons`?

Trả lời:
- Toán tử `+` trong Boolean Mode yêu cầu **tất cả** các từ phải cùng xuất hiện trong **cùng một bản ghi** được đánh index (`courses` hoặc `lessons`).
- Vì `ft_courses_search` đánh trên `(title, short_description, description)` của `courses`, nếu người dùng tìm từ nằm trong bài học (`lessons.title` / `lessons.content`), điều kiện `OR EXISTS (SELECT 1 FROM lessons l WHERE l.course_id = c.id AND l.status = 'PUBLISHED' AND MATCH(l.title, l.content) AGAINST(...))` sẽ giúp tìm ra khóa học chứa bài học đó mà vẫn giữ chặt ranh giới `l.status = 'PUBLISHED'`.

#### Câu 4: Tại sao `CourseRepositoryImpl` dùng phân trang 2 pha (Two-Phase ID Pagination) thay vì dùng thẳng `@Query(nativeQuery = true)` trả về `Page<Course>`?

Trả lời:
- Khi có `Sort` động từ API (ví dụ `sort=totalStudents,desc`), Spring Data JPA với `nativeQuery = true` truyền thẳng tên thuộc tính Java (`totalStudents`) vào SQL, gây lỗi `Unknown column 'totalStudents'` trên MariaDB.
- Bằng cách viết custom repository qua `EntityManager`: Phase 1 map `Sort` theo whitelist (`totalStudents -> c.total_students`) kèm tie-breaker `c.id DESC` để lấy `List<Long> orderedIds` đúng trang; Phase 2 `JOIN FETCH c.teacher WHERE c.id IN :ids` và xếp lại theo `orderedIds`, vừa an toàn SQL injection, vừa tránh N+1 query cho `teacher` và không bị Hibernate phân trang trên RAM.

---

## Audit Event Durability & Transactional Outbox

#### Câu 1: Tại sao không thêm cột `status` / `retry_count` trực tiếp vào bảng `audit_logs` mà phải tách riêng bảng `audit_outbox`?

Trả lời:
- Bảng `audit_logs` được thiết kế **append-only & immutable** (`@Immutable`, `AuditLogRepository` chặn toàn bộ `delete*()`, không có setter) để đảm bảo tính toàn vẹn pháp lý/bảo mật (audit trail không thể bị sửa đổi sau khi ghi).
- Nếu trộn trạng thái retry (`PENDING`, `RETRYING`, `PROCESSED`) vào `audit_logs`, bảng này buộc phải cho phép `UPDATE`/`DELETE`, phá vỡ cam kết bất biến.
- Tách riêng [`audit_outbox`](file:///home/glitchtran/CODETHU/IT/ITWork/b2c_120626_JapaneseLearningWeb/backend/src/main/java/com/japaneselearning/common/audit/AuditOutbox.java) giúp giữ `audit_logs` bất biến 100%, đồng thời outbox có thể tự do cập nhật `retry_count`, `next_retry_at`, `DEAD_LETTER` và dọn bản ghi `PROCESSED` sau 30 ngày.

#### Câu 2: Điều gì xảy ra nếu một action `critical` (ví dụ `PAYMENT_COMPLETED`) gặp lỗi khi ghi `audit_logs`?

Trả lời:
- **Bước 1 (Outbox Fallback)**: `AuditServiceImpl` ghi nhận metric `app.audit.persistence.failures(critical=true)` và đẩy bản ghi (đã được redact qua `AuditDataRedactor`) vào `audit_outbox` trong transaction `REQUIRES_NEW`. Sau đó `AuditOutboxService` sẽ tự động retry với exponential backoff để đưa vào `audit_logs`.
- **Bước 2 (Ngăn mất âm thầm nếu cả outbox lỗi)**: Nếu cả `audit_logs` lẫn `audit_outbox` đều thất bại, hệ thống tăng metric `app.audit.events.lost(critical=true)` và ném [`AuditPersistenceException`](file:///home/glitchtran/CODETHU/IT/ITWork/b2c_120626_JapaneseLearningWeb/backend/src/main/java/com/japaneselearning/common/audit/AuditPersistenceException.java) thay vì nuốt lỗi, đảm bảo không có sự kiện bảo mật/tài chính quan trọng nào bị mất trong im lặng.

#### Câu 3: Tại sao cần `TaskDecorator` và `waitForTasksToCompleteOnShutdown` trong `AuditAsyncConfig`?

Trả lời:
- **`TaskDecorator` ([`AuditAsyncConfig`](file:///home/glitchtran/CODETHU/IT/ITWork/b2c_120626_JapaneseLearningWeb/backend/src/main/java/com/japaneselearning/common/audit/AuditAsyncConfig.java))**: Khi dùng `@Async`, Spring chạy tác vụ trên thread pool `audit-exec-*`, nơi `MDC` (`correlationId`, `clientIp`) và `SecurityContext` mặc định bị trống. `TaskDecorator` sao chép hai context này từ caller thread sang worker thread và khôi phục/clear ở khối `finally` để tránh rò rỉ context giữa các tác vụ tái sử dụng thread.
- **`waitForTasksToCompleteOnShutdown(true)` + `awaitTerminationSeconds(30)`**: Khi deploy hoặc restart server (`SIGTERM`), thread pool sẽ ngừng nhận task mới nhưng chờ tối đa 30 giây để các audit event đang nằm trong hàng đợi (tối đa 500 task) được lưu xong trước khi JVM tắt.

#### Câu 4: Các metrics audit cần tuân thủ nguyên tắc gì để không làm quá tải Prometheus?

Trả lời:
- Tuyệt đối tuân thủ **low-cardinality tags**: chỉ gắn nhãn có tập giá trị nhỏ cố định như `critical=true|false`, `result=persisted|outbox_enqueued|suppressed|lost`, `status=pending|dead_letter`.
- Không bao giờ đưa `actorId`, `actorEmail`, `targetId`, `correlationId` hay `action` (nếu mở rộng nhiều) làm label khi không cần thiết để tránh cardinality explosion.

---

## Multi-Instance Audit Outbox Scaling & Idempotency

#### Câu 1: Tại sao `processPendingOutboxEvents()` gọi `this.processSingleOutboxItem()` lại không tạo transaction `REQUIRES_NEW` mới, và khắc phục thế nào?

Trả lời:
- Spring `@Transactional` hoạt động qua AOP Proxy. Khi một method trong cùng class gọi `this.methodB()`, lời gọi đi trực tiếp qua `this` chứ không qua proxy, nên `@Transactional(propagation = Propagation.REQUIRES_NEW)` bị bỏ qua hoàn toàn.
- Trong [`AuditOutboxService`](file:///home/glitchtran/CODETHU/IT/ITWork/b2c_120626_JapaneseLearningWeb/backend/src/main/java/com/japaneselearning/common/audit/AuditOutboxService.java), ta dùng `TransactionTemplate` cấu hình `PROPAGATION_REQUIRES_NEW` để đảm bảo bước **claim lease** được commit độc lập ngay lập tức trước khi chạy bước **recover**, giúp các instance khác nhìn thấy lease ngay.

#### Câu 2: Điều gì xảy ra nếu một worker claim lease xong nhưng bị crash trước khi kịp ghi `audit_logs`?

Trả lời:
- Lease có thời hạn `lease_expires_at = now + 60s`. Khi worker bị crash, sau 60 giây điều kiện `(lease_expires_at IS NULL OR lease_expires_at <= :now)` trở lại đúng, cho phép một worker khỏe mạnh khác atomically thu hồi lease và phục hồi sự kiện.
- Nếu worker cũ thực ra chỉ bị treo GC rồi tỉnh lại và cũng cố ghi `audit_logs`, ràng buộc `uq_audit_logs_event_id UNIQUE (event_id)` sẽ chặn bản ghi trùng, và `DataIntegrityViolationException` được xử lý idempotent để đánh dấu `PROCESSED`.

#### Câu 3: Tại sao xóa `_remote.repositories` lại giải quyết được lỗi Maven Central `429 Too Many Requests` trên CI?

Trả lời:
- Khi `actions/setup-java` khôi phục cache `~/.m2/repository`, các file `_remote.repositories` lưu ID repository từ môi trường trước. Maven 3.9+ (đã bỏ cờ `-llr`) thấy ID khác sẽ gửi hàng trăm request kiểm tra lại lên `repo.maven.apache.org`, gây `429 Too Many Requests`.
- Xóa `_remote.repositories` sau bước `setup-java` kết hợp `-ntp -itr -Daether.connector.http.retryHandler.count=5` giúp Maven dùng trực tiếp artifact đã cache và chỉ tải những gói thực sự thiếu.

---

## Quiz Discovery Latest-Attempt Optimization

#### Câu 1: Tại sao `findByUserIdAndQuizIdInOrderByStartedAtDesc` trong `getLessonQuizzes` lại là nút cổ chai khi học viên làm bài nhiều lần?

Trả lời:
- Phương thức này tải toàn bộ các `QuizAttempt` của user cho các quiz trong bài học kèm `JOIN FETCH qa.quiz` lên JVM Heap chỉ để lấy 1 bản ghi mới nhất cho mỗi quiz.
- Khi học viên có hàng trăm lần làm bài, ứng dụng tốn băng thông DB và bộ nhớ $O(\text{total\_attempts})$ thay vì $O(\text{quiz\_count})$.
- Thay bằng [`findLatestAttemptsByUserIdAndQuizIds`](file:///home/glitchtran/CODETHU/IT/ITWork/b2c_120626_JapaneseLearningWeb/backend/src/main/java/com/japaneselearning/module_quiz/repository/QuizAttemptRepository.java#L49-L65) trả về `LatestQuizAttemptProjection` (đúng 1 dòng/quiz, không hydrate `Quiz`).

#### Câu 2: Composite index `(user_id, quiz_id, started_at DESC, id DESC)` hỗ trợ truy vấn này như thế nào?

Trả lời:
- Thứ tự cột `(user_id, quiz_id)` khớp chính xác với điều kiện lọc `WHERE user_id = ? AND quiz_id = ?`.
- Hai cột tiếp theo `(started_at DESC, id DESC)` giúp engine tìm ngay `MAX(started_at)` và `MAX(id)` (tie-breaker khi trùng timestamp) bằng index lookup thay vì quét toàn bộ các attempt cũ của user.


---

## Learning Curriculum Assembly Optimization

#### Câu 1: Vì sao `LearningServiceImpl.getLessonCurriculum` cũ bị chậm và tốn bộ nhớ khi khóa học có nhiều chương và nhiều bài học?

Trả lời:
- Ở tầng DB, code cũ tải full entity `CourseSection`, `Lesson` (bao gồm cột `LONGTEXT content` của toàn bộ bài học trong khóa) và `LessonProgress`.
- Ở tầng Java, với mỗi section ($S$), code lại gọi `publishedLessons.stream().filter(...)` trên toàn bộ danh sách bài học ($L$), tạo độ phức tạp $O(S \times L)$.
- Giải pháp: dùng 3 interface projection (`SectionCurriculumProjection`, `LessonCurriculumProjection`, `LessonProgressSummaryProjection`), nhóm `lessonsBySectionId` một lần bằng `Collectors.groupingBy` và duyệt lắp ráp trong $O(S + L)$ với tối đa `<= 6` câu SQL cố định ($O(1)$ query count).

#### Câu 2: Lỗi tiềm ẩn nào về thứ tự `previousLessonId` / `nextLessonId` đã được khắc phục trong đợt tối ưu này?

Trả lời:
- Query cũ chỉ `ORDER BY l.sortOrder ASC` mà không sắp theo `section.sortOrder` trước. Nếu Chương 1 và Chương 2 đều đánh `sortOrder` bài học là `1, 2, 3...`, danh sách phẳng bị trộn bài giữa các chương khiến nút Previous/Next nhảy sai chương.
- Query mới [`findPublishedCurriculumLessonsByCourseId`](file:///home/glitchtran/CODETHU/IT/ITWork/b2c_120626_JapaneseLearningWeb/backend/src/main/java/com/japaneselearning/module_course/repository/LessonRepository.java#L45-L52) sắp xếp `l.section.sortOrder ASC, l.section.id ASC, l.sortOrder ASC, l.id ASC`, và `getLessonCurriculum` tính `previousLessonId` / `nextLessonId` ngay trong 1 vòng lặp theo đúng thứ tự hiển thị của từng section.


---

## Scheduled Job Hardening & Multi-Instance Coordination

#### Câu 1: Vì sao trong hệ thống multi-instance chỉ nên gắn DB lock cho một số `@Scheduled` job nhất định thay vì tất cả?

Trả lời:
- Các job dọn dẹp/retention toàn bảng (`token-cleanup`, `payment-retention`, `audit-outbox-cleanup`) cần chạy **đúng 1 lần trên toàn cụm** để tránh nhiều node cùng quét và khóa bảng.
- Ngược lại, `InMemoryRateLimiterService.evictStaleKeys()` dọn `ConcurrentHashMap` cục bộ của từng JVM — nếu dùng DB lock, các node khác sẽ bị bỏ qua và rò rỉ bộ nhớ. Còn `AuditOutboxService.processPendingOutboxEvents()` (per-row lease) và `QuizAttemptScheduler` (atomic conditional `UPDATE`) đã an toàn khi chạy song song nhiều node.

#### Câu 2: Vì sao `ScheduledJobLock` phải implement `Persistable<String>` và lock acquire/release phải chạy trong `REQUIRES_NEW`?

Trả lời:
- `ScheduledJobLock` dùng khóa chính gán tay (`jobName` là `String`), không có `@GeneratedValue`. Nếu không implement `Persistable<String>`, `SimpleJpaRepository.save()` coi `isNew() == false` và gọi `em.merge()`, khiến 2 node race insert cùng lúc có thể `SELECT` rồi `UPDATE` đè lên nhau thay vì ném `DataIntegrityViolationException`.
- Tách acquire và release vào `PROPAGATION_REQUIRES_NEW` giúp transaction trên `scheduled_job_locks` commit ngay lập tức trước khi job chạy, không giữ row lock DB suốt thời gian thực thi job.


---

## Frontend Dashboard Resilience & Stale Response Protection

#### Câu 1: Vì sao `AbortController` đơn thuần là chưa đủ nếu muốn chống stale response ghi đè dữ liệu mới?

Trả lời:
- `AbortController.abort()` hủy HTTP request ở tầng Axios/XHR, nhưng trong thực tế (hoặc khi response đã về tới microtask queue, hoặc trong unit test với mock service không kiểm tra `signal`), promise cũ vẫn có thể resolve/reject sau khi request mới đã chạy.
- Kết hợp thêm **monotonic sequence counter (`seq`)** cho từng section (`if (isUnmounted || requestId !== tracker.seq) return`) đảm bảo tuyệt đối không có response/lỗi cũ nào ghi đè state mới hoặc tắt nhầm `loading` của request đang chạy.

#### Câu 2: Vì sao phải tách riêng `progressState`, `coursesState`, `attemptsState` thay vì dùng `Promise.all`?

Trả lời:
- Với `Promise.all`, chỉ cần `getDashboardProgress()` lỗi thì toàn bộ danh sách khóa học và quiz gần đây đều bị ẩn sau màn hình lỗi chung.
- Tách state độc lập giúp giữ nguyên phần giao diện khỏe mạnh, cho phép người dùng bấm **Thử lại** đúng API bị lỗi mà không phải gọi lại các API đã thành công.


---

## Atomic Refresh-Token Rotation & Concurrency

#### Câu 1: Vì sao `refreshTokenEntity.setRevoked(true); save(...)` không an toàn khi nhiều instance cùng xử lý 1 refresh token?

Trả lời:
- Dưới `REPEATABLE READ` hoặc `READ COMMITTED`, 2 transaction chạy song song đều `SELECT` được `revoked = false` trước khi transaction kia commit, nên cả 2 đều vượt qua kiểm tra và phát hành 2 cặp `(accessToken, refreshToken)` hợp lệ.
- Thay bằng conditional `UPDATE ... WHERE id = :id AND (revoked = false OR revoked IS NULL) AND expired_at >= :now` ép DB lock dòng và chỉ trả `1` cho đúng 1 caller; caller nhận `0` kích hoạt thu hồi toàn bộ session (`REFRESH_TOKEN_REVOKED`).

#### Câu 2: Vì sao `consumeActiveToken` dùng `@Modifying(flushAutomatically = true)` mà không dùng `clearAutomatically = true`?

Trả lời:
- `clearAutomatically = true` xóa toàn bộ L1 cache của Hibernate ngay sau `UPDATE`, làm entity `User` vừa load bị detach. Khi bước tiếp theo gọi `jwtUtil.generateAccessToken(user)` truy cập `user.getRoles()` (lazy), Hibernate sẽ ném `LazyInitializationException`.
- Dùng `flushAutomatically = true` (không clear L1 cache) giữ `User` attached trong cùng transaction vì `refreshTokenEntity` không được đọc lại sau `consumeActiveToken`.


---

## Idempotent Payment Initiation & Lock Minimization

#### Câu 1: Vì sao không nên đặt `@Transactional` + `findByIdForUpdate` bao quanh lời gọi `gateway.initPayment(...)`?

Trả lời:
- Gọi cổng thanh toán bên ngoài (VNPay/HTTP) có độ trễ mạng không dự đoán được. Nếu giữ `PESSIMISTIC_WRITE` trên bảng `orders` và DB connection trong suốt lúc gọi gateway, các webhook (`handleVnPayIpn`) hoặc request khác sẽ bị block, dễ gây cạn HikariCP pool và lock wait timeout.
- Tách thành 3 pha (đọc ngắn -> gọi gateway ngoài TX -> ghi ngắn có `findByIdForUpdate` + `uq_payments_pending_order`) giữ lock DB ở mức mili-giây.

#### Câu 2: Làm sao đảm bảo tối đa 1 `PENDING` payment cho mỗi order trên cả MariaDB và H2 mà vẫn giữ được lịch sử các giao dịch cũ?

Trả lời:
- Dùng cột `pending_order_id BIGINT NULL` có ràng buộc `UNIQUE (pending_order_id)`: chỉ gán `order.getId()` khi `status == PENDING` và xóa về `NULL` (`clearPendingOrderId`) khi order chuyển sang trạng thái kết thúc.
- Vì SQL `UNIQUE` cho phép nhiều `NULL`, bảng `payments` vẫn lưu được nhiều bản ghi `FAILED`/`CANCELLED`/`SUCCESS` cho cùng một order trong khi chặn tuyệt đối 2 bản ghi `PENDING` đồng thời.


---

## Payment Return URL Allow-List & Open Redirect Prevention

#### Câu 1: Vì sao kiểm tra `returnUrl.startsWith("http://localhost:5173")` hoặc dùng `java.net.URL` vẫn có thể bị bypass Open Redirect?

Trả lời:
- `startsWith("http://localhost:5173")` bị bypass bởi `http://localhost:5173.evil.com/checkout` hoặc `http://localhost:5173@evil.com/checkout`.
- Giải pháp chuẩn là parse bằng `java.net.URI`, từ chối `userinfo` (`@`), backslash, và so khớp chính xác tuple `(scheme, host, effectivePort)` cùng `allowedPathPrefixes` (`equals(prefix)` hoặc `startsWith(prefix + "/")`).

#### Câu 2: Vì sao nên validate `returnUrl` ngay đầu `PaymentServiceImpl.createPayment` trước khi chạm DB/gateway?

Trả lời:
- Từ chối sớm (`400 INVALID_REQUEST`) giúp không tốn DB connection/lock, không gọi external gateway, và chặn cả trường hợp attacker gửi `returnUrl` độc hại khi retry một order đang `PENDING`.
- Đồng thời vẫn đặt defense-in-depth trong `VnPayPaymentGateway` và `SimulationPaymentGateway` để bảo vệ ngay cả khi gateway được gọi từ luồng khác.


---

## Concurrency-Safe Enrollment Reactivation & TotalStudents Counter

#### Câu 1: Vì sao `saveAndFlush` trên một enrollment đang `CANCELLED` không thể chống double-increment `Course.totalStudents` khi có 2 request đồng thời?

Trả lời:
- `DataIntegrityViolationException` chỉ xảy ra khi `INSERT` vi phạm `UNIQUE (user_id, course_id)`, còn tái kích hoạt là `UPDATE` trên bản ghi đã tồn tại nên cả 2 transaction đều `saveAndFlush` thành công và đều gọi `incrementTotalStudents`.
- Dùng conditional `UPDATE ... WHERE status IN ('CANCELLED', 'PAUSED')` ép DB chỉ trả về `1` cho đúng 1 caller thực sự chuyển trạng thái; caller còn lại nhận `0` và không tăng `totalStudents`.

#### Câu 2: Vì sao `PaymentServiceImpl.activateEnrollmentsForOrder` cần `REQUIRES_NEW` khi insert `CourseEnrollment` mới?

Trả lời:
- Nếu `saveAndFlush(newEnrollment)` ném `DataIntegrityViolationException` trực tiếp trong transaction thanh toán chính (`@Transactional`), Hibernate/Spring sẽ đánh dấu transaction chính là `rollback-only`, làm hỏng luôn việc ghi nhận `Order -> PAID` và `Payment -> SUCCESS`.
- Chạy `saveAndFlush` trong `REQUIRES_NEW` cô lập lỗi duplicate insert, giữ transaction thanh toán bên ngoài commit an toàn.


---

## Public Course Detail Projections & Bounded Curriculum Pagination

#### Câu 1: Vì sao việc dùng `LessonPublicMetadataProjection` + `LessonPreviewPayloadProjection` tốt hơn việc load entity `Lesson` rồi trả `null` ở DTO?

Trả lời:
- Nếu load full entity `Lesson`, Hibernate vẫn thực hiện `SELECT` toàn bộ cột `LONGTEXT content`, `videoUrl`, `audioUrl` của hàng trăm bài học từ DB qua network và cấp phát String lớn trên heap JVM chỉ để... vứt bỏ.
- Tách 2 projection đảm bảo SQL không bao giờ đọc các cột nặng hoặc nhạy cảm cho bài `isPreview = false`, giảm đáng kể DB I/O, bộ nhớ JVM và loại bỏ nguy cơ rò rỉ dữ liệu nếu mapper thay đổi.

#### Câu 2: Làm sao tối ưu query cho khóa học lớn mà không làm gãy frontend (`CourseDetailPage.vue`) đang dùng `GET /api/v1/courses/{slug}`?

Trả lời:
- Giữ nguyên cấu trúc JSON của `GET /api/v1/courses/{slug}` (`sections`, `lessons`, `isPreview`, `isEnrolled`, `lastLessonId`) bằng cách thay nguồn dữ liệu bên dưới sang projection nhẹ, nên frontend không cần sửa đổi.
- Đồng thời cung cấp thêm endpoint phân trang `GET /api/v1/courses/{slug}/curriculum` với page size bị clamp trong `[1, 100]` (mặc định `50`) để hỗ trợ tải curriculum theo trang khi cần mở rộng.


---

## Bounded Refresh-Token Retention Cleanup (#520)

#### Câu 1: Vì sao nên tách `DELETE ... WHERE expired_at < :now OR revoked = true` thành 2 query select ID theo index rồi mới `DELETE WHERE id IN :ids`?

Trả lời:
- Điều kiện `OR` trên hai cột khác nhau (`expired_at` và `revoked`) thường buộc MariaDB dùng `index_merge` hoặc quét bảng, và một câu `DELETE` không giới hạn sẽ giữ row lock/undo log rất lâu khi bảng lớn.
- Tách thành `findExpiredTokenIds` (dùng `idx_refresh_tokens_expired_at`) và `findRevokedTokenIds` (dùng `idx_refresh_tokens_revoked`) với `PageRequest.of(0, batchSize)` giúp mỗi bước là một covering index scan gọn nhẹ, rồi `deleteBatchByIdsIfEligible` xóa theo `PRIMARY KEY` kèm điều kiện bảo vệ `(r.expiredAt < :now OR r.revoked = true)` để đảm bảo không bao giờ xóa nhầm active token.

#### Câu 2: Làm sao cleanup có thể resume an toàn khi bị gián đoạn giữa chừng mà vẫn giữ khóa đa instance?

Trả lời:
- `ScheduledJobCoordinator.runWithLock("token-cleanup", ...)` giữ lease lock trong `scheduled_job_locks` ở transaction riêng (`REQUIRES_NEW`) và tự động nhả lock ngay khi job kết thúc hoặc ném exception.
- Bên trong `TokenCleanupScheduler`, mỗi batch xóa chạy trong `TransactionTemplate` với `PROPAGATION_REQUIRES_NEW` nên các batch hoàn thành trước khi gặp lỗi hoặc chạm `maxBatches` đều đã commit hẳn. Lần chạy kế tiếp lấy lock thành công và tiếp tục chọn `PageRequest.of(0, batchSize)` trên các row còn lại.


---

## Idempotent Quiz Submission & Row Locking (#523)

#### Câu 1: Vì sao `SELECT ... FOR UPDATE` (`findByIdForUpdate`) giải quyết được race condition khi nộp bài quiz đồng thời?

Trả lời:
- Nếu chỉ dùng `findById` thường, hai transaction chạy song song đều đọc `status == IN_PROGRESS`, cùng vượt qua bước kiểm tra và cùng insert `QuizAttemptAnswer` gây trùng dữ liệu.
- `findByIdForUpdate` (`@Lock(LockModeType.PESSIMISTIC_WRITE)`) khóa row `quiz_attempts` ở mức database: chỉ 1 transaction được đi tiếp với `IN_PROGRESS`, các transaction còn lại phải chờ và sau khi transaction đầu commit sẽ đọc thấy `status == SUBMITTED` nên đi vào nhánh idempotent.

#### Câu 2: Khi client retry nộp một `QuizAttempt` đã `SUBMITTED`, cần đảm bảo những bất biến nào?

Trả lời:
- **Ownership & Quiz Matching**: Vẫn phải kiểm tra `attempt.getUser().getId()` khớp user hiện tại và `attempt.getQuiz().getId()` khớp `quizId` trước khi trả kết quả.
- **Canonical Result & Side-effect Free**: Trả về `QuizResultRes` đã lưu trong DB (bỏ qua payload mới nếu có sai khác), không tạo thêm `QuizAttemptAnswer`, không ghi đè `score`/`submittedAt`, không gọi lại `observabilityMetrics.recordQuizSubmission` hay `scoringService.addXp`.
- **Expired Rejection**: Nếu `status == EXPIRED`, luôn ném `QUIZ_ATTEMPT_EXPIRED`.


---

## Progressive Course Curriculum Loading (#526)

#### Câu 1: Vì sao nên bỏ luôn việc fetch `LONGTEXT content` và `videoUrl` của bài preview khỏi `GET /api/v1/courses/{slug}` và `/curriculum`?

Trả lời:
- Ở trang chi tiết khóa học (`CourseDetailPage.vue`), người dùng chỉ xem danh sách tên chương, tên bài học và nhãn `Học thử` — khi click vào bài học mới điều hướng sang `/student/lessons/{lessonId}` để xem nội dung.
- Việc bỏ hoàn toàn `LessonPreviewPayloadProjection` khỏi cả 2 API danh sách giúp loại bỏ `LONGTEXT` I/O không cần thiết và đảm bảo nội dung bài học chỉ được tải khi người dùng thực sự mở bài học.

#### Câu 2: Khi `sections[i].lessons` rỗng ở response đầu tiên, làm sao `CourseDetailPage.vue` vẫn giữ nguyên được nút "Tiếp tục học" / điều hướng sau khi enroll?

Trả lời:
- Backend bổ sung `firstLessonId` (lấy bằng `PageRequest.of(0, 1)` trên metadata đã publish) vào `CourseDetailPublicRes`.
- Trên frontend, `getFirstLessonId()` ưu tiên `course.firstLessonId`, fallback sang bài học đầu tiên trong `curriculumLessons` đã tải, nên `handleContinueLearning()` và `handleEnroll()` luôn điều hướng chính xác kể cả trước khi tải hết các trang.


---

## Trusted Client-IP Resolution (#529)

#### Câu 1: Vì sao không nên lấy IP đầu tiên (bên trái nhất) của `X-Forwarded-For`, kể cả khi request đi qua reverse proxy tin cậy?

Trả lời:
- Client có thể tự chèn sẵn `X-Forwarded-For: 6.6.6.6` trước khi gửi request tới proxy. Proxy tin cậy sẽ nối IP thật của client vào cuối thành `6.6.6.6, 198.51.100.42`.
- Nếu lấy phần tử đầu tiên, attacker dễ dàng bypass IP rate limiting và làm giả audit logs. Duyệt từ **phải sang trái** và dừng ở IP đầu tiên không nằm trong `trustedProxies` CIDR sẽ lấy đúng `198.51.100.42`.

#### Câu 2: Vì sao phải tắt `server.forward-headers-strategy=framework` khi tự quản lý `TrustedClientIpResolver`?

Trả lời:
- `ForwardedHeaderFilter` của Spring chạy ở `HIGHEST_PRECEDENCE` và sẽ ghi đè `request.getRemoteAddr()` dựa trên `X-Forwarded-For` / `Forwarded` trước khi filter hoặc controller kịp kiểm tra CIDR tin cậy.
- Đặt `server.forward-headers-strategy: none` giữ nguyên `request.getRemoteAddr()` là địa chỉ socket thật, đảm bảo `TrustedClientIpResolver` là nguồn sự thật duy nhất cho cả rate limiting, MDC logging và audit events.


---

## Production Hot-Path Load Testing & Sub-Second JWT `jti` (#532)

#### Câu 1: Vì sao `JwtUtil.generateRefreshToken` cần thêm `jti` (UUID) khi đã có `userId`, `sub`, `iat`, `exp`?

Trả lời:
- JWT `iat` và `exp` chỉ có độ chính xác tới **giây**. Trong kịch bản tải cao (hoặc user login/refresh 2 lần trong cùng 1 giây), token sinh ra sẽ giống hệt nhau nếu không có `jti` ngẫu nhiên.
- Vì DB lưu `SHA-256(refreshToken)` với unique constraint `uq_refresh_tokens_token_hash`, hai token giống nhau sẽ gây `DataIntegrityViolationException`. Thêm `jti = UUID.randomUUID()` đảm bảo tính duy nhất tuyệt đối.

#### Câu 2: Làm sao chạy load test có bước seed dữ liệu và ghi tiến độ học tập trong CI mà không bao giờ đụng tới dữ liệu production?

Trả lời:
- `load_test.mjs` kiểm tra hostname của `TARGET_URL`: nếu không phải `localhost`/`127.0.0.1`/`::1` và không có `PERF_ALLOW_REMOTE_SEED=true`, script từ chối chạy ngay lập tức (`exit 1`).
- Dữ liệu test dùng email cô lập theo `runId` (`@loadtest.local`) và khóa học test riêng trên container MariaDB/Redis tạm thời của GitHub Actions.


---

## Automated Encrypted Restore Drills & InnoDB Upsert Deadlock (#538)

#### Câu 1: Làm sao tổ chức diễn tập khôi phục MariaDB mã hóa tự động trên CI mà không bao giờ lộ credentials hoặc chạm vào database production?

Trả lời:
- Workflow `.github/workflows/restore-drill.yml` chạy trên GitHub-hosted runner cô lập, sử dụng secret riêng (`RESTORE_DRILL_S3_URI`, `RESTORE_DRILL_ENCRYPTION_KEY`) hoặc tự sinh bản dump mã hóa từ các migration Flyway hiện tại nếu chưa cấu hình kho ngoài.
- `verify-restore.sh` bật `DRILL_ISOLATED_MODE=true` để bỏ qua `.env.prod`, tạo container MariaDB tạm trên Docker network `--internal` với mật khẩu tạm thời, kiểm tra Flyway/bảng/row-count/`utf8mb4`, xác nhận xóa sạch container/network rồi mới xuất báo cáo.

#### Câu 2: Vì sao `upsertLessonProgress` vẫn có thể deadlock trên MariaDB dù đã bắt `DataIntegrityViolationException`?

Trả lời:
- Khi `updateProgressAtomically` và `save` chạy trong cùng một `@Transactional`, 2 transaction đồng thời cùng `UPDATE ... WHERE user_id=? AND lesson_id=?` (0 dòng) đều giữ gap lock, rồi cùng gọi `INSERT` tạo thành vòng chờ insert intention lock (InnoDB deadlock 1213 / `CannotAcquireLockException`) và đánh dấu `rollback-only` cả transaction ngoài.
- Bọc từng bước trong `PROPAGATION_REQUIRES_NEW` giải phóng gap lock ngay sau bước `UPDATE` và cô lập lỗi cạnh tranh nếu xảy ra.


---

## Frontend `MULTIPLE_CHOICE` Quiz Flow (#543)

#### Câu 1: Vì sao cần tách `answerIds` cho `MULTIPLE_CHOICE` và `answerId` cho `SINGLE_CHOICE`/`TRUE_FALSE` khi serialize payload?

Trả lời:
- Backend `QuizSubmitAnswerReq` có cả `answerId` (cho lựa chọn đơn) và `List<Long> answerIds` (cho chọn nhiều), đồng thời `QuizLearningServiceImpl` kiểm tra cấu trúc: nếu `SINGLE_CHOICE`/`TRUE_FALSE` có > 1 đáp án sẽ bị từ chối.
- Phân nhánh rõ theo `questionType` ở `handleSubmitQuiz` đảm bảo mỗi loại câu hỏi gửi đúng trường dữ liệu và bỏ qua câu chưa chọn (`answerIds.length === 0`).


---

## Atomic Quiz Attempt Allocation (#546)

#### Câu 1: Vì sao không thể chỉ dùng `try { saveAndFlush(); } catch (DataIntegrityViolationException e) { retry }` trong cùng một `@Transactional`?

Trả lời:
- Trong Spring/Hibernate, khi `saveAndFlush` ném `DataIntegrityViolationException`, persistence context hiện tại bị hỏng và transaction bị đánh dấu `rollback-only`. Mọi thao tác DB tiếp theo trong cùng transaction đó sẽ thất bại khi commit.
- Dùng `TransactionTemplate` với `PROPAGATION_REQUIRES_NEW` cho từng lần thử giúp cô lập rollback ở sub-transaction bị trùng, để lần retry sau đọc được `MAX(attemptNumber)` mới nhất trong transaction sạch.


---

## Consistent Leaderboard Competition Ranking (#549)

#### Câu 1: Làm sao tính đúng Standard Competition Ranking (`1, 1, 3`) cho trang `page > 0` mà không phải tải toàn bộ bảng hoặc chạy N+1 query?

Trả lời:
- Vì danh sách đã được sắp xếp `ORDER BY totalXp DESC, id ASC`, chỉ có **phần tử đầu tiên của trang** (`i = 0`) mới có khả năng bị ảnh hưởng bởi nhóm đồng điểm từ trang trước.
- Ta chỉ cần gọi 1 query `COUNT(us)` đếm số user public có `totalXp > content.get(0).getTotalXp()` để xác định `currentRank` cho phần tử đầu trang (`page == 0` thì mặc định là `1` không cần query).
- Các phần tử còn lại trên trang chỉ cần so sánh `xp` với `previousXp`: bằng nhau thì giữ `currentRank`, nhỏ hơn thì gán `offset + i + 1`.


---

## Paginated Student History & Targeted Pending Order Lookup (#552)

#### Câu 1: Tại sao không nên dùng `GET /v1/orders/me` ở frontend để kiểm tra đơn hàng `PENDING` của một khóa học?

Trả lời:
- `GET /v1/orders/me` là API phân trang (mặc định `size = 10`). Nếu học viên có nhiều hơn 10 đơn hàng, đơn `PENDING` có thể nằm ở trang 1 hoặc trang 2, khiến `.find(...)` trên trang 0 bị miss.
- Tạo endpoint chuyên biệt `GET /api/v1/orders/me/pending?courseId=` truy vấn trực tiếp trên DB theo `(userId, courseId, PENDING)` với `PageRequest.of(0, 1)` giải quyết triệt để cả hiệu năng lẫn tính đúng đắn và bảo mật ownership phía server.


---

## Payment Webhook Simulation Bypass Hardening (#558)

#### Câu 1: Vì sao đã chặn `SIMULATION` ở `createPayment` và `simulatePayment` rồi mà vẫn có lỗ hổng nếu không chặn ở `handleGenericWebhook`?

Trả lời:
- `/api/v1/payments/webhook` được cấu hình `permitAll()` trong `SecurityConfig` để nhận callback từ cổng thanh toán bên ngoài.
- Nếu `handleGenericWebhook` không chặn `method=SIMULATION`, kẻ tấn công không cần đăng nhập vẫn có thể gọi trực tiếp `POST /api/v1/payments/webhook?method=SIMULATION&orderCode=ORD-123` để kích hoạt `SimulationPaymentGateway.processWebhook` (vốn luôn trả về `signatureValid=true`, `SUCCESS`) và hoàn tất đơn hàng trên production.
## Admin Dashboard Optimization (#555)

#### Câu 1: Vì sao `findTop5ByOrderByCreatedAtDesc()` kèm `@EntityGraph(attributePaths = {"roles"})` lại nguy hiểm khi bảng `users` lớn?

Trả lời:
- Vì `roles` là quan hệ `@ManyToMany` (collection). Khi kết hợp `JOIN FETCH` / `@EntityGraph` trên collection với phân trang (`Top 5` / `Pageable`), Hibernate không thể đẩy `LIMIT 5` xuống SQL mà phải tải toàn bộ kết quả vào bộ nhớ JVM rồi mới cắt (`HHH90003004`), gây tốn RAM và chậm dần theo kích thước bảng.
- Tách thành 2 bước: (1) query projection `findRecentUserSummaries(PageRequest.of(0, 5))` có `ORDER BY createdAt DESC, id DESC` (dùng index `V29`), và (2) query batch `findRoleNamesByUserIds(userIds)` cho tối đa 5 user vừa lấy.


---

## Payment Webhook Amount Verification (#561)

#### Câu 1: Trong Java, vì sao kiểm tra số tiền thanh toán bằng `BigDecimal.equals()` có thể gây lỗi và cần dùng `compareTo()`?

Trả lời:
- `BigDecimal.equals()` kiểm tra cả giá trị và `scale` (`500000.00` khác `500000` theo `equals()`). Nếu cột DB là `DECIMAL(12,2)` trả về `500000.00` trong khi gateway parse ra `500000` (`scale = 0`), `equals()` sẽ báo sai số tiền dù giá trị bằng nhau.
- `BigDecimal.compareTo(expected) == 0` so sánh thuần giá trị số học, kết hợp kiểm tra `!= null` và `> 0` để chặn hoàn toàn amount tampering và thiếu trường `amount`.


---

## Bounded Enrolled Learning Curriculum (#564)

#### Câu 1: Khi phân trang chương trình học (`page`, `size`), làm sao vẫn biết chính xác `previousLessonId` và `nextLessonId` ở trang trước/sau hoặc khác section mà không phải tải toàn bộ khóa học?

Trả lời:
- Ta dùng 2 truy vấn mục tiêu với `PageRequest.of(0, 1)` dựa trên tuple thứ tự `(section.sortOrder, section.id, lesson.sortOrder, lesson.id)`:
  - `findPreviousPublishedLessonIds`: lọc các bài có tuple nhỏ hơn bài hiện tại, sắp xếp giảm dần và lấy 1 dòng đầu.
  - `findNextPublishedLessonIds`: lọc các bài có tuple lớn hơn bài hiện tại, sắp xếp tăng dần và lấy 1 dòng đầu.
- Khi client không truyền `page`, dùng thêm 1 scalar `COUNT` (`countPublishedLessonsBefore / size`) để tự mở đúng trang chứa bài học hiện tại.


---

## Concurrent Section & Lesson `sortOrder` Allocation (#567)

#### Câu 1: Vì sao `SELECT ... FOR UPDATE` trên bản ghi cha (`Course` / `CourseSection`) giúp `MAX(sortOrder) + 1` an toàn trên MariaDB `REPEATABLE READ`?

Trả lời:
- Khóa `PESSIMISTIC_WRITE` trên bản ghi cha buộc các transaction tạo section trong cùng course (hoặc lesson trong cùng section) phải chạy tuần tự.
- Quan trọng hơn, vì `findByIdForUpdate` là câu lệnh DB **đầu tiên** trong transaction, transaction đến sau bị chặn trước khi InnoDB khởi tạo MVCC read-view; đến khi lấy được khóa, nó đọc được toàn bộ bản ghi đã commit từ transaction trước và tính `MAX(sortOrder) + 1` chính xác tuyệt đối, không bị trùng hay mất dữ liệu khi rollback.


---

## Trusted Client IP Forwarding in Payment Initiation (#570)

#### Câu 1: Vì sao nên resolve `TrustedClientIpResolver` ở `PaymentController` rồi truyền `clientIp` vào `PaymentService`, thay vì để `PaymentServiceImpl` tự đọc `X-Forwarded-For`?

Trả lời:
- Tầng service nên độc lập với `HttpServletRequest` và logic tin cậy proxy. Khi dùng chung `TrustedClientIpResolver` tại `PaymentController`, toàn bộ hệ thống (rate limit đăng nhập, correlation logging, audit log, và thanh toán VNPay) dùng đúng một nguồn sự thật cho IP khách hàng: bỏ qua header giả mạo từ client trực tiếp, chỉ duyệt hop từ phải sang trái khi `remoteAddr` thuộc CIDR proxy tin cậy, và fallback an toàn về `127.0.0.1` nếu không có HTTP context.


---

## Monotonic Curriculum Cache Version Invalidation (#573)

#### Câu 1: Vì sao dùng Redis `INCR` cho versioned cache key lại có thể gây stale cache ở lần eviction đầu tiên nếu không khởi tạo key bằng `SETNX` (`setIfAbsent`)?

Trả lời:
- Vì trong Redis, `INCR` trên một key chưa tồn tại sẽ coi giá trị ban đầu là `0` và trả về `1`.
- Nếu code đọc mặc định trả về `v1` khi key chưa tồn tại và lưu dữ liệu dưới key `:v1`, thì lần gọi `evict` đầu tiên chỉ dùng `INCR` sẽ đưa version key từ `null` thành `1` — trùng đúng với `:v1` đang chứa dữ liệu cũ!
- Gọi `setIfAbsent(key, "1")` trước `increment(key)` (và ở bước khởi tạo đọc) đảm bảo key luôn bắt đầu từ `1` và lần eviction đầu tiên luôn nhảy sang `>= 2`.


---

## Hardening `LessonLearningPage` Against Out-of-Order Async Responses (#576)

#### Câu 1: Vì sao nên kết hợp cả `AbortController` lẫn `request-generation counter (seq)` thay vì chỉ dùng một trong hai khi xử lý điều hướng nhanh trong Vue?

Trả lời:
- `AbortController` hủy kết nối HTTP ở tầng trình duyệt/Axios khi đổi route hoặc unmount, tránh lãng phí băng thông và server load.
- Tuy nhiên, nếu một response đã hoàn tất trước khi `.abort()` kịp chặn hoặc gặp transport/mock bỏ qua `signal`, `seq` tăng đơn điệu cùng kiểm tra `route.params.id` và `isUnmounted` sẽ đảm bảo promise cũ không bao giờ ghi đè state hay tắt `isLoading` của request mới.
- Ngoài ra, trong test Vitest với `reactive(mockRoute)`, cần unmount các wrapper sau mỗi test để watcher cũ không bị rò rỉ sang test sau.


---

## Bounded & Deterministic Lesson Resource Retrieval (#579)

#### Câu 1: Làm thế nào để chuyển một endpoint trả `List<T>` không giới hạn sang phân trang mà không làm gãy các caller cũ ở backend lẫn frontend?

Trả lời:
- Ở **Service**, giữ nguyên signature `getLessonResources(Long lessonId)` trả `List<ResourceRes>` nhưng ủy quyền sang `getLessonResources(lessonId, 0, DEFAULT_RESOURCE_PAGE_SIZE).getData()` (`50` phần tử) để loại bỏ truy vấn không giới hạn.
- Ở **Controller**, chỉ trả `PageResponse<ResourceRes>` khi client truyền `page != null || size != null` (validate `page >= 0`, `1 <= size <= 100`, vi phạm trả HTTP 400 `INVALID_REQUEST` `1005`); khi bỏ qua cả hai vẫn trả `List<ResourceRes>` tối đa `50` phần tử.
- Ở **Repository**, luôn dùng `ORDER BY r.sortOrder ASC, r.id ASC` để phân trang `LIMIT/OFFSET` xác định khi trùng `sortOrder`.
- Ở **Frontend**, `learningService.getLessonResources` hỗ trợ linh hoạt `(lessonId)`, `(lessonId, { signal })`, và `(lessonId, { page, size }, { signal })`, đồng thời gắn metadata phân trang lên mảng kết quả để `LessonLearningPage.vue` điều hướng Prev/Next (`size = 20`) mà không phá vỡ caller cũ.


---

## CurriculumCacheService Resilience During Redis Outages (#582)

#### Câu 1: Vì sao khi hết thời gian cooldown của Redis cache cần dùng `AtomicBoolean probeInFlight` thay vì mở mạch ngay cho tất cả request?

Trả lời:
- Nếu cho tất cả request đồng loạt gọi Redis ngay thời điểm hết cooldown (thundering herd), khi Redis vẫn đang chết, hàng loạt thread sẽ cùng bị kẹt chờ timeout mạng và cùng mở lại cooldown.
- Dùng `probeInFlight.compareAndSet(false, true)` đảm bảo chỉ **duy nhất 1 luồng** được cấp phép `PROBE` gọi Redis, trong khi các luồng đồng thời khác vẫn đi đường fallback DB ngay lập tức. Nếu probe thành công mới reset mạch và ghi nhận metric `app.curriculum.cache.recoveries`; nếu probe thất bại sẽ gia hạn cooldown thêm một chu kỳ và giải phóng `probeInFlight` trong khối `finally`.


---

## Constant-Query Authorization in `getLessonQuizzes` (#585)

#### Câu 1: Vì sao một endpoint đã dùng batch query (`COUNT ... GROUP BY`, `IN (...)`) vẫn có thể phát sinh $2N$ truy vấn DB theo số lượng phần tử?

Trả lời:
- Vì logic kiểm tra quyền truy cập thường được tách thành helper đơn lẻ như `validateQuizAccess(quiz)` (tự gọi `getCurrentUser()` -> truy vấn bảng `users` và gọi `existsByUserIdAndCourseIdAndStatusIn()` -> truy vấn bảng `enrollments`). Khi gọi helper này trong `stream().filter(...)` trên danh sách `N` quiz, mỗi quiz lại kích hoạt thêm 2 query.
- Giải pháp là tách bước xác thực theo **phạm vi request** (kiểm tra user, lesson/section/course publication, và enrollment của course chứa lesson đúng 1 lần), sau đó lọc `N` quiz in-memory và dùng `verifyNoMoreInteractions(...)` trong regression test với tập lớn (25 quiz) để khóa chặt hành vi $O(1)$ query.


---

## Constant-Query Quiz Result Construction with `JOIN FETCH` (#588)

#### Câu 1: Khi dùng `JOIN FETCH` để tối ưu `buildResultRes`, vì sao phải dùng `LEFT JOIN FETCH aa.answer` thay vì `JOIN FETCH aa.answer`, và cách kiểm chứng số query bằng Hibernate Statistics có lưu ý gì?

Trả lời:
- Câu hỏi dạng `FILL_BLANK` hoặc tự luận lưu `userAnswerText` và để `answer_id = NULL`. Nếu dùng inner `JOIN FETCH aa.answer`, toàn bộ câu trả lời dạng văn bản sẽ bị loại khỏi kết quả. `LEFT JOIN FETCH aa.answer` giữ lại đủ mọi dòng và khởi tạo sẵn `aa.getAnswer()` là `null` hoặc đối tượng `Answer` tương ứng.
- Khi đo `stats.getPrepareStatementCount()` từ `SessionFactory.getStatistics()`, bộ đếm này là **global trên toàn `SessionFactory`** (bao gồm cả các `@Scheduled` thread chạy nền như `audit_outbox` polling). Vì vậy trong integration test đo số câu SQL (`QuizResultQueryCountIT`), cần tắt scheduler (`spring.task.scheduling.enabled=false`) và đặt `spring.jpa.open-in-view=false` để kết quả đo chính xác và ổn định tuyệt đối.
