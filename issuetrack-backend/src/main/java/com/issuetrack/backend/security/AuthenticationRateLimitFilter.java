package com.issuetrack.backend.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class AuthenticationRateLimitFilter
        extends OncePerRequestFilter {

    private final AuthenticationRateLimiter rateLimiter;

    private static final RequestMatcher LOGIN =
            PathPatternRequestMatcher.withDefaults()
                    .matcher(HttpMethod.POST, "/api/auth/login");

    private static final RequestMatcher REGISTER =
            PathPatternRequestMatcher.withDefaults()
                    .matcher(HttpMethod.POST, "/api/auth/register");

    public AuthenticationRateLimitFilter(
            AuthenticationRateLimiter rateLimiter) {
        this.rateLimiter = rateLimiter;
    }

    @Override
    protected boolean shouldNotFilter(
            HttpServletRequest request) {
        return !LOGIN.matches(request)
                && !REGISTER.matches(request);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        AuthenticationRateLimiter.Decision decision;

        if (LOGIN.matches(request)) {
            decision = rateLimiter.checkLogin(
                    request.getParameter("email")
            );
        } else {
            decision = rateLimiter.checkRegistration();
        }

        if (decision.allowed()) {
            filterChain.doFilter(request, response);
            return;
        }

        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        response.setHeader(
                HttpHeaders.RETRY_AFTER,
                Long.toString(decision.retryAfterSeconds())
        );

        response.getWriter().write(
                "{\"message\":\"Too many requests. Please try again later.\"}"
        );
    }
}