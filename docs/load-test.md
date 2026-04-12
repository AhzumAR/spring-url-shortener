# Load Test Notes

Local smoke test run on May 28, 2026 against the redirect endpoint with PostgreSQL and Redis running through Docker Compose.

## Setup

```bash
docker compose up -d postgres redis
./mvnw spring-boot:run
```

A short URL was created through the authenticated API, then the redirect path was tested with ApacheBench:

```bash
ab -n 300 -c 20 http://127.0.0.1:8080/{shortCode}
```

## Result

- Complete requests: 300
- Failed requests: 0
- Non-2xx responses: 300, expected because redirects return `302`
- Requests per second: 1,259.11
- Mean time per request: 15.884 ms
- p95 latency: 22 ms
- p99 latency: 26 ms
- Longest request: 31 ms

Redis contained the redirect cache entry after the run:

```bash
docker compose exec -T redis redis-cli keys 'url:redirect:*'
```

This is a small local measurement, not a formal benchmark. A deployment benchmark should run from a separate machine against the public URL.
