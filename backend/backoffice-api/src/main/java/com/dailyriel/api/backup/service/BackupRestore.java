package com.dailyriel.api.backup.service;

import com.dailyriel.api.setup.service.AccountSetupService;
import com.dailyriel.common.domain.*;
import jakarta.persistence.EntityManager;
import java.sql.Date;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class BackupRestore {
    private final EntityManager entities;
    private final JdbcTemplate db;

    Map<String,Long> currentCounts(long userId) {
        return Map.of("incomes",count("incomes","and not deleted",userId), "expenses",count("expenses","and not deleted",userId),
                "favourites",count("favourites","and not removed",userId),
                "incomeCategories",count("categories","and kind = 'INCOME'",userId),
                "expenseCategories",count("categories","and kind = 'EXPENSE'",userId),
                "startingMoney",count("budget_movements","and kind in ('OPENING','MANUAL_OPENING')",userId));
    }
    private long count(String table,String condition,long userId) {
        return db.queryForObject("select count(*) from " + table + " where user_id = ? " + condition,Long.class,userId);
    }

    void replace(long userId, PrototypeBackup backup) {
        // Remove dependants first. Authentication and every other account are outside these tables.
        for (String table : List.of("expenses","incomes","favourites","categories","budget_movements"))
            db.update("delete from " + table + " where user_id = ?", userId);
        var settings = entities.find(AccountSettings.class, userId);
        if (settings == null) {
            settings = new AccountSettings(userId);
            entities.persist(settings);
        }
        settings.update(backup.firstPayday(), backup.secondPayday(), backup.salary(), backup.rate());
        var defaults = AccountSetupService.defaultCategories(userId);
        var categories = new EnumMap<Category.Kind, Map<String,Category>>(Category.Kind.class);
        for (var kind : Category.Kind.values()) {
            var lookup = new HashMap<String,Category>();
            categories.put(kind,lookup);
            int position = 0;
            for (var pair : backup.categories().get(kind).entrySet()) {
                String icon = defaults.stream().filter(c -> c.getKind()==kind && c.getName().equals(pair.getKey()))
                        .map(Category::getIcon).findFirst().orElse("circle-ellipsis");
                var category = new Category(userId,kind,pair.getKey(),icon,position++);
                category.setHidden(pair.getValue());
                entities.persist(category);
                lookup.put(category.getName(),category);
            }
        }
        int position = 0;
        var expenseCategories = categories.get(Category.Kind.EXPENSE);
        for (var shortcut:backup.favourites()) {
            var favourite = new Favourite(userId,position++);
            favourite.revise(shortcut.name(),shortcut.amount(),shortcut.currency(),expenseCategories.get(shortcut.category()));
            entities.persist(favourite);
        }
        entities.flush();
        insertRows("incomes","received_on",userId,backup.incomes(),categories.get(Category.Kind.INCOME));
        insertRows("expenses","spent_on",userId,backup.expenses(),expenseCategories);
        db.execute((org.springframework.jdbc.core.ConnectionCallback<Void>) connection -> {
            ImportedMovements.insert(connection, userId, backup.movements());
            return null;
        });
    }

    private void insertRows(String table,String dateColumn,long userId,List<PrototypeBackup.Row> rows,Map<String,Category> categories) {
        // The prototype records both the original amount and the settled USD cents. Restore those cents verbatim.
        String sql = "insert into " + table + " (user_id,category_id," + dateColumn
                + ",amount,currency,khr_per_usd,amount_usd_cents,note,deleted,created_at,updated_at)"
                + " values (?,?,?,?,?,?,?,?,false,current_timestamp,current_timestamp)";
        if (!rows.isEmpty()) db.batchUpdate(sql,rows,500,(ps,row)->{
            ps.setLong(1,userId);ps.setLong(2,categories.get(row.category()).getId());ps.setDate(3,Date.valueOf(row.date()));
            ps.setBigDecimal(4,row.amount());ps.setString(5,row.currency().name());ps.setInt(6,row.rate());
            ps.setLong(7,row.usdCents());ps.setString(8,row.note());
        });
    }
}
