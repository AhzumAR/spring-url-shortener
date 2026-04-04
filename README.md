# URL Shortener with Analytics

Production-minded URL shortener built with Java 21, Spring Boot, Maven, PostgreSQL, JWT authentication, analytics, Docker, and JUnit.

## Current Phase

Phase 7 is complete:

- Authenticated URL creation, redirects, owner controls, and analytics.
- PostgreSQL persistence with Flyway migrations.
- JUnit integration tests backed by Testcontainers PostgreSQL.
- JaCoCo coverage reporting with an 80% line and instruction coverage gate.
- Docker deployment, health/readiness checks, CI Docker build, and request logging.

## Run Locally

Start PostgreSQL first:

```bash
docker compose up -d postgres
```

Then run the app:

```bash
./mvnw spring-boot:run
```

Then open:

- Frontend: `http://localhost:8080`
- API health: `http://localhost:8080/api/v1/health`
- Platform health: `http://localhost:8080/health`
- Readiness: `http://localhost:8080/ready`
- Actuator health: `http://localhost:8080/actuator/health`

## Test

```bash
./mvnw verify
```

Coverage report:

```bash
open target/site/jacoco/index.html
```

The Maven `verify` lifecycle enforces at least 80% line and instruction coverage.

## Docker

```bash
cp .env.example .env
docker compose up --build
```

The app is exposed on `http://localhost:8080`. PostgreSQL is included, and Compose passes the database and JWT settings from `.env`.

## Deployment

See `DEPLOYMENT.md` for Railway, Render, and Fly.io deployment notes. A live public URL can be added here after choosing the hosting platform.

## Architecture

```mermaid
flowchart LR
    Browser["HTML/CSS/JS frontend"] --> API["Spring Boot REST API"]
    API --> DB["PostgreSQL"]
    API --> Redis["Redis cache and rate limiter"]
    API --> JWT["Spring Security JWT"]
    API --> Analytics["Analytics queries"]
```

Redis is planned for Phase 8.

## API Examples

Register and log in:

```bash
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"email":"user@example.com","password":"password123"}'

curl -X POST http://localhost:8080/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"user@example.com","password":"password123"}'
```

Create a short URL:

```bash
curl -X POST http://localhost:8080/api/v1/urls \
  -H 'Authorization: Bearer {token}' \
  -H 'Content-Type: application/json' \
  -d '{"originalUrl":"https://example.com/long/path"}'
```

Resolve URL metadata:

```bash
curl http://localhost:8080/api/v1/urls/{shortCode}
```

Follow a redirect:

```bash
curl -i http://localhost:8080/{shortCode}
```

View analytics for an owned URL:

```bash
curl http://localhost:8080/api/v1/urls/{shortCode}/analytics \
  -H 'Authorization: Bearer {token}'
```

## Roadmap

See `PROJECT_PLAN.md` for the full phase plan and `DESIGN.md` for endpoint, schema, auth, and algorithm decisions.
