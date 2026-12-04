package com.dailyriel.common.repository;

import com.dailyriel.common.domain.AccountSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountSettingsRepository extends JpaRepository<AccountSettings, Long> {}
