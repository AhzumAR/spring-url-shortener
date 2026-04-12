# Design: URL Shortener with Analytics

## Overview

This service provides short links, redirects, authenticated ownership, and click analytics. It is intentionally designed as a general software engineering project: REST API, relational schema, migrations, authentication, tests, containerization, CI, and a small frontend.

## API Versioning

Versioned API routes use `/api/v1`. Redirects stay at the root so short links are compact.

## Public Frontend

`GET /` serves a static HTML/CSS/JavaScript frontend from Spring Boot. The frontend starts small in Phase 1 and grows with the API:

- Phase 1: API status dashboard.
- Phase 3: URL creation and redirect lookup.
- Phase 4: login/register and user-owned links.
- Phase 5: analytics view.
- Phase 8: OpenAPI link and performance-ready status.

## Endpoints

### System

`GET /api/v1/health` and `GET /health`

Response `200 OK`:

```json
{
  "status": "ok",
  "service": "url-shortener"
}
```

Deployment endpoints:

- `GET /ready` checks PostgreSQL and returns `503` when dependencies are unavailable.
- `GET /actuator/health`
- `GET /actuator/health/liveness`
- `GET /actuator/health/readiness`

### Authentication

`POST /api/v1/auth/register`

Request:

```json
{
  "email": "user@example.com",
  "password": "correct horse battery staple"
}
```

Response `201 Created`:

```json
{
  "id": "01J...",
  "email": "user@example.com",
  "createdAt": "2026-05-27T12:00:00Z"
}
```

`POST /api/v1/auth/login`

Request:

```json
{
  "email": "user@example.com",
  "password": "correct horse battery staple"
}
```

Response `200 OK`:

```json
{
  "accessToken": "jwt-token",
  "tokenType": "Bearer",
  "expiresInSeconds": 3600
}
```

### URLs

`POST /api/v1/urls`

Authorization: Bearer token required starting in Phase 4.

Request:

```json
{
  "originalUrl": "https://example.com/some/long/path",
  "expiresAt": "2026-12-31T23:59:59Z"
}
```

Response `201 Created`:

```json
{
  "shortCode": "aB92kLm",
  "shortUrl": "https://short.example/aB92kLm",
  "originalUrl": "https://example.com/some/long/path",
  "createdAt": "2026-05-27T12:00:00Z",
  "expiresAt": "2026-12-31T23:59:59Z"
}
```

`GET /{shortCode}`

Behavior:

- `302 Found` with `Location: originalUrl` when the code exists and is not expired.
- `404 Not Found` when the code does not exist.
- `410 Gone` when the code is expired.
- Logs a click event for successful redirects.

`GET /api/v1/urls/{shortCode}`

Response `200 OK`:

```json
{
  "shortCode": "aB92kLm",
  "originalUrl": "https://example.com/some/long/path",
  "createdAt": "2026-05-27T12:00:00Z",
  "expiresAt": null,
  "ownerEmail": "user@example.com"
}
```

`GET /api/v1/urls/me`

Authorization: Bearer token required.

Response `200 OK`:

```json
[
  {
    "shortCode": "aB92kLm",
    "originalUrl": "https://example.com/some/long/path",
    "createdAt": "2026-05-27T12:00:00Z",
    "expiresAt": null
  }
]
```

`DELETE /api/v1/urls/{shortCode}`

Authorization: Bearer token required. Only the owner can delete.

Response:

- `204 No Content` when deleted.
- `403 Forbidden` when the authenticated user does not own the URL.
- `404 Not Found` when no URL exists.

### Analytics

`GET /api/v1/urls/{shortCode}/analytics`

Authorization: Bearer token required. Only the owner can view analytics.

Response `200 OK`:

```json
{
  "shortCode": "aB92kLm",
  "totalClicks": 42,
  "clicksByDay": [
    {
      "date": "2026-05-27",
      "clicks": 12
    }
  ],
  "topReferrers": [
    {
      "referrer": "https://news.ycombinator.com",
      "clicks": 7
    }
  ],
  "countries": [
    {
      "country": "US",
      "clicks": 30
    }
  ],
  "devices": [
    {
      "device": "Desktop",
      "clicks": 25
    }
  ],
  "browsers": [
    {
      "browser": "Chrome",
      "clicks": 18
    }
  ]
}
```

## Database Schema

Table: `users`

| Column | Type | Notes |
| --- | --- | --- |
| `id` | UUID | Primary key |
| `email` | VARCHAR(320) | Unique, indexed, lowercase canonical form |
| `hashed_password` | VARCHAR(255) | BCrypt hash |
| `created_at` | TIMESTAMPTZ | Not null |
| `updated_at` | TIMESTAMPTZ | Not null |

Table: `short_urls`

| Column | Type | Notes |
| --- | --- | --- |
| `id` | UUID | Primary key |
| `short_code` | VARCHAR(16) | Unique, indexed |
| `original_url` | TEXT | Not null |
| `user_id` | UUID | Foreign key to `users.id`, nullable until auth is mandatory |
| `created_at` | TIMESTAMPTZ | Not null |
| `updated_at` | TIMESTAMPTZ | Not null |
| `expires_at` | TIMESTAMPTZ | Nullable |
| `deleted_at` | TIMESTAMPTZ | Nullable soft-delete marker |

Table: `clicks`

| Column | Type | Notes |
| --- | --- | --- |
| `id` | UUID | Primary key |
| `url_id` | UUID | Foreign key to `short_urls.id` |
| `clicked_at` | TIMESTAMPTZ | Not null, indexed |
| `ip_address` | VARCHAR(45) | Store IPv4 or IPv6 client IP when available |
| `user_agent` | TEXT | Raw user-agent |
| `referrer` | TEXT | Raw referrer header |
| `country` | VARCHAR(2) | ISO country code when available |
| `device` | VARCHAR(64) | Parsed device class |
| `browser` | VARCHAR(64) | Parsed browser |

Important indexes:

- Unique index on `users.email`.
- Unique index on `short_urls.short_code`.
- Index on `short_urls.user_id`.
- Composite index on `clicks.url_id, clicks.clicked_at`.
- Index on `clicks.url_id, country`.
- Index on `clicks.url_id, referrer`.

## Short-Code Generation

The default algorithm will use secure random base62 codes:

- Alphabet: `0-9A-Za-z`.
- Initial code length: 7 characters.
- Collision handling: insert under a unique constraint; retry with a new code on collision.
- Retry limit: bounded, then fail with a server error and alert-worthy log.

Why this choice:

- Short codes are compact.
- Codes are not sequential, so total URL volume is not obvious.
- The database unique constraint is the source of truth.
- The implementation is easy to test with deterministic random injection.

Custom slugs can be added as a stretch goal with stricter validation and reserved-word checks.

## Authentication

Authentication uses Spring Security with JWT bearer tokens:

- Passwords hashed with BCrypt.
- `POST /api/v1/auth/login` returns an HMAC-signed JWT access token.
- JWT subject stores the user id.
- JWT claims include email and expiration.
- Protected endpoints use Spring Security's filter chain and method-level authorization where useful.
- Refresh tokens are intentionally out of scope for the first version.

## Error Shape

API errors should use a consistent JSON shape:

```json
{
  "timestamp": "2026-05-27T12:00:00Z",
  "status": 404,
  "error": "Not Found",
  "message": "Short URL was not found",
  "path": "/abc123"
}
```

Spring Boot's default error handling can be used initially, then replaced with `@ControllerAdvice` when domain errors arrive.

## Testing Strategy

- Unit tests for base62 generation, validators, and analytics aggregation helpers.
- Web tests with MockMvc for controller behavior and status codes.
- Integration tests with Testcontainers PostgreSQL for repositories and migrations.
- Security tests for JWT verification and owner-only permissions.
- Coverage reporting through JaCoCo with an 80% line and instruction coverage gate.

## Performance

- Redirect target lookups are cached in Redis as `url:redirect:{shortCode}` with a 10-minute TTL.
- Cached redirect targets include the URL id, original URL, and expiration timestamp.
- Successful redirects still write click analytics to PostgreSQL.
- URL deletion evicts the redirect cache entry.
- `POST /api/v1/urls` is rate limited to 10 requests per minute per client IP by default.
- Redis failures fall back to in-memory rate limiting and database redirect lookup so local development can still run without Redis.
- OpenAPI documentation is exposed at `/swagger-ui/index.html` and `/v3/api-docs`.

## Deployment Shape

Local:

- Spring Boot app on port `8080`.
- PostgreSQL through Docker Compose.
- Redis through Docker Compose for redirect caching and rate limiting.

Production:

- Multi-stage Docker image.
- Non-root runtime user.
- Environment variables for database URL, JWT secret, allowed origins, and Redis.
- Deploy to Railway, Render, or Fly.io.
- GitHub Actions runs tests on PRs and builds the image on `main`.
