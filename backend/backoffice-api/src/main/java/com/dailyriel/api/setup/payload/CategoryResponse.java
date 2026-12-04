package com.dailyriel.api.setup.payload;

import com.dailyriel.common.domain.Category;

public record CategoryResponse(long id, Category.Kind kind, String name, String icon, int sortOrder, boolean hidden) {
    public static CategoryResponse from(Category category) {
        return new CategoryResponse(category.getId(), category.getKind(), category.getName(),
                category.getIcon(), category.getSortOrder(), category.isHidden());
    }
}
