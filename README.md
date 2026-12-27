# ApplyForOnce

Backend for managing a job search: log in, save jobs, and follow each application from saved to offer.

**Stack:** Java, Spring Boot 4, Spring Security (JWT), Spring Data JPA, PostgreSQL, Flyway, Testcontainers, Docker, GitHub Actions

## Status

| Part | State |
| --- | --- |
| `auth-service`: register, login, JWT | Working |
| `tracker-service`: job applications, status rules, history | Working |
| AI job matching | Next |
| Job discovery, Gmail and other integrations | Planned, see [architecture.md](architecture.md) |

## Run it

You need Docker.

1. Copy `.env.example` to `.env` and fill in both values.
2. Run `docker compose up --build`.

`auth-service` listens on port 8081 and `tracker-service` on port 8082.

To run the tests, go into a service folder and run `mvn verify` with JDK 21. The tests start their own PostgreSQL in Docker.

## API

Log in first, then send `Authorization: Bearer <accessToken>` with every tracker request.

| Method | Path | What it does |
| --- | --- | --- |
| POST | `:8081/api/v1/auth/register` | Create a user |
| POST | `:8081/api/v1/auth/login` | Get a token, valid for 15 minutes |
| GET | `:8081/api/v1/auth/me` | The logged-in user |
| POST | `:8082/api/v1/applications` | Save a job |
| GET | `:8082/api/v1/applications?status=&page=&size=` | List my applications |
| GET, PUT, DELETE | `:8082/api/v1/applications/{id}` | Read with history, edit, delete |
| PATCH | `:8082/api/v1/applications/{id}/status` | Move to the next stage |

## Design decisions

1. **The tracker checks tokens itself.** It verifies the signature with the shared secret, so it does not call `auth-service` on each request and keeps working if that service is down. The cost is that a token cannot be cancelled before it expires, so tokens last only 15 minutes.
2. **Status rules live in one enum.** `SAVED` can become `APPLIED`, but not `OFFER`. Every change is also written to a history table.
3. **Optimistic locking on updates.** Two edits of the same application at once are rare, so nothing waits. The second one gets a 409 instead of silently overwriting the first.
4. **Each service has its own database.** The tracker stores only the user's id from the token.
