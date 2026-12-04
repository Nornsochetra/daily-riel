package com.dailyriel.common.repository;

import com.dailyriel.common.domain.User;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);

    // Serialize issuance, renewal and logout so a refresh token can only be used once.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.email = :email")
    Optional<User> lockByEmail(@Param("email") String email);

    // A restore preview is valid only until the next financial write on this account.
    default long beginFinanceWrite(String email) {
        var user = lockByEmail(email).orElseThrow(() -> new com.dailyriel.common.exception.BusinessException(
                com.dailyriel.common.api.StatusCode.UNAUTHORIZED));
        user.markFinanceChanged();
        return user.getId();
    }
}
