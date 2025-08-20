package com.example.code_collaboration_app.auth;

import com.example.code_collaboration_app.auth.dto.LoginUserDto;
import com.example.code_collaboration_app.auth.dto.RegisterUserDto;
import com.example.code_collaboration_app.auth.dto.VerifyUserDto;
import com.example.code_collaboration_app.jwt.JwtService;
import com.example.code_collaboration_app.user.Role;
import com.example.code_collaboration_app.user.User;
import com.example.code_collaboration_app.user.UserRepository;
import jakarta.servlet.http.Cookie;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.mockito.Mockito.when;


@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuthIT {
    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:latest");

    @Autowired
    TestRestTemplate restTemplate;

    @Autowired
    UserRepository userRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    JwtService jwtService;

    // since we can't really hit our OAuth endpoints, we'll need to mock
    @Autowired
    OAuth2Handler oAuth2Handler;

    @AfterEach
    void cleanup() {
        userRepository.deleteAll(); // need to clean up as using Transactional won't work when we need to selectively save users in various tests
    }

    @Test
    void shouldRegisterNewUser() {
        RegisterUserDto newUser = new RegisterUserDto("newuser", "password123", "newuser@email.com");

        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                "/auth/register",
                HttpMethod.POST,
                new HttpEntity<>(newUser),
                new ParameterizedTypeReference<>() {}
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> body = response.getBody();
        assertThat(body).containsKey("email");
        assertThat(body.get("email")).isEqualTo("newuser@email.com");
    }

    @Test
    void shouldVerifyNewUser() {

        User user = new User("new-user", "newuser@email.com", passwordEncoder.encode("password"));
        user.setVerificationCode("100000");
        user.setVerificationCodeExpiresAt(LocalDateTime.now().plusMinutes(15));
        userRepository.save(user);

        VerifyUserDto newUser = new VerifyUserDto("newuser@email.com", "100000");
        ResponseEntity<String> response = restTemplate.exchange(
                "/auth/verify",
                HttpMethod.POST,
                new HttpEntity<>(newUser),
                String.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo("User verified successfully");
    }

    @Test
    void shouldResendCodeToNewUser() {

        User user = new User("new-user", "newuser@email.com", passwordEncoder.encode("password"));
        user.setVerificationCode("100000");
        user.setVerificationCodeExpiresAt(LocalDateTime.now().plusMinutes(15));
        userRepository.save(user);

        ResponseEntity<String> response = restTemplate.exchange(
                "/auth/resend?email=newuser@email.com",
                HttpMethod.POST,
                new HttpEntity<>(null),
                String.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo("Verification code resent");
    }

    @Test
    void shouldLoginNewUser() {
        User user = new User("new-user", "newuser@email.com", passwordEncoder.encode("password"));
        user.setEnabled(true);
        userRepository.save(user);

        LoginUserDto newUser = new LoginUserDto("newuser@email.com", "password");
        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                "/auth/login",
                HttpMethod.POST,
                new HttpEntity<>(newUser),
                new ParameterizedTypeReference<>() {}
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);

        HttpHeaders headers = response.getHeaders();
        List<String> setCookies = headers.get(HttpHeaders.SET_COOKIE);
        assertThat(setCookies).isNotNull();
        assertThat(setCookies).anyMatch(s -> s.contains("jwt="));
    }

    @Test
    void shouldLogoutNewUser() {
        User user = new User("new-user", "newuser@email.com", passwordEncoder.encode("password"));
        user.setEnabled(true);
        userRepository.save(user);

        Cookie jwtCookie = new Cookie("jwt", "mock-jwt-token");
        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                "/auth/logout",
                HttpMethod.POST,
                new HttpEntity<>(new Cookie[]{jwtCookie}),
                new ParameterizedTypeReference<>() {}
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> body = response.getBody();
        assertThat(body).containsKey("message");
        assertThat(body.get("message")).isEqualTo("Logged out successfully");
    }

    @Test
    void shouldValidateSessionTokenForUser() {
        User user = new User("new-user", "newuser@email.com", passwordEncoder.encode("password"));
        user.setEnabled(true);
        userRepository.save(user);

        String jwtToken = jwtService.generateToken(user);
        HttpHeaders headers = new HttpHeaders();
        headers.add("Cookie", "jwt=" + jwtToken);

        ResponseEntity<String> response = restTemplate.exchange(
                "/auth/session",
                HttpMethod.POST,
                new HttpEntity<>(headers),
                String.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }
    @Test
    void shouldRefreshTokenForUser() {
        User user = new User("new-user", "newuser@email.com", passwordEncoder.encode("password"));
        user.setEnabled(true);
        userRepository.save(user);

        String jwtToken = jwtService.generateToken(user, 10000);
        HttpHeaders headers = new HttpHeaders();
        headers.add("Cookie", "jwt=" + jwtToken);

        ResponseEntity<String> response = restTemplate.exchange(
                "/auth/session",
                HttpMethod.POST,
                new HttpEntity<>(headers),
                String.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void shouldCreateOAuth2UserAndSetJwtCookie() throws Exception {
        Map<String, Object> attributes = new HashMap<>();
        attributes.put("email", "oauthuser@email.com");
        attributes.put("name", "OAuth User");
        attributes.put("sub", "google-id-123");

        OAuth2User oAuth2User = new DefaultOAuth2User(
                Collections.singleton(new SimpleGrantedAuthority("ROLE_USER")),
                attributes,
                "sub"
        );

        OAuth2AuthenticationToken token = new OAuth2AuthenticationToken(
                oAuth2User,
                oAuth2User.getAuthorities(),
                "google"
        );

        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        oAuth2Handler.onAuthenticationSuccess(request, response, token);

        String setCookie = response.getHeader(HttpHeaders.SET_COOKIE);
        assertThat(setCookie).isNotNull();
        assertThat(setCookie).contains("jwt=");

        User user = userRepository.findByEmail("oauthuser@email.com").orElseThrow();
        assertThat(user.getProvider()).isEqualTo("google");
    }

}