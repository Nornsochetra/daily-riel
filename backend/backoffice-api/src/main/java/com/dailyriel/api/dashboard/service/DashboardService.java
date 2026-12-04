package com.dailyriel.api.dashboard.service;

import com.dailyriel.api.dashboard.payload.DashboardResponse;
import com.dailyriel.api.dashboard.payload.DashboardResponse.*;
import com.dailyriel.api.dashboard.payload.EntryPreview;
import com.dailyriel.common.api.StatusCode;
import com.dailyriel.common.domain.AccountSettings;
import com.dailyriel.common.domain.BudgetMovement.Kind;
import com.dailyriel.common.domain.Category;
import com.dailyriel.common.domain.MoneyEntry;
import com.dailyriel.common.exception.BusinessException;
import com.dailyriel.common.repository.*;
import com.dailyriel.common.utils.DateTimeUtils;
import java.math.BigInteger;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
@RequiredArgsConstructor
public class DashboardService {
    private static final BigInteger ZERO = BigInteger.ZERO;
    private final UserRepository users;
    private final AccountSettingsRepository settings;
    private final JdbcTemplate db;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public DashboardResponse snapshot(String email, LocalDate date) {
        long owner = users.findByEmail(email).orElseThrow(() -> new BusinessException(StatusCode.UNAUTHORIZED)).getId();
        var account = settings.findById(owner).orElseGet(() -> new AccountSettings(owner));
        var period = PayPeriod.containing(date, account.getFirstPayday(), account.getSecondPayday());
        var month = YearMonth.from(date);
        var from = period.start().isBefore(month.atDay(1)) ? period.start() : month.atDay(1);
        var incomes = dailyTotals(owner, "incomes", "received_on", from, month.atEndOfMonth());
        var expenses = dailyTotals(owner, "expenses", "spent_on", from, month.atEndOfMonth());
        var moves = new HashMap<LocalDate,BigInteger>();
        var byKind = new EnumMap<Kind,BigInteger>(Kind.class);
        var manualOpening = new HashMap<LocalDate,BigInteger>();
        db.query("""
                select movement_date, kind, sum(amount_cents) from budget_movements
                where user_id=? and movement_date between ? and ? group by movement_date,kind
                """, (RowCallbackHandler) row -> {
                    var day = row.getObject(1,LocalDate.class);
                    var kind = Kind.valueOf(row.getString(2));
                    var value = row.getBigDecimal(3).toBigIntegerExact();
                    moves.merge(day,value,BigInteger::add);
                    byKind.merge(kind,value,BigInteger::add);
                    if (kind == Kind.MANUAL_OPENING) manualOpening.put(day,value);
                },owner,period.start(),date);

        var periodIncome = ZERO;
        var periodSpent = ZERO;
        var remaining = ZERO;
        var pool = ZERO;
        var limit = ZERO;
        var chart = new ArrayList<Day>();
        for (LocalDate day=period.start(); !day.isAfter(date); day=day.plusDays(1)) {
            var income = incomes.getOrDefault(day,ZERO);
            var spent = expenses.getOrDefault(day,ZERO);
            periodIncome = periodIncome.add(income);
            periodSpent = periodSpent.add(spent);
            pool = remaining.add(income).add(moves.getOrDefault(day,ZERO));
            limit = dailyLimit(pool,ChronoUnit.DAYS.between(day,period.next()));
            remaining = pool.subtract(spent);
            chart.add(new Day(day,limit.toString(),spent.toString()));
        }
        var spentToday = expenses.getOrDefault(date,ZERO);
        var left = limit.subtract(spentToday);
        var rate = account.getManualKhrPerUsd();
        // The accompanying riel amount represents spendable cash and rounds down in 100-riel steps.
        String approx = rate == null ? null : left.max(ZERO).multiply(BigInteger.valueOf(rate))
                .divide(BigInteger.valueOf(10000)).multiply(BigInteger.valueOf(100)).toString();
        var opening = byKind.getOrDefault(Kind.OPENING,ZERO).add(byKind.getOrDefault(Kind.MANUAL_OPENING,ZERO));
        var loan = byKind.getOrDefault(Kind.BORROWED,ZERO).add(byKind.getOrDefault(Kind.LENT,ZERO))
                .add(byKind.getOrDefault(Kind.REPAID,ZERO)).add(byKind.getOrDefault(Kind.RECOVERED,ZERO));
        boolean paydayReminder = date.equals(period.start()) && Boolean.FALSE.equals(db.queryForObject("""
                select exists(select 1 from incomes i join categories c on c.id=i.category_id
                where i.user_id=? and not i.deleted and i.received_on=? and c.name='Salary')
                """, Boolean.class,owner,date));
        var budget = new Period(period.start(),period.next().minusDays(1),period.next(),
                (int)ChronoUnit.DAYS.between(date,period.next()),periodIncome.toString(),periodSpent.toString(),opening.toString(),
                byKind.getOrDefault(Kind.GOAL_SAVED,ZERO).negate().toString(),byKind.getOrDefault(Kind.GOAL_RETURNED,ZERO).toString(),
                loan.toString(),remaining.toString(),pool.toString(),limit.toString(),spentToday.toString(),left.toString(),approx,
                remaining.negate().max(ZERO).toString(),left.signum()>=0 && left.multiply(BigInteger.valueOf(5)).compareTo(limit)<0,
                periodIncome.signum()==0 && pool.signum()<=0 && remaining.signum()>=0,manualOpening.getOrDefault(date,ZERO).toString());
        var monthIncome = monthTotal(incomes,month);
        var monthExpense = monthTotal(expenses,month);
        return new DashboardResponse(date,new Month(monthIncome.toString(),monthExpense.toString(),
                monthIncome.subtract(monthExpense).toString()),budget,paydayReminder,chart);
    }

    private Map<LocalDate,BigInteger> dailyTotals(long owner,String table,String column,LocalDate from,LocalDate to) {
        var totals = new HashMap<LocalDate,BigInteger>();
        db.query("select "+column+", sum(amount_usd_cents) from "+table+" where user_id=? and not deleted and "
                +column+" between ? and ? group by "+column, (RowCallbackHandler) row ->
                totals.put(row.getObject(1,LocalDate.class),row.getBigDecimal(2).toBigIntegerExact()),owner,from,to);
        return totals;
    }
    private static BigInteger monthTotal(Map<LocalDate,BigInteger> values,YearMonth month) {
        return values.entrySet().stream().filter(e -> YearMonth.from(e.getKey()).equals(month))
                .map(Map.Entry::getValue).reduce(ZERO,BigInteger::add);
    }

    private static BigInteger dailyLimit(BigInteger pool, long daysLeft) {
        return pool.max(ZERO).divide(BigInteger.valueOf(daysLeft));
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public EntryPreview.Result preview(String email, EntryPreview change, LocalDate today) {
        boolean income = change.kind() == Category.Kind.INCOME;
        if (change.date().isAfter(today) || change.date().getYear() < 1)
            throw new BusinessException(income ? StatusCode.INVALID_INCOME_DATE : StatusCode.INVALID_EXPENSE_DATE);
        if (change.currency() == MoneyEntry.Currency.KHR && change.amount().stripTrailingZeros().scale() > 0)
            throw new BusinessException(StatusCode.INVALID_RIEL_AMOUNT);
        var period = snapshot(email,today).period();
        long owner = users.findByEmail(email).orElseThrow().getId();
        var pool = new BigInteger(period.poolCents());
        var spent = new BigInteger(period.spentTodayCents());
        int rate;
        if (change.id() != null) {
            String source = income ? "received_on from incomes" : "spent_on from expenses";
            record Old(LocalDate date,long cents,int rate) {}
            var old = db.query("select amount_usd_cents,khr_per_usd,"+source+" where id=? and user_id=? and not deleted",
                    (rs,n)->new Old(rs.getObject(3,LocalDate.class),rs.getLong(1),rs.getInt(2)),change.id(),owner)
                    .stream().findFirst().orElseThrow(()->new BusinessException(StatusCode.NOT_FOUND));
            rate = old.rate();
            if (!old.date().isBefore(period.start()) && !old.date().isAfter(today)) {
                var cents = BigInteger.valueOf(old.cents());
                if (income) pool = pool.subtract(cents);
                else if (old.date().equals(today)) spent = spent.subtract(cents);
                else pool = pool.add(cents);
            }
        } else {
            rate = settings.findById(owner).map(AccountSettings::getManualKhrPerUsd)
                    .orElseThrow(()->new BusinessException(StatusCode.SETUP_REQUIRED));
        }
        if (!change.date().isBefore(period.start())) {
            var cents = BigInteger.valueOf(MoneyEntry.usdCents(change.amount(), change.currency(), rate));
            if (income) pool = pool.add(cents);
            else if (change.date().equals(today)) spent = spent.add(cents);
            else pool = pool.subtract(cents);
        }
        return new EntryPreview.Result(period.leftTodayCents(),
                dailyLimit(pool,period.daysLeft()).subtract(spent).toString());
    }

    @Transactional
    public void setStartingMoney(String email,LocalDate date,long cents) {
        if (!DateTimeUtils.todayInCambodia().equals(date)) throw new BusinessException(StatusCode.OPENING_DATE_CHANGED);
        long owner = users.beginFinanceWrite(email);
        db.update("delete from budget_movements where user_id=? and movement_date=? and kind='MANUAL_OPENING'",owner,date);
        if (cents>0) db.update("insert into budget_movements(user_id,movement_date,kind,amount_cents) values(?,?,'MANUAL_OPENING',?)",
                owner,date,cents);
    }
}
