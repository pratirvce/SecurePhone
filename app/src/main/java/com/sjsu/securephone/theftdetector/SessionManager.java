package com.sjsu.securephone.theftdetector;

import android.content.Context;
import android.text.TextUtils;
import android.util.Patterns;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

final class SessionManager {
    static final int MAX_FAILED_ATTEMPTS = 5;
    static final long BASE_LOCKOUT_MS = 30000L;

    private SessionManager() {
    }

    static boolean isAuthenticated(Context context) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user != null && SecurePrefs.getBoolean(context, key(context, R.string.preference_logged_on_key), false);
    }

    static String currentUid() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user == null ? null : user.getUid();
    }

    static String currentEmail(Context context) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null && !TextUtils.isEmpty(user.getEmail())) {
            return user.getEmail();
        }
        return SecurePrefs.getString(context, key(context, R.string.preferences_email_key), "");
    }

    static void startSession(Context context, String email, String password) {
        String salt = PasswordHasher.newSalt();
        SecurePrefs.putString(context, key(context, R.string.preferences_email_key), email);
        SecurePrefs.putString(context, key(context, R.string.preferences_password_salt), salt);
        SecurePrefs.putString(context, key(context, R.string.preferences_password_hash), PasswordHasher.hash(password, salt));
        SecurePrefs.putString(context, key(context, R.string.preferences_password_kdf), PasswordHasher.KDF_PBKDF2);
        SecurePrefs.putBoolean(context, key(context, R.string.preference_logged_on_key), true);
        SecurePrefs.putBoolean(context, key(context, R.string.preference_allow_power_key), false);
        SecurePrefs.putBoolean(context, key(context, R.string.preference_require_unlock_key), false);
        SecurePrefs.putInt(context, key(context, R.string.preferences_failed_attempts), 0);
        SecurePrefs.putLong(context, key(context, R.string.preferences_lockout_until), 0L);
        SecurePrefs.remove(context, key(context, R.string.preferences_password));
        SecurePrefs.remove(context, key(context, R.string.preferences_device_id));
        SecurePrefs.wipeLegacyPlaintextPrefs(context);
    }

    static void endSession(Context context) {
        FirebaseAuth.getInstance().signOut();
        SecurePrefs.clear(context);
        SecurePrefs.wipeLegacyPlaintextPrefs(context);
    }

    static boolean isEmailValid(String email) {
        return email != null && Patterns.EMAIL_ADDRESS.matcher(email).matches();
    }

    static boolean isPasswordValid(String password) {
        if (password == null || password.length() < 8) {
            return false;
        }
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (Character.isLetter(c)) {
                hasLetter = true;
            } else if (Character.isDigit(c)) {
                hasDigit = true;
            }
        }
        return hasLetter && hasDigit;
    }

    static boolean isLockedOut(Context context) {
        return lockoutRemainingMs(context) > 0;
    }

    static long lockoutRemainingMs(Context context) {
        long until = SecurePrefs.getLong(context, key(context, R.string.preferences_lockout_until), 0L);
        return Math.max(0L, until - System.currentTimeMillis());
    }

    static void recordFailedUnlock(Context context) {
        int attempts = SecurePrefs.getInt(context, key(context, R.string.preferences_failed_attempts), 0) + 1;
        SecurePrefs.putInt(context, key(context, R.string.preferences_failed_attempts), attempts);
        if (attempts >= MAX_FAILED_ATTEMPTS) {
            int extra = attempts - MAX_FAILED_ATTEMPTS;
            long lockout = BASE_LOCKOUT_MS * (1L << Math.min(extra, 4));
            SecurePrefs.putLong(context, key(context, R.string.preferences_lockout_until), System.currentTimeMillis() + lockout);
        }
    }

    static void recordSuccessfulUnlock(Context context) {
        SecurePrefs.putInt(context, key(context, R.string.preferences_failed_attempts), 0);
        SecurePrefs.putLong(context, key(context, R.string.preferences_lockout_until), 0L);
        SecurePrefs.putBoolean(context, key(context, R.string.preference_require_unlock_key), false);
    }

    static boolean verifyLocalPassword(Context context, String password) {
        String salt = SecurePrefs.getString(context, key(context, R.string.preferences_password_salt), null);
        String storedHash = SecurePrefs.getString(context, key(context, R.string.preferences_password_hash), null);
        String kdf = SecurePrefs.getString(context, key(context, R.string.preferences_password_kdf), PasswordHasher.KDF_PBKDF2);
        if (salt == null || storedHash == null) {
            return false;
        }
        if (!PasswordHasher.matches(password, salt, storedHash, kdf)) {
            return false;
        }
        if (!PasswordHasher.KDF_PBKDF2.equals(kdf)) {
            String newSalt = PasswordHasher.newSalt();
            SecurePrefs.putString(context, key(context, R.string.preferences_password_salt), newSalt);
            SecurePrefs.putString(context, key(context, R.string.preferences_password_hash), PasswordHasher.hash(password, newSalt));
            SecurePrefs.putString(context, key(context, R.string.preferences_password_kdf), PasswordHasher.KDF_PBKDF2);
        }
        return true;
    }

    private static String key(Context context, int resId) {
        return context.getString(resId);
    }
}
