package com.devguideai.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import com.devguideai.dto.LoginRequest;
import com.devguideai.dto.LoginResponse;
import com.devguideai.entity.User;
import com.devguideai.repository.UserRepository;

class AuthServiceTest {

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private JwtEncoder jwtEncoder;
    private AuthService authService;
    private User user;

    @BeforeEach
    void setUp() {

        userRepository = org.mockito.Mockito.mock(UserRepository.class);
        passwordEncoder = org.mockito.Mockito.mock(PasswordEncoder.class);
        jwtEncoder = org.mockito.Mockito.mock(JwtEncoder.class);

        authService = new AuthService(
                userRepository,
                passwordEncoder,
                jwtEncoder,
                "devguide-ai",
                900
        );

        user = new User();
        user.setId(42L);
        user.setFullName("Test User");
        user.setEmail("test@example.com");
        user.setPasswordHash("encoded-password");
        user.setRole("CUSTOMER");

        Jwt jwt = Jwt.withTokenValue("mock-access-token")
                .header("alg", "HS256")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(900))
                .build();

        when(jwtEncoder.encode(any(JwtEncoderParameters.class)))
                .thenReturn(jwt);
    }

    @Test
    void shouldLoginSuccessfullyAndNormalizeEmail() {

        LoginRequest request = new LoginRequest();
        request.setEmail("  TEST@EXAMPLE.COM  ");
        request.setPassword("CorrectPassword123");

        when(userRepository.findByEmailIgnoreCase("test@example.com"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(
                "CorrectPassword123",
                "encoded-password"))
                .thenReturn(true);

        LoginResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals("mock-access-token", response.accessToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals(900, response.expiresIn());
        assertEquals(42L, response.id());
        assertEquals("Test User", response.fullName());
        assertEquals("test@example.com", response.email());
        assertEquals("CUSTOMER", response.role());

        verify(userRepository)
                .findByEmailIgnoreCase("test@example.com");
    }

    @Test
    void shouldRejectIncorrectPassword() {

        LoginRequest request = new LoginRequest();
        request.setEmail("test@example.com");
        request.setPassword("WrongPassword");

        when(userRepository.findByEmailIgnoreCase("test@example.com"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(
                "WrongPassword",
                "encoded-password"))
                .thenReturn(false);

        assertThrows(
                BadCredentialsException.class,
                () -> authService.login(request)
        );

        org.mockito.Mockito.verifyNoInteractions(jwtEncoder);
    }

    @Test
    void shouldRejectUnknownEmail() {

        LoginRequest request = new LoginRequest();
        request.setEmail("unknown@example.com");
        request.setPassword("SomePassword123");

        when(userRepository.findByEmailIgnoreCase("unknown@example.com"))
                .thenReturn(Optional.empty());

        assertThrows(
                BadCredentialsException.class,
                () -> authService.login(request)
        );

        org.mockito.Mockito.verifyNoInteractions(passwordEncoder);
        org.mockito.Mockito.verifyNoInteractions(jwtEncoder);
    }

    @Test
    void shouldIncludeCorrectClaimsInGeneratedJwt() {

        LoginRequest request = new LoginRequest();
        request.setEmail("test@example.com");
        request.setPassword("CorrectPassword123");

        when(userRepository.findByEmailIgnoreCase("test@example.com"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(
                "CorrectPassword123",
                "encoded-password"))
                .thenReturn(true);

        authService.login(request);

        ArgumentCaptor<JwtEncoderParameters> captor =
                ArgumentCaptor.forClass(JwtEncoderParameters.class);

        verify(jwtEncoder).encode(captor.capture());

        var claims = captor.getValue().getClaims();

        assertEquals("devguide-ai", claims.getClaimAsString("iss"));
        assertEquals("test@example.com", claims.getSubject());
        assertEquals(42L, ((Number) claims.getClaim("userId")).longValue());
        assertEquals("Test User", claims.getClaim("fullName"));
        assertEquals(List.of("CUSTOMER"), claims.getClaim("roles"));
        assertNotNull(claims.getIssuedAt());
        assertNotNull(claims.getExpiresAt());
    }
}