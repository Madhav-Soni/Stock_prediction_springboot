package com.stockflow.auth.security;

import com.stockflow.auth.config.JwtProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {
    private JwtService jwtService;
    private UserDetails userDetails;

    @BeforeEach
    void setUp() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret("MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=");
        properties.setExpirationSeconds(3600);
        jwtService = new JwtService(properties);
        userDetails = User.withUsername("manager@stockflow.local")
                .password("not-used-in-this-test")
                .roles("MANAGER")
                .build();
    }

    @Test
    void generatedTokenContainsTheExpectedUsernameAndIsValid() {
        String token = jwtService.generateToken(userDetails);

        assertThat(jwtService.extractUsername(token)).isEqualTo("manager@stockflow.local");
        assertThat(jwtService.isTokenValid(token, userDetails)).isTrue();
        assertThat(jwtService.extractRole(token)).isEqualTo("MANAGER");
    }
}
