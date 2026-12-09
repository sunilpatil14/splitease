# SplitEase Frontend (Phase 4)

React + Vite + TypeScript. Talks to the Spring Boot backend via JWT auth, with automatic
access-token refresh on 401s.

## Setup

### 1. Install Node dependencies
```bash
cd frontend
npm install
```

### 2. Configure the API URL
Copy `.env.example` to `.env.local` (not `.env` — Vite and git both treat `.env.local` as the
"your machine only" file by convention):
```bash
cp .env.example .env.local
```
The default (`http://localhost:8080`) already matches your backend's default port, so you
usually don't need to change anything.

**Important — add this to your root `.gitignore`** if it isn't already covered (check the
`frontend/*.local` line that should already be there from Phase 1):
```
frontend/.env.local
```

### 3. Make sure the backend is running first
This frontend expects `BackendApplication.java` to already be running on port 8080 (same as
every curl test you've done so far).

### 4. Run the dev server
```bash
npm run dev
```
Open the URL it prints (usually `http://localhost:5173`).

## What's implemented
- **Login / Register** pages, with the access + refresh tokens stored and auto-attached to
  every API call
- **Automatic token refresh**: if an access token expires mid-session, the app silently uses
  the refresh token to get a new one and retries the request — you're never randomly logged out
  just because 15 minutes passed
- **Groups list** — view your groups, create a new one
- **Group detail page**:
  - Members panel — add by email, remove (admin only, respects the backend's balance-check rule)
  - Add Expense form — all 4 split types (EQUAL / EXACT / PERCENTAGE / SHARES), dynamic inputs
    appear only when needed
  - Expenses list — paginated, shows each split, edit (opens a modal, pre-filled) and delete buttons
  - Balances panel — net balance per member, color-coded (green = owed, red = owes)
  - Settlements panel — the simplified who-pays-whom plan from the backend's settlement algorithm

## Design notes worth remembering for interviews
- Token refresh uses an interceptor pattern with a single in-flight refresh guard: if 3 requests
  all get a 401 at once, only ONE refresh call fires, and the other 2 wait for it and retry
  afterward — rather than firing 3 competing refresh calls.
- API error messages are extracted through one shared `getErrorMessage()` helper that understands
  the backend's actual error shape (`{ error, fieldErrors, ... }`), so every form shows consistent,
  real validation messages instead of a generic "request failed."
- TanStack Query handles all server-state caching/invalidation — e.g. adding an expense
  automatically invalidates and refetches the balances and settlements, so the UI never shows
  stale numbers after an action.
- Split inputs in `ExpenseForm` only render for split types that need them (EQUAL needs
  nothing from the user) — avoids showing irrelevant/confusing fields.
- `ExpenseForm` is one shared component for both creating and editing an expense (an
  `existingExpense` prop switches its mode) — avoids maintaining two near-identical forms that
  would drift out of sync over time.

## Known simplifications (intentional, for scope)
- No toast/notification system — errors show inline per-form instead.
