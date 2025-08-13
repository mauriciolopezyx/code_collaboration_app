package com.example.code_collaboration_app.jwt;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtServiceTest {

    @InjectMocks private JwtService jwtService;
    @Mock private UserDetails userDetails;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(jwtService, "secretKey", "iRSiiLBBsJqxhUImawgLo58h3rtN6jRUArW+kTUANzGL+m/+lEjTByZoawXHhtm0QpUYjEQer0zHyFV7KNYNLg==");
        ReflectionTestUtils.setField(jwtService, "jwtExpiration", 1800000);
    }

    @Test
    void testTokenValid() {

        when(userDetails.getUsername()).thenReturn("UlyssesJohnson");

        String token = jwtService.generateToken(userDetails);
        assertThat(token).isNotNull();
        assertThat(token).isNotEmpty();

        Boolean isValidToken = jwtService.isTokenValid(token, userDetails);
        assertThat(isValidToken).isTrue();

        String extractedUsername = jwtService.extractUsername(token);
        assertThat(extractedUsername).isEqualTo("UlyssesJohnson");

        long globalExpiration = jwtService.getExpirationTime();
        Instant relativeExpiration = jwtService.extractRelativeExpiration(token);
    }

    @Test
    void testTokenExpired() {
        when(userDetails.getUsername()).thenReturn("UlyssesJohnson");

        String token = jwtService.generateToken(userDetails, -1);
        assertThat(token).isNotNull();
        assertThat(token).isNotEmpty();

        Boolean isValidToken = jwtService.isTokenValid(token, userDetails);
        assertThat(isValidToken).isFalse();

        String extractedUsername = jwtService.extractUsername(token);
        assertThat(extractedUsername).isBlank();
    }

}