package com.example.auth.service;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("JwtService Unit Tests")
class JwtServiceTest {

    private JwtService jwtService;

    private static final String TEST_SECRET = "myTestSecretKeyThatIsLongEnoughForHS256Algorithm123456";
    private static final long TEST_EXPIRATION = 3600L;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secret", TEST_SECRET);
        ReflectionTestUtils.setField(jwtService, "expiration", TEST_EXPIRATION);
    }

    @Nested
    @DisplayName("Token Generation")
    class TokenGenerationTests {

        @Test
        @DisplayName("Should generate valid token for username")
        void shouldGenerateValidToken() {
            String token = jwtService.generateToken("testuser");

            assertThat(token).isNotNull();
            assertThat(token.split("\\.")).hasSize(3); // JWT has 3 parts
        }

        @Test
        @DisplayName("Should generate token with extra claims")
        void shouldGenerateTokenWithExtraClaims() {
            Map<String, Object> claims = new HashMap<>();
            claims.put("role", "ADMIN");
            claims.put("userId", 123);

            String token = jwtService.generateToken(claims, "testuser");

            assertThat(token).isNotNull();
            assertThat(jwtService.extractUsername(token)).isEqualTo("testuser");
        }

        @Test
        @DisplayName("Should generate different tokens for different users")
        void shouldGenerateDifferentTokensForDifferentUsers() {
            String token1 = jwtService.generateToken("user1");
            String token2 = jwtService.generateToken("user2");

            // Tokens for different users should be different
            assertThat(token1).isNotEqualTo(token2);
        }
    }

    @Nested
    @DisplayName("Token Extraction")
    class TokenExtractionTests {

        @Test
        @DisplayName("Should extract username from valid token")
        void shouldExtractUsername() {
            String token = jwtService.generateToken("testuser");

            String username = jwtService.extractUsername(token);

            assertThat(username).isEqualTo("testuser");
        }

        @Test
        @DisplayName("Should throw exception for malformed token")
        void shouldThrowExceptionForMalformedToken() {
            assertThatThrownBy(() -> jwtService.extractUsername("invalid.token"))
                    .isInstanceOf(MalformedJwtException.class);
        }

        @Test
        @DisplayName("Should throw exception for token with invalid signature")
        void shouldThrowExceptionForInvalidSignature() {
            String token = jwtService.generateToken("testuser");
            // Tamper with the token
            String tamperedToken = token.substring(0, token.length() - 5) + "xxxxx";

            assertThatThrownBy(() -> jwtService.extractUsername(tamperedToken))
                    .isInstanceOf(SignatureException.class);
        }
    }

    @Nested
    @DisplayName("Token Validation")
    class TokenValidationTests {

        @Test
        @DisplayName("Should validate token for correct username")
        void shouldValidateTokenForCorrectUsername() {
            String token = jwtService.generateToken("testuser");

            boolean isValid = jwtService.isTokenValid(token, "testuser");

            assertThat(isValid).isTrue();
        }

        @Test
        @DisplayName("Should invalidate token for wrong username")
        void shouldInvalidateTokenForWrongUsername() {
            String token = jwtService.generateToken("testuser");

            boolean isValid = jwtService.isTokenValid(token, "anotheruser");

            assertThat(isValid).isFalse();
        }

        @Test
        @DisplayName("Should detect expired token")
        void shouldDetectExpiredToken() {
            // Create service with very short expiration
            JwtService shortLivedService = new JwtService();
            ReflectionTestUtils.setField(shortLivedService, "secret", TEST_SECRET);
            ReflectionTestUtils.setField(shortLivedService, "expiration", -1L); // Already expired

            String token = shortLivedService.generateToken("testuser");

            assertThatThrownBy(() -> shortLivedService.isTokenValid(token, "testuser"))
                    .isInstanceOf(ExpiredJwtException.class);
        }
    }

    @Nested
    @DisplayName("Expiration Time")
    class ExpirationTimeTests {

        @Test
        @DisplayName("Should return configured expiration time")
        void shouldReturnExpirationTime() {
            long expirationTime = jwtService.getExpirationTime();

            assertThat(expirationTime).isEqualTo(TEST_EXPIRATION);
        }
    }
}
