# AGENTS.md — ddm-digital-document-client

> Global code style, Javadoc rules, environment config policy, Git conventions,
> and prohibited operations are defined in the [Global CLAUDE.md](../CLAUDE.md).
> This file covers only what is specific to this library.

---

## Build & Test Commands

```shell
# Full build: compile + tests + checkstyle + SBOM generation
mvn verify

# Build without tests
mvn package -DskipTests

# Unit/integration tests only (all modules)
mvn test

# Run a single test class (run from repo root or the client sub-module)
mvn test -Dtest=DigitalDocumentServiceRestClientTest
mvn test -Dtest=ByteArrayMultipartFileTest
mvn test -Dtest=DigitalDocumentErrorDecoderTest

# Run a single test method
mvn test -Dtest=DigitalDocumentServiceRestClientTest#shouldUploadDocument

# Run tests in a specific module only
mvn test -pl ddm-digital-document-client

# Checkstyle only
mvn checkstyle:check

# Skip checkstyle during build
mvn verify -Dcheckstyle.skip
```

There are **no integration tests** (`src/it/java/`) in this library — all tests live in
`src/test/java/` and are named `*Test.java`. They use a Spring Boot context + WireMock,
so `mvn test` is sufficient.

---

## Architecture

This library is a **two-module Maven project**:

| Module | Purpose |
|---|---|
| `ddm-digital-document-api` | Pure DTO/contract module. No Spring context, no Feign. Consumed by both this client and the server. |
| `ddm-digital-document-client` | Feign client implementation. Registers clients as Spring beans via `@EnableFeignClients`. |

**Four Feign client interfaces** are provided:

| Interface | Bean name | URL prefix |
|---|---|---|
| `DigitalDocumentServiceRestClient` | `digital-document-client` | `/` |
| `DigitalDocumentServiceInternalApiRestClient` | `digital-document-internal-api-client` | `/internal-api/documents` |
| `DigitalDocumentServiceInternalApiV2RestClient` | `digital-document-internal-api-v2-client` | `/internal-api/v2/documents` |
| `DigitalDocumentServiceV1AlphaRestClient` | `digital-document-v1alpha-client` | `/v1alpha/documents` |

All clients resolve their base URL from `${digital-document-service.url}` — no hardcoded default.

**Error handling:** HTTP 422 responses are decoded by `DigitalDocumentErrorDecoder` into a
`ValidationException` (from `ddm-starter-error-handler`). All other error codes fall through
to Feign's default `FeignException.errorStatus()`.

**Config split:**
- `RestClientConfig` — registers the public-facing Feign client.
- `InternalApiRestClientConfig` — registers the three internal-API Feign clients and wires
  in `DigitalDocumentErrorDecoder` as a `@Bean`.

---

## Security Configuration

This module is a **client library** — it has no security layer of its own. Authentication
headers (JWT tokens, X-Access-Token, etc.) are passed through by the caller via `HttpHeaders`
parameters on Feign client methods. No Spring Security starter is included.

---

## Testing Conventions

- **Location:** `ddm-digital-document-client/src/test/java/`
- **Naming:** `*Test.java` (JUnit 5; no `*IT.java` files exist here)
- **Frameworks:** JUnit 5 + AssertJ + WireMock (`wiremock-standalone`). Mockito is **not**
  used — all Feign client tests hit a real Feign client bound to a WireMock server.
- **WireMock port:** `9561` (defined in `WireMockConfig.java`; mapped in `application.yml`
  as `digital-document-service.url: http://localhost:9561`)
- **Base class:** Client tests extend `BaseTest`, which calls
  `wireMockServer.start()` / `resetAll()` / `stop()` via `@BeforeEach` / `@AfterEach`.
- **Pure unit tests** (no Spring context): `ByteArrayMultipartFileTest`,
  `DigitalDocumentErrorDecoderTest`.
- **Sonar coverage exclusion:** `**/config/**` packages are excluded from coverage checks.

---

## Code Style

### Formatting
- Java 21, 2-space indentation, max line length 120 characters.
- `var` and `final var` are used for local variable type inference throughout.
- Follow Google Java Style Guide.

### Imports
- **Never** use fully-qualified class names inline (e.g., write `List`, not `java.util.List`).
- Static imports at the top (e.g., WireMock DSL: `import static com.github.tomakehurst.wiremock.client.WireMock.*`).
- No wildcard imports.
- Import order: static → `java.*` → third-party → Spring → internal DDM packages.

### Lombok
Use the standard quartet on DTOs:
```java
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
```
For DTOs that extend another DTO, use:
```java
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
```
For DTOs requiring Jackson deserialization with a builder (no public no-arg constructor):
```java
@Data
@Builder
@Jacksonized
```
For immutable value objects, use selective `@Getter` per field + `@Builder` (see `ByteArrayMultipartFile`).
Use `@Builder.Default` to specify default field values.

### Naming
- Classes: `PascalCase`
- Methods / variables: `camelCase`
- Constants: `UPPER_SNAKE_CASE`
- Test methods: `should*` pattern (e.g., `shouldSendDeleteRequest`, `shouldHandleValidationException`)
- Feign bean names: kebab-case strings (e.g., `"digital-document-internal-api-v2-client"`)

### Javadoc
- **Always** use `/** */` for class-level and public method documentation.
- Use `//` only for short clarifications *inside* method bodies.
- Feign interface methods with non-trivial parameters must have `@param`, `@return`, `@throws`.
- DTO fields with domain meaning (non-obvious semantics) should have field-level Javadoc.
- Validation annotations must carry human-readable `message` attributes:
  `@NotBlank(message = "System ID is required")`.

### Error Handling
- Throw `IllegalStateException` (with cause) when an unrecoverable internal error occurs
  (e.g., failing to decode an error response body): `throw new IllegalStateException("...", e)`.
- Do **not** swallow exceptions silently.
- Feign error decoding: check status code explicitly, deserialize with `JsonMapper`, and
  wrap checked `IOException` in `IllegalStateException`.

### Dependency Injection
- **No field injection** (`@Autowired` on fields) in production code.
- Use constructor injection (Lombok `@RequiredArgsConstructor` where applicable).
- `@Autowired` is acceptable in `@SpringBootTest` test classes only.

### Environment Configuration
- **Never** hardcode URLs or environment-specific values in Java or `application.yaml`.
- Use `${PROPERTY_NAME}` with **no default** (e.g., `url = "${digital-document-service.url}"`).
- Hardcoded localhost values are acceptable **only** in `src/test/resources/application.yml`.

### Feign Client Patterns
- Register clients explicitly with `@EnableFeignClients(clients = {MyClient.class})` — no classpath scan.
- One `@Configuration` class per logical group of clients.
- `@Bean` return types should be interface types (e.g., `ErrorDecoder`), not implementation types.
- Pass headers explicitly via `@RequestHeader HttpHeaders headers` parameters.
