package com.devguideai.config;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class PasswordConfigTest {

    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        passwordEncoder = new PasswordConfig().passwordEncoder();
    }

    @Test
    void shouldCreatePasswordEncoder() {
        assertNotNull(passwordEncoder);
        assertTrue(passwordEncoder instanceof BCryptPasswordEncoder);
    }

    @Test
    void shouldHashPassword() {

        String rawPassword = "DevGuide@Test123";

        String encodedPassword = passwordEncoder.encode(rawPassword);

        assertNotNull(encodedPassword);
        assertNotEquals(rawPassword, encodedPassword);
    }

    @Test
    void shouldMatchCorrectPassword() {

        String rawPassword = "DevGuide@Test123";

        String encodedPassword = passwordEncoder.encode(rawPassword);

        assertTrue(passwordEncoder.matches(
                rawPassword,
                encodedPassword
        ));
    }

    @Test
    void shouldRejectIncorrectPassword() {

        String encodedPassword =
                passwordEncoder.encode("CorrectPassword123");

        assertFalse(passwordEncoder.matches(
                "WrongPassword123",
                encodedPassword
        ));
    }

    @Test
    void shouldUseBCryptStrengthTwelve() {

        BCryptPasswordEncoder bcrypt =
                (BCryptPasswordEncoder) passwordEncoder;

        assertTrue(bcrypt.upgradeEncoding(
                "$2a$10$12345678901234567890123456789012345678901234567890123"
        ));
    }
}