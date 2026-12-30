package com.sjsu.securephone.theftdetector;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.ByteBuffer;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

final class SecurePrefs {
    private static final String PREFS_NAME = "secure_phone_encrypted_prefs";
    private static final String KEY_ALIAS = "secure_phone_aes_gcm";
    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final int GCM_IV_BYTES = 12;
    private static final int GCM_TAG_BITS = 128;

    private SecurePrefs() {
    }

    static synchronized String getString(Context context, String key, String defaultValue) {
        String stored = prefs(context).getString(key, null);
        if (stored == null) {
            return defaultValue;
        }
        try {
            return decrypt(stored);
        } catch (Exception e) {
            return defaultValue;
        }
    }

    static synchronized void putString(Context context, String key, String value) {
        if (value == null) {
            remove(context, key);
            return;
        }
        try {
            prefs(context).edit().putString(key, encrypt(value)).commit();
        } catch (Exception e) {
            throw new IllegalStateException("Unable to store secure preference", e);
        }
    }

    static synchronized boolean getBoolean(Context context, String key, boolean defaultValue) {
        String value = getString(context, key, null);
        if (value == null) {
            return defaultValue;
        }
        return Boolean.parseBoolean(value);
    }

    static synchronized void putBoolean(Context context, String key, boolean value) {
        putString(context, key, Boolean.toString(value));
    }

    static synchronized int getInt(Context context, String key, int defaultValue) {
        String value = getString(context, key, null);
        if (value == null) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    static synchronized void putInt(Context context, String key, int value) {
        putString(context, key, Integer.toString(value));
    }

    static synchronized long getLong(Context context, String key, long defaultValue) {
        String value = getString(context, key, null);
        if (value == null) {
            return defaultValue;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    static synchronized void putLong(Context context, String key, long value) {
        putString(context, key, Long.toString(value));
    }

    static synchronized void remove(Context context, String key) {
        prefs(context).edit().remove(key).commit();
    }

    static synchronized void clear(Context context) {
        prefs(context).edit().clear().commit();
    }

    static void wipeLegacyPlaintextPrefs(Context context) {
        SharedPreferences legacy = context.getSharedPreferences(
                context.getString(R.string.preference_file_key), Context.MODE_PRIVATE);
        legacy.edit().clear().commit();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    private static String encrypt(String plaintext) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey());
        byte[] iv = cipher.getIV();
        byte[] ciphertext = cipher.doFinal(plaintext.getBytes("UTF-8"));
        ByteBuffer buffer = ByteBuffer.allocate(iv.length + ciphertext.length);
        buffer.put(iv);
        buffer.put(ciphertext);
        return Base64.encodeToString(buffer.array(), Base64.NO_WRAP);
    }

    private static String decrypt(String encoded) throws Exception {
        byte[] packed = Base64.decode(encoded, Base64.NO_WRAP);
        ByteBuffer buffer = ByteBuffer.wrap(packed);
        byte[] iv = new byte[GCM_IV_BYTES];
        buffer.get(iv);
        byte[] ciphertext = new byte[buffer.remaining()];
        buffer.get(ciphertext);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), new GCMParameterSpec(GCM_TAG_BITS, iv));
        return new String(cipher.doFinal(ciphertext), "UTF-8");
    }

    private static SecretKey getOrCreateKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
        keyStore.load(null);
        if (keyStore.containsAlias(KEY_ALIAS)) {
            return (SecretKey) keyStore.getKey(KEY_ALIAS, null);
        }
        KeyGenerator keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);
        keyGenerator.init(new KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build());
        return keyGenerator.generateKey();
    }
}
