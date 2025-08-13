package com.example.code_collaboration_app.jwt;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

import java.io.IOException;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtAuthFilterTest {

    @InjectMocks private JwtAuthFilter jwtAuthFilter;
    @Mock private JwtService jwtService;
    @Mock private UserDetailsService userDetailsService;
    @Mock private UserDetails userDetails;
    @Mock private FilterChain chain;
    @Mock private HttpServletRequest request;
    @Mock private HttpServletResponse response;
    @Mock private SecurityContext securityContext;
    @Mock private Authentication authentication;

    // So we're not supposed to have the when's all in BeforeEach, that was just for
    // JwtService that was really simple and everything called each other and only required 1 "main" test
    // For something like the FilterCHain that has many "paths", we separate per test

    @Test
    void testDoFilterInternalNoCookies() throws ServletException, IOException {
        when(request.getCookies()).thenReturn(null);

        jwtAuthFilter.doFilterInternal(request, response, chain);
        verify(chain).doFilter(request, response);
        verify(jwtService, never()).extractUsername(any(String.class));
        verify(userDetailsService, never()).loadUserByUsername(any(String.class));
        verify(jwtService, never()).isTokenValid(any(String.class), any(UserDetails.class));

    }

    @Test
    void testDoFilterInternalEmptyCookie() throws ServletException, IOException {
        Cookie jwtCookie = new Cookie("jwt", "");
        when(request.getCookies()).thenReturn(new Cookie[]{jwtCookie});

        jwtAuthFilter.doFilterInternal(request, response, chain);
        verify(chain).doFilter(request, response);
        verify(jwtService, never()).extractUsername(any(String.class));
        verify(userDetailsService, never()).loadUserByUsername(any(String.class));
        verify(jwtService, never()).isTokenValid(any(String.class), any(UserDetails.class));
    }

    @Test
    void testDoFilterInternalCookiesWithoutJwt() throws ServletException, IOException {
        Cookie randomCookie = new Cookie("something-random", "");
        when(request.getCookies()).thenReturn(new Cookie[]{randomCookie});

        jwtAuthFilter.doFilterInternal(request, response, chain);
        verify(chain).doFilter(request, response);
        verify(jwtService, never()).extractUsername(any(String.class));
        verify(userDetailsService, never()).loadUserByUsername(any(String.class));
        verify(jwtService, never()).isTokenValid(any(String.class), any(UserDetails.class));
    }

    @Test
    void testDoFilterInternalValidCookies() throws ServletException, IOException {
        Cookie jwtCookie = new Cookie("jwt", "mock-jwt-token");
        when(request.getCookies()).thenReturn(new Cookie[]{jwtCookie});

        when(jwtService.extractUsername(any(String.class))).thenReturn("UlyssesJohnson");
        when(userDetailsService.loadUserByUsername(any(String.class))).thenReturn(userDetails);
        when(jwtService.isTokenValid(any(String.class), any(UserDetails.class))).thenReturn(true);
        when(userDetails.getAuthorities()).thenReturn(Collections.emptyList());
        when(securityContext.getAuthentication()).thenReturn(null);
        SecurityContextHolder.setContext(securityContext);

        jwtAuthFilter.doFilterInternal(request, response, chain);
        verify(chain).doFilter(request, response);
        verify(jwtService).extractUsername("mock-jwt-token");
        verify(userDetailsService).loadUserByUsername("UlyssesJohnson");
        verify(jwtService).isTokenValid("mock-jwt-token", userDetails);

    }

    @Test
    void testDoFilterInternalValidCookiesNoUsername() throws ServletException, IOException {
        Cookie jwtCookie = new Cookie("jwt", "mock-jwt-token");
        when(request.getCookies()).thenReturn(new Cookie[]{jwtCookie});

        when(jwtService.extractUsername(any(String.class))).thenReturn(null);

        jwtAuthFilter.doFilterInternal(request, response, chain);
        verify(chain).doFilter(request, response);
        verify(jwtService).extractUsername("mock-jwt-token");
        verify(userDetailsService, never()).loadUserByUsername(any(String.class));
        verify(jwtService, never()).isTokenValid(any(String.class), any(UserDetails.class));

    }

    @Test
    void testDoFilterInternalValidCookiesTokenExpired() throws ServletException, IOException {
        Cookie jwtCookie = new Cookie("jwt", "mock-jwt-token");
        when(request.getCookies()).thenReturn(new Cookie[]{jwtCookie});

        when(jwtService.extractUsername(any(String.class))).thenReturn("UlyssesJohnson");
        when(securityContext.getAuthentication()).thenReturn(null);
        when(userDetailsService.loadUserByUsername(any(String.class))).thenReturn(userDetails);
        when(jwtService.isTokenValid(any(String.class), any(UserDetails.class))).thenReturn(false);
        SecurityContextHolder.setContext(securityContext);

        jwtAuthFilter.doFilterInternal(request, response, chain);
        verify(chain).doFilter(request, response);
        verify(jwtService).extractUsername("mock-jwt-token");
        verify(userDetailsService).loadUserByUsername(any(String.class));
        verify(jwtService).isTokenValid(any(String.class), any(UserDetails.class));

    }

    @Test
    void testDoFilterInternalValidCookiesAlreadyAuthenticated() throws ServletException, IOException {
        Cookie jwtCookie = new Cookie("jwt", "mock-jwt-token");
        when(request.getCookies()).thenReturn(new Cookie[]{jwtCookie});

        when(jwtService.extractUsername(any(String.class))).thenReturn("UlyssesJohnson");
        when(securityContext.getAuthentication()).thenReturn(authentication);
        SecurityContextHolder.setContext(securityContext);

        jwtAuthFilter.doFilterInternal(request, response, chain);
        verify(chain).doFilter(request, response);
        verify(jwtService).extractUsername("mock-jwt-token");
        verify(userDetailsService, never()).loadUserByUsername(any(String.class));
        verify(jwtService, never()).isTokenValid(any(String.class), any(UserDetails.class));

    }

}