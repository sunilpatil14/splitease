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

## Phase 2: Groups & Expenses (new in this update)

New endpoints (all require `Authorization: Bearer <accessToken>`):
- `POST /api/groups` — create a group (you become ADMIN automatically)
- `GET /api/groups` — list groups you belong to
- `GET /api/groups/{groupId}` — get one group + its members
- `POST /api/groups/{groupId}/members` — add a member by email (must already have an account)
- `POST /api/groups/{groupId}/expenses` — add an expense with a split
- `GET /api/groups/{groupId}/expenses?page=0&size=20` — paginated expense list

### Split types explained
When creating an expense, `splitType` is one of:
- `EQUAL` — divides evenly across all group members; leftover paise go to the first members so the total always matches exactly
- `EXACT` — you specify each member's exact share in `splits`; they must sum to the total amount
- `PERCENTAGE` — you specify each member's percentage in `splits` (values out of 100); last entry absorbs rounding
- `SHARES` — you specify relative shares (e.g. 2 shares vs 1 share); last entry absorbs rounding

### Try it end to end (after registering/logging in as before)

Create a group:
```bash
curl -X POST http://localhost:8080/api/groups \
  -H "Authorization: Bearer <TOKEN>" -H "Content-Type: application/json" \
  -d '{"name":"Goa Trip","description":"March trip"}'
```

Add a second user (register them first via `/api/auth/register`), then add them to the group:
```bash
curl -X POST http://localhost:8080/api/groups/1/members \
  -H "Authorization: Bearer <TOKEN>" -H "Content-Type: application/json" \
  -d '{"email":"friend@example.com"}'
```

Add an expense, split equally:
```bash
curl -X POST http://localhost:8080/api/groups/1/expenses \
  -H "Authorization: Bearer <TOKEN>" -H "Content-Type: application/json" \
  -d '{"description":"Dinner","amount":1000,"category":"FOOD","splitType":"EQUAL"}'
```

Add an expense, split by exact amounts (replace user ids with real ones from the group response):
```bash
curl -X POST http://localhost:8080/api/groups/1/expenses \
  -H "Authorization: Bearer <TOKEN>" -H "Content-Type: application/json" \
  -d '{"description":"Cab","amount":500,"splitType":"EXACT","splits":[{"userId":1,"value":200},{"userId":2,"value":300}]}'
```

List expenses:
```bash
curl "http://localhost:8080/api/groups/1/expenses?page=0&size=20" -H "Authorization: Bearer <TOKEN>"
```

### Design notes worth remembering for interviews
- Only group members can view or add expenses to a group — enforced server-side in `GroupService.assertIsMember`, not just hidden in the UI.
- Split math uses `BigDecimal` throughout (never `double`) to avoid floating-point rounding errors with money — a classic interview topic.
- Each split-type calculation handles its own rounding remainder so shares always sum to exactly the total amount, down to the paisa.
- Schema changes are additive Flyway migrations (`V2__...`) — nothing destructive, matching how you'd evolve a real production database.

## Next: Phase 3
The balance engine (net balance per member) and the debt-simplification settlement algorithm — the centerpiece of this project.
