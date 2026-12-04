package com.dailyriel.common.repository;

import com.dailyriel.common.domain.Income;
import java.time.LocalDate;
import java.util.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;

public interface IncomeRepository extends JpaRepository<Income, Long> {
    @EntityGraph(attributePaths = "category")
    List<Income> findByUserIdAndDeletedFalseAndReceivedOnBetweenOrderByReceivedOnDescIdDesc(
            long userId, LocalDate first, LocalDate last);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Income> findByUserIdAndId(long userId, long id);
    Optional<Income> findByUserIdAndRequestId(long userId, UUID requestId);
}
