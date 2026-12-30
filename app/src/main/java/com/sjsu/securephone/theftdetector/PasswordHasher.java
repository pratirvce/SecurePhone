package com.sjsu.securephone.theftdetector;

import android.util.Base64;

import java.security.MessageDigest;
import java.security.SecureRandom;

final class PasswordHasher {
    private static final int SALT_BYTES = 16;

    private PasswordHasher() {
    }

    static String newSalt() {
        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        return Base64.encodeToString(salt, Base64.NO_WRAP);
    }

    static String hash(String password, String saltBase64) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(Base64.decode(saltBase64, Base64.NO_WRAP));
            byte[] hashed = digest.digest(password.getBytes("UTF-8"));
            return Base64.encodeToString(hashed, Base64.NO_WRAP);
        } catch (Exception e) {
            throw new IllegalStateException("Unable to hash password", e);
        }
    }

    static boolean matches(String password, String saltBase64, String expectedHash) {
        if (password == null || saltBase64 == null || expectedHash == null) {
            return false;
        }
        try {
            String actualHash = hash(password, saltBase64);
            return MessageDigest.isEqual(
                    actualHash.getBytes("UTF-8"),
                    expectedHash.getBytes("UTF-8"));
        } catch (Exception e) {
            return false;
        }
    }
}
