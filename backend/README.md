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

## Phase 3: Balance Engine + Settlement Algorithm (new in this update)

New endpoints (require `Authorization: Bearer <accessToken>`, must be a group member):
- `GET /api/groups/{groupId}/balances` — each member's total paid, total owed, and net balance
- `GET /api/groups/{groupId}/settlements` — the simplified list of who-pays-whom to settle the group

### Try it

```bash
curl http://localhost:8080/api/groups/1/balances -H "Authorization: Bearer <TOKEN>"
curl http://localhost:8080/api/groups/1/settlements -H "Authorization: Bearer <TOKEN>"
```

With the 3 expenses from Phase 2 testing (Dinner ₹1000 EQUAL, Cab ₹500 EXACT 200/300, Groceries ₹1200
PERCENTAGE 840/360 — all paid by user 2), user 2 should show a large positive net balance (they fronted
most of the money), and user 3 should show a matching negative balance. The settlements endpoint should
then suggest exactly one transaction: user 3 pays user 2 the net difference.

### How the settlement algorithm works
1. Compute each member's net balance: `totalPaid - totalOwed`.
2. Split members into creditors (net > 0, owed money) and debtors (net < 0, owe money), each in a max-heap.
3. Repeatedly pop the biggest creditor and biggest debtor, settle the smaller of the two amounts between
   them as one transaction, and push back whichever side has a remainder.
4. Stop when one heap is empty — everyone left in the other heap is already at zero.

This is a **greedy heuristic**, not a provably mathematically-optimal solution — finding the true minimum
number of transactions for an arbitrary debt graph is NP-hard. This greedy approach is what real
expense-splitting apps use in practice: it runs in O(n log n), and in virtually all real-world cases
produces the same result as (or very close to) the true minimum.

### Design notes worth remembering for interviews
- `BalanceServiceTest` unit-tests the algorithm directly with mocked repositories — no real database needed
  to verify the math, which is why it's fast and runs in CI on every PR.
- Net balances across a group should always sum to exactly zero — one of the tests asserts this invariant,
  which is a good sanity check for this kind of ledger logic in general.
- Both endpoints are read-only (`@Transactional(readOnly = true)`), matching the lazy-loading fix from Phase 2.

## Extra backend depth: edit/delete expenses, remove members

New endpoints (require `Authorization: Bearer <accessToken>`):
- `PUT /api/groups/{groupId}/expenses/{expenseId}` — edit an expense (same body shape as create; splits are fully recalculated)
- `DELETE /api/groups/{groupId}/expenses/{expenseId}` — delete an expense (204 No Content)
- `DELETE /api/groups/{groupId}/members/{userId}` — remove a member from a group

### Permission rules (this is the part worth understanding, not just using)
- **Editing/deleting an expense**: only the person who originally paid for it, or a group **ADMIN**, can do this.
  Anyone else gets a 403.
- **Removing a member**: only a group **ADMIN** can do this, and only two further conditions:
  - The group's original creator can never be removed (someone has to stay accountable for the group).
  - **A member with any non-zero net balance cannot be removed** — otherwise you'd silently erase a debt
    someone owes (or is owed). They need to be settled up first. Trying anyway returns a 409 with the
    exact outstanding amount in the error message.

### Try it

Edit an expense (change the Cab expense from Phase 2 testing to a different amount/split):
```bash
curl -X PUT http://localhost:8080/api/groups/1/expenses/2 \
  -H "Authorization: Bearer <TOKEN>" -H "Content-Type: application/json" \
  -d '{"description":"Cab (updated)","amount":600,"splitType":"EXACT","splits":[{"userId":2,"value":300},{"userId":3,"value":300}]}'
```

Delete an expense:
```bash
curl -X DELETE http://localhost:8080/api/groups/1/expenses/2 -H "Authorization: Bearer <TOKEN>"
```

Try removing a member who still owes money (should fail with 409):
```bash
curl -X DELETE http://localhost:8080/api/groups/1/members/3 -H "Authorization: Bearer <TOKEN>"
```

### Design notes worth remembering for interviews
- Editing an expense fully replaces its splits rather than trying to patch individual rows — relying on
  `orphanRemoval = true` on `Expense.splits` to clean up the old ones. This keeps the split-calculation
  logic identical between create and update instead of duplicating it with edge cases.
- The "can't remove a member with a balance" rule is intentionally **not** something that could be
  bypassed from the frontend — it's enforced in the service layer, so even a direct API call can't skip it.
- `GroupService.toResponse()` now queries group membership fresh from the repository on every call instead
  of trusting the entity's in-memory collection — a small but deliberate choice to avoid subtle stale-state
  bugs after an add/remove happens earlier in the same request.

## Tests, Docker, and email notifications (new in this update)

### Tests
Two new test files, both unit tests using Mockito (no real database needed, fast, run in CI):
- `ExpenseServiceTest` — verifies all 4 split calculation modes, including rounding edge cases
  (e.g. ₹100 split 3 ways: does the leftover paisa actually go somewhere, or vanish?)
- `GroupServiceTest` — verifies the member-removal permission rules (non-admins can't remove anyone,
  admins can't remove someone with an outstanding balance, the group creator can never be removed)
  and that adding a member actually triggers the invite email

Run all tests: right-click the `src/test/java` folder in IntelliJ → Run 'All Tests', or `mvn test`.

### Docker
`backend/Dockerfile` is a multi-stage build: one stage compiles the jar with Maven, a second,
much smaller stage runs it on just a JRE. `docker-compose.yml` (at the repo root) wires up the
backend + a real Postgres container together.

**You don't need Docker installed locally for this to count.** The CI workflow's `docker` job builds
this image on every push using GitHub's own runners — if that check is green, the Dockerfile is proven
to work. If you install Docker Desktop later: `docker compose up --build` from the repo root.

### Email notifications (Mailtrap)
When someone is added to a group, they get an email (async — doesn't slow down the API response).

**Setup**: create a free account at mailtrap.io → Email Testing → your inbox → SMTP Settings tab →
copy the username and password. In IntelliJ: Run → Edit Configurations → your BackendApplication
config → Environment Variables → add:
```
MAILTRAP_USERNAME=<paste here>;MAILTRAP_PASSWORD=<paste here>
```
Restart the app, add a member to a group, check the Mailtrap inbox for the email.

If you don't set these, the app still runs fine — `NotificationService` catches and logs any send
failure rather than breaking the request that triggered it.

### Design notes worth remembering for interviews
- Notifications are `@Async` and deliberately fail-soft: a broken SMTP connection should never cause
  "add member to group" to fail for the user.
- The Docker image is multi-stage so the final runtime image carries only a JRE and the compiled jar —
  no Maven, no JDK, no source code.
- Test coverage targets the two riskiest areas of business logic (money-splitting math and permission
  rules) rather than trying to test everything.

## Next: Phase 4
The React/Vite frontend — auth pages, group list/detail, and wiring up to these APIs with TanStack Query.
