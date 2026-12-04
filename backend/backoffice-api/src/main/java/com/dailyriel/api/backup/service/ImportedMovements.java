package com.dailyriel.api.backup.service;

import com.dailyriel.common.domain.BudgetMovement.Kind;
import com.fasterxml.jackson.databind.JsonNode;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

/** Reads the cash movements from an already validated prototype schema 2–4 backup. */
public record ImportedMovements(LocalDate date, Kind kind, long cents) {
    private static ImportedMovements move(JsonNode row, Kind kind, long amount) {
        return new ImportedMovements(LocalDate.parse(row.get("date").asText()), kind, amount);
    }

    public static List<ImportedMovements> read(JsonNode data) {
        var moves = new ArrayList<ImportedMovements>();
        var migratedOpenings = new HashSet<String>();
        for (var row : data.path("startingMoney")) {
            moves.add(move(row, Kind.OPENING, row.get("amount").longValue()));
            if (row.hasNonNull("legacyPeriodId")) migratedOpenings.add(row.get("legacyPeriodId").asText());
        }
        if (data.path("schemaVersion").asInt(2) < 4) {
            for (var period : data.path("periods")) {
                long opening = period.path("opening").asLong();
                if (opening > 0 && migratedOpenings.add(period.get("id").asText()))
                    moves.add(new ImportedMovements(LocalDate.parse(period.get("start").asText()), Kind.OPENING, opening));
            }
        }
        for (var row : data.path("goalEntries")) {
            long amount = row.get("amount").longValue();
            if (amount > 0 && "spending".equals(row.path("source").asText())) moves.add(move(row, Kind.GOAL_SAVED, -amount));
            if (amount < 0 && row.path("toSpending").asBoolean()) moves.add(move(row, Kind.GOAL_RETURNED, -amount));
        }
        for (var loan : data.path("loans")) {
            boolean lent = "lent".equals(loan.path("kind").asText());
            long usd = loan.get("usd").longValue();
            moves.add(move(loan, lent ? Kind.LENT : Kind.BORROWED, lent ? -usd : usd));
            for (var payment : loan.path("paybacks")) {
                long paid = payment.get("usd").longValue();
                moves.add(move(payment, lent ? Kind.RECOVERED : Kind.REPAID, lent ? paid : -paid));
            }
        }
        return moves;
    }

    public static void insert(Connection connection, long user, List<ImportedMovements> moves) throws SQLException {
        try (var statement = connection.prepareStatement("insert into budget_movements(user_id,movement_date,kind,amount_cents) values(?,?,?,?)")) {
            int pending = 0;
            for (var move : moves) {
                statement.setLong(1,user); statement.setObject(2,move.date());
                statement.setString(3,move.kind().name()); statement.setLong(4,move.cents());
                statement.addBatch();
                if (++pending == 500) { statement.executeBatch(); pending = 0; }
            }
            if (pending > 0) statement.executeBatch();
        }
    }
}
