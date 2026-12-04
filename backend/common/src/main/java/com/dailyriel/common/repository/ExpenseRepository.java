package com.dailyriel.common.repository;

import com.dailyriel.common.domain.Expense;
import java.time.LocalDate;
import java.util.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {
    @EntityGraph(attributePaths = "category")
    List<Expense> findByUserIdAndDeletedFalseAndSpentOnBetweenOrderBySpentOnDescIdDesc(
            long userId, LocalDate first, LocalDate last);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Expense> findByUserIdAndId(long userId, long id);
    Optional<Expense> findByUserIdAndRequestId(long userId, UUID requestId);
}
