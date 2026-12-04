# Daily Riel

Daily Riel is a personal money tracker for people who spend in Cambodian riel (KHR) and US dollars (USD). It shows how much you can spend today while keeping enough for the rest of your pay period.

## Run the prototype

Open [prototype/index.html](prototype/index.html) in a browser. The prototype runs directly from the file and includes its own HTML, CSS, and JavaScript. No installation or build step is required. The current interface uses the name **Moto Money**.

Choose **Try the demo** on the setup screen. On Tuesday, 8 December 2026, the sample dashboard shows **$7.72** left today. Tap the **Coffee** favourite to record **6,000 ៛**. At the demo rate of 4,000 ៛ per dollar, that leaves **$6.22**. Tap **Undo** to restore the original amount. Demo changes last only for that session.

To track your own money, choose **More → Demo mode → Exit demo**. First-time setup lets you enter the exchange rate, choose two monthly paydays, set a salary shortcut, and configure goals, favourites, and optional starting money.

## Daily use

- **Dashboard** shows your daily allowance, spending so far, and monthly income, expense, and balance. The allowance divides available spending money across the days left in the pay period, including today. **Left today** subtracts what you have already spent today.
- **Income and Expense** let you record money in either currency. Tap **Salary** when you receive it, or use an expense favourite for a repeat purchase. Monthly totals use USD, and each entry keeps the exchange rate used when it was recorded.
- **Goals** lets you set money aside and track progress. Saving from spending money reduces what is available for the pay period. Saving from elsewhere leaves that allowance unchanged.
- **Owed** tracks money you lend or borrow and the repayments for each person. **History** brings income, expenses, savings, and loans together in one searchable list.

The tracker uses the date in Cambodia (`Asia/Phnom_Penh`) to determine today and the current pay period.

## Save and restore your records

The prototype saves real entries in your browser’s local storage. To move records to another browser or device, choose **More → Backup → Export backup** and keep the downloaded JSON file. In the destination browser, choose **Import a backup** during setup or **More → Backup → Import backup**. Review the preview before confirming replacement of the destination’s records.

## Web app

The dashboard shows **Left today**, monthly totals, the current pay period, and a daily limit and spending chart. Use **Set starting money** to enter cash you already have when joining mid-period. Income and expense forms preview the effect on today’s allowance before saving.

To move prototype records into the web app, choose **Dashboard → Import backup**. The preview shows the account and file counts and totals. **Replace account data** applies the import to the signed-in account. Starting money and spending-related goal and loan transactions feed the daily budget. **Download original file** retrieves the latest confirmed source.

The Next.js web app lives in [frontend/](frontend/). From that directory, run `npm ci` and `npm run dev`, then open http://localhost:3000. Sign in, set your exchange rate on the dashboard, and open **Income** or **Expenses** to record money in USD or KHR. On **Expenses**, tap **Coffee** to record 6,000 ៛ or choose **Manage favourites** to change your shortcuts. The Spring Boot API stores entries in PostgreSQL and calculates monthly and category totals. See the [frontend setup guide](frontend/CLAUDE.md) for environment variables and production builds.

The Spring Boot backend lives in [backend/](backend/). Its [setup and operations guide](backend/CLAUDE.md) covers the Java 21 build, PostgreSQL setup, RSA keys, and authentication endpoints.

The budgeting formulas are in §§2–5, and the demo acceptance checks are in §12.7 of the [money tracker plan](docs/money-tracker/money-tracker-plan.md).
