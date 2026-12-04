package com.dailyriel.common.api;

import org.springframework.http.ResponseEntity;

public abstract class BaseController {
    protected <T> ResponseEntity<ApiResponse<T>> ok(T data) {
        return ResponseEntity.ok(ApiResponse.success(StatusCode.SUCCESS, data));
    }

    protected <T> ResponseEntity<ApiResponse<T>> created(T data) {
        return ResponseEntity.status(201).body(ApiResponse.success(StatusCode.CREATED, data));
    }

    protected ResponseEntity<ApiResponse<EmptyJsonResponse>> noContent() {
        return ok(new EmptyJsonResponse());
    }
}
