# Daily Money Tracker: Plan

> **Status: plan v4.** Simpler, everything by hand. Three focused areas:
>
> - **Income**: money that comes in. You add it yourself: salary on payday, OT, bonus, gifts.
> - **Expense**: what you spend every day: coffee, food, fuel, phone card, family…
> - **Goals**: your dreams (moto first). You add money to a goal on whatever day you want.
>
> Nothing happens automatically: no automatic salary, no automatic bills, no automatic
> saving. From what you add, the app shows every day:
>
> 1. **How much can I still spend today?** ("Left today")
> 2. **How much came in, how much went out, and the balance** this month.
> 3. **How much have I saved** for each goal.
>
> The current prototype (`prototype/index.html`) was built from v2/v3. §12 says what to change.
> Amounts marked *example* are not yours yet; fill them in from §11.

---

## 1. Decisions so far

| Topic | Decision |
|---|---|
| Stack | Same as WeCafe: **Next.js** website + **Spring Boot** API + **PostgreSQL**, with a login |
| Currency | **USD and KHR**. Each entry keeps the currency you paid with; totals are in USD |
| Exchange rate | **Official National Bank of Cambodia (NBC) rate**, fetched daily by the API; you can override it. The prototype has no API, so there you type the rate |
| Screens | **Dashboard, Income, Expense, Goals, Owed, History**. Rate, paydays, categories and backup sit in a small **⋯ More** menu, not a screen |
| Income | **Added by hand** on the Income screen: Salary, OT, Bonus, Gift / family, Other. One-tap "Salary $200" button. No Payday confirm screen |
| Expense | **Added by hand** on the Expense screen, for daily life: coffee, food, fuel, phone card, family support… One-tap favourites. No automatic bills |
| Goals | Your dreams, several at once (Moto first). **Save to a goal by hand, any day you want.** Never automatic. Price and target date are optional |
| Paydays | **5th and 19th**. Used only to split time into pay periods for the daily limit, and to remind you to add your salary |
| Daily limit | **From this pay period's income**: money that came in between paydays, minus what you spent and put into goals, spread over the days left |
| Lend / borrow | Tracked per person on **Owed**. Changes the daily limit. Not income or expense |
| History | One log of everything: income, expenses, goal money, loans |
| Use | **Real daily use from now**: real date, data kept, backup by export / import |
| Time zone | Asia/Phnom_Penh (UTC+7). "Today" always means today in Cambodia |

---

## 2. The core idea

### Income, expense, balance

- **Income**: every income entry you add (salary, OT, bonus, gift…).
- **Expense**: every expense entry you add (coffee, phone card, family…).
- **Balance** = income − expense, for this month.

Saving to a goal, lending, borrowing and paybacks only **move** money: they are never income
or expense.

### Pay periods and the daily limit

Paydays split time into **pay periods**: **5th → 18th** (14 days) and **19th → 4th of next
month** (14 to 17 days). Periods follow the calendar on their own; you never confirm anything.

```
Money for this pay period
   + income you added in this period (salary, OT, bonus…)
   + money paid back to you, money you borrow, money taken out of a goal to spend
   − money you put into goals from your spending money
   − money you lend, money you repay
   − expenses
```

**Daily limit** = money left for the period ÷ days left in the period (today included).

- Add your salary → the limit goes up straight away.
- Overspend today → tomorrow's limit drops a little. Spend less → it rises.
- A big expense (e.g. family support) lowers the limit for the rest of the period.
- Save to a goal from spending money → the limit drops a little, so it stays honest.
- Before you add any income in a period, the limit is $0.00 and the app says
  "Add your income to see today's limit".

### Worked example (*example* amounts)

**Sat 5 Dec 2026** (payday, period 5 → 18 Dec, 14 days):

| Step | Calculation | Daily limit |
|---|---|---|
| You add income: Salary $200 | $200.00 ÷ 14 | $14.28 |
| You save $40 to Moto from spending money | $160.00 ÷ 14 | **$11.42** |
| You spend: family support *$50*, phone card *$5*, coffee, breakfast, fuel ($7.50) | spent today $62.50 → left today −$51.08 | (over today) |

**Tue 8 Dec** (day 4). Spent so far $75.00 (the $55 above + $20 of daily things, including a
20,000 ៛ lunch = $5 at 4,000 ៛ = $1):

| | Calculation | Result |
|---|---|---|
| Money left for the period | $200 − $40 − $75 | $85.00 |
| Days left (8 → 18 Dec) | | 11 |
| **Left today** | $85.00 ÷ 11 (rounded down) | **$7.72 (≈ 30,800 ៛)** |
| This month | Income $200.00 · Expense $75.00 | **Balance $125.00** |

Then the same day:

| Event | Income / Expense / Balance | Left today |
|---|---|---|
| You add income: OT $30 | $230 / $75 / $155 | $115.00 ÷ 11 = **$10.45** |
| You save $10 of it to Moto | unchanged | $105.00 ÷ 11 = **$9.54** |
| *Instead of both:* you lend a friend $10 | unchanged | $75.00 ÷ 11 = **$6.81** |
| The friend pays the $10 back | unchanged | back to **$7.72** |

---

## 3. Features

### Version 1 (build this first)

| # | Feature | What it does |
|---|---|---|
| F1 | **Income screen** | Add income by hand (Salary, OT, Bonus, Gift / family, Other); one-tap "Salary $200"; month total and by-category; list by day; edit, delete. Reminder on paydays |
| F2 | **Expense screen** | Add daily expenses by hand; one-tap favourites (Coffee 6,000 ៛…); today's spent and left today; month total and by-category; list by day; edit, delete |
| F3 | **Goals screen** | Several dreams at once. **Save to goal** any day, from spending money or from elsewhere; take money out; progress, pace, expected finish |
| F4 | **Dashboard** | Left today; this month's income, expense, balance; this pay period; goals; owed; daily chart; recent activity |
| F5 | **Owed** | Lend / borrow per person, partial paybacks, due dates, overdue marked |
| F6 | **History** | Everything in one log, with filters and search |
| F7 | **Daily limit** | §5, from this pay period's income |
| F8 | **More menu** | Rate, paydays, salary amount for the one-tap button, categories, backup (export / import), demo, erase |
| F9 | **Backup** | Export all data to a file and import it back. Reminder when the last export is over 7 days old |

### Later (nice to have)

- **End-of-period leftover**: "You have $8 left from last period. Move it to a goal or into
  this period?"
- **Income vs expense chart** per day or per month.
- **Reminders** outside the app (phone notification on paydays and loan due dates).
- **No-spend days** streak and a weekly 5-minute review.
- **Install as an app** on the phone (PWA), with offline entry that syncs later.
- Khmer language, CSV export, shared use with family.

---

## 4. Screens

| Screen | Focus |
|---|---|
| **Dashboard** (home) | Today and this month at a glance |
| **Income** | Only money coming in |
| **Expense** | Only money going out, every day |
| **Goals** | Your dreams and the money you put in |
| **Owed** | Lend / borrow |
| **History** | Everything together |
| **Setup** (first run) | Rate, paydays, salary amount, goals, favourites, money you have now |

The layout and each screen in detail are in §12.3.

---

## 5. Calculations (exact rules)

All totals are in **USD**. Money is stored as whole **cents** (USD) or whole **riel** (KHR),
never as floating-point numbers.

### Income, expense, balance

| Value | Formula |
|---|---|
| Entry in USD | KHR amount ÷ the exchange rate **saved on that entry**, rounded to the nearest cent. Changing the rate never changes old entries |
| Income (month) | sum of income entries dated in the month |
| Expense (month) | sum of expense entries dated in the month |
| Balance (month) | income − expense |
| Not counted | Goal money, loans, paybacks and starting money are never income or expense |

### Daily limit

| Value | Formula |
|---|---|
| Pay period | from a payday to the day before the next payday (5th → 18th, 19th → 4th) |
| Money moves (period) | + income + starting money + paid back to you + borrowed + goal money taken out to spend − saved to goals from spending money − lent − repaid by you |
| Pool on a date | money moves dated in the period **up to and including** that date − expenses dated in the period **before** that date |
| **Daily limit today** | pool today ÷ days left including today, rounded **down** to the cent; $0.00 if the pool is ≤ 0 |
| **Left today** | daily limit today − expenses today (can go negative: shown in red) |
| Over budget | pool − expenses today < 0 → "Over budget by $X this period" |
| "≈ KHR" display | USD × current rate, rounded **down** to the nearest 100 ៛ |

### Goals and loans

| Value | Formula |
|---|---|
| Goal saved | starting amount + everything you saved to it − everything taken out |
| Goal progress | saved ÷ price, rounded **down** to a whole percent (only when a price is set) |
| Saving pace | money saved to the goal in the last 90 days (or since the goal started, if shorter) ÷ those days × 30 = **per month**. Shown only once the goal is at least 30 days old; before that: "Save for a month to see your pace" |
| Expected finish | today + (price − saved) ÷ pace months (only with a price and a pace above $0) |
| Needed per month | (price − saved) ÷ (days to target date ÷ 30), rounded up to the cent (only with a price and a target date) |
| On track? | pace ≥ needed per month. If behind: "Save about $X a month to make it" |
| Loan balance | amount − paybacks, in the loan's own currency |

Rounding down means the app never tells you that you can spend more than you have.

---

## 6. Data model (PostgreSQL)

| Table | Main columns |
|---|---|
| `users` | id, email, password_hash, display_name, created_at |
| `settings` | user_id, payday_days (`5,19`), salary_preset_cents (20000), rate_mode (`NBC`/`MANUAL`), manual_khr_per_usd |
| `exchange_rates` | id, rate_date, khr_per_usd, source (`NBC`/`MANUAL`), fetched_at |
| `categories` | id, user_id, kind (`INCOME`/`EXPENSE`), name, icon, sort_order, hidden |
| `incomes` | id, user_id, received_on, amount, currency, khr_per_usd, amount_usd_cents, category_id, note, created_at |
| `expenses` | id, user_id, spent_on, amount, currency, khr_per_usd, amount_usd_cents, category_id, favourite_id, note, created_at |
| `favourites` | id, user_id, name, amount, currency, category_id, sort_order |
| `starting_money` | id, user_id, dated_on, amount_cents, note ("Start now" in Setup) |
| `goals` | id, user_id, name, price_cents (null), target_date (null), starting_cents, started_on, sort_order, status (`ACTIVE`/`DONE`/`ARCHIVED`) |
| `goal_entries` | id, goal_id, entry_on, amount_cents (+ saved / − taken out), spending_money (bool: came from / went to this period's spending money), note |
| `loans` | id, user_id, direction (`LENT`/`BORROWED`), person, amount, currency, khr_per_usd, lent_on, due_on (null), note, status (`OPEN`/`SETTLED`) |
| `loan_payments` | id, loan_id, paid_on, amount (loan currency), khr_per_usd, note |

Notes:

- Pay periods are **calculated** from `payday_days`; they are not stored.
- Default income categories: **Salary, OT, Bonus, Gift / family, Other**.
- Default expense categories: **Food, Coffee/Drinks, Transport/Fuel, Phone card/Internet,
  Shopping, Health, Family, Fun, Other**.

---

## 7. API (Spring Boot, `/api/v1`)

| Method | Path | Purpose |
|---|---|---|
| POST | `/auth/login`, `/auth/refresh`, `/auth/logout` | Sign-in (JWT, same pattern as WeCafe) |
| GET | `/dashboard` | Everything the dashboard needs in one call |
| GET/POST/PUT/DELETE | `/incomes` | Income screen: list (month, category), add, edit, delete; month total and by category |
| GET/POST/PUT/DELETE | `/expenses` | Expense screen: same for expenses |
| GET | `/periods/current` | Current pay period, its money and today's limit |
| GET/POST/PUT/DELETE | `/goals`, `/goals/{id}/entries` | Goals; save to a goal, take money out |
| GET/POST/PUT/DELETE | `/loans`, `/loans/{id}/payments` | Lend / borrow and paybacks |
| GET | `/history` | All activity, with filters |
| GET/POST/PUT/DELETE | `/categories`, `/favourites` | Categories (income and expense), favourites |
| GET/PUT | `/settings` | Paydays, salary preset, rate mode |
| GET | `/exchange-rates/today` | Today's rate (NBC, or your manual one) |
| GET/POST | `/backup` | Export / import all your data as JSON |

A scheduled job fetches the NBC official rate each morning (Phnom Penh time) and stores it in
`exchange_rates`. If the fetch fails, the last rate stays in use and the app says from which
day it is. All calculations from §5 live in the **API**; the website only shows them.

---

## 8. Project structure

Root: `C:\PROJECT-PERSONAL\daily-tracking`. Reuse the WeCafe blueprints
(`docs/backend/backend-structure.md` and `docs/frontend/frontend-structure.md` in the WeCafe
workspace), simplified for one user:

| Part | Difference from WeCafe |
|---|---|
| `money-tracker-api` | **One** Spring Boot app (no backoffice/mobile split), one port (8080), Flyway owns the schema, plus the daily NBC rate job |
| `money-tracker-web` | Dashboard with a sidebar that becomes a menu on phones (§12.3), installable as a PWA later |
| `prototype/` | The single-file prototype (§12), used daily until the real app exists |

Hosting (when you want it online): one small VPS or a free tier, with PostgreSQL and HTTPS.
Until then, run it on your laptop and open it from your phone on the same Wi-Fi.

---

## 9. Build plan

| Step | Deliverable | Result you can use |
|---|---|---|
| 0 | **Prototype v4** (§12), used daily in the browser | Track income, expenses and goals now |
| 1 | API + DB: users, settings, categories, favourites, incomes, expenses; login; import a prototype backup | Your prototype data moves into the real app |
| 2 | Web: login, **Income** and **Expense** screens, favourites, dashboard top | Daily entry on the real app |
| 3 | Pay periods and the §5 daily limit, NBC rate job | Know how much you can spend today |
| 4 | **Goals** (several, save by hand) | See savings grow |
| 5 | Owed, History, charts | Full picture of where money goes |
| 6 | Later list (§3) | Nicer to use every day |

---

## 10. Habits that make it work (not code)

- **Add your salary the day it arrives.** The app reminds you on the 5th and 19th.
- **Record every expense immediately**, even 1,000 ៛. Favourites make coffee one tap.
- **Save to your goal when you can, and record it straight away.** A cheap day or an OT
  payment is a good moment. Put the money in a separate account or envelope: money you can't
  see is money you don't spend.
- **Record a loan the moment the money leaves or arrives**, with the person's name.
- **Look at "left today" before buying** anything that isn't planned.
- **Export a backup every week** while you use the prototype.

---

## 11. Answered, and still open

Answered: income, expense and goals as separate screens, all added by hand; salary added by
hand on Income (one-tap button, payday reminder); no automatic bills, phone card and family
support are normal expenses; goals saved to by hand on any day; daily limit from this pay
period's income; paydays 5th + 19th, salary $200; screens Dashboard, Income, Expense, Goals,
Owed, History; NBC rate; real use now.

Still open (change them in ⋯ More any time):

| # | Question | Why it matters |
|---|---|---|
| Q1 | **Moto**: price and target date, if you know them | Progress, on track, expected finish |
| Q2 | **Coffee** usual price; other favourites (fuel, phone card…) | One-tap buttons |
| Q3 | Money left from last period: drop it, or carry it into the new period? | Today it is dropped (Later list) |
| Q4 | Only you, or family members later? | Changes the login and data model |
| Q5 | Repo names | `money-tracker-api`, `money-tracker-web` |

---

## 12. Prototype brief (v4: Income, Expense, Goals, all by hand)

A single-file prototype you can **use every day** until the real app exists. Anyone (a
developer or an AI tool) should be able to build the same prototype from this section plus
§2–§5. v4 updates the current prototype: keep what works (look and feel, saving, backup,
demo, goals, Owed, favourites, chart) and change what's listed in §12.1.

### 12.1 What changes from the current prototype

| Remove | Add or change |
|---|---|
| **Payday** screen and payday confirmation | Salary is added by hand on **Income**; on a payday a banner says "Today is payday · Add salary $200" (one tap) |
| **Bills** (Setup step, Settings, automatic bill entries, "From payday" tags) | Phone card, family support… are normal **expenses** |
| **Income & Expense** combined page | Separate **Income** and **Expense** screens |
| **Summary** and **Settings** screens | Month totals live on Income and Expense; settings move to the **⋯ More** menu (dialogs) |
| Spendable base, salary / bills / buffer on periods | Daily limit from the period's **income** (§5); periods are calculated from paydays |
| "+ Add" with Expense / Income tabs on every page | Each screen's own button: **+ Add income**, **+ Add expense**, **Save to goal**, **Lend / borrow**. Dashboard and History: **+ Add ▾** with all four |

### 12.2 Scope

| Topic | Decision |
|---|---|
| Format | **One HTML file**, `prototype/index.html`: HTML, CSS and JavaScript in the file, no build step, no server. Opens by double-click. Web fonts are the only outside files, with system fallbacks |
| Screens | Setup, **Dashboard, Income, Expense, Goals, Owed, History**, plus ⋯ More dialogs |
| Today | The **real date in Asia/Phnom_Penh** (`Intl` with that time zone, not the computer's zone). Updates at midnight while the page is open |
| Saving data | `localStorage`, key `moto-money:v2`, `schemaVersion: 4`, saved after every change inside try/catch. If saving fails, a red banner points to Export |
| Migration | Data from earlier versions is upgraded on load and on import: salary recorded by Payday → Salary income entries; bills recorded by Payday → expense entries (category Family if the name says family, Phone card/Internet if it says phone or internet, otherwise Other); "Start now" opening money → starting money; bill and buffer settings dropped. Nothing else changes; nothing is lost |
| Backup | **Export** downloads `moto-money-backup-YYYY-MM-DD.json`. **Import** checks the file, shows what it contains, replaces data only after an in-page confirm. Reminder banner when the last export is over 7 days old (or never) |
| Exchange rate | Typed by you (Setup and ⋯ More), with a link to NBC's exchange-rate page on nbc.gov.kh and "last changed" date. New entries use the current rate; old ones keep theirs |
| Demo mode | "Try the demo" (Setup and ⋯ More) loads §12.3 data with a fixed date. **Nothing is saved**; banner "Demo · nothing is saved · Exit demo". Only demo has the ±1 day control |
| Calculations | Exactly §5, in the browser |
| Not included | Login, automatic NBC fetch, the Later list in §3, Khmer UI text |

### 12.3 Starting data

**Your real start** (Setup prefills these; all editable later in ⋯ More):

| Item | Value |
|---|---|
| Exchange rate | You type today's NBC rate (placeholder "e.g. 4,000") |
| Paydays | 5th and 19th |
| Salary amount (for the one-tap button) | $200 |
| Income categories | Salary, OT, Bonus, Gift / family, Other |
| Expense categories | Food, Coffee/Drinks, Transport/Fuel, Phone card/Internet, Shopping, Health, Family, Fun, Other |
| Favourites | Coffee: Coffee/Drinks, 6,000 ៛ (*example* price, change it in Setup) |
| Goals | Moto: no price, no target date, $0 saved |
| Money you have now | Last Setup step: "How much money do you have to spend until <day before next payday>?" (optional). Saved as **starting money**: it counts for the daily limit, not as income |

**Demo data** (demo mode only; matches the worked example in §2):

| Item | Value |
|---|---|
| Demo "today" | **Tue 8 Dec 2026**; period 5 → 18 Dec |
| Rate | 4,000 ៛ = $1 |
| Income | 5 Dec · Salary · $200.00 |
| Goals | Moto: price $1,800, no target date, started 5 Dec. Saved $40.00 on 5 Dec from spending money |
| Favourites | Coffee 6,000 ៛ (Coffee/Drinks), Fuel $3.00 (Transport/Fuel), Phone card $5.00 (Phone card/Internet) |
| Loans | None |

Demo expenses (total **$75.00**, none yet on 8 Dec):

| Date | Category | Paid | USD | Note |
|---|---|---|---|---|
| 5 Dec | Family | $50.00 | $50.00 | Family support |
| 5 Dec | Phone card/Internet | $5.00 | $5.00 | Phone card |
| 5 Dec | Coffee/Drinks | 6,000 ៛ | $1.50 | Coffee |
| 5 Dec | Food | 12,000 ៛ | $3.00 | Breakfast |
| 5 Dec | Transport/Fuel | $3.00 | $3.00 | Fuel |
| 6 Dec | Coffee/Drinks | 6,000 ៛ | $1.50 | Coffee |
| 6 Dec | Food | 20,000 ៛ | $5.00 | Lunch with friends |
| 7 Dec | Coffee/Drinks | 6,000 ៛ | $1.50 | Coffee |
| 7 Dec | Shopping | $4.50 | $4.50 | Phone charger |

### 12.4 Screens and behaviour

**Layout:** sidebar dashboard.

```
┌──────────────┬────────────────────────────────────────────────────────────────┐
│ Moto Money   │ Dashboard   Tue 8 Dec 2026 · period 5–18 Dec       [+ Add ▾]   │
│              ├─────────────────────┬──────────────────────────────────────────┤
│ ▦ Dashboard  │ Left today          │ This month                               │
│ ↓ Income     │ $7.72  ≈ 30,800 ៛   │ Income       Expense       Balance       │
│ ↑ Expense    │ Daily limit $7.72   │ +$200.00     −$75.00       $125.00       │
│ ◎ Goals      │ Spent today $0.00   ├──────────────────────────────────────────┤
│ ⇄ Owed       │ [Coffee] [Fuel] [+] │ This pay period: in $200.00 · spent      │
│ ☰ History    ├─────────────────────┤ $75.00 · to goals $40.00 · left $85.00   │
│              │ Goals               ├──────────────────────────────────────────┤
│ Next payday  │ Moto 2 % $40/$1,800 │ Daily limit vs spent (5–18 Dec)          │
│ 19 Dec (11 d)│ [Save to goal]      │ █ ▂ ▂ · · · · · · · · · · ·              │
│ Rate 4,000 ៛ ├─────────────────────┼──────────────────────────────────────────┤
│ ◐ Dark       │ Owed  to you $0.00  │ Recent activity                          │
│ ⋯ More       │       you owe $0.00 │ 7 Dec  Shopping  Phone charger   −$4.50  │
└──────────────┴─────────────────────┴──────────────────────────────────────────┘
```

| Part | Rule |
|---|---|
| **Sidebar** | "Moto Money"; nav: **Dashboard, Income, Expense, Goals, Owed, History**; bottom: next payday (days left), current rate, Dark / Light switch, **⋯ More** |
| **Top bar** | Page title, today's date, current period, and the screen's own button: Dashboard and History **+ Add ▾** (Expense, Income, Save to goal, Lend / borrow); Income **+ Add income**; Expense **+ Add expense**; Goals **New goal** and **Save to goal**; Owed **Lend / borrow** |
| **Dialogs** | Centred on laptop/tablet, bottom sheet on phone |
| **Phone (< 768 px)** | Sidebar behind ☰; one column; on the dashboard Left today first, then the month's income / expense / balance as three compact stats in one row |
| **Tablet (768–1199 px)** | Sidebar icons only; two columns |

| Screen | Shows | Actions |
|---|---|---|
| **Setup** (first run, no sidebar) | 1) rate, 2) paydays and salary amount, 3) goals (Moto; optional price / date / already saved; add more), 4) favourites, 5) money you have now (optional) | Back / Next; "Try the demo"; "Import a backup" |
| **Dashboard** | **Left today** (big, ≈ KHR, daily limit, spent today, favourite chips + a "+" chip for a new expense); **This month**: Income (save colour), Expense (danger colour), Balance; **This pay period**: in, spent, to goals, money left; **Goals** (each active goal, Save to goal); **Owed** (to you, you owe, overdue count); **Daily limit vs spent** chart; **Recent activity** (last 5). Banners: payday ("Today is payday · Add salary $200"), add income ("Add your income to see today's limit"), backup reminder, saving failed, demo | Click This month's Income or Expense to open that screen. Tap a favourite: adds the expense for today with Undo |
| **Income** | Month switch ‹ Dec 2026 › with **This month**. Big **total income** for the month. Quick buttons: **Salary $200** (one tap adds it for today, with Undo) and one per income category ("+ OT", "+ Bonus"…, open the dialog with that category). **By category** bars (save colour) with amounts and %. List grouped by day, newest first: category, note, amount (+, save colour), USD when paid in KHR. Empty: "No income this month. Add your salary or any money you receive." | + Add income; click a row to edit or delete (Undo) |
| **Add / Edit income** | Amount, USD / KHR toggle, category chips (Salary, OT, Bonus, Gift / family, Other), date (default today), note. Live effect: "Today's limit: $7.72 → $10.45" | Save; Delete on edit |
| **Expense** | Month switch ‹ Dec 2026 ›. Top: **Today**: spent today and left today (same as dashboard), favourite chips. Then the **month's total expense**. **By category** bars (danger colour) with amounts and %. List grouped by day with each day's total: category icon, note, amount (−, danger colour), USD when paid in KHR. Filter by category; search notes. Empty: "Nothing spent this month yet." | + Add expense; tap a favourite; click a row to edit or delete (Undo); manage favourites (add, edit, reorder, remove) |
| **Add / Edit expense** | Amount, USD / KHR toggle (KHR default), live USD value, favourites row that fills the form, category chips, note, date (default today). Live effect on today's limit | Save; Delete on edit |
| **Goals** | One card per dream: name, saved, price / left / % (when set), saving pace per month, expected finish, target date with On track / Behind and "Save about $X a month" (when set), its entries. Done / archived folded below. Empty: "No goals yet. Add your first dream." | **New goal**; **Save to goal** (any day; goal, amount, from **spending money** (lowers today's limit) or **money from elsewhere** (doesn't), date, note); **Take out** (to spending money or not); Edit; Mark done; Archive |
| **Owed** | Owed to you / You owe. Each loan: person, amount, paid back, balance in its currency (≈ USD), date, due date (overdue in warning colour). Settled folded below | Lend / borrow (I lent / I borrowed, person, amount, currency, date, due date, note; live effect on today's limit); Record payback (part or all); Edit; Delete |
| **History** | Everything by day: income (+, save colour), expenses (−, danger colour), goal money, loans and paybacks (info colour) | Filter by type (All, Income, Expense, Goals, Loans), category, month; search; click a row to edit |
| **⋯ More** (menu, dialogs) | Exchange rate (+ NBC link, last changed); paydays; salary amount for the one-tap button; income and expense categories (add, rename, hide); backup (Export, Import, last export date); demo mode (enter / exit, ±1 day); erase all data (type ERASE) | Changes apply and save immediately |

### 12.5 Rules for the unclear cases

| Case | Rule |
|---|---|
| Automatic entries | **None.** No automatic salary, bills or saving. Everything comes from what you add |
| Payday | Only a reminder banner on the 5th and 19th until a Salary entry exists in the new period. The period starts by date anyway |
| No income yet in the period | Daily limit $0.00 with "Add your income to see today's limit" (unless starting money or other money moves exist) |
| What counts as income / expense | Only income and expense entries. Never goal money, loans, paybacks or starting money |
| Big expense | Counts on its day like any other: left today goes very negative that day, and the limit drops for the rest of the period |
| Overspending today | Left today negative in the danger colour; tomorrow's limit is recalculated lower |
| Period overspent | Pool ≤ 0: daily limit $0.00 and "Over budget by $X this period" in the danger colour |
| Near the limit | Left today in the warning colour when below **20 %** of today's daily limit (and ≥ 0) |
| Period length | 5 → 18 Dec, 19 Dec → 4 Jan, 19 Feb → 4 Mar |
| Days left | Counted **including today** |
| Money moves dated today | Count in today's pool straight away, so adding income or saving today changes today's limit |
| Leftover at period end | Not carried over (open question Q3) |
| Saving more than is left | With "spending money", the amount can't exceed the period's money left (pool − expenses today) |
| Taking money out of a goal | Can't take more than saved |
| Goal without a price | Shows saved and pace only; no %, no finish date |
| Goal price reached | Card says "Goal reached" and offers Mark done |
| Loan currency | A loan and its paybacks stay in the currency used; balance in that currency, ≈ USD beside it |
| Payback more than balance | Not allowed; the field says the balance |
| Amount input | > 0. USD up to 2 decimals; KHR whole number. Error under the field; Save disabled until valid |
| Dates | Not in the future |
| KHR → USD | Amount ÷ the rate saved on the entry, nearest cent |
| "≈ KHR" display | USD × current rate, rounded **down** to the nearest 100 ៛ |
| Daily limit / goal % | Rounded **down** |
| Rate changed | Only new entries use the new rate |
| Import a bad file | "This file isn't a Moto Money backup" or "made by a newer version"; current data untouched |

### 12.6 Design

**Theme:** dark by default; light as an option (sidebar switch).

| Token | Dark (default) | Light | Used for |
|---|---|---|---|
| `bg-canvas` | `#090D16` | `#F8FAFC` | Page background |
| `bg-card` | `#111827` | `#FFFFFF` | Sidebar, cards, panels, dialogs |
| `bg-elevated` | `#1E293B` | `#F1F5F9` | Hover/pressed rows, inputs, unselected chips, favourite and quick buttons |
| `border` | `#1F2937` | `#E2E8F0` | Card and input edges, dividers |
| `save` | `#10B981` | `#059669` | **Income**, positive balance, goals, saving amounts, On track, progress bars, primary buttons |
| `save-tint` | `#064E3B` | `#D1FAE5` | Goal cards, Income screen's total card, progress-bar tracks |
| `warn` | `#F59E0B` | `#D97706` | Near daily limit, Behind, overdue loans, payday and backup banners |
| `danger` | `#F43F5E` | `#E11D48` | **Expense**, negative balance, over budget, negative left-today, Delete, saving failed |
| `info` | `#38BDF8` | `#0284C7` | USD/KHR toggle, loans and paybacks, links, selected filters, KHR conversions |
| `text-primary` | `#F8FAFC` | `#0F172A` | Main text and all numbers |
| `text-secondary` | `#94A3B8` | `#475569` | Labels, secondary lines |
| `text-muted` | `#64748B` | `#94A3B8` | Hints, placeholders, disabled |

Text on a `save` button: `#090D16` in dark mode, `#FFFFFF` in light mode.

| Topic | Rule |
|---|---|
| Font | **Inter** for Latin text and numbers, **Noto Sans Khmer** for ៛ and Khmer, system sans-serif fallback. Tabular figures for numbers |
| Sizes | Left-today number 44–56 px bold; month totals on Income / Expense 36–44 px bold; dashboard income / expense / balance 24–28 px (16–18 px on phone); page titles 22 px; body 16 px; labels 14 px; nothing under 13 px |
| Labels | Sentence case. No uppercase letter-spaced labels, no eyebrows or slogans |
| Layout | Sidebar 240 px; content max 1280 px; Income and Expense screens: totals + by category on the right (or on top on phone), list on the left; 24 px padding (16 px on phone); 16 px gaps; 16 px corner radius; cards in a row end at the same height |
| Sidebar items | 44 px tall; current page `bg-elevated`, `save` icon and text, 3 px `save` bar on the left |
| Charts | Day bars `danger` when over that day's limit, `text-secondary` otherwise; limit line `save`; income category bars `save`; expense category bars `danger`; axis labels `text-muted` 13 px |
| Touch | Every button, chip and row ≥ 44 px tall; inputs 16 px text |
| Motion | Dialogs and the phone menu slide in; off under reduced motion |

### 12.7 Acceptance checks

Run each check from a **fresh demo** (⋯ More → demo), unless it says otherwise.

| Situation | Expected |
|---|---|
| Open the demo (Tue 8 Dec) | Left today **$7.72 ≈ 30,800 ៛**; spent today $0.00; this month **Income $200.00, Expense $75.00, Balance $125.00**; this pay period in $200.00, spent $75.00, to goals $40.00, left $85.00; next payday 19 Dec (11 days); Moto **2 %**, $40.00 of $1,800.00 |
| Sidebar | Dashboard, Income, Expense, Goals, Owed, History, ⋯ More. No Payday, Summary, Settings or Income & Expense pages; no bills anywhere |
| Demo chart | 5 Dec spent $62.50 vs $11.42 limit (over, red); 6 Dec $6.50 vs $7.50; 7 Dec $6.00 vs $7.58; 8 Dec limit $7.72 |
| Income screen, Dec 2026 | Total **$200.00**; by category: Salary $200.00 (100 %); one row on 5 Dec |
| Expense screen, Dec 2026 | Total **$75.00**; by category: Family $50.00, Food $8.00, Phone card/Internet $5.00, Coffee/Drinks $4.50, Shopping $4.50, Transport/Fuel $3.00 |
| Expense: tap the Coffee favourite | Spent today $1.50; left today **$6.22**; month expense $76.50; Balance $123.50; Undo restores |
| Income: + OT → $30 | Preview $7.72 → $10.45; income total **$230.00**; Balance **$155.00**; left today **$10.45**; Moto unchanged |
| Then Goals: Save $10 to Moto from spending money | Left today **$9.54**; Moto $50.00 (2 %); income / expense / balance unchanged |
| Instead, Save $10 to Moto from money from elsewhere | Left today stays **$7.72**; Moto $50.00 |
| Owed: lend Sokha $10 | Preview $7.72 → $6.81; left today **$6.81**; "Sokha owes you $10.00"; income / expense unchanged. Record the $10 payback → **$7.72**, loan settled |
| Goals: Moto | "Save for a month to see your pace"; no target date, so no On track line |
| Demo +11 days → Sat 19 Dec | New period 19 Dec → 4 Jan (17 days); banner "Today is payday · Add salary $200"; left today **$0.00** with "Add your income to see today's limit"; Moto **still $40.00** |
| Then tap "Add salary $200" | Income entry Salary $200.00 on 19 Dec; left today **$11.76**; Dec income **$400.00**, expense $75.00, balance $325.00 |
| Resize to phone width | Sidebar behind ☰; Left today first; income / expense / balance in one row; no sideways scrolling |
| Real mode: add an expense, reload | Still there |
| Real mode: Export, Erase all, Import the file | Everything is back as before |
| Real mode with data saved by an earlier version | Payday salary became Salary income entries; payday bills became expenses; nothing lost |
| Real mode on 3 Dec 2026, Setup "money you have now" $30 | Period 19 Nov → 4 Dec; 2 days left → left today **$15.00**; this month income $0.00 (starting money is not income) |
