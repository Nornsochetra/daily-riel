# Frontend Structure Blueprint (Next.js App Router)

A reusable template for a web frontend, taken from the **WeMeet frontend**
(`C:\PROJECT_HANDLE\wemeet\frontend`). Use it to scaffold a new frontend (e.g. `wecafe-web`)
or to check that an existing one follows the same conventions. It pairs with
[`../backend/backend-structure.md`](../backend/backend-structure.md): the frontend talks to the
backend's `backoffice-api` and relies on its response envelope and JWT auth.

> **Placeholders**
>
> | Placeholder | Meaning | WeMeet value | Example for WeCafe |
> |---|---|---|---|
> | `{app}` | package / display name | `wemeet-frontend` / `WeMeet` | `wecafe-web` / `WeCafe` |
> | `{port}` | local dev port | `3001` | `3000` (the WeCafe backend's default CORS origin) |
> | `{apiUrl}` | backend base URL incl. version | `http://localhost:8082/api/bo/v1` | `http://localhost:8080/api/bo/v1` |
> | `{basePath}` | sub-path behind the reverse proxy | `/wemeet-web` (prod), empty locally | `/wecafe-web` |
> | `{home}` | landing route after login | `/calendar` | e.g. `/orders` |
> | `{area}` / `{Area}` | a business area | `room` / `Room` | `menu` / `Menu` |

---

## 1. Tech stack

| Concern | Choice |
|---|---|
| Framework | Next.js 16, **App Router**, TypeScript (`strict`) |
| UI runtime | React 19 (WeMeet uses 18, but Next 16 deprecates React 18 and Next 17 drops it) |
| Styling | Tailwind CSS 3 (default) + `clsx` + `tailwind-merge` via `cn()` |
| Complex inputs | MUI v9 + Emotion, **only** for date/time pickers (`@mui/x-date-pickers`) |
| Server state | TanStack Query 5 (+ Devtools in dev) |
| Tables | TanStack Table 8 behind a shared `DataTable` |
| HTTP | Axios, one shared instance with auth interceptors |
| Dates | `dayjs` + the app-time helpers in `lib/appTime.ts` (fixed business time zone) |
| Icons | `lucide-react` |
| Toasts | `react-hot-toast` |
| Extras (as needed) | `@dnd-kit` (drag and drop), `motion` (animation), `react-day-picker`, `qrcode.react`, `@radix-ui/react-popover` |
| i18n | Hand-rolled typed message catalogue (no i18n library) |
| Lint / format | ESLint (`eslint-config-next`), Prettier + `prettier-plugin-tailwindcss` |
| Output | `output: "standalone"` Node server, optional `basePath` |

---

## 2. Repository layout

```
{app}/
├── package.json             # scripts: dev (-p {port}), build, build:uat, build:prod, start, lint, format
├── next.config.ts           # output: "standalone", basePath from NEXT_PUBLIC_BASE_PATH
├── tsconfig.json            # strict, "@/*" → "./src/*"
├── tailwind.config.ts       # content: ./src/**, brand colour scale, font stack
├── postcss.config.js        # tailwindcss + autoprefixer
├── eslint.config.mjs        # flat config: eslint-config-next core-web-vitals + typescript
├── .prettierrc              # semi, double quotes, 2 spaces, trailing commas, tailwind plugin
├── .env.local.example       # committed template → copy to .env.local (gitignored)
├── .gitignore               # node_modules, .next, out, .env*.local, .env.uat, .env.prod, *.tsbuildinfo
├── CLAUDE.md                # operational notes for AI/devs
├── public/                  # static assets (flags/, logos, …) — NOT auto-prefixed by basePath
└── src/
    ├── app/                 # routes only (App Router)
    ├── components/
    │   ├── ui/              # domain-free primitives (Button, Modal, DataTable, …)
    │   ├── layout/          # app shell (Navbar, AdminSidebar, AdminTopbar, PageHeader, …)
    │   └── {area}/          # feature components, one folder per business area
    ├── services/            # one file per API area: API functions + TanStack Query hooks
    ├── hooks/               # cross-cutting hooks and React contexts (auth, locale, toast, …)
    ├── providers/           # client providers mounted in the root layout
    ├── lib/                 # api client, auth storage, queryKeys, time, utils
    ├── i18n/                # locales, message catalogue, useT()
    ├── config/              # static app config (navigation menus)
    └── types/               # API types, one file per area + api.ts (envelope)
```

---

## 3. Config files

**`package.json` scripts**
```json
{
  "scripts": {
    "dev": "next dev -p {port}",
    "build": "next build",
    "build:uat": "set -a && . ./.env.uat && set +a && next build",
    "build:prod": "set -a && . ./.env.prod && set +a && next build",
    "start": "next start",
    "lint": "eslint .",
    "typecheck": "tsc --noEmit",
    "format": "prettier --write ."
  }
}
```
`build:uat` / `build:prod` load a per-environment env file **before** `next build`, because
`NEXT_PUBLIC_*` values are baked into the bundle at build time. They use POSIX shell syntax, so
they work in Git Bash, WSL or CI, but not in `cmd.exe`.

**`next.config.ts`**
```ts
import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  output: "standalone",
  // The reverse proxy serves the app under a sub-path in prod. Baked in at build time;
  // leave NEXT_PUBLIC_BASE_PATH empty locally so the app runs at "/".
  basePath: process.env.NEXT_PUBLIC_BASE_PATH || "",
};

export default nextConfig;
```

**`tsconfig.json`**: `strict: true`, `moduleResolution: "bundler"`, `jsx: "react-jsx"`, the
`next` plugin, and the alias **`"@/*": ["./src/*"]`**. Always import with `@/…`, never with
long relative paths.

**`tailwind.config.ts`**: `content: ["./src/**/*.{js,ts,jsx,tsx,mdx}"]`, a full
`primary` 50–900 colour scale (used as `bg-primary-600`, `ring-primary-500`, …), any
domain colour maps, and `fontFamily.sans` set to the same stack as `body` in `globals.css`.

**`.prettierrc`**
```json
{ "semi": true, "singleQuote": false, "tabWidth": 2, "trailingComma": "all",
  "plugins": ["prettier-plugin-tailwindcss"] }
```

**`.env.local.example`**
```dotenv
# Backend base URL, including the /api/bo/v1 prefix
NEXT_PUBLIC_API_URL={apiUrl}
# Sub-path behind the reverse proxy. Empty locally; e.g. {basePath} for prod builds.
NEXT_PUBLIC_BASE_PATH=
# Display name
NEXT_PUBLIC_APP_NAME={App}
```
Everything prefixed `NEXT_PUBLIC_` is **public**: it is inlined into the browser bundle. Never
put secrets there.

---

## 4. `src/app/`: routing

```
src/app/
├── layout.tsx               # root: <html>, fonts, globals.css, provider stack
├── page.tsx                 # redirect("{home}")
├── not-found.tsx            # global 404
├── globals.css              # @tailwind layers, body font, shared keyframe classes
├── (auth)/                  # public pages — no URL segment
│   ├── layout.tsx           # centred card + LanguageSwitcher
│   ├── login/{page,loading,error}.tsx
│   └── signup/page.tsx
├── (app)/                   # signed-in users — no URL segment
│   ├── layout.tsx           # client guard → /login; Navbar shell
│   ├── {area}/page.tsx      # e.g. calendar/, rooms/
│   ├── {area}/my/page.tsx   # "my …" views, e.g. bookings/my, reports/my
│   └── {area}/{loading,error}.tsx
├── (admin)/                 # admins only — no URL segment of its own
│   ├── layout.tsx           # client guard → /login or {home}; AdminSidebar + AdminTopbar
│   └── admin/{area}/page.tsx  # real URL: /admin/{area}
└── sso/install/             # external SSO landing (server page + client child)
```

**Rules**
- **Route groups** `(auth)`, `(app)`, `(admin)` add no URL segment. They exist to give each
  audience its own layout and guard. Admin pages sit under a real `admin/` folder, so their URLs
  are `/admin/...`.
- **Pages** are thin: they compose feature components and call service hooks. Page-only helpers
  (pure functions such as aggregation) can live next to the page (e.g. `reports/my/aggregation.ts`).
- Add `loading.tsx` (skeleton) and `error.tsx` (`"use client"`, translated message plus a
  **Retry** button calling `reset()`) for data-heavy routes.
- `page.tsx` at the root only redirects to `{home}`.

### 4.1 Auth guards (client-side layouts)

There is no `middleware.ts`. Tokens live in `localStorage`, which only the browser can read,
so the group layouts guard on the client:

```tsx
"use client";
export default function AppLayout({ children }: { children: React.ReactNode }) {
  const { isAuthenticated } = useAuth();
  const router = useRouter();
  const mounted = useMounted(); // false on the server and during hydration, true after

  useEffect(() => {
    if (mounted && !isAuthenticated) router.replace("/login");
  }, [mounted, isAuthenticated, router]);

  // Render nothing until mounted, so server and client markup match (no hydration error)
  // and protected UI never flashes for signed-out users.
  if (!mounted || !isAuthenticated) return null;

  return (
    <div className="flex h-screen flex-col overflow-hidden">
      <Navbar />
      <main className="flex-1 overflow-auto">{children}</main>
    </div>
  );
}
```
`hooks/useMounted.ts` is `useSyncExternalStore(subscribe, () => true, () => false)`. WeMeet
uses `useState(false)` plus `useEffect(() => setMounted(true))` instead, which the React hooks
lint rules in `eslint-config-next` 16 flag (setState inside an effect).

The `(admin)` layout is the same guard, plus `user?.role !== "ADMIN"` → `router.replace("{home}")`.
This is a UX guard only. **The backend's `@PreAuthorize` is the real access control.**

### 4.2 Root layout and provider order

```tsx
<body className="bg-slate-50 text-slate-900 antialiased">
  <LocaleProvider>            {/* outermost: date formatting depends on locale */}
    <QueryProvider>           {/* TanStack Query client */}
      <AuthProvider>          {/* needs router + api; consumed by guards */}
        <ToastProvider>       {/* <Toaster/> */}
          <MuiPickersProvider>{children}</MuiPickersProvider>
        </ToastProvider>
      </AuthProvider>
    </QueryProvider>
  </LocaleProvider>
</body>
```
`metadata` (title, description) is exported from the root layout. Fonts are loaded with
`<link>` tags in `<head>`, with `preconnect` hints.

---

## 5. Data layer

The flow is always: **component → service hook → service function → `lib/api.ts` → backend**.
Components never import `axios` and never call `api` directly.

### 5.1 `lib/api.ts`: the one HTTP client

```ts
const api = axios.create({
  baseURL: process.env.NEXT_PUBLIC_API_URL,
  headers: { "Content-Type": "application/json" },
});
```
- **Request interceptor:** reads the access token from `localStorage` and sets
  `Authorization: Bearer …`. If the token expires within 10 s and a refresh token exists, it
  refreshes **before** sending (proactive refresh).
- **Response interceptor:** acts only when `response.data.status.code === "UNAUTHORIZED"`.
  It refreshes once (`_retry` flag) and replays the request. If that fails, or there is no
  refresh token, it clears auth and does a hard redirect to `${basePath}/login`.
  Other auth codes (e.g. `INVALID_CREDENTIALS`) pass through so the page can show them.
- **Single-flight refresh:** a shared `refreshPromise` makes parallel 401s trigger only one
  `/auth/refresh` call.
- Every `window` / `localStorage` access is guarded with `typeof window === "undefined"`.

### 5.2 `lib/auth.ts`: token storage

`getToken`, `getRefreshToken`, `getUser`, `setAuth(access, refresh, user)`, `clearAuth`,
`isAdmin(user)`. Keys: `token`, `refreshToken`, `user` in `localStorage`. Nothing else
reads or writes these keys.

### 5.3 `types/`: mirror the backend contract

`types/api.ts` mirrors the backend envelope exactly:
```ts
export interface ApiResponse<T> {
  status: { code: string; message: string };
  data: T;
  common: { apiId: string; requestId: string; timestamp: string };
  error: {
    type: "VALIDATION" | "BUSINESS" | "AUTH";
    details: { field: string | null; message: string }[];
  } | null;
}

export interface PaginatedData<T> {   // backend Pagination<T>
  content: T[]; page: number; size: number; totalElements: number; totalPages: number;
}
```
Then one file per area (`types/{area}.ts`) holding the entity, `Create{Area}Request`,
`Update{Area}Request` and other response types. Field names match the backend JSON
(camelCase), and dates are ISO strings.

### 5.4 `services/{area}Service.ts`: API functions and query hooks together

One file per backend area. The top half holds plain async functions, which unwrap the envelope
and return `res.data.data`. The bottom half holds the TanStack Query hooks that wrap them.

```ts
"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import api from "@/lib/api";
import type { ApiResponse, PaginatedData } from "@/types/api";
import type { {Area}, Create{Area}Request } from "@/types/{area}";
import { {area}Keys } from "@/lib/queryKeys";

// ── API ─────────────────────────────────────────────
export async function get{Area}s(params?: { page?: number; size?: number }) {
  const res = await api.get<ApiResponse<PaginatedData<{Area}>>>("/{areas}", { params });
  return res.data.data;
}

export async function create{Area}(data: Create{Area}Request): Promise<{Area}> {
  const res = await api.post<ApiResponse<{Area}>>("/{areas}", data);
  return res.data.data;
}

// ── Hooks ───────────────────────────────────────────
export function use{Area}s(params?: { page?: number; size?: number }) {
  return useQuery({ queryKey: {area}Keys.list(params), queryFn: () => get{Area}s(params) });
}

export function useCreate{Area}() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: create{Area},
    onSuccess: () => qc.invalidateQueries({ queryKey: {area}Keys.all }),
  });
}
```
- Name functions `get…`, `create…`, `update…`, `delete…`, plus action verbs (`toggle…`, `regenerate…`).
- Name hooks `use{Things}`, `useAdmin{Things}`, `useCreate{Thing}`, `useUpdate{Thing}`, `useDelete{Thing}`, and so on.
- Mutations invalidate the area's `all` key on success.

### 5.5 `lib/queryKeys.ts`: every query key in one place

```ts
export const {area}Keys = {
  all: ["{areas}"] as const,
  list: (params?: Record<string, unknown>) => ["{areas}", "list", params ?? {}] as const,
  detail: (id: number) => ["{areas}", "detail", id] as const,
};
```
Every key starts with the area's `all` prefix, so `invalidateQueries({ queryKey: x.all })`
refreshes all of that area's lists and details. Never write inline key arrays in components.

### 5.6 `QueryProvider` defaults

```ts
new QueryClient({
  defaultOptions: { queries: { staleTime: 30_000, refetchOnWindowFocus: false, retry: 1 } },
});
```
Devtools render only when `NODE_ENV !== "production"`.

### 5.7 Showing API errors

- **Field errors:** when `error.response?.data?.error?.type === "VALIDATION"`, map
  `details[]` to `{ [field]: message }` and show them under the inputs.
- **Everything else:** show a toast with `error.response?.data?.error?.details?.[0]?.message`,
  falling back to a translated generic message.
- WeMeet repeats this code in several components. In a new project, put it in one helper
  (e.g. `lib/apiError.ts` with `getApiErrorMessage(err)` and `getFieldErrors(err)`).

### 5.8 Real-time (SSE)

`hooks/useNotificationStream.ts` opens `new EventSource(`${API_URL}/…/stream?token=…`)`.
EventSource cannot send headers, so the token goes in the query string, and the backend's JWT
filter accepts it there. On each event the hook invalidates the related query keys and can show
an OS notification. It is mounted from the `(app)` and `(admin)` layouts, and the stream
reconnects when the token changes.

---

## 6. Components

```
components/
├── ui/          # primitives: Button, Input, Modal, Card, Badge, Avatar, Skeleton, EmptyState,
│                #   DataTable, Toast, TimePickerInput, DiscardChangesDialog
├── layout/      # Navbar, AdminSidebar, AdminTopbar, AdminMobileDrawer, AvatarDropdown, PageHeader
└── {area}/      # {Area}FormPanel, {Area}DetailPanel, Admin{Area}sTable, Admin{Area}sFilters,
                 #   {Thing}Modal, {Thing}Badge, small pure helpers (statusBadge.ts, colors.ts)
```

**`ui/` primitives** have no domain knowledge and no data fetching. They take `className`
and merge it with `cn()`, and offer variant and size maps:
```tsx
const variants = { primary: "bg-primary-600 text-white hover:bg-primary-700 …", outline: "…",
                   danger: "…", ghost: "…" };
const sizes = { sm: "px-3 py-1.5 text-xs", md: "px-4 py-2 text-sm", lg: "px-5 py-2.5 text-base" };

export const Button = forwardRef<HTMLButtonElement, ButtonProps>(
  ({ className, variant = "primary", size = "md", loading = false, disabled, children, ...props }, ref) => (
    <button ref={ref} disabled={disabled || loading}
      className={cn("inline-flex items-center justify-center gap-2 rounded-lg …", variants[variant], sizes[size], className)}
      {...props}>
      {loading && <Loader2 className="h-4 w-4 animate-spin" />}
      {children}
    </button>
  ),
);
Button.displayName = "Button";
```
`Modal`: closes on ESC and overlay click, locks body scroll, sets `role="dialog"` and `aria-modal`.

**Feature components** in `components/{area}/` may use service hooks, `useT()` and `useToast()`.
Common patterns:
- **Form panels** (`{Area}FormPanel`): one component handles both create and edit (`item: T | null`,
  where `null` means create). It keeps field `useState`s, an initial snapshot in a `useRef` for
  dirty detection, guards closing with `useDirtyClose` + `DiscardChangesDialog`, and maps server
  validation errors to fields.
- **Admin list screens:** `Admin{Area}sFilters` (debounced search via `useDebounce`) plus
  `Admin{Area}sTable` (built on `ui/DataTable`) plus a `{Area}DetailPanel` side panel.
- Put pure helpers (status → badge colour, colour maps) in `.ts` files next to the components.

Mark components that use state, effects, context or browser APIs with `"use client"`. Plain
presentational primitives don't need it. In practice nearly every page and feature component
is a client component (§11).

---

## 7. Hooks, contexts and providers

| File | Role |
|---|---|
| `hooks/useAuth.ts` | `AuthContext` + `useAuth()`. The context type is `{ user, token, isAuthenticated, signInWithTokens, logout, … }`. Throws if used outside `AuthProvider`. |
| `providers/AuthProvider.tsx` | Initial state read lazily from `localStorage`. `signInWithTokens(res)` stores tokens and pushes `{home}`. `logout()` calls `/auth/logout`, then always clears client state, even if the call fails. |
| `hooks/useLocale.ts` + `providers/LocaleProvider.tsx` | Locale context, persisted in `localStorage` (`{app}_lang`), with browser-language detection. |
| `hooks/useToast.ts` | `showToast(message, "success" | "error" | "info")` over `react-hot-toast`. |
| `hooks/useDebounce.ts` | `useDebounce(value, 300)` for search inputs. |
| `hooks/useDirtyClose.ts` | Unsaved-changes guard for panels and modals. |
| `hooks/useNotificationStream.ts` | SSE subscription (§5.8). |

Pattern: **the context and its `use…()` hook live in `hooks/`, the stateful `…Provider` lives
in `providers/`.** Each hook throws a clear error when its provider is missing.

---

## 8. i18n (hand-rolled, typed)

```
i18n/
├── locale.ts     # type Locale = "en" | "km" | "ko"; LOCALES (code, label, native, flag); detectBrowserLocale()
├── messages.ts   # messages = { en: {...}, km: {...}, ko: {...} }; MessageKey type; resolveMessage()
└── useT.ts       # const t = useT(); t("admin.rooms.title", { count: 3 })
```
- Keys are flat, dot-separated and grouped by screen: `nav.*`, `common.*`, `settings.*`,
  `admin.{area}.*`, `booking.*`, `day.*`.
- `MessageKey` is derived from the English catalogue, so a typo in `t("…")` fails type-checking.
- Fallback order: current locale → English → the raw key. Text never renders blank.
- Changing locale applies instantly, with no reload.
- **All user-visible text goes through `t()`**, including config such as navigation (`labelKey`).

---

## 9. Dates and time

- The backend sends ISO timestamps. Business time is a **fixed zone** (`APP_TIMEZONE =
  "Asia/Phnom_Penh"` in WeMeet), so display must not depend on the browser's time zone.
- `lib/appTime.ts` holds every helper. Its naming rule:
  - `getApp*` / `formatApp*` take an ISO string or `Date` and always render in `APP_TIMEZONE`:
    `getAppDate` gives `"YYYY-MM-DD"` for inputs and API params, `getAppTime` gives `"HH:mm"`,
    and the `formatAppDate*` / `getAppTimeLabel` helpers give human labels.
  - `dateToIsoLocal` / `formatLocal*` work in browser-local time and are **only** for
    calendar-grid `Date`s built with local arithmetic.
  - Bare `"YYYY-MM-DD"` values are anchored to midday in the business zone before formatting,
    so they can't drift to the neighbouring day.
- Human formatters follow the current locale through `setDateFormattingLocale()`, which
  `LocaleProvider` calls during render. Khmer month names and digits are hand-rolled, because
  browsers ship incomplete Khmer locale data.
- Don't add other date libraries, and don't do raw `Date` arithmetic in components.

---

## 10. Styling

- Use Tailwind utilities by default. Merge classes with `cn()` (`clsx` + `tailwind-merge`) so a
  caller's `className` overrides the defaults.
- Use the brand scale `primary-50…900`. Neutrals are Tailwind `slate`. Feedback colours are
  `red`/`green`/`amber`.
- `globals.css` contains only the `@tailwind` layers, the `body` font stack and a few shared
  animation classes (`.page-enter`, `.modal-enter`, `.modal-card-enter`).
- Use MUI only where Tailwind has no good equivalent (date/time pickers), wrapped by
  `MuiPickersProvider`. Don't bring in MUI for buttons, inputs or layout.
- Make layouts responsive with Tailwind breakpoints (`sm:`, `md:`, …). For example, a header
  can show an icon-only button on phones and the full button from `sm:` up.
- **`basePath` caveat:** `next/link` and `router.push` add `basePath` automatically. Raw URLs
  don't: `window.location.href`, files in `public/` (`<img src>`) and `EventSource` URLs. Use
  `withBasePath(path)` from `lib/utils.ts` for those.

---

## 11. Server and client components

WeMeet is effectively a **client-rendered SPA inside the App Router**. About 80 files under
`src/` are `"use client"`, including every page except the root redirect and the SSO landing
page. Only simple presentational primitives (e.g. `Button`, `Card`) have no directive; they
still render on the client because client components import them. That follows from the auth
model: tokens live in `localStorage`, so data can only be fetched in the browser.

If you keep this model:
- Keep `layout.tsx` (root) and simple wrappers as server components. Put `"use client"` on pages
  and components that use hooks.
- Don't read `localStorage` during the server render: guard it with
  `typeof window === "undefined"`, or read it in a lazy `useState` initialiser and render after
  the `mounted` flag is set (§4.1).

If you want real server rendering or route protection without a client-side flash, move
tokens to httpOnly cookies, use `middleware.ts`, and do server-side fetching. That needs
backend support (cookie auth, CSRF), so decide it at the start of the project.

---

## 12. Build, run, deploy

```bash
npm install
cp .env.local.example .env.local      # set NEXT_PUBLIC_API_URL
npm run dev                            # http://localhost:{port}
npm run lint
npm run format
npm run build && npm run start         # production build locally
npm run build:uat                      # needs .env.uat (gitignored) on the build machine
npm run build:prod                     # needs .env.prod (gitignored) on the build machine
```
- `output: "standalone"` produces `.next/standalone/server.js`, which runs with
  `node server.js`. Copy `.next/static` to `.next/standalone/.next/static` and `public/` to
  `.next/standalone/public` alongside it.
- In prod, Apache serves the app under `{basePath}`. Set `NEXT_PUBLIC_BASE_PATH` at **build**
  time; changing it needs a rebuild.
- The backend's `CORS_ALLOWED_ORIGINS` must contain the frontend origin (`http://localhost:{port}`
  in dev). Keep the two in sync when either changes.
- No test runner is configured in WeMeet. If you add one (e.g. Vitest + Testing Library), add a
  `test` script and document it in `CLAUDE.md`.

---

## 13. Naming cheat-sheet

| Thing | Convention | Example |
|---|---|---|
| Route folder | kebab-case, plural resource | `admin/blackout-dates`, `bookings/my` |
| Route group | `(audience)` | `(auth)`, `(app)`, `(admin)` |
| Component file | PascalCase, one component per file | `BookingFormPanel.tsx` |
| Component folder | singular area, lowercase | `components/booking/` |
| Admin components | `Admin{Area}s{Table,Filters}` | `AdminUsersTable.tsx` |
| Panels / modals | `{Area}FormPanel`, `{Area}DetailPanel`, `{Action}{Area}Modal` | `CancelBookingModal.tsx` |
| Service file | `{area}Service.ts` | `roomService.ts` |
| Service hook | `use{Things}`, `useCreate{Thing}`, `useAdmin{Things}` | `useAdminRooms` |
| Query keys | `{area}Keys.{all,list,detail}` | `roomKeys.list(params)` |
| Types file | `types/{area}.ts`; `Create{X}Request`, `Update{X}Request`, `{X}Response` | `types/room.ts` |
| Hook file | `use{Thing}.ts` | `useDebounce.ts` |
| Provider | `{Thing}Provider.tsx` | `LocaleProvider.tsx` |
| i18n key | `screen.section.item` | `admin.rooms.addRoom` |
| Non-component helper | camelCase `.ts` | `statusBadge.ts`, `appTime.ts` |

---

## 14. Checklist: adding a feature area

1. **Types:** `types/{area}.ts` mirroring the backend DTOs.
2. **Query keys:** add `{area}Keys` to `lib/queryKeys.ts`.
3. **Service:** `services/{area}Service.ts` with API functions plus query and mutation hooks
   that invalidate `{area}Keys.all`.
4. **Components:** `components/{area}/` with the form panel, table, filters, detail panel and
   modals, built on `components/ui/`.
5. **Page:** `app/(app)/{area}/page.tsx`, or `app/(admin)/admin/{area}/page.tsx` for admin
   screens, plus `loading.tsx` / `error.tsx` if data-heavy.
6. **Navigation:** add the entry to `config/navigation.ts` with a `labelKey` and a lucide icon.
7. **i18n:** add every new string to **all** locales in `messages.ts`.
8. **Dates:** use the `lib/appTime.ts` helpers only.
9. **Check:** run `npm run lint` and `npm run build`, then click through the screen in each locale.

## 15. Checklist: starting a new project from this blueprint

1. `npx create-next-app@latest {app} --ts --tailwind --eslint --app --src-dir --import-alias "@/*"`,
   then align the config files with §3 (dev port, `standalone`, `basePath`, Prettier).
   If the target folder already holds files (e.g. a GitLab `README.md`), create-next-app may
   refuse it. Writing `package.json` and the §3 config files by hand and then running
   `npm install` works too; that is how `wecafe-web` was set up. Recent create-next-app
   versions set up Tailwind 4 (CSS-based config) rather than the Tailwind 3
   `tailwind.config.ts` this doc describes.
2. Install the core dependencies: `@tanstack/react-query @tanstack/react-query-devtools axios
   clsx tailwind-merge dayjs lucide-react react-hot-toast`. Add the others only when a feature
   needs them.
3. Create the `src/` folders from §2.
4. Write `lib/api.ts`, `lib/auth.ts`, `lib/utils.ts` (`cn`, `withBasePath`), `lib/queryKeys.ts`,
   `lib/appTime.ts` and `types/api.ts`.
5. Write the providers (`Locale`, `Query`, `Auth`, `Toast`) and mount them in the root layout
   in the §4.2 order.
6. Set up `i18n/` with at least `en`.
7. Add the route groups `(auth)`, `(app)` and `(admin)` with their guard layouts, a `/login`
   page, and the root `page.tsx` redirect.
8. Add the `ui/` primitives (`Button`, `Input`, `Modal`, `Card`, `Skeleton`, `EmptyState`) and
   the layout shell.
9. Write `.env.local.example`, `.gitignore` and `CLAUDE.md`.
10. Build `auth` first (login, me, logout, refresh) against the backend's auth endpoints.

---

## 16. Lessons learned from WeMeet (avoid repeating)

- **Keep docs in sync with the code.** WeMeet's `CLAUDE.md` says query hooks live in `hooks/`,
  but they actually live in `services/`. This doc describes the real layout.
- **Centralise API error handling.** Error extraction (`error.response?.data?.error?.details…`)
  is copied across several components. Use one helper (§5.7).
- **`field` can be `null`.** Backend error details have `field: null` for non-field errors,
  so type it `string | null`. WeMeet's `types/api.ts` says `string`.
- **`next lint` is deprecated** in recent Next.js versions. In a new project, run the ESLint
  CLI directly (`"lint": "eslint ."`) with a flat `eslint.config.mjs`, not `.eslintrc.json`.
- **Decide on token storage early.** `localStorage` tokens are simple but readable by any
  injected script, and they force client-only rendering and client-side guards (§11).
- **The build scripts are POSIX-only.** `build:uat` / `build:prod` use `set -a && . ./file`,
  which fails in Windows `cmd`. Run them from Git Bash/CI, or use `dotenv-cli`.
- **Keep the frontend port and backend CORS together.** A port change silently breaks every API
  call with a CORS error.
- **Raw URLs and `basePath`:** prod-only 404s come from links that skip `withBasePath()` (§10).
