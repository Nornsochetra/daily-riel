package com.dailyriel.common.repository;

import com.dailyriel.common.domain.Category;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    Optional<Category> findByIdAndUserId(long id, long userId);
    Optional<Category> findByUserIdAndKindAndName(long userId, Category.Kind kind, String name);
    List<Category> findAllByUserIdOrderByKindAscSortOrderAscIdAsc(long userId);
}
