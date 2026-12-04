package com.dailyriel.common.api;

import com.dailyriel.common.helper.HeaderContext;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(ApiStatus status, T data, ApiCommon common, ApiError error) {
    public static <T> ApiResponse<T> success(StatusCode code, T data) {
        return new ApiResponse<>(new ApiStatus(code, code.getMessage()), data, HeaderContext.current(), null);
    }

    public static ApiResponse<Void> failure(StatusCode code, List<ApiErrorDetail> details) {
        return new ApiResponse<>(new ApiStatus(code, code.getMessage()), null, HeaderContext.current(),
                new ApiError(code.getType(), details));
    }
}
