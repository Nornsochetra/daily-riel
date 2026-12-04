# Daily Riel web frontend

Run commands from `frontend/` using Node.js 22.12 or newer.

```sh
npm ci
npm run dev
```

Open http://localhost:3000. The local defaults work with the Spring Boot API at http://localhost:8080/api/v1. Sign in with an existing backend account. See the [backend setup guide](../backend/CLAUDE.md) for PostgreSQL, keys and account provisioning. The financial tracker currently runs in the [standalone prototype](../prototype/index.html).

After signing in, use **Account setup** on the dashboard to enter the manual exchange rate and review paydays, salary and categories. Saved accounts show a summary with **Edit settings**. Apply backend migration V2 before using this feature.

Open **Income** in the navigation after completing account setup. The page loads a calendar month, records USD or KHR income, and supports editing, deletion and Undo. **Salary** records the configured amount for today in Cambodia. Apply backend migration V3 before using Income.

Open **Expenses** to see spending today and by month, search notes, filter by category, or tap a favourite. **Manage favourites** lets you change shortcut amounts, categories and order. Existing expenses keep the amount, date and rate recorded at the time of entry. Apply backend migration V4 before using Expenses.

The dashboard shows today’s allowance in USD, an approximate riel amount at the current exchange rate, monthly totals, and the pay-period chart. Use **Set starting money** to record cash on hand or tap a favourite to record an expense with Undo. Income and expense forms show how the draft changes today’s remaining allowance.

Use **Dashboard → Import backup** to upload a Moto Money JSON export (up to 16 MiB). Review the counts, settings, and historical totals before choosing **Replace account data**. The account retains its latest confirmed original file for download. Apply backend migrations through V6 for budget support, including previously imported files.

## Configuration and builds

Copy `.env.local.example` to `.env.local` for local overrides. Set `NEXT_PUBLIC_API_URL` to the browser-accessible API prefix, `NEXT_PUBLIC_BASE_PATH` to an empty string or a deployment path such as `/daily-riel`, and `NEXT_PUBLIC_APP_NAME` to the display name. These values are public and embedded at build time. Include the web origin in the backend’s `CORS_ALLOWED_ORIGINS`.

| Command                                    | Purpose                                                       |
| ------------------------------------------ | ------------------------------------------------------------- |
| `npm run lint`                             | Check ESLint rules                                            |
| `npm run typecheck`                        | Generate Next route types and check strict TypeScript         |
| `npm run format`                           | Format source and Tailwind class lists                        |
| `npm run build`                            | Build the standalone server and copy public and static assets |
| `npm run build:uat` / `npm run build:prod` | Build with a local `.env.uat` / `.env.prod` file              |
| `npm start`                                | Run the built server, default port 3000                       |

Deploy the contents of `.next/standalone/` and run `node server.js` within that directory. Next links and router navigation handle the configured base path. Use `withBasePath()` for public assets and raw browser redirects.

## Structure

The [frontend blueprint](../docs/frontend/frontend-structure.md) defines the directory conventions. Keep route files thin. Add feature components under `src/components/<area>/`, backend DTOs under `src/types/`, query keys in `src/lib/queryKeys.ts`, and requests and TanStack Query hooks together in `src/services/<area>Service.ts`. Add navigation in `src/config/navigation.ts` and strings in both English and Khmer in `src/i18n/messages.ts`. Format business dates with `src/lib/appTime.ts` in `Asia/Phnom_Penh`.

The root layout mounts locale, query, auth and toast providers in that order. Public sign-in lives in `(auth)`; `(app)` guards the dashboard and `(admin)` supplies the role guard for future admin routes. The backend issues the role in the access token and enforces authorization. The dashboard loads account details from `GET /auth/me`.

The shared Axios client attaches bearer tokens and coordinates token rotation. Access and refresh tokens are stored together under `daily-riel.auth` in browser local storage. Scripts on this origin can read that storage. Signing out calls the backend and clears the local session even if the API is unavailable.
