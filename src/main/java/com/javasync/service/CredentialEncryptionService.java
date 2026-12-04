
package com.javasync.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

@Service
public class CredentialEncryptionService {

    private static final String PREFIX = "enc:v1:";
    private static final int NONCE_LENGTH = 12;
    private static final int TAG_LENGTH_BITS = 128;

    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${JAVASYNC_ENCRYPTION_KEY:}")
    private String encodedKey;

    public String encrypt(String plainText) {

        if (plainText == null || plainText.isEmpty()) {
            return plainText;
        }

        // Prevent accidental double encryption.
        if (plainText.startsWith(PREFIX)) {
            return plainText;
        }

        try {
            byte[] nonce = new byte[NONCE_LENGTH];
            secureRandom.nextBytes(nonce);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");

            cipher.init(
                    Cipher.ENCRYPT_MODE,
                    getSecretKey(),
                    new GCMParameterSpec(TAG_LENGTH_BITS, nonce)
            );

            byte[] encryptedBytes =
                    cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));

            byte[] combined = new byte[nonce.length + encryptedBytes.length];

            System.arraycopy(nonce, 0, combined, 0, nonce.length);
            System.arraycopy(
                    encryptedBytes, 0,
                    combined, nonce.length,
                    encryptedBytes.length
            );

            String result = PREFIX
                    + Base64.getEncoder().encodeToString(combined);

            if (result.length() > 2048) {
                throw new IllegalArgumentException(
                        "Credential is too long to encrypt"
                );
            }

            return result;

        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException(
                    "Could not encrypt credential", ex
            );
        }
    }

    public String decryptIfEncrypted(String value) {

        if (value == null || value.isEmpty()) {
            return value;
        }

        // Support credentials saved before encryption was introduced.
        if (!value.startsWith(PREFIX)) {
            return value;
        }

        try {
            byte[] combined = Base64.getDecoder().decode(
                    value.substring(PREFIX.length())
            );

            if (combined.length <= NONCE_LENGTH) {
                throw new IllegalArgumentException(
                        "Invalid encrypted credential"
                );
            }

            byte[] nonce = new byte[NONCE_LENGTH];
            byte[] encryptedBytes =
                    new byte[combined.length - NONCE_LENGTH];

            System.arraycopy(
                    combined, 0, nonce, 0, NONCE_LENGTH
            );

            System.arraycopy(
                    combined, NONCE_LENGTH,
                    encryptedBytes, 0, encryptedBytes.length
            );

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");

            cipher.init(
                    Cipher.DECRYPT_MODE,
                    getSecretKey(),
                    new GCMParameterSpec(TAG_LENGTH_BITS, nonce)
            );

            byte[] decryptedBytes = cipher.doFinal(encryptedBytes);

            return new String(
                    decryptedBytes, StandardCharsets.UTF_8
            );

        } catch (GeneralSecurityException | IllegalArgumentException ex) {
            throw new IllegalStateException(
                    "Could not decrypt credential. Check the encryption key.",
                    ex
            );
        }
    }

    private SecretKeySpec getSecretKey() {

        if (encodedKey == null || encodedKey.isBlank()) {
            throw new IllegalStateException(
                    "JAVASYNC_ENCRYPTION_KEY environment variable is not configured"
            );
        }

        try {
            byte[] keyBytes = Base64.getDecoder().decode(encodedKey);

            if (keyBytes.length != 32) {
                throw new IllegalStateException(
                        "JAVASYNC_ENCRYPTION_KEY must decode to exactly 32 bytes"
                );
            }

            return new SecretKeySpec(keyBytes, "AES");

        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException(
                    "JAVASYNC_ENCRYPTION_KEY must be a valid Base64-encoded 32-byte key",
                    ex
            );
        }
    }
}
