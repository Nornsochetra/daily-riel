package com.dailyriel.common.api;

import java.util.List;
public record ApiError(ErrorType type, List<ApiErrorDetail> details) {}
