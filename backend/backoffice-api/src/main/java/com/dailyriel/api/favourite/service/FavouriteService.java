package com.dailyriel.api.favourite.service;

import com.dailyriel.api.favourite.payload.*;
import com.dailyriel.api.setup.service.AccountSetupService;
import com.dailyriel.common.api.StatusCode;
import com.dailyriel.common.domain.*;
import com.dailyriel.common.exception.BusinessException;
import com.dailyriel.common.repository.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class FavouriteService {
    private final AccountSetupService setup;
    private final UserRepository users;
    private final FavouriteRepository favourites;
    private final CategoryRepository categories;

    public List<FavouriteResponse> list(String email) {
        return favourites.findByUserIdAndRemovedFalseOrderBySortOrderAscIdAsc(setup.getOrInitialize(email).getUserId())
                .stream().map(FavouriteResponse::from).toList();
    }

    // All list changes share the owner's lock, including assigning new positions.
    private long lockOwner(String email) {
        return users.beginFinanceWrite(email);
    }

    private Favourite active(long userId, long id) {
        return favourites.findByIdAndUserIdAndRemovedFalse(id, userId)
                .orElseThrow(() -> new BusinessException(StatusCode.NOT_FOUND));
    }

    public FavouriteResponse save(String email, Long id, FavouriteRequest request) {
        long userId = lockOwner(email);
        setup.getOrInitialize(email);
        if (request.currency() == MoneyEntry.Currency.KHR && request.amount().stripTrailingZeros().scale() > 0)
            throw new BusinessException(StatusCode.INVALID_RIEL_AMOUNT);
        var category = categories.findByIdAndUserId(request.categoryId(), userId)
                .filter(c -> c.getKind() == Category.Kind.EXPENSE && !c.isHidden())
                .orElseThrow(() -> new BusinessException(StatusCode.INVALID_EXPENSE_CATEGORY));
        Favourite item;
        if (id == null) {
            var existing = favourites.findByUserIdAndRemovedFalseOrderBySortOrderAscIdAsc(userId);
            int next = existing.isEmpty() ? 0 : existing.getLast().getSortOrder() + 1;
            item = new Favourite(userId, next);
        } else {
            item = active(userId, id);
        }
        item.revise(request.name(), request.amount(), request.currency(), category);
        return FavouriteResponse.from(favourites.save(item));
    }

    public void remove(String email, long id) { active(lockOwner(email), id).remove(); }

    public List<FavouriteResponse> reorder(String email, List<Long> ids) {
        long userId = lockOwner(email);
        var current = favourites.findByUserIdAndRemovedFalseOrderBySortOrderAscIdAsc(userId);
        Map<Long, Favourite> byId = new HashMap<>();
        current.forEach(f -> byId.put(f.getId(), f));
        if (ids.size() != current.size() || !new HashSet<>(ids).equals(byId.keySet()))
            throw new BusinessException(StatusCode.FAVOURITES_CHANGED);
        for (int i = 0; i < ids.size(); i++) byId.get(ids.get(i)).moveTo(i);
        return ids.stream().map(byId::get).map(FavouriteResponse::from).toList();
    }
}
