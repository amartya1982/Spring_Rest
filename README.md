# Rest Framework API (Developer Docs)

This project is a demo REST API demonstrating a circuit-breaker pattern, error handling, and Splunk-compatible logging.

## Run the application

Prerequisites: Java 17, Maven

Build:

```powershell
.\mvnw.cmd -DskipTests package
```

Run:

```powershell
.\mvnw.cmd spring-boot:run
```

The API will run on http://localhost:8080 by default.

## OpenAPI / Swagger UI

This project includes Springdoc OpenAPI. While running the application, visit:

- Swagger UI: http://localhost:8080/swagger-ui/index.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs

You can also inspect `openapi.yaml` at the project root which documents the endpoints.

## Endpoints

Base path: /api

- GET /api/testRest?name=World
  - Returns a simple greeting string.

- GET /api/status
  - Returns application status JSON.

- GET /api/external/{input}
  - Calls a simulated external service protected by a circuit breaker. Returns a string or fallback message.

- GET /api/external/controlled?shouldFail=true
  - Simulates a controlled external failure; triggers fallback.

- GET /api/external/slow/{input}
  - Simulates a slow external service with fallback.

- POST /api/payment?userId=...&amount=...&currency=USD
  - Processes a payment (demo stub). Returns PaymentResponse { status, transactionId }.

- GET /api/circuit-breaker/status?serviceName=externalService
  - Returns circuit breaker state.

- POST /api/circuit-breaker/reset?serviceName=externalService
  - Resets circuit breaker to CLOSED.

- POST /api/circuit-breaker/open?serviceName=externalService
  - Transitions circuit breaker to open state (demo toggle).

## Error handling

The app uses a global `@ControllerAdvice` to translate `ServiceException` into JSON error responses:

Error response:

```json
{
  "status": 503,
  "error": "Service Unavailable",
  "message": "External service unavailable",
  "timestamp": "2025-11-23T19:...Z"
}
```

## Authentication

This demo does not enforce authentication for the endpoints. If you integrate an API gateway or add security, ensure the `X-Request-Id` header is propagated; a RequestId will be generated if missing.

## Logging to Splunk

Configure Splunk HEC in `src/main/resources/application.properties`:

```
splunk.hec.url=https://splunk.example.com:8088
splunk.hec.token=YOUR_SPLUNK_HEC_TOKEN
splunk.hec.index=main
splunk.hec.source=rest-framework-api
splunk.hec.sourcetype=_json
```

Logs include `requestId` in MDC and are emitted as structured JSON to Splunk.

## OAuth2 / OIDC integration (framework-ready)

This project includes a security framework using Spring Security that supports both:

1. OAuth2 / OIDC login (browser-based) via `spring-security-oauth2-client` (for interactive users)
2. JWT Resource Server validation via `spring-security-oauth2-resource-server` (for API tokens)

Configuration
- In `src/main/resources/application.properties` configure your provider and client registration. Example placeholders are included:

```
spring.security.oauth2.client.provider.myprovider.issuer-uri=https://example-oidc.com/
spring.security.oauth2.client.registration.myclient.client-id=your-client-id
spring.security.oauth2.client.registration.myclient.client-secret=your-client-secret
spring.security.oauth2.client.registration.myclient.scope=openid,profile,email

spring.security.oauth2.resourceserver.jwt.issuer-uri=https://example-oidc.com/
```

How it behaves
- Endpoints under `/api` are secured by default except for those explicitly permitted in `SecurityConfig` (for demo we permit `/api/testRest`, `/api/status`, swagger endpoints, and circuit management endpoints). All other endpoints require a valid JWT access token.
- For browser login, visit any protected endpoint in a browser; Spring will redirect to your configured OIDC provider for login (OAuth2 login flow).
- For API clients, send an Authorization header with a bearer JWT token issued by your OIDC provider:

```
Authorization: Bearer <JWT_TOKEN>
```

Testing locally (example)
- If you have a local Keycloak/Okta/Auth0 instance:
  - Register a client with redirect URI `http://localhost:8080/login/oauth2/code/myclient` (Spring's default)
  - Use the client credentials to configure `application.properties`
- Example curl call with bearer token:

```powershell
curl -H "Authorization: Bearer eyJhbGci..." http://localhost:8080/api/external/hello
```

Mapping claims to roles
- By default the JWT's `scope` and `scp` are not automatically converted to granted authorities; you can implement a custom `JwtGrantedAuthoritiesConverter` and register it in `SecurityConfig#jwtAuthConverter()` if you need role-based checks (e.g., `@PreAuthorize("hasRole('ADMIN')")`).

Securing Swagger UI
- If you want Swagger UI to use an authenticated session, configure the `springdoc` OAuth2 support or secure the `/swagger-ui/**` endpoints and let oauth2 login authenticate users.

Next steps I can take
- Add a `JwtGrantedAuthoritiesConverter` that converts `roles` or `realm_access.roles` (Keycloak) into Spring authorities.
- Lock down circuit management endpoints behind admin role and demonstrate `@PreAuthorize` checks.
- Add sample docker-compose with Keycloak for local test environment.

## Local Keycloak for development

I added a `docker-compose.yml` and a sample Keycloak realm export at `keycloak/realm-export.json` so you can spin up a local OIDC provider for development and Swagger UI testing.

Start Keycloak:

```powershell
docker compose up -d
```

This will start Keycloak on port 8081 (mapped to the container's 8080). The sample realm `demo-realm` contains a client `demo-client` (secret `demo-secret`) and two users:

- `alice` / `password` (role `user`)
- `admin` / `admin` (role `admin`)

Test the OAuth flow:
1. Start the app:
```powershell
.\mvnw.cmd spring-boot:run
```
2. Open Swagger UI:
- http://localhost:8080/swagger-ui/index.html
3. Click "Authorize" and follow the Keycloak login flow (login as `admin` to exercise admin endpoints).

To stop Keycloak:

```powershell
docker compose down
```

## Next steps

- Add integration tests with WireMock to assert circuit breaker behavior.
- Swap the custom Splunk appender for the official Splunk library if available.
- Add security and API keys.

---

If you'd like, I can also hook the Swagger UI into the running app so you can try endpoints interactively and generate client code (OpenAPI YAML -> client SDK).
