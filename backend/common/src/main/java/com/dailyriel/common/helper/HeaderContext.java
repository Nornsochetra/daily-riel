package com.dailyriel.common.helper;

import com.dailyriel.common.api.ApiCommon;
import java.time.Instant;

public final class HeaderContext {
    private static final ThreadLocal<ApiCommon> CURRENT = new ThreadLocal<>();

    private HeaderContext() {}

    public static void set(String apiId, String requestId) {
        CURRENT.set(new ApiCommon(apiId, requestId, Instant.now()));
    }

    public static ApiCommon current() { return CURRENT.get(); }

    public static void clear() { CURRENT.remove(); }
}
