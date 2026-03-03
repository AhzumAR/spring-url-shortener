# Project Plan: URL Shortener with Analytics

## Stack

- Java 21
- Spring Boot 3.5.x
- Maven
- Spring Web for REST APIs
- Spring Validation for request validation
- Spring Data JPA for persistence
- PostgreSQL for relational storage
- Flyway for database migrations
- Spring Security with JWT bearer tokens
- JUnit 5, Spring Boot Test, MockMvc, and Testcontainers
- Docker and Docker Compose
- GitHub Actions for CI
- HTML, CSS, and vanilla JavaScript for a small frontend
- Redis in the performance phase for caching and rate limiting

## Phase 1: Design and Setup

Goals:

- Establish the Java/Spring Boot architecture before building features.
- Create a runnable app skeleton.
- Add the first browser-facing frontend shell.
- Add a basic test suite and CI.

Deliverables:

- `DESIGN.md` with API, schema, auth, and algorithm decisions.
- Maven Spring Boot project using package `com.ahzum.urlshortener`.
- `GET /api/v1/health` for API smoke checks.
- Static frontend served from `/`.
- Dockerfile, Docker Compose, `.env.example`, and GitHub Actions workflow.
- Passing Maven verification.

## Phase 2: Database Layer

Goals:

- Add durable persistence with migrations and testable repository behavior.

Tasks:

- Add Spring Data JPA, PostgreSQL driver, Flyway, and Testcontainers.
- Configure local PostgreSQL through Docker Compose.
- Create initial Flyway migration.
- Model `users`, `short_urls`, and `clicks`.
- Add indexes for `short_code`, owner lookups, click aggregation, and time filtering.
- Add repository integration tests using PostgreSQL Testcontainers.

Deliverables:

- Migrations apply cleanly.
- Repository tests exercise insert and query behavior against PostgreSQL.

## Phase 3: Core URL Shortening

Goals:

- Build the minimum viable shortening flow.

Tasks:

- Implement `POST /api/v1/urls`.
- Implement `GET /{shortCode}` redirect with click logging.
- Implement `GET /api/v1/urls/{shortCode}` info lookup.
- Add short-code generation with base62 random codes, unique database constraint, and bounded collision retries.
- Validate URLs, code lengths, expiration dates, and request sizes.
- Wire the frontend form to create short links.

Deliverables:

- URLs can be shortened, resolved, redirected, and inspected through API and frontend.

## Phase 4: Authentication

Goals:

- Add user accounts and ownership boundaries.

Tasks:

- Implement `POST /api/v1/auth/register`.
- Implement `POST /api/v1/auth/login`.
- Store passwords using BCrypt.
- Issue and verify signed JWT access tokens.
- Add `getCurrentUser` style security support through Spring Security.
- Associate created URLs with authenticated users.
- Implement `GET /api/v1/urls/me`.
- Implement `DELETE /api/v1/urls/{shortCode}` with owner-only authorization.
- Add simple frontend login/register state.

Deliverables:

- Full authenticated flow with permission tests.

## Phase 5: Analytics

Goals:

- Turn click data into useful owner-facing analytics.

Tasks:

- Implement `GET /api/v1/urls/{shortCode}/analytics`.
- Return total clicks, clicks per day for the last 30 days, top referrers, country distribution, and device/browser breakdown.
- Parse user agents with a Java user-agent parser.
- Add optional GeoIP enrichment using a local GeoLite2 database.
- Optimize queries with grouping, time filters, and supporting indexes.
- Add frontend analytics view.

Deliverables:

- Owned URLs expose useful analytics through API and frontend.

## Phase 6: Testing Discipline

Goals:

- Build confidence across pure functions, API behavior, persistence, and security.

Tasks:

- Add unit tests for code generation and validators.
- Add integration tests for URL creation, redirects, click logging, and analytics.
- Add auth-flow and permission-boundary tests.
- Add JaCoCo coverage reporting.
- Keep the test suite fast enough to run in CI on every commit.

Deliverables:

- 80%+ meaningful coverage target with CI enforcement.

## Phase 7: Deployment

Goals:

- Make the service deployable and observable.

Tasks:

- Harden the Dockerfile with a non-root runtime user.
- Make Docker Compose run API, PostgreSQL, and optional Redis.
- Add production-ready environment configuration.
- Publish a deploy guide for Railway, Render, or Fly.io.
- Expose `/health`, `/ready`, and Actuator health probes.
- Add structured logging.

Deliverables:

- Public deployment URL documented in `README.md`.

## Phase 8: Performance and Polish

Goals:

- Show performance awareness on the hot path.

Tasks:

- Add Redis caching for short-code lookups.
- Add Redis-backed rate limiting for URL creation.
- Add OpenAPI documentation links.
- Run a small load test with `wrk`, `k6`, or similar.
- Document latency and throughput results.
- Polish README with setup, architecture, API examples, screenshots, and next steps.

Deliverables:

- Production-quality project presentation with measured performance notes.
