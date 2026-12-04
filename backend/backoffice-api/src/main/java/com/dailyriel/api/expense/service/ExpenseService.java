package com.dailyriel.api.expense.service;

import com.dailyriel.api.expense.payload.*;
import com.dailyriel.common.api.StatusCode;
import com.dailyriel.common.domain.*;
import com.dailyriel.common.exception.BusinessException;
import com.dailyriel.common.repository.*;
import com.dailyriel.common.utils.DateTimeUtils;
import java.math.BigInteger;
import java.time.YearMonth;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class ExpenseService {
    private final UserRepository users;
    private final ExpenseRepository expenses;
    private final FavouriteRepository favourites;
    private final CategoryRepository categories;
    private final AccountSettingsRepository settings;

    private long owner(String email) {
        return users.findByEmail(email).orElseThrow(() -> new BusinessException(StatusCode.UNAUTHORIZED)).getId();
    }

    @Transactional(readOnly = true)
    public ExpenseMonth month(String email, YearMonth month, Long categoryId) {
        var today = DateTimeUtils.todayInCambodia();
        var current = YearMonth.from(today);
        var selected = month == null ? current : month;
        long userId = owner(email);
        var entries = expenses.findByUserIdAndDeletedFalseAndSpentOnBetweenOrderBySpentOnDescIdDesc(
                userId, selected.atDay(1), selected.atEndOfMonth());
        var todayRows = current.equals(selected) ? entries :
                expenses.findByUserIdAndDeletedFalseAndSpentOnBetweenOrderBySpentOnDescIdDesc(userId, today, today);
        var todayTotal = todayRows.stream().filter(row -> row.getSpentOn().equals(today))
                .map(row -> BigInteger.valueOf(row.getAmountUsdCents())).reduce(BigInteger.ZERO, BigInteger::add);
        return ExpenseMonth.from(selected, entries, categoryId, todayTotal.toString());
    }

    public ExpenseResponse create(String email, ExpenseRequest request) {
        return insert(email, request, request.favouriteId(), request.requestId());
    }

    public ExpenseResponse recordFavourite(String email, long favouriteId, UUID requestId) {
        return insert(email, null, favouriteId, requestId);
    }

    private ExpenseResponse insert(String email, ExpenseRequest request, Long favouriteId, UUID requestId) {
        // Serialize duplicate submissions with the same request ID for this account.
        long userId = users.beginFinanceWrite(email);
        if (requestId != null) {
            var existing = expenses.findByUserIdAndRequestId(userId, requestId);
            if (existing.isPresent()) return ExpenseResponse.from(existing.get());
        }
        var account = settings.findById(userId).filter(s -> s.getManualKhrPerUsd() != null)
                .orElseThrow(() -> new BusinessException(StatusCode.SETUP_REQUIRED));
        var entry = new Expense(userId, account.getManualKhrPerUsd(), requestId);
        if (request == null) {
            var fav = favourite(userId, favouriteId);
            if (fav.getCategory().isHidden()) throw new BusinessException(StatusCode.INVALID_EXPENSE_CATEGORY);
            entry.revise(fav.getCategory(), DateTimeUtils.todayInCambodia(), fav.getAmount(), fav.getCurrency(), fav.getName());
            entry.setFavouriteId(fav.getId());
        } else {
            apply(entry, request);
        }
        return ExpenseResponse.from(expenses.save(entry));
    }

    private Favourite favourite(long userId, long id) {
        return favourites.findByIdAndUserIdAndRemovedFalse(id, userId).orElseThrow(() -> new BusinessException(StatusCode.NOT_FOUND));
    }

    private void apply(Expense entry, ExpenseRequest request) {
        if (request.spentOn().isAfter(DateTimeUtils.todayInCambodia()) || request.spentOn().getYear() < 1)
            throw new BusinessException(StatusCode.INVALID_EXPENSE_DATE);
        if (request.currency() == Expense.Currency.KHR && request.amount().stripTrailingZeros().scale() > 0)
            throw new BusinessException(StatusCode.INVALID_RIEL_AMOUNT);
        var category = categories.findByIdAndUserId(request.categoryId(), entry.getUserId())
                .filter(c -> c.getKind() == Category.Kind.EXPENSE)
                .filter(c -> !c.isHidden() || c.equals(entry.getCategory()))
                .orElseThrow(() -> new BusinessException(StatusCode.INVALID_EXPENSE_CATEGORY));
        if (request.favouriteId() != null && !request.favouriteId().equals(entry.getFavouriteId())) {
            favourite(entry.getUserId(), request.favouriteId());
        }
        entry.setFavouriteId(request.favouriteId());
        entry.revise(category, request.spentOn(), request.amount(), request.currency(), request.note());
    }

    private Expense entry(String email, long id) {
        return expenses.findByUserIdAndId(users.beginFinanceWrite(email), id).orElseThrow(() -> new BusinessException(StatusCode.NOT_FOUND));
    }

    public ExpenseResponse update(String email, long id, ExpenseRequest request) {
        var entry = entry(email, id);
        if (entry.isDeleted()) throw new BusinessException(StatusCode.NOT_FOUND);
        apply(entry, request);
        return ExpenseResponse.from(entry);
    }

    public void delete(String email, long id) { entry(email, id).markDeleted(true); }
    public ExpenseResponse restore(String email, long id) {
        var entry = entry(email, id);
        entry.markDeleted(false);
        return ExpenseResponse.from(entry);
    }
}
