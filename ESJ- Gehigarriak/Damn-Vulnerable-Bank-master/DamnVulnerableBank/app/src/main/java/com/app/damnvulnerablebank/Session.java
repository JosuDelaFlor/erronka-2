package com.app.damnvulnerablebank;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

final class Session {
    private static final String KEY = "bank-session-v1";
    private static final long LIFETIME_MS = 15 * 60 * 1000L;

    private Session() {}

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("secure-session", Context.MODE_PRIVATE);
    }

    private static SecretKey key() throws GeneralSecurityException, java.io.IOException {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        SecretKey existing = (SecretKey) store.getKey(KEY, null);
        if (existing != null) return existing;
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(KEY,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build());
        return generator.generateKey();
    }

    static boolean save(Context context, String token, boolean admin) {
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key());
            byte[] encrypted = cipher.doFinal(token.getBytes(StandardCharsets.UTF_8));
            return prefs(context).edit()
                    .putString("iv", Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP))
                    .putString("token", Base64.encodeToString(encrypted, Base64.NO_WRAP))
                    .putBoolean("admin", admin)
                    .putLong("expires", System.currentTimeMillis() + LIFETIME_MS)
                    .commit();
        } catch (GeneralSecurityException | java.io.IOException e) {
            clear(context);
            return false;
        }
    }

    static String token(Context context) {
        SharedPreferences values = prefs(context);
        String token = values.getString("token", null);
        String iv = values.getString("iv", null);
        if (token == null || iv == null || values.getLong("expires", 0) <= System.currentTimeMillis()) {
            clear(context);
            return null;
        }
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)));
            return new String(cipher.doFinal(Base64.decode(token, Base64.NO_WRAP)), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | java.io.IOException | IllegalArgumentException e) {
            clear(context);
            return null;
        }
    }

    static boolean admin(Context context) {
        return prefs(context).getBoolean("admin", false);
    }

    static void clear(Context context) {
        prefs(context).edit().clear().apply();
        context.getSharedPreferences("jwt", Context.MODE_PRIVATE).edit().clear().apply();
    }
}
