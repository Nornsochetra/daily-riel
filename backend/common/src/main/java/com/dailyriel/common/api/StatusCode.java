package com.dailyriel.common.api;

import org.springframework.http.HttpStatus;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum StatusCode {
    SUCCESS(HttpStatus.OK, ErrorType.NONE, "Success"),
    CREATED(HttpStatus.CREATED, ErrorType.NONE, "Created"),
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, ErrorType.VALIDATION, "Invalid request"),
    OPENING_DATE_CHANGED(HttpStatus.CONFLICT, ErrorType.BUSINESS, "The date changed. Reload the dashboard before updating starting money"),
    INVALID_BACKUP(HttpStatus.BAD_REQUEST, ErrorType.VALIDATION, "Invalid Moto Money backup"),
    NEWER_BACKUP(HttpStatus.BAD_REQUEST, ErrorType.VALIDATION, "This backup was made by a newer version"),
    BACKUP_PREVIEW_CHANGED(HttpStatus.CONFLICT, ErrorType.BUSINESS, "The account, file, or preview changed. Preview the file again"),
    SETUP_REQUIRED(HttpStatus.CONFLICT, ErrorType.BUSINESS, "Set the exchange rate in Account setup first"),
    INVALID_INCOME_CATEGORY(HttpStatus.BAD_REQUEST, ErrorType.VALIDATION, "Choose an income category from your account"),
    INVALID_INCOME_DATE(HttpStatus.BAD_REQUEST, ErrorType.VALIDATION, "Choose a date on or before today"),
    INVALID_RIEL_AMOUNT(HttpStatus.BAD_REQUEST, ErrorType.VALIDATION, "Enter a whole number of riel"),
    INVALID_EXPENSE_CATEGORY(HttpStatus.BAD_REQUEST, ErrorType.VALIDATION, "Choose an expense category from your account"),
    INVALID_EXPENSE_DATE(HttpStatus.BAD_REQUEST, ErrorType.VALIDATION, "Choose a date on or before today"),
    FAVOURITES_CHANGED(HttpStatus.CONFLICT, ErrorType.BUSINESS, "The favourites list changed. Reload it and try again"),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, ErrorType.AUTH, "Invalid credentials"),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, ErrorType.AUTH, "Authentication required"),
    FORBIDDEN(HttpStatus.FORBIDDEN, ErrorType.AUTH, "Access denied"),
    NOT_FOUND(HttpStatus.NOT_FOUND, ErrorType.BUSINESS, "Resource not found"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, ErrorType.BUSINESS, "Internal server error");

    private final HttpStatus httpStatus;
    private final ErrorType type;
    private final String message;
}
