package com.sjsu.securephone.theftdetector;

import android.util.Base64;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.spec.KeySpec;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

final class PasswordHasher {
    private static final int SALT_BYTES = 16;
    private static final int PBKDF2_ITERATIONS = 120000;
    private static final int PBKDF2_KEY_BITS = 256;
    static final String KDF_PBKDF2 = "pbkdf2-sha1";
    static final String KDF_LEGACY_SHA256 = "sha256";

    private PasswordHasher() {
    }

    static String newSalt() {
        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        return Base64.encodeToString(salt, Base64.NO_WRAP);
    }

    static String hash(String password, String saltBase64) {
        try {
            byte[] salt = Base64.decode(saltBase64, Base64.NO_WRAP);
            KeySpec spec = new PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS);
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1");
            byte[] hashed = factory.generateSecret(spec).getEncoded();
            return Base64.encodeToString(hashed, Base64.NO_WRAP);
        } catch (Exception e) {
            throw new IllegalStateException("Unable to hash password", e);
        }
    }

    static boolean matches(String password, String saltBase64, String expectedHash) {
        return matches(password, saltBase64, expectedHash, KDF_PBKDF2);
    }

    static boolean matches(String password, String saltBase64, String expectedHash, String kdf) {
        if (password == null || saltBase64 == null || expectedHash == null) {
            return false;
        }
        try {
            String actualHash;
            if (KDF_LEGACY_SHA256.equals(kdf)) {
                actualHash = legacySha256(password, saltBase64);
            } else {
                actualHash = hash(password, saltBase64);
            }
            return MessageDigest.isEqual(
                    actualHash.getBytes("UTF-8"),
                    expectedHash.getBytes("UTF-8"));
        } catch (Exception e) {
            return false;
        }
    }

    private static String legacySha256(String password, String saltBase64) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        digest.update(Base64.decode(saltBase64, Base64.NO_WRAP));
        byte[] hashed = digest.digest(password.getBytes("UTF-8"));
        return Base64.encodeToString(hashed, Base64.NO_WRAP);
    }
}
