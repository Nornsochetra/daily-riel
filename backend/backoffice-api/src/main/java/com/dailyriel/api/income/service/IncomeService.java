package com.dailyriel.api.income.service;

import com.dailyriel.api.income.payload.*;
import com.dailyriel.common.api.StatusCode;
import com.dailyriel.common.domain.*;
import com.dailyriel.common.exception.BusinessException;
import com.dailyriel.common.repository.*;
import com.dailyriel.common.utils.DateTimeUtils;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class IncomeService {
    private final UserRepository users;
    private final IncomeRepository incomes;
    private final CategoryRepository categories;
    private final AccountSettingsRepository settings;

    private long owner(String email) {
        return users.findByEmail(email).orElseThrow(() -> new BusinessException(StatusCode.UNAUTHORIZED)).getId();
    }

    @Transactional(readOnly = true)
    public IncomeMonth month(String email, YearMonth month, Long categoryId) {
        var selected = month == null ? YearMonth.from(DateTimeUtils.todayInCambodia()) : month;
        var entries = incomes.findByUserIdAndDeletedFalseAndReceivedOnBetweenOrderByReceivedOnDescIdDesc(
                owner(email), selected.atDay(1), selected.atEndOfMonth());
        return IncomeMonth.from(selected, entries, categoryId);
    }

    public IncomeResponse create(String email, IncomeRequest request) {
        return insert(email, request, request.requestId());
    }

    public IncomeResponse salary(String email, UUID requestId) {
        return insert(email, null, requestId);
    }

    private IncomeResponse insert(String email, IncomeRequest request, UUID requestId) {
        // Serialize duplicate submissions with the same request ID for this account.
        long userId = users.beginFinanceWrite(email);
        if (requestId != null) {
            var existing = incomes.findByUserIdAndRequestId(userId, requestId);
            if (existing.isPresent()) return IncomeResponse.from(existing.get());
        }
        var account = settings.findById(userId).filter(s -> s.getManualKhrPerUsd() != null)
                .orElseThrow(() -> new BusinessException(StatusCode.SETUP_REQUIRED));
        var entry = new Income(userId, account.getManualKhrPerUsd(), requestId);
        if (request == null) {
            var salary = categories.findByUserIdAndKindAndName(userId, Category.Kind.INCOME, "Salary")
                    .filter(c -> !c.isHidden()).orElseThrow(() -> new BusinessException(StatusCode.INVALID_INCOME_CATEGORY));
            entry.revise(salary, DateTimeUtils.todayInCambodia(), BigDecimal.valueOf(account.getSalaryPresetCents(), 2),
                    Income.Currency.USD, "");
        } else {
            apply(entry, request);
        }
        return IncomeResponse.from(incomes.save(entry));
    }

    private void apply(Income entry, IncomeRequest request) {
        if (request.receivedOn().isAfter(DateTimeUtils.todayInCambodia()) || request.receivedOn().getYear() < 1)
            throw new BusinessException(StatusCode.INVALID_INCOME_DATE);
        if (request.currency() == Income.Currency.KHR && request.amount().stripTrailingZeros().scale() > 0)
            throw new BusinessException(StatusCode.INVALID_RIEL_AMOUNT);
        var category = categories.findByIdAndUserId(request.categoryId(), entry.getUserId())
                .filter(c -> c.getKind() == Category.Kind.INCOME)
                .filter(c -> !c.isHidden() || c.equals(entry.getCategory()))
                .orElseThrow(() -> new BusinessException(StatusCode.INVALID_INCOME_CATEGORY));
        entry.revise(category, request.receivedOn(), request.amount(), request.currency(), request.note());
    }

    private Income entry(String email, long id) {
        return incomes.findByUserIdAndId(users.beginFinanceWrite(email), id).orElseThrow(() -> new BusinessException(StatusCode.NOT_FOUND));
    }

    public IncomeResponse update(String email, long id, IncomeRequest request) {
        var entry = entry(email, id);
        if (entry.isDeleted()) throw new BusinessException(StatusCode.NOT_FOUND);
        apply(entry, request);
        return IncomeResponse.from(entry);
    }

    public void delete(String email, long id) { entry(email, id).markDeleted(true); }
    public IncomeResponse restore(String email, long id) {
        var entry = entry(email, id);
        entry.markDeleted(false);
        return IncomeResponse.from(entry);
    }
}
