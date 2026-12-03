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

## Project plan

The budgeting formulas are in §§2–5, and the demo acceptance checks are in §12.7 of the [money tracker plan](docs/money-tracker/money-tracker-plan.md).
