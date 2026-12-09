package io.lapassion.persistence;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Cryptographic helper for hashing tenant API keys before storage or lookup (SHA-256 hex). */
public final class ApiKeyHasher {

    private ApiKeyHasher() {}

    public static String sha256Hex(String rawApiKey) {
        if (rawApiKey == null || rawApiKey.isBlank()) {
            throw new IllegalArgumentException("rawApiKey must not be blank");
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawApiKey.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
        }
    }

    public static String extractPrefix(String rawApiKey) {
        if (rawApiKey == null) {
            return "";
        }
        return rawApiKey.length() <= 16 ? rawApiKey : rawApiKey.substring(0, 16);
    }
}
