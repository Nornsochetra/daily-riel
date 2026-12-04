package com.dailyriel.common.repository;

import com.dailyriel.common.domain.Favourite;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface FavouriteRepository extends JpaRepository<Favourite, Long> {
    @EntityGraph(attributePaths = "category")
    List<Favourite> findByUserIdAndRemovedFalseOrderBySortOrderAscIdAsc(long userId);
    Optional<Favourite> findByIdAndUserIdAndRemovedFalse(long id, long userId);
}
