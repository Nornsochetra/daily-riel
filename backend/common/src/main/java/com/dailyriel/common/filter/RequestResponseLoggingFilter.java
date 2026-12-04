package com.dailyriel.common.filter;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 5)
public class RequestResponseLoggingFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        long started = System.nanoTime();
        try { chain.doFilter(request, response); }
        finally {
            log.info("{} {} {} {}ms requestId={}", request.getMethod(), request.getRequestURI(),
                    response.getStatus(), TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started),
                    response.getHeader("X-Request-Id"));
        }
    }
}
