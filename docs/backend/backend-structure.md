# Backend Structure Blueprint (Spring Boot multi-module)

A reusable template for a backend project's structure, taken from the **WeMeet backend**
(`C:\PROJECT_HANDLE\wemeet\backend`). Use it to scaffold a new backend (e.g. `wecafe-api`)
or to check that an existing one follows the same conventions.

> **Placeholders**
>
> | Placeholder | Meaning | WeMeet value | Example for WeCafe |
> |---|---|---|---|
> | `{app}` | project / root Gradle name | `wemeet` | `wecafe` |
> | `{basepkg}` | root Java package | `com.kosign.wemeet` | `com.kosign.wecafe` |
> | `{bo}` | backoffice (web) URL prefix | `/api/bo` | `/api/bo` |
> | `{mob}` | mobile URL prefix | `/api/app` | `/api/app` |
> | `{Feature}` / `{feature}` | a business area | `Room` / `room` | `Menu` / `menu` |

---

## 1. Tech stack

| Concern | Choice |
|---|---|
| Language / runtime | Java 21 (Gradle toolchain) |
| Framework | Spring Boot 3.4.x (Web MVC, Data JPA, Security, Validation) |
| Build | Gradle, **Kotlin DSL** (`*.gradle.kts`), multi-module |
| Database | PostgreSQL 14+ |
| Migrations | Flyway (run by **one** app only) |
| Auth | Stateless JWT signed with RSA (RS256) via Nimbus JOSE |
| Passwords | BCrypt (strength 12) |
| Boilerplate | Lombok (project-wide) |
| API docs | springdoc-openapi (`/v3/api-docs`, `/swagger-ui.html`) |
| Env loading | `me.paulschwarz:spring-dotenv` (reads `.env`) |
| Logging | Logback (`logback-spring.xml`) with secret masking |
| Packaging | WAR (`SpringBootServletInitializer`), deployed to external Tomcat; `bootRun` for local |
| Tests | JUnit 5, Mockito, AssertJ, spring-security-test |

---

## 2. Repository layout

```
backend/
├── settings.gradle.kts          # include("common", "backoffice-api", "mobile-api")
├── build.gradle.kts             # root: plugin versions, group/version, Java toolchain, Lombok, JUnit for all subprojects
├── gradlew / gradlew.bat / gradle/wrapper/
├── .env.example                 # committed template — copy to .env (gitignored)
├── .gitignore                   # build/, .gradle/, .idea/, .env, *.pem, logs/, uploads/
├── CLAUDE.md                    # operational notes for AI/devs
├── deploy/
│   └── setenv.sh.example        # Tomcat setenv.sh: loads env file, fails fast on missing vars
│
├── common/                      # shared library (java-library) — NO main class
│   ├── build.gradle.kts
│   └── src/main/java/{basepkg}/common/...
│
├── backoffice-api/              # web app for admin + employees  → {bo}, port 8082
│   ├── build.gradle.kts
│   └── src/main/
│       ├── java/{basepkg}/api/...
│       └── resources/
│           ├── application.yml, application-{dev,sit,uat,prod}.yml
│           ├── logback-spring.xml
│           ├── certs/           # RSA PEMs (gitignored) + README on how to generate
│           └── db/migration/    # Flyway V<n>__<name>.sql — owned by THIS app only
│
└── mobile-api/                  # employee mobile/hybrid app API → {mob}, port 8083
    ├── build.gradle.kts
    └── src/main/
        ├── java/{basepkg}/mobile/...
        └── resources/           # same set as backoffice, but no db/migration (Flyway off)
```

**Rules**

- Gradle module names (`backoffice-api`, `mobile-api`, `common`) do not have to match Java
  packages (`{basepkg}.api`, `{basepkg}.mobile`, `{basepkg}.common`).
- Both apps share one database and depend on `common`.
- **Only `backoffice-api` runs Flyway.** `mobile-api` must never migrate.
- Runtime artifacts (`logs/`, `uploads/`, `build/`, `.env`, `*.pem`) are gitignored.

---

## 3. Gradle setup (Kotlin DSL)

WeMeet uses the Groovy DSL (`build.gradle`). This blueprint uses the **Kotlin DSL**
(`*.gradle.kts`), which gives compile-checked build scripts and IDE completion. The module
structure and dependencies are the same as WeMeet's.

Kotlin DSL rules that differ from Groovy:
- Strings use double quotes, and every call needs parentheses: `implementation("g:a:v")`, `project(":common")`.
- Inside the root `subprojects { }` block, plugin accessors such as `java { }` and `compileOnly(...)`
  are **not** generated. Use `configure<JavaPluginExtension> { }` and quoted configuration names
  (`"compileOnly"(...)`).
- In a module's own `build.gradle.kts`, accessors are generated for plugins applied in its
  `plugins { }` block, so `dependencyManagement { }`, `tasks.bootRun { }` etc. work directly.

**`settings.gradle.kts`**
```kotlin
rootProject.name = "{app}"
include("common", "backoffice-api", "mobile-api")
```

**Root `build.gradle.kts`**: declares plugin versions once without applying them, and configures
what every module shares (group/version, repositories, Java toolchain, Lombok, JUnit 5).
```kotlin
plugins {
    id("org.springframework.boot") version "3.4.1" apply false
    id("io.spring.dependency-management") version "1.1.7" apply false
}

allprojects {
    group = "com.kosign"
    version = "0.0.1-SNAPSHOT"
    repositories { mavenCentral() }
}

subprojects {
    apply(plugin = "java")

    configure<JavaPluginExtension> {
        toolchain { languageVersion.set(JavaLanguageVersion.of(21)) }
    }

    // No versions here: each module applies io.spring.dependency-management,
    // which supplies them from the Spring Boot BOM.
    dependencies {
        "compileOnly"("org.projectlombok:lombok")
        "annotationProcessor"("org.projectlombok:lombok")
        "testCompileOnly"("org.projectlombok:lombok")
        "testAnnotationProcessor"("org.projectlombok:lombok")
        // Without this, tests fail with "OutputDirectoryProvider not available" (Gradle's
        // bundled JUnit launcher doesn't match the BOM's JUnit version).
        "testRuntimeOnly"("org.junit.platform:junit-platform-launcher")
    }

    tasks.withType<Test>().configureEach { useJUnitPlatform() }
}
```

**`common/build.gradle.kts`** is a `java-library` that **exposes the starters with `api(...)`**,
so the apps get them transitively. It imports the Spring Boot BOM without applying the Boot
plugin, because `common` is a plain library and not a runnable app.
```kotlin
import org.springframework.boot.gradle.plugin.SpringBootPlugin

plugins {
    `java-library`
    id("io.spring.dependency-management")
}

dependencyManagement {
    // Boot's BOM coordinates, so the version is never repeated here.
    imports { mavenBom(SpringBootPlugin.BOM_COORDINATES) }
}

dependencies {
    api("org.springframework.boot:spring-boot-starter-data-jpa")
    api("org.springframework.boot:spring-boot-starter-security")
    api("org.springframework.boot:spring-boot-starter-web")
    api("org.springframework.boot:spring-boot-starter-validation")
    api("com.nimbusds:nimbus-jose-jwt:9.47")
    implementation("org.apache.httpcomponents.client5:httpclient5")

    runtimeOnly("org.postgresql:postgresql")

    testImplementation("org.junit.jupiter:junit-jupiter")
}
```
`SpringBootPlugin` can be imported because the root script puts the Boot plugin on the build
classpath (`apply false`). If you prefer not to rely on that, use
`mavenBom("org.springframework.boot:spring-boot-dependencies:3.4.1")` instead.

**`backoffice-api/build.gradle.kts`**
```kotlin
plugins {
    id("org.springframework.boot")
    id("io.spring.dependency-management")
    war
}

dependencies {
    implementation(project(":common"))

    implementation("me.paulschwarz:spring-dotenv:4.0.0")
    implementation("org.springframework.boot:spring-boot-starter-mail")
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:2.7.0")
    implementation("org.flywaydb:flyway-core")                 // backoffice-api only
    implementation("org.flywaydb:flyway-database-postgresql")  // backoffice-api only

    // The WAR runs in an external Tomcat, so don't bundle the embedded one.
    // (WeMeet omits this line; adding it is recommended.)
    providedRuntime("org.springframework.boot:spring-boot-starter-tomcat")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.security:spring-security-test")
}

// Run from backend/ so that backend/.env, ./logs and ./uploads resolve there.
tasks.bootRun {
    workingDir = rootProject.projectDir
}
```

**`mobile-api/build.gradle.kts`** is the same, minus the two Flyway lines (mobile never migrates).

JUnit 5 is switched on for every module by the root `tasks.withType<Test>()` block, so module
scripts don't repeat `useJUnitPlatform()`.

---

## 4. `common` module: the shared kernel

```
{basepkg}/common/
├── annotation/    ApiId.java                     # @ApiId("ROOM-0100") on every endpoint
├── api/           ApiResponse, ApiStatus, ApiCommon, ApiError, ApiErrorDetail,
│                  BaseController, StatusCode, ErrorType, Pagination, EmptyJsonResponse
├── config/        AppConfig (RSA key → JWS signer/verifier, PasswordEncoder),
│                  AuditConfig (@EnableJpaAuditing), JacksonConfig
├── converter/     AbstractEnumConverter (JPA enum ↔ code), LogMaskConverter (logback)
├── domain/        BaseEntity + all JPA @Entity classes
├── enums/         Domain enums (+ GenericEnum interface for value/label enums)
├── exception/     BusinessException, ResourceNotFoundException, GlobalExceptionHandler
├── filter/        RequestResponseLoggingFilter, ApiIdValidationFilter, JwtAuthenticationFilter
├── helper/        AuthHelper (current user), HeaderContext (ThreadLocal apiId/requestId)
├── notification/  Outbound clients for push and email (+ request/response DTOs)
├── properties/    @ConfigurationProperties records (JwtProperties, RsaKeysProperties, ...)
├── repository/    Spring Data JPA repositories (all of them live here)
├── security/      JwtTokenProvider, JwtClaims, TokenType, AuthUnauthorizedHandler,
│                  AuthAccessDeniedHandler
└── utils/         DateTimeUtils (single app time zone + all formatters)
```

**What goes in `common`:** anything both apps need, such as entities, repositories, enums,
the response envelope, error codes, security/JWT, filters, outbound integration clients and
date utilities.
**What stays in an app:** controllers, services, request/response DTOs, mappers, schedulers,
app-specific config, and SecurityConfig (permit-lists differ per app).

### 4.1 Response envelope

Every response, success or error, has the same JSON shape:

```json
{
  "status": { "code": "SUCCESS", "message": "Success" },
  "data":   { ... },
  "common": { "apiId": "ROOM-0100", "requestId": "uuid", "timestamp": "2026-12-02T03:00:00Z" },
  "error":  { "type": "VALIDATION", "details": [ { "field": "name", "message": "Name is required" } ] }
}
```
`ApiResponse<T>` is `@JsonInclude(NON_NULL)`: `data` is left out on errors and `error` is left
out on success.

Controllers never build this by hand. They extend `BaseController`:

```java
protected <T> ResponseEntity<ApiResponse<T>> ok(T data)        // 200 SUCCESS
protected <T> ResponseEntity<ApiResponse<T>> created(T data)   // 201 CREATED
protected ResponseEntity<ApiResponse<EmptyJsonResponse>> noContent() // 200 with data: {}
```

Paged lists return `Pagination<T>` (`content, page, size, totalElements, totalPages`), built with
`Pagination.of(page)` or `Pagination.of(page, mapper::toResponse)`.

### 4.2 Errors: `StatusCode` + `BusinessException`

- `StatusCode` is **one enum that lists every outcome**: `(HttpStatus, ErrorType, message)`.
  The enum name *is* the wire `code` (e.g. `BOOKING_CONFLICT`).
- `ErrorType`: `NONE | VALIDATION | BUSINESS | AUTH`.
- Group entries with comments by area (Common, Auth, Resource, Business per feature, Internal).
- Services signal failure only by throwing `new BusinessException(StatusCode.X, args...)`.
  Messages may use `MessageFormat` placeholders (`{0}`).
- `GlobalExceptionHandler` (`@RestControllerAdvice`) maps:

| Exception | Result |
|---|---|
| `BusinessException` | its `StatusCode`'s HTTP status / code |
| `MethodArgumentNotValidException` | 400 `VALIDATION_ERROR` + per-field details |
| `MethodArgumentTypeMismatchException` | 400 + hint (e.g. date format `YYYY-MM-DD`) |
| `HttpMessageNotReadableException` | 400, lists accepted values for bad enums |
| `MaxUploadSizeExceededException` | 400 "too large" |
| `BadCredentialsException` | 401 `INVALID_CREDENTIALS` |
| `AccessDeniedException` | 403 `FORBIDDEN` |
| `Exception` | 500 `INTERNAL_ERROR` (raw message only on `dev` profile) |

- 401 and 403 raised **inside the security chain** are written by `AuthUnauthorizedHandler` and
  `AuthAccessDeniedHandler`, using the same envelope.

### 4.3 API IDs and request tracing

- Every controller method has `@ApiId("<AREA>-<NNNN>")`, for example `ROOM-0100` or `BOOK-0200`.
  Area prefixes used in WeMeet: `AUTH, ROOM, BOOK, BLKOUT, CAL, CHKIN, INV, NOTIF, OPT, RPT,
  USER, AUDIT, DEVCRED`. Numbering goes up in hundreds per operation.
- `ApiIdValidationFilter` finds the handler, reads `@ApiId` (method first, then class), takes or
  generates `X-Request-Id`, stores both in `HeaderContext` (ThreadLocal), echoes `X-Request-Id`
  back, and clears the context in `finally`. It logs a warning when an endpoint has no `@ApiId`.
- Both values are written into `common` on every response.

### 4.4 Request lifecycle

```
HTTP request
  → RequestResponseLoggingFilter   (@Order HIGHEST_PRECEDENCE; skips swagger + SSE /stream)
  → ApiIdValidationFilter          (HeaderContext: apiId + requestId)
  → Spring Security chain
      → JwtAuthenticationFilter    (Bearer header, or ?token= for SSE) → SecurityContext
      → authorizeHttpRequests      (permit-list, else authenticated)
  → Controller  (@PreAuthorize for admin, @Valid DTO, @ApiId)
  → Service     (@Transactional, business rules, throws BusinessException)
  → Repository  (Spring Data JPA, in common)
  ← Mapper → Response DTO → BaseController.ok()/created() → ApiResponse envelope
  (any exception → GlobalExceptionHandler → same envelope)
```

### 4.5 Security / JWT

- `AppConfig` builds `RSAKey` from `RsaKeysProperties` (`rsa.public-key`, `rsa.private-key`,
  which point to PEM resources) and exposes `JWSSigner` and `JWSVerifier` beans, plus
  `BCryptPasswordEncoder(12)`.
- `JwtTokenProvider`:
  - access token: `sub=email`, `role`, `token_type=ACCESS_TOKEN`, `jti`, `iat`, `exp=jwt.expiration`
  - refresh token: `sub=email`, `token_type=REFRESH_TOKEN`, `exp=jwt.refresh-expiration`
  - `validateToken` (signature + expiry), `getUsername`, `getRoles` (`roles` list, falling back to `role`)
- `JwtAuthenticationFilter` turns roles into `ROLE_<role>` authorities. The principal name is
  the **email**.
- `AuthHelper.getCurrentUser()` loads the `User` entity by the principal email and throws
  `UNAUTHORIZED` if it is missing.
- Each app's `SecurityConfig` (kept in the app, not in common):
  - CORS from `cors.allowed-origins` (comma-separated); allowed headers
    `Authorization, Content-Type, X-Api-Id, X-Request-Id`
  - CSRF off, `STATELESS` sessions
  - `ASYNC` and `ERROR` dispatcher types are permitted (needed for SSE)
  - an **explicit permit-list** of public auth endpoints plus Swagger; everything else is `authenticated()`
  - admin access is enforced with **`@PreAuthorize("hasRole('ADMIN')")` on admin controllers**,
    not with URL segments (paths stay flat, with no `/admin`)
  - CSP `default-src 'self'` and `Referrer-Policy: strict-origin-when-cross-origin`
- `@EnableMethodSecurity` is required for `@PreAuthorize`.

### 4.6 Persistence conventions

**BaseEntity** (`@MappedSuperclass`): `createdAt` (`@CreationTimestamp`, not updatable) and
`updatedAt` (`@UpdateTimestamp`), both `Instant`, mapped to `TIMESTAMPTZ`.

**Entity template**
```java
@Entity
@Table(name = "{features}")              // snake_case, plural
@Getter @Setter @SuperBuilder @NoArgsConstructor
@DynamicInsert @DynamicUpdate
public class {Feature} extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String name;

    @Builder.Default
    @Column(name = "is_enabled", nullable = false)
    private Boolean isEnabled = true;     // defaults via @Builder.Default

    @ManyToOne(fetch = FetchType.LAZY)    // always LAZY
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Enumerated(EnumType.STRING)          // enums stored as names
    @Column(nullable = false, length = 20)
    private {Feature}Status status;
}
```

- Use `Instant` for timestamps (UTC). Use `LocalTime` / `LocalDate` only for wall-clock config
  such as opening hours.
- Enums are `@Enumerated(STRING)`. For enums persisted as custom codes, implement `GenericEnum`
  (`getValue()`/`getLabel()`) and subclass `AbstractEnumConverter`.
- Repositories extend `JpaRepository<E, Long>` and, when dynamic filters are needed,
  `JpaSpecificationExecutor<E>`. Use JPQL `@Query` with `JOIN FETCH` to avoid N+1 queries,
  nullable filters (`:x IS NULL OR ...`), and `@Modifying` bulk updates. Comment each query
  with **why** it exists (which FR/CR it supports).
- Complex dynamic filtering lives in an app-level `{feature}/spec/{Feature}Specifications`
  class: static `Specification<E>` builders combined with `.and()`.
- `spring.jpa.open-in-view: false` and `ddl-auto: none`. The schema comes **only** from Flyway.

**Flyway migrations** (`backoffice-api/src/main/resources/db/migration/`)
- Name them `V<n>__<snake_description>.sql`, e.g. `V22__add_display_order_to_rooms.sql`.
  Use `V16_1__...` for a fix inserted after V16.
- One change per file. Start with a header comment (purpose plus FR/CR reference) and end with
  `-- ROLLBACK:` SQL as a comment.
- `V1` creates the shared `update_updated_at()` trigger function. Every table gets
  `BEFORE UPDATE ... EXECUTE FUNCTION update_updated_at()`.
- Use `BIGSERIAL` PKs and `TIMESTAMPTZ NOT NULL DEFAULT NOW()` for `created_at`/`updated_at`,
  and add explicit indexes (`idx_<table>_<col>`).
- Seed data can go in the create migration.
- Flyway is **disabled in every profile yml** (`spring.flyway.enabled: false`). Migrations are
  applied deliberately, either by enabling Flyway on a run or by applying them manually.

### 4.7 Time zone

- The JVM is forced to UTC in `main()`: `TimeZone.setDefault(TimeZone.getTimeZone("UTC"))`.
- **All** business time zone logic goes through `DateTimeUtils` (`APP_ZONE = Asia/Phnom_Penh`):
  `toStartOfDay`, `toEndOfDay`, `toInstant(date, time)`, `todayInCambodia()`,
  `toOffsetDateTime()` for responses, and human labels (`"Apr 24, 2026"`, `"2:25 PM"`).
- Never create a `DateTimeFormatter` outside `DateTimeUtils`.
- `JacksonConfig`: ISO dates (not timestamps), and unknown JSON properties are ignored.

---

## 5. App modules (`backoffice-api`, `mobile-api`)

### 5.1 Package layout: vertical feature slices

```
{basepkg}/api/                       # backoffice-api  ({basepkg}/mobile/ for mobile-api)
├── Application.java
├── config/          SecurityConfig, SwaggerConfig, StaticResourceConfig, (AsyncConfig, JacksonConfig)
├── scheduler/       @Scheduled jobs (one class per job)
├── {feature}/                       # one package per business area
│   ├── controller/  {Feature}Controller        (all authenticated users)
│   │                Admin{Feature}Controller   (@PreAuthorize ADMIN, same base path)
│   ├── service/     {Feature}Service
│   ├── mapper/      {Feature}Mapper            (@Component, hand-written, no MapStruct)
│   ├── payload/     Create{Feature}Request, Update{Feature}Request, {Feature}Response, ...
│   ├── spec/        {Feature}Specifications    (optional — dynamic JPA filters)
│   ├── client/      {External}Client           (optional — outbound HTTP)
│   ├── config/      feature-specific beans     (optional)
│   └── property/    feature @ConfigurationProperties (optional)
└── ...
```

WeMeet features: backoffice `auth, audit, blackout, booking, calendar, checkin, invitation,
notification, option, report, room, sso, storage, user`; mobile `auth, booking, checkin,
device, invitation, notification, option, room, sso, user`.
To add a feature, **add a sibling package**. Do not create layer-first packages such as a
global `controllers/` folder.

When a feature exists in both apps, each app has **its own** controller, service and payloads
(mobile services are named `Mobile{Feature}Service`). They share only `common`.

### 5.2 `Application.java`

```java
@SpringBootApplication(scanBasePackages = "{basepkg}")             // picks up common beans
@EntityScan(basePackages = "{basepkg}.common.domain")
@EnableJpaRepositories(basePackages = "{basepkg}.common.repository")
@ConfigurationPropertiesScan("{basepkg}.common.properties")
@EnableScheduling
public class Application extends SpringBootServletInitializer {      // WAR-deployable
    public static void main(String[] args) {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        SpringApplication.run(Application.class, args);
    }
    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder b) {
        return b.sources(Application.class);
    }
}
```
App-level `@ConfigurationProperties` classes are outside the scanned package, so register them
with `@EnableConfigurationProperties(X.class)` in a feature `config/` class.

### 5.3 Layer templates

**Controller**: thin. It handles routing, validation, `@ApiId`, Swagger annotations and the
envelope. It contains no business logic.
```java
@RestController
@RequestMapping("{bo}/v1/{features}")
@RequiredArgsConstructor
@Tag(name = "Admin — {Feature} Management", description = "...")
@PreAuthorize("hasRole('ADMIN')")                 // admin controllers only
public class Admin{Feature}Controller extends BaseController {
    private final {Feature}Service service;

    @ApiId("{AREA}-0200")
    @PostMapping
    @Operation(summary = "Create {feature}")
    public ResponseEntity<ApiResponse<{Feature}Response>> create(
            @Valid @RequestBody Create{Feature}Request request) {
        return created(service.create(request));
    }

    @ApiId("{AREA}-0100")
    @GetMapping
    public ResponseEntity<ApiResponse<Pagination<{Feature}Response>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ok(service.list(page, size));
    }
}
```
URL style: `{prefix}/v1/<plural-kebab-resource>`, `/{id}`, and action sub-resources such as
`PATCH /{id}/toggle`, `POST /{id}/regenerate-code`, `PUT /reorder` and `GET /my`.

**Payloads**: Java `record`s with Jakarta Validation and explicit messages.
```java
public record Create{Feature}Request(
        @NotBlank(message = "Name is required")
        @Size(max = 50, message = "Name must be at most 50 characters") String name,
        @NotNull @Min(1) @Max(100) Integer capacity,
        @Pattern(regexp = "^\\d{2}:\\d{2}$", message = "Open time must be in HH:mm format") String openTime
) {}

public record {Feature}Response(Long id, String name, Integer capacity, Instant createdAt, Instant updatedAt) {}
```

**Mapper**: a hand-written `@Component` with `toEntity(request)`,
`updateEntity(entity, request)` (null-safe partial updates) and `toResponse(entity)`. It also
converts formats, for example `List<Integer>` to a `"1,2,3"` column, or `LocalTime` to and from
`"HH:mm"` using `DateTimeUtils.TIME_FMT`.

**Service**: owns transactions, rules and side effects.
```java
@Service
@RequiredArgsConstructor
public class {Feature}Service {
    private final {Feature}Repository repository;
    private final {Feature}Mapper mapper;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public {Feature}Response getById(Long id) {
        return mapper.toResponse(repository.findById(id)
                .orElseThrow(() -> new BusinessException(StatusCode.{FEATURE}_NOT_FOUND)));
    }

    @Transactional
    public {Feature}Response create(Create{Feature}Request req) {
        if (repository.existsByName(req.name())) throw new BusinessException(StatusCode.DUPLICATE);
        {Feature} e = repository.save(mapper.toEntity(req));
        auditService.record(AuditAction.{FEATURE}_CREATED, AuditTargetType.{FEATURE}, e.getName(), "Created");
        return mapper.toResponse(e);
    }
}
```
- Put `@Transactional(readOnly = true)` on reads and `@Transactional` on writes.
- Validate cross-field rules in the service and throw `BusinessException`.
- Record admin changes through `AuditService.record(action, targetType, label, [from, to], details)`.
  The audit log is append-only and has no update or delete path.
- Do side effects (notifications, push) in the service after the state change.

### 5.4 Cross-cutting building blocks (copy as needed)

| Block | Where | Pattern |
|---|---|---|
| **Schedulers** | `scheduler/` | `@Component` + `@Scheduled(fixedDelay = 60_000, initialDelay = 30_000)` + `@Transactional`; one job per class with a Javadoc stating the rule (e.g. auto-release after a 15-min grace period). |
| **In-app real-time** | `notification/service/SseEmitterService` | Per-user `ConcurrentHashMap<Long, List<SseEmitter>>`, 30-min timeout, `connected` handshake, dead emitters removed lazily. Single node only. JWT passed as `?token=` because EventSource cannot set headers. |
| **Notifications table as outbox** | backoffice writes rows → mobile `PushDispatchScheduler` polls `findPendingPush` → sends → marks `pushSent` | Decouples the two apps without a message broker. |
| **Push / email** | `common/notification/*Client` + `PushNotificationService` | `@Async` fire-and-forget plus `...Sync` variants. Respects the user's `isNotify` setting. Clients log to a dedicated logback file. |
| **Pluggable senders** | `auth/config/OtpAuthConfig` | Interface (`OtpMailSender`) with several implementations chosen by `@ConditionalOnProperty`/`@ConditionalOnExpression`, plus a `@ConditionalOnMissingBean` fallback (log-only on dev, no-op with a warning elsewhere). Switching is manual through an env var, with no silent runtime fallback. |
| **External HTTP client** | `{feature}/client/*Client` | `RestClient.create()`, config through `@Value` with blank checks, 4xx → `BusinessException(UNAUTHORIZED)`, 5xx/IO → `INTERNAL_ERROR`, response records with `@JsonIgnoreProperties(ignoreUnknown = true)`. |
| **File uploads** | `storage/service/*StorageService` + `config/StaticResourceConfig` | Local disk under `app.avatar-storage-dir`, served by a Spring resource handler, public path with unguessable filenames; `spring.servlet.multipart.max-file-size`. |
| **Rate limiting** | `auth/service/AuthRateLimiter` | In-memory limiter for OTP and login endpoints. |
| **Audit log** | `audit/` + `common/domain/AuditLog` | `AuditAction` and `AuditTargetType` enums; actor name and email are taken from `AuthHelper`. |

---

## 6. Configuration

### 6.1 Profile files (per app)

| File | Holds |
|---|---|
| `application.yml` | app name, `spring.profiles.active: ${SPRING_PROFILES_ACTIVE:dev}`, multipart limits, `forward-headers-strategy: framework` (behind Apache), integration URLs/ids from env, feature switches |
| `application-dev.yml` | datasource (env with dev defaults), Hikari 20, `show-sql: true`, Flyway off, mail, `server.port`, `jwt.*`, `rsa.*` (classpath PEM defaults), `cors.*`, springdoc paths |
| `application-sit.yml` / `-uat.yml` | same keys, env-driven |
| `application-prod.yml` | **no defaults for secrets** (`${DATABASE_URL}` etc.), Hikari 50, `show-sql: false`, shorter JWT (30m), public base URL |

All values come from environment variables, written as `${VAR:default}`. In `.env.example`,
leave an optional variable **commented out** instead of setting it to blank, because a blank
value overrides the yml default.

### 6.2 Environment variables (`.env.example` template)

```dotenv
# Database
DATABASE_URL=jdbc:postgresql://localhost:5432/{app}_dev
DATABASE_USERNAME={app}
DATABASE_PASSWORD={app}
# RSA keys (classpath for dev; file:/etc/{app}/certs/*.pem in prod)
RSA_PUBLIC_KEY=classpath:certs/public-key.pem
RSA_PRIVATE_KEY=classpath:certs/private-key.pem
# JWT
JWT_EXPIRATION=60m
JWT_REFRESH_EXPIRATION=7d
# Server / CORS
SERVER_PORT=8082
CORS_ALLOWED_ORIGINS=http://localhost:3001
# Logging / storage (relative to backend/, the bootRun workingDir)
LOG_DIR=./logs
AVATAR_DIR=./uploads/avatars
APP_PUBLIC_BASE_URL=
SPRING_PROFILES_ACTIVE=dev
# SSO client (real values only in .env / server env files — never commit)
CLIENT_ID=
CLIENT_SECRET=
# Integrations (URLs, API keys, channel ids) ...
# Mail
MAIL_HOST=
MAIL_PORT=587
MAIL_USERNAME=
MAIL_PASSWORD=
MAIL_FROM=
```
> dotenv-java silently drops values that contain `@`. Set email-like values (`MAIL_USERNAME`,
> `MAIL_FROM`) as OS env vars instead.

### 6.3 RSA keys (`resources/certs/README.md`)
```bash
openssl genrsa -out keypair.pem 2048
openssl rsa -in keypair.pem -pubout -out public-key.pem
openssl pkcs8 -topk8 -inform PEM -outform PEM -nocrypt -in keypair.pem -out private-key.pem
```

---

## 7. Logging (`logback-spring.xml`)

- A `LogMaskConverter` conversion word (`%maskedMsg`) masks `password`, `client_secret`,
  `secret` and `token` in JSON and query strings.
- `LOG_DIR` comes from the `LOG_DIR` property (default `./logs`). The rolling file is
  `${LOG_DIR}/<app>.log` with archives at `archived/<app>-%d{yyyy-MM-dd}.%i.log.gz`
  (100MB per file, 60 days, 20GB cap).
- Integration clients get their own appender and file (`additivity="false"`).
- Per profile:
  - `dev | local`: console, `{basepkg}` at DEBUG
  - `sit | uat`: console INFO; access log goes to file
  - `prod`: root WARN, `{basepkg}` INFO, SQL off
- What `RequestResponseLoggingFilter` logs:
  - dev: headers, request body and response body
  - sit/uat: headers and request body
  - prod: method, URI, IP, status and duration only
  - bodies are truncated at 2000 chars; Swagger and SSE are skipped

---

## 8. Build, run, deploy

```bash
# from backend/
cp .env.example .env                    # first time
./gradlew clean build                   # compile + test all modules
./gradlew :backoffice-api:bootRun       # :8082  {bo}
./gradlew :mobile-api:bootRun           # :8083  {mob}
./gradlew test
./gradlew :backoffice-api:bootWar       # WAR for Tomcat
```
- Swagger: `http://localhost:<port>/swagger-ui.html`
- Deployment: **one external Tomcat per WAR**, each with its own env file loaded by
  `bin/setenv.sh` (copied from `deploy/setenv.sh.example`). The script:
  - picks the module from `WEMEET_MODULE` (rename for the new project)
  - refuses a world-readable env file
  - loads it with `set -a`
  - fails fast if a required variable is missing
  - sets `CATALINA_OPTS` (heap, heap dump, UTF-8)
- Port and context path come from Tomcat's `server.xml`, not from `SERVER_PORT`.
- TLS is terminated at Apache httpd. The app trusts `X-Forwarded-*` headers and builds public
  URLs from `APP_PUBLIC_BASE_URL`, because the proxy strips the path prefix.

---

## 9. Testing

```
{module}/src/test/java/{basepkg}/<same package as class under test>/{Class}Test.java
```
- Service unit tests use `@ExtendWith(MockitoExtension.class)` with `@Mock` repositories and
  collaborators, construct the service by hand in `@BeforeEach`, assert with AssertJ, and
  inspect saved entities with `ArgumentCaptor`.
- Each test class has a Javadoc naming the FR/CR it covers. Test methods are named
  `method_condition_expectedResult`.
- Config tests (e.g. `OtpAuthConfigTest`) check conditional bean selection.
- `ApplicationTests` is a context-load smoke test.

---

## 10. Naming cheat-sheet

| Thing | Convention | Example |
|---|---|---|
| Feature package | singular, lowercase | `booking`, `blackout` |
| Controller | `{Feature}Controller`, `Admin{Feature}Controller`, `My{Feature}Controller` | `AdminRoomController` |
| Service | `{Feature}Service` (mobile: `Mobile{Feature}Service`) | `MobileBookingService` |
| DTO in | `Create{X}Request`, `Update{X}Request`, `{Action}{X}Request` | `CancelBookingRequest` |
| DTO out | `{X}Response`, `{X}ListResponse`, `{X}DetailResponse` | `BookingDetailResponse` |
| Repository | `{Entity}Repository` (in common) | `BookingRepository` |
| Table / column | snake_case plural / snake_case | `blackout_dates.released_at` |
| Boolean column | `is_*` / `has_*` | `is_enabled`, `has_tv` |
| Error code | UPPER_SNAKE in `StatusCode` | `BOOKING_CONFLICT` |
| API id | `<AREA>-<NNNN>` | `BOOK-0300` |
| Migration | `V<n>__<verb>_<what>.sql` | `V21__add_released_at_to_blackout_dates.sql` |
| Scheduler | `<Purpose>Scheduler` | `AutoReleaseScheduler` |

---

## 11. Checklist: adding a feature

1. **Migration**: `V<next>__create_<table>.sql` with trigger, indexes and a ROLLBACK comment (backoffice-api).
2. **Entity** in `common/domain` (extends `BaseEntity`), plus any **enums** in `common/enums`.
3. **Repository** in `common/repository`, with commented `@Query` methods.
4. **Error codes**: add a grouped block to `StatusCode`.
5. **Payloads**: request and response `record`s with validation messages.
6. **Mapper**: `toEntity`, `updateEntity`, `toResponse`.
7. **Service**: transactions, rules, audit, notifications.
8. **Controller(s)**: user and admin (`@PreAuthorize`), `@ApiId` on **every** method, Swagger `@Tag`/`@Operation`.
9. **Security**: add a path to the permit-list only if the endpoint is genuinely public.
10. **Tests**: service unit tests for the rules.
11. If mobile needs it, add a separate `mobile/{feature}` slice on the same repositories.

## 12. Checklist: starting a new project from this blueprint

1. Create `settings.gradle.kts`, the root `build.gradle.kts`, and a `build.gradle.kts` for
   `common` and each app module, as in §3. Rename `{app}` and `{basepkg}`.
2. Copy the `common` kernel (§4) as-is: `api/`, `annotation/`, `exception/`, `filter/`,
   `helper/`, `security/`, `config/`, `converter/`, `properties/`, `utils/`, plus `BaseEntity`.
   Then reset `StatusCode` to the generic entries and set `APP_ZONE`.
3. Create `Application.java`, `SecurityConfig` and `SwaggerConfig` per app (§5.2, §4.5).
4. Add `application*.yml`, `logback-spring.xml`, `certs/README.md`, `.env.example`, `.gitignore`.
5. Write `V1__create_users_table.sql` with the `update_updated_at()` trigger function and the `users` table.
6. Build `auth` first (login/OTP, refresh, me, logout) as the reference slice.
7. Copy `deploy/setenv.sh.example` and rename the module variables.
8. Write a `CLAUDE.md` in `backend/` with stack, layout, commands, ports/base paths and integration points.

---

## 13. Lessons learned from WeMeet (avoid repeating)

- **Keep docs in sync with the build.** WeMeet's `CLAUDE.md` says Java 17 while `build.gradle` uses 21.
- **Permit-lists must be explicit.** A blanket `/auth/**` permit let `/me` run with no principal
  and return 500 instead of 401. List each public endpoint.
- `ResourceNotFoundException(String, Object)` ignores its arguments and always returns the generic
  `NOT_FOUND`. Prefer specific `StatusCode`s (`ROOM_NOT_FOUND`).
- `StatusCode.DUPLICATE` has a room-specific message ("Room name already exists"). Use
  per-feature duplicate codes or a parameterized message.
- In-memory SSE emitters and rate limiters work on **one node only**. Plan for Redis if you scale out.
- Mobile and backoffice apiId schemes drifted (`AUTH-0200` vs `AUTH-0100` for login).
  Choose **one** apiId registry shared by both apps and the API contract.
- Duplicated auth code in both apps (`TokenIssuer`, `AuthRateLimiter`, mail senders) should move
  to `common` once the two copies stop diverging.
- Never commit real secrets in `.env.example`. Use empty placeholders.
