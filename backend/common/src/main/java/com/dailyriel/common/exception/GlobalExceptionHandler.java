package com.dailyriel.common.exception;

import com.dailyriel.common.api.*;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.ErrorResponse;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
    private ResponseEntity<ApiResponse<Void>> respond(StatusCode code, List<ApiErrorDetail> details) {
        return ResponseEntity.status(code.getHttpStatus()).body(ApiResponse.failure(code, details));
    }

    @ExceptionHandler(BusinessException.class)
    ResponseEntity<ApiResponse<Void>> business(BusinessException ex) {
        return respond(ex.getCode(), ex.getDetail() == null ? List.of() : List.of(ex.getDetail()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiResponse<Void>> validation(MethodArgumentNotValidException ex) {
        var fields = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> new ApiErrorDetail(e.getField(), e.getDefaultMessage())).toList();
        return respond(StatusCode.VALIDATION_ERROR, fields);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MaxUploadSizeExceededException.class})
    ResponseEntity<ApiResponse<Void>> invalidInput(Exception ex) {
        return respond(StatusCode.VALIDATION_ERROR, List.of());
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ApiResponse<Void>> forbidden() { return respond(StatusCode.FORBIDDEN, List.of()); }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ApiResponse<Void>> missing() { return respond(StatusCode.NOT_FOUND, List.of()); }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiResponse<Void>> unexpected(Exception ex) {
        if (ex instanceof ErrorResponse web && web.getStatusCode().is4xxClientError()) {
            return ResponseEntity.status(web.getStatusCode()).headers(web.getHeaders())
                    .body(ApiResponse.failure(StatusCode.VALIDATION_ERROR, List.of()));
        }
        log.error("Request failed", ex);
        return respond(StatusCode.INTERNAL_ERROR, List.of());
    }
}
