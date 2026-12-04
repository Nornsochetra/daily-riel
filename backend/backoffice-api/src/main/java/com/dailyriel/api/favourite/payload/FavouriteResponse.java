package com.dailyriel.api.favourite.payload;

import com.dailyriel.common.domain.*;

public record FavouriteResponse(long id, String name, long categoryId, String amount, MoneyEntry.Currency currency, int sortOrder) {
    public static FavouriteResponse from(Favourite f) {
        return new FavouriteResponse(f.getId(), f.getName(), f.getCategory().getId(),
                f.getAmount().stripTrailingZeros().toPlainString(), f.getCurrency(), f.getSortOrder());
    }
}
