# Deploying SplitEase (all free tiers)

Three services, all free: **Neon** (Postgres), **Render** (backend), **Vercel** (frontend).
Do them in this order — each step needs something from the one before it.

## 1. Database — Neon

1. Sign up free at neon.tech → Create a project (any region close to you) → name the
   database `splitease`.
2. On the project dashboard, copy the **connection string** shown (looks like
   `postgresql://user:password@ep-xxxx.region.aws.neon.tech/splitease?sslmode=require`).
3. Split it into three pieces you'll need in step 2:
   - URL: `jdbc:postgresql://ep-xxxx.region.aws.neon.tech/splitease?sslmode=require`
     (same host/db, just with `jdbc:` prefixed and `postgresql://user:password@` removed)
   - Username: the `user` part
   - Password: the `password` part

## 2. Backend — Render

1. Sign up free at render.com, connect your GitHub account, grant it access to the
   `splitease` repo.
2. New → Blueprint → select your repo. Render will detect `render.yaml` at the repo root
   automatically and show the `splitease-backend` service it defines.
3. Before the first deploy finishes, go to the service's **Environment** tab and fill in
   the variables `render.yaml` declared (marked `sync: false`, meaning "you set these manually"):

   | Variable | Value |
   |---|---|
   | `SPRING_DATASOURCE_URL` | the `jdbc:postgresql://...` string from step 1 |
   | `SPRING_DATASOURCE_USERNAME` | from step 1 |
   | `SPRING_DATASOURCE_PASSWORD` | from step 1 |
   | `JWT_SECRET` | a long random string — generate one with `openssl rand -base64 48` |
   | `APP_CORS_ALLOWED_ORIGINS` | leave blank for now, come back after step 3 |
   | `MAILTRAP_USERNAME` / `MAILTRAP_PASSWORD` | same ones from your local Mailtrap setup |

4. Deploy. Render builds `backend/Dockerfile` and gives you a URL like
   `https://splitease-backend-xxxx.onrender.com`. Confirm it's alive:
   ```
   curl https://splitease-backend-xxxx.onrender.com/actuator/health
   ```
   should return `{"status":"UP"}`.

   **Free-tier note**: Render's free web services spin down after 15 minutes of no traffic.
   The first request after that takes ~30-50 seconds to wake back up — this is normal and
   fine for a portfolio project; mention it if an interviewer asks why the first load is slow.

## 3. Frontend — Vercel

1. Sign up free at vercel.com, import the `splitease` repo.
2. When it asks for the project's root directory, set it to `frontend` (not the repo root —
   this is a monorepo).
3. Build settings should auto-detect as Vite (`npm run build`, output `dist`). Leave them.
4. Before deploying, add one environment variable:
   - `VITE_API_BASE_URL` = your Render backend URL from step 2 (no trailing slash)
5. Deploy. Vercel gives you a URL like `https://splitease-xxxx.vercel.app`.

## 4. Close the loop: update CORS

Now that you have your real Vercel URL, go back to Render → your backend service →
Environment → set:
```
APP_CORS_ALLOWED_ORIGINS=https://splitease-xxxx.vercel.app
```
Save — Render redeploys automatically. Without this step, your deployed frontend's requests
will be blocked by CORS even though the backend is reachable (the backend only trusts
`localhost:5173` by default, for local dev).

## 5. Verify end to end

Open your Vercel URL, register a new account, create a group, add an expense, check balances
and settlements — all against your real deployed backend and database.

## What to put on your resume/portfolio
- Live frontend: `https://splitease-xxxx.vercel.app`
- Backend repo (shows the engineering): `https://github.com/sunilpatil14/splitease`

## Design notes worth remembering for interviews
- `render.yaml` is Infrastructure as Code — the deployment config lives in the repo, versioned,
  rather than being manual clicks nobody can reproduce.
- CORS, the JWT secret, and the database credentials are all environment-variable-driven rather
  than hardcoded — the exact same Docker image runs unchanged in local dev, CI, and production;
  only the environment around it differs. This is a core 12-factor-app principle.
- `/actuator/health` only exposes a bare up/down status, not Spring Boot Actuator's full surface
  (which can leak environment variables, bean definitions, etc. if left open) — deliberately
  scoped down for a public deployment.
