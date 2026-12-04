package com.dailyriel.common.filter;

import com.dailyriel.common.annotation.ApiId;
import com.dailyriel.common.helper.HeaderContext;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.springframework.web.util.ServletRequestPathUtils;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class ApiIdValidationFilter extends OncePerRequestFilter {
    private final RequestMappingHandlerMapping mappings;

    public ApiIdValidationFilter(@Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping mappings) {
        this.mappings = mappings;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        String requestId = request.getHeader("X-Request-Id");
        if (requestId == null || !requestId.matches("[A-Za-z0-9._-]{1,100}")) requestId = UUID.randomUUID().toString();
        String apiId = null;
        try {
            ServletRequestPathUtils.parseAndCache(request);
            var mapping = mappings.getHandler(request);
            if (mapping != null && mapping.getHandler() instanceof HandlerMethod handler) {
                ApiId id = handler.getMethodAnnotation(ApiId.class);
                if (id == null) id = handler.getBeanType().getAnnotation(ApiId.class);
                if (id != null) apiId = id.value();
                else if (handler.getBeanType().getName().startsWith("com.dailyriel")) log.warn("Missing API ID on {}", handler.getMethod().getName());
            }
        } catch (Exception ignored) {
            // MVC owns routing errors, including unsupported methods.
        }
        HeaderContext.set(apiId, requestId);
        response.setHeader("X-Request-Id", requestId);
        try { chain.doFilter(request, response); }
        finally { HeaderContext.clear(); }
    }
}
