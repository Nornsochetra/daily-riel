package com.dailyriel.api.setup.service;

import com.dailyriel.api.setup.payload.*;
import com.dailyriel.common.api.StatusCode;
import com.dailyriel.common.domain.*;
import com.dailyriel.common.exception.BusinessException;
import com.dailyriel.common.repository.*;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class AccountSetupService {
    private final UserRepository users;
    private final AccountSettingsRepository settings;
    private final CategoryRepository categories;
    private final FavouriteRepository favourites;

    public SettingsResponse settings(String email) {
        return SettingsResponse.from(getOrInitialize(email));
    }

    public SettingsResponse update(String email, SettingsRequest request) {
        users.beginFinanceWrite(email);
        var account = getOrInitialize(email);
        account.update(request.paydayDays().getFirst(), request.paydayDays().getLast(),
                request.salaryPresetCents(), request.manualKhrPerUsd());
        return SettingsResponse.from(account);
    }

    public List<CategoryResponse> categories(String email) {
        var account = getOrInitialize(email);
        return categories.findAllByUserIdOrderByKindAscSortOrderAscIdAsc(account.getUserId()).stream()
                .map(CategoryResponse::from).toList();
    }

    public AccountSettings getOrInitialize(String email) {
        var user = users.findByEmail(email).orElseThrow(() -> new BusinessException(StatusCode.UNAUTHORIZED));
        return settings.findById(user.getId()).orElseGet(() -> {
            // Both endpoints can be the first request. Seed once under the owning user's row lock.
            var owner = users.lockByEmail(email).orElseThrow(() -> new BusinessException(StatusCode.UNAUTHORIZED));
            return settings.findById(owner.getId()).orElseGet(() -> {
                owner.markFinanceChanged();
                return initialize(owner.getId());
            });
        });
    }

    private AccountSettings initialize(long userId) {
        var account = settings.save(new AccountSettings(userId));
        var defaults = categories.saveAll(defaultCategories(userId));
        var coffeeCategory = defaults.stream().filter(c -> c.getKind() == Category.Kind.EXPENSE && c.getName().equals("Coffee/Drinks"))
                .findFirst().orElseThrow();
        var coffee = new Favourite(userId, 0);
        coffee.revise("Coffee", java.math.BigDecimal.valueOf(6000), MoneyEntry.Currency.KHR, coffeeCategory);
        favourites.save(coffee);
        return account;
    }

    public static List<Category> defaultCategories(long userId) {
        return List.of(
                new Category(userId, Category.Kind.INCOME, "Salary", "wallet", 0),
                new Category(userId, Category.Kind.INCOME, "OT", "clock", 1),
                new Category(userId, Category.Kind.INCOME, "Bonus", "award", 2),
                new Category(userId, Category.Kind.INCOME, "Gift / family", "gift", 3),
                new Category(userId, Category.Kind.INCOME, "Other", "circle-ellipsis", 4),
                new Category(userId, Category.Kind.EXPENSE, "Food", "utensils", 0),
                new Category(userId, Category.Kind.EXPENSE, "Coffee/Drinks", "coffee", 1),
                new Category(userId, Category.Kind.EXPENSE, "Transport/Fuel", "fuel", 2),
                new Category(userId, Category.Kind.EXPENSE, "Phone card/Internet", "smartphone", 3),
                new Category(userId, Category.Kind.EXPENSE, "Shopping", "shopping-bag", 4),
                new Category(userId, Category.Kind.EXPENSE, "Health", "heart-pulse", 5),
                new Category(userId, Category.Kind.EXPENSE, "Family", "users", 6),
                new Category(userId, Category.Kind.EXPENSE, "Fun", "gamepad-2", 7),
                new Category(userId, Category.Kind.EXPENSE, "Other", "circle-ellipsis", 8));
    }
}
