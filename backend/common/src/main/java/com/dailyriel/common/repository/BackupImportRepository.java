package com.dailyriel.common.repository;

import com.dailyriel.common.domain.BackupImport;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BackupImportRepository extends JpaRepository<BackupImport, Long> {
    boolean existsByUserIdAndConfirmedIdIsNotNull(long userId);
}
