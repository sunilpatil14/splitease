# SplitEase Backend (Phase 1: Auth)

Spring Boot 3 + Java 21 + PostgreSQL + Flyway + JWT auth.

## What's working right now
- `POST /api/auth/register` — create account, returns access + refresh tokens
- `POST /api/auth/login` — returns access + refresh tokens
- `POST /api/auth/refresh` — exchange a valid refresh token for a new pair
- `GET /api/users/me` — protected route, requires `Authorization: Bearer <accessToken>`

## Setup on your machine

### 1. Create the database
Open psql or pgAdmin and run:
```sql
CREATE DATABASE splitease;
```
(Username/password default to `postgres`/`postgres` in `application.yml` — change them there
to match your local Postgres install.)

### 2. Open in IntelliJ
- File -> Open -> select this folder (`splitease-backend`)
- IntelliJ will detect the `pom.xml` and prompt to load it as a Maven project — click yes
- Let it download dependencies (needs internet, first time only)
- Make sure Project SDK is set to a JDK that supports source level 21 (your installed JDK 22 works fine)

### 3. Run it
- Run `BackendApplication.java` (right-click -> Run)
- On startup, Flyway will automatically create the `users` table
- Server starts on `http://localhost:8080`

### 4. Test it (use Postman, Insomnia, or curl)

Register:
```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"fullName":"Test User","email":"test@example.com","password":"password123"}'
```

Login:
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"test@example.com","password":"password123"}'
```

Call the protected route (replace `<TOKEN>` with the `accessToken` from the login response):
```bash
curl http://localhost:8080/api/users/me \
  -H "Authorization: Bearer <TOKEN>"
```

## Project structure
```
entity/      -> JPA entities (User)
repository/  -> Spring Data JPA repositories
security/    -> JwtService, JwtAuthFilter, UserDetailsService
config/      -> SecurityConfig (CORS, filter chain, auth provider)
dto/         -> request/response records
service/     -> business logic (AuthService)
controller/  -> REST endpoints
exception/   -> global error handling
db/migration/-> Flyway SQL migrations (versioned schema)
```

## Design notes worth remembering for interviews
- Passwords are hashed with BCrypt, never stored in plain text.
- Access tokens are short-lived (15 min); refresh tokens are long-lived (7 days) — this limits
  the damage window if an access token leaks.
- The JWT filter checks the `type` claim so a refresh token can never be used to authenticate
  a normal API call — only `/api/auth/refresh` accepts it.
- Schema is managed by Flyway migrations, not Hibernate auto-DDL — this is how real production
  systems version their database schema.

## Next: Phase 2
Group / Expense / ExpenseSplit entities + CRUD APIs.
