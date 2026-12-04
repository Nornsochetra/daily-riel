package com.dailyriel.common.api;

import java.time.Instant;

public record ApiCommon(String apiId, String requestId, Instant timestamp) {}
