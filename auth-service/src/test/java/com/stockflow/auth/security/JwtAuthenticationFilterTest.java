package com.stockflow.auth.security;

import com.stockflow.auth.config.JwtProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwtAuthenticationFilterTest {
    private static final String SECRET = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";
    private static final String OTHER_SECRET = "MTIzNDU2Nzg5MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTI=";

    private JwtService jwtService;
    private UserDetailsService userDetailsService;
    private JwtAuthenticationFilter filter;
    private UserDetails viewer;

    private static JwtService serviceWith(String secret) {
        JwtProperties properties = new JwtProperties();
        properties.setSecret(secret);
        properties.setExpirationSeconds(3600);
        return new JwtService(properties);
    }

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        jwtService = serviceWith(SECRET);
        userDetailsService = mock(UserDetailsService.class);
        filter = new JwtAuthenticationFilter(jwtService, userDetailsService);
        viewer = User.withUsername("viewer@stockflow.local").password("x").roles("VIEWER").build();
        when(userDetailsService.loadUserByUsername("viewer@stockflow.local")).thenReturn(viewer);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private Authentication run(String authorizationHeader) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/auth/me");
        if (authorizationHeader != null) {
            request.addHeader("Authorization", authorizationHeader);
        }
        filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());
        return SecurityContextHolder.getContext().getAuthentication();
    }

    @Test
    void viewerTokenAuthenticatesWithViewerAuthority() throws Exception {
        Authentication authentication = run("Bearer " + jwtService.generateToken(viewer));

        assertThat(authentication).isNotNull();
        assertThat(authentication.getName()).isEqualTo("viewer@stockflow.local");
        assertThat(authentication.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_VIEWER");
    }

    @Test
    void requestWithoutAuthorizationHeaderStaysAnonymous() throws Exception {
        assertThat(run(null)).isNull();
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() throws Exception {
        String forged = serviceWith(OTHER_SECRET).generateToken(viewer);

        assertThat(run("Bearer " + forged)).isNull();
    }
}
