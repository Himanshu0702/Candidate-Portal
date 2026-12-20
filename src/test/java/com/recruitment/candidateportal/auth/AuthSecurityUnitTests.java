package com.recruitment.candidateportal.auth;

import com.recruitment.candidateportal.auth.security.JwtUtil;
import com.recruitment.candidateportal.auth.util.PasswordHasher;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthSecurityUnitTests {

    private static final String TEST_SECRET = "dGVzdC1qd3Qtc2VjcmV0LXNoYXJlZC1rZXktMzItYnl0ZXM=";

    @Test
    void passwordHasherStoresOnlyAnEncodedPasswordAndVerifiesIt() {
        PasswordHasher passwordHasher = new PasswordHasher(new BCryptPasswordEncoder());
        String rawPassword = "SecureTestPass123!";

        String hash = passwordHasher.hashPassword(rawPassword);

        assertNotEquals(rawPassword, hash);
        assertTrue(passwordHasher.checkPassword(rawPassword, hash));
        assertFalse(passwordHasher.checkPassword("WrongPassword123!", hash));
    }

    @Test
    void jwtUtilityValidatesValidInvalidAndExpiredTokens() {
        JwtUtil jwtUtil = new JwtUtil(TEST_SECRET);
        String validToken = jwtUtil.generateToken("test-user", Duration.ofMinutes(1));
        String expiredToken = jwtUtil.generateToken("test-user", Duration.ofMillis(1));
        try {
            Thread.sleep(10);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new AssertionError("Test interrupted while waiting for token expiry", exception);
        }

        assertTrue(jwtUtil.validateToken(validToken));
        assertFalse(jwtUtil.validateToken("not.a.jwt"));
        assertFalse(jwtUtil.validateToken(expiredToken));
    }

    @Test
    void jwtUtilityRejectsWeakSecrets() {
        assertThrows(IllegalStateException.class, () -> new JwtUtil("dG9vLXNob3J0"));
    }
}
