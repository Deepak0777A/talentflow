package com.talentflow.api_gateway.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Explicitly ordered right after {@link RateLimitFilter} so auth is fully resolved before anything
 * downstream that makes decisions based on the outcome — notably {@link CacheControlFilter}/
 * {@link ScopedEtagFilter}, which must never run (and thus never add caching headers) for a request this
 * filter rejects.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 2)
public class JwtAuthFilter extends OncePerRequestFilter {

    @Value("${jwt.secret}")
    private String jwtSecret;

    private static final Set<String> PUBLIC_AUTH_POSTS = Set.of(
            "/api/auth/register",
            "/api/auth/login",
            "/api/auth/refresh",
            "/api/auth/logout",
            "/api/auth/password-reset/request",
            "/api/auth/password-reset/confirm"
    );
    private static final Set<String> ACTUATOR_PATHS = Set.of(
            "/actuator/health",
            "/actuator/info",
            "/actuator/prometheus"
    );
    private static final Set<String> USER_ROLES = Set.of("JOB_SEEKER", "RECRUITER", "ADMIN");

    // Avatars are rendered via <img src>, which cannot send an Authorization header,
    // so this specific GET is allowed through unauthenticated regardless of the
    // blanket auth requirement below.
    private static final Pattern PUBLIC_AVATAR_PATH = Pattern.compile("^/api/users/\\d+/avatar$");

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();

        // Allow public endpoints
        if (("POST".equals(request.getMethod()) && PUBLIC_AUTH_POSTS.contains(path))
                || ACTUATOR_PATHS.contains(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        if ("GET".equalsIgnoreCase(request.getMethod()) && PUBLIC_AVATAR_PATH.matcher(path).matches()) {
            filterChain.doFilter(request, response);
            return;
        }

        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            response.sendError(HttpStatus.UNAUTHORIZED.value(), "Missing Authorization header");
            return;
        }

        String token = authHeader.substring(7);

        try {
            SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes());
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            String role = claims.get("role", String.class);
            if (role == null || !USER_ROLES.contains(role) || Long.parseLong(claims.getSubject()) <= 0) {
                response.sendError(HttpStatus.UNAUTHORIZED.value(), "Invalid access token");
                return;
            }
            request.setAttribute("userId", claims.getSubject());
            request.setAttribute("role", role);

        } catch (Exception e) {
            response.sendError(HttpStatus.UNAUTHORIZED.value(), "Invalid or expired token");
            return;
        }

        filterChain.doFilter(request, response);
    }
}
