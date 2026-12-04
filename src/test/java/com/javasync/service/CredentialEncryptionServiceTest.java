package com.javasync.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class CredentialEncryptionServiceTest {

    private CredentialEncryptionService encryptionService;

    private final String testKey =
            Base64.getEncoder().encodeToString(new byte[32]);

    @BeforeEach
    void setUp() {
        encryptionService = new CredentialEncryptionService();

        ReflectionTestUtils.setField(
                encryptionService,
                "encodedKey",
                testKey
        );
    }

    @Test
    void shouldEncryptAndDecryptCredential() {
        String original = "test-password-123";

        String encrypted = encryptionService.encrypt(original);

        assertNotEquals(original, encrypted);
        assertTrue(encrypted.startsWith("enc:v1:"));

        String decrypted =
                encryptionService.decryptIfEncrypted(encrypted);

        assertEquals(original, decrypted);
    }

    @Test
    void shouldGenerateDifferentCiphertextForSamePlaintext() {
        String original = "test-password-123";

        String first = encryptionService.encrypt(original);
        String second = encryptionService.encrypt(original);

        assertNotEquals(first, second);

        assertEquals(
                original,
                encryptionService.decryptIfEncrypted(first)
        );

        assertEquals(
                original,
                encryptionService.decryptIfEncrypted(second)
        );
    }

    @Test
    void shouldHandleNullAndEmptyValues() {
        assertNull(encryptionService.encrypt(null));
        assertEquals("", encryptionService.encrypt(""));
    }

    @Test
    void shouldSupportExistingPlaintextCredentials() {
        String plaintext = "legacy-password";

        assertEquals(
                plaintext,
                encryptionService.decryptIfEncrypted(plaintext)
        );
    }

    @Test
    void shouldRejectIncorrectEncryptionKey() {
        String encrypted =
                encryptionService.encrypt("secret-value");

        CredentialEncryptionService wrongService =
                new CredentialEncryptionService();

        String wrongKey =
                Base64.getEncoder().encodeToString(new byte[32]);

        // Use a different valid 32-byte key.
        byte[] differentKey = new byte[32];
        differentKey[0] = 1;

        wrongKey = Base64.getEncoder()
                .encodeToString(differentKey);

        ReflectionTestUtils.setField(
                wrongService,
                "encodedKey",
                wrongKey
        );

        assertThrows(
                IllegalStateException.class,
                () -> wrongService.decryptIfEncrypted(encrypted)
        );
    }
}