# SplitEase

A group expense-splitting app (like Splitwise) built to demonstrate a real full-stack skill
set, not just CRUD: secure JWT authentication, a properly modeled relational schema,
enforced business rules, and a graph-based algorithm that simplifies group debts down to
the minimum number of payments needed to settle everyone up.

**Live demo:** [https://splitease-xxxx.vercel.app](https://splitease-xxxx.vercel.app) *(replace with your real Vercel URL)*
**Backend API:** [https://splitease-backend-xxxx.onrender.com](https://splitease-backend-xxxx.onrender.com) *(replace with your real Render URL)*

> Free-tier hosting note: the backend spins down after 15 minutes of inactivity, so the
> first request after a while takes ~30-50 seconds to wake up. Totally normal — just give
> it a moment on first load.

## Why this project

Most portfolio projects are CRUD with no real logic behind them. This one needed an actual
algorithm: given a group where money has flowed in complicated, overlapping ways (A paid
for dinner, B paid for the cab, everyone owes everyone a bit), **what's the smallest number
of payments that settles the whole group?** That's a genuine graph/greedy-algorithm problem,
not just a database query — and it sits on top of a backend with real-world concerns most
tutorials skip: permission rules, a classic Hibernate lazy-loading bug I had to debug and fix,
a race condition in a collection update, and CI that actually proves the thing builds and
passes its tests before anything merges.

## Features

- **Auth**: JWT access + refresh tokens, BCrypt password hashing, Spring Security
- **Groups**: create, invite members by email, remove members (admin-only, blocked if the
  member has an outstanding balance — you can't silently erase a debt)
- **Expenses**: 4 split types — equal, exact amounts, percentage, and shares — all computed
  with `BigDecimal` (never floating point) so splits always add up to the exact total, down
  to the paisa
- **Edit/delete expenses**: restricted to whoever paid, or a group admin
- **Balance engine**: each member's net balance (paid minus owed) across the whole group
- **Settlement algorithm**: a greedy max-heap approach that collapses a group's tangled debts
  into the minimum set of direct payments
- **Email notifications**: async email when someone's added to a group (Mailtrap in dev)
- **Full test suite**: unit tests for the settlement algorithm, split-calculation math, and
  permission rules — run automatically in CI on every pull request
- **CI/CD**: GitHub Actions builds and tests the backend (against a real throwaway Postgres
  container), builds the frontend, and builds the Docker image — all three have to pass
  before anything can merge into `dev`, which is branch-protected

## Tech stack

| | |
|---|---|
| **Backend** | Java 21, Spring Boot 3, Spring Security, Spring Data JPA, PostgreSQL, Flyway, JUnit + Mockito |
| **Frontend** | React, Vite, TypeScript, TanStack Query, Tailwind CSS |
| **Infra** | Docker (multi-stage build), GitHub Actions CI, Render (backend), Vercel (frontend), Neon (Postgres) |

## Architecture

```
+-------------+      JWT (access + refresh)      +------------------+
|   React     | --------------------------------> |   Spring Boot    |
|  (Vite, TS) | <-------------------------------- |   REST API       |
+-------------+         JSON over HTTPS            +--------+---------+
                                                             |
                                                   +---------v--------+
                                                   |   PostgreSQL     |
                                                   | (Flyway-managed) |
                                                   +------------------+
```

```
backend/    Spring Boot REST API — see backend/README.md for full setup + endpoint docs
frontend/   React + Vite client — see frontend/README.md for setup
render.yaml               Render deployment blueprint for the backend
DEPLOYMENT.md             Full deploy guide: Neon -> Render -> Vercel
.github/workflows/ci.yml  CI: backend tests, frontend build, Docker image build
```

## The settlement algorithm, briefly

1. Compute each member's net balance: `totalPaid - totalOwed`.
2. Split members into creditors (net > 0) and debtors (net < 0), each in a max-heap.
3. Repeatedly match the biggest creditor with the biggest debtor, settle the smaller of the
   two amounts as one transaction, and push back whichever side has a remainder.
4. Stop when one heap is empty.

This is a greedy heuristic, not a formally proven minimum — finding the mathematically
optimal number of transactions for an arbitrary debt graph is NP-hard. This approach is
what real expense-splitting apps use in practice: O(n log n), and in virtually all
real-world cases it matches (or comes very close to) the true minimum. Covered by
`BalanceServiceTest` in the backend.

## Running it locally

See `backend/README.md` and `frontend/README.md` for full setup — short version:

1. Create a local `splitease` PostgreSQL database
2. `cd backend && ./mvnw spring-boot:run` (or run `BackendApplication` from your IDE)
3. `cd frontend && npm install && npm run dev`
4. Open `http://localhost:5173`

## Status

- [x] Backend: auth, groups, expenses (4 split types), balance engine, settlement algorithm
- [x] Permission rules: expense edit/delete restricted, member removal balance-checked
- [x] Tests: JWT, settlement algorithm, split calculations, permission rules
- [x] Docker (multi-stage build, verified in CI)
- [x] Email notifications (async, Mailtrap)
- [x] Frontend: full React/Vite UI — auth, groups, expenses (add/edit/delete), balances, settlements
- [x] Deployed: Neon + Render + Vercel
