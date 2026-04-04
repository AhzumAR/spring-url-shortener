# Deployment Guide

This service is ready to deploy as a Dockerized Spring Boot API with PostgreSQL.

## Required Environment Variables

Set these in the deployment platform:

```bash
SPRING_DATASOURCE_URL=jdbc:postgresql://<host>:5432/<database>
SPRING_DATASOURCE_USERNAME=<database-user>
SPRING_DATASOURCE_PASSWORD=<database-password>
JWT_SECRET=<at-least-32-random-bytes>
PORT=8080
```

For Docker Compose, copy `.env.example` to `.env` and replace `JWT_SECRET` before starting the stack.

## Health Checks

Use these endpoints for platform health checks:

- `/health` confirms the process is serving HTTP.
- `/ready` confirms the app can query PostgreSQL.
- `/actuator/health/liveness` and `/actuator/health/readiness` are also enabled for Spring Boot platforms.

## Railway

1. Create a new project and add a PostgreSQL database.
2. Add the environment variables above using Railway's generated Postgres values.
3. Deploy from GitHub using the repository Dockerfile.
4. Set the service health check path to `/ready`.

## Render

1. Create a PostgreSQL instance.
2. Create a Web Service from this repository.
3. Choose Docker as the runtime.
4. Add the environment variables above.
5. Set the health check path to `/ready`.

## Fly.io

1. Create a Fly app and provision Postgres.
2. Set secrets with `fly secrets set`.
3. Deploy with `fly deploy`.
4. Configure checks to call `/ready`.

## CI

GitHub Actions runs `./mvnw verify` for pull requests and pushes to `main`. Pushes to `main` also build the Docker image to catch packaging regressions before deployment.
