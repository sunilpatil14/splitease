# SplitEase

A group expense-splitting app (like Splitwise) built to demonstrate a real full-stack
skill set: JWT auth, relational data modeling, and a graph-based debt-simplification
algorithm to minimize the number of transactions needed to settle a group's balances.

## Stack
- **Backend:** Java 21, Spring Boot 3, Spring Security (JWT), Spring Data JPA, PostgreSQL, Flyway
- **Frontend:** React, Vite, TypeScript, TanStack Query, Tailwind CSS

## Status
- [x] Phase 1 — Backend auth (register / login / refresh, JWT, protected routes)
- [ ] Phase 2 — Groups & Expenses domain model + CRUD APIs
- [ ] Phase 3 — Balance engine + debt-simplification settlement algorithm
- [ ] Phase 4 — React/Vite frontend: auth + groups
- [ ] Phase 5 — Expenses UI + dashboard
- [ ] Phase 6 — Notifications, file uploads, tests, Docker, CI

## Structure
```
backend/    -> Spring Boot REST API (see backend/README.md for setup)
frontend/   -> React + Vite client (coming in Phase 4)
```

## Why this project
Most portfolio projects are CRUD with no real logic. The settlement feature here needs
an actual algorithm (minimizing transactions via a greedy max-heap of debtors/creditors)
on top of a properly modeled relational schema and secure auth — closer to what a real
production feature looks like.
