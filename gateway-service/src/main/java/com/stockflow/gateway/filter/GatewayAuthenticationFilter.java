package com.stockflow.gateway.filter;

import com.stockflow.gateway.security.JwtValidator;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

/**
 * Gateway Authentication Filter.
 *
 * Verifies JWT tokens directly at the API Gateway entry point.
 * Unauthorized requests to protected microservice endpoints are blocked
 * immediately with HTTP 401 before forwarding to downstream microservices.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class GatewayAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(GatewayAuthenticationFilter.class);

    private static final List<String> PUBLIC_PREFIXES = List.of(
            "/api/auth/login",
            "/api/auth/register",
            "/actuator",
            "/favicon.ico"
    );

    private final JwtValidator jwtValidator;

    public GatewayAuthenticationFilter(JwtValidator jwtValidator) {
        this.jwtValidator = jwtValidator;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        String method = request.getMethod();

        // 1. Allow HTTP OPTIONS (CORS preflight) unconditionally
        if ("OPTIONS".equalsIgnoreCase(method)) {
            filterChain.doFilter(request, response);
            return;
        }

        // 2. Allow public endpoints (login, register, health checks)
        if (isPublicPath(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        // 3. For all protected endpoints, inspect and validate the JWT token
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            reject(response, path, "Missing or malformed Authorization header. Expected 'Bearer <token>'.");
            return;
        }

        String token = authHeader.substring(7).trim();
        Claims claims = jwtValidator.validateToken(token);

        if (claims == null) {
            reject(response, path, "Token is invalid, malformed, or has expired.");
            return;
        }

        // 4. Token is valid: pass user context via request attributes
        String email = claims.getSubject();
        String role = claims.get("role", String.class);
        request.setAttribute("gateway_user_email", email);
        request.setAttribute("gateway_user_role", role);

        log.debug("Gateway authenticated user '{}' [role={}] for path '{}'", email, role, path);

        filterChain.doFilter(request, response);
    }

    private boolean isPublicPath(String path) {
        for (String prefix : PUBLIC_PREFIXES) {
            if (path.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private void reject(HttpServletResponse response, String path, String reason) throws IOException {
        log.warn("Gateway rejected unauthenticated request to '{}': {}", path, reason);
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        String json = String.format(
                "{\"timestamp\":\"%s\",\"status\":401,\"error\":\"Unauthorized\",\"message\":\"Authentication checked at API Gateway: %s\",\"path\":\"%s\"}",
                Instant.now(), reason, path
        );
        response.getWriter().write(json);
    }
}
