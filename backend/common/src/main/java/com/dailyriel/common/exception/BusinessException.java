package com.dailyriel.common.exception;

import com.dailyriel.common.api.StatusCode;
import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException {
    private final StatusCode code;
    private final com.dailyriel.common.api.ApiErrorDetail detail;

    public BusinessException(StatusCode code) {
        this(code, null);
    }

    public BusinessException(StatusCode code, com.dailyriel.common.api.ApiErrorDetail detail) {
        super(detail == null ? code.getMessage() : detail.message());
        this.code = code;
        this.detail = detail;
    }
}
