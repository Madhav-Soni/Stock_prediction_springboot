package com.stockflow.prediction.security;

import com.stockflow.prediction.config.JwtProperties;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

class JwtAuthenticationFilterTest {
    private static final String SECRET = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";
    private static final String OTHER_SECRET = "MTIzNDU2Nzg5MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTI=";

    private JwtAuthenticationFilter filter;

    private static SecretKey key(String base64) {
        return Keys.hmacShaKeyFor(Decoders.BASE64.decode(base64));
    }

    private static String token(String secret, String subject, String role, long secondsFromNow) {
        Instant now = Instant.now();
        var builder = Jwts.builder()
                .subject(subject)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(secondsFromNow)));
        if (role != null) {
            builder.claim("role", role);
        }
        return builder.signWith(key(secret)).compact();
    }

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        JwtProperties properties = new JwtProperties();
        properties.setSecret(SECRET);
        filter = new JwtAuthenticationFilter(new JwtTokenService(properties));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private Authentication run(String header) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/inventory/products");
        if (header != null) {
            request.addHeader("Authorization", header);
        }
        filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());
        return SecurityContextHolder.getContext().getAuthentication();
    }

    @Test
    void validTokenAuthenticatesWithRoleAuthority() throws Exception {
        Authentication authentication = run("Bearer " + token(SECRET, "manager@stockflow.local", "MANAGER", 3600));

        assertThat(authentication).isNotNull();
        assertThat(authentication.getName()).isEqualTo("manager@stockflow.local");
        assertThat(authentication.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_MANAGER");
    }

    @Test
    void missingHeaderStaysAnonymous() throws Exception {
        assertThat(run(null)).isNull();
    }

    @Test
    void tokenWithoutRoleClaimIsRejected() throws Exception {
        assertThat(run("Bearer " + token(SECRET, "viewer@stockflow.local", null, 3600))).isNull();
    }

    @Test
    void tokenWithUnknownRoleIsRejected() throws Exception {
        assertThat(run("Bearer " + token(SECRET, "x@stockflow.local", "SUPERUSER", 3600))).isNull();
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() throws Exception {
        assertThat(run("Bearer " + token(OTHER_SECRET, "admin@stockflow.local", "ADMIN", 3600))).isNull();
    }

    @Test
    void expiredTokenIsRejected() throws Exception {
        assertThat(run("Bearer " + token(SECRET, "admin@stockflow.local", "ADMIN", -60))).isNull();
    }
}
