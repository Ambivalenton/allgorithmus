package de.tomczyk.quiz;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public final class ConnectionStore {
    private final String alias;
    private final SharedPreferences preferences;

    ConnectionStore(Context context) {
        this(context, "gateway", "quiz-gateway");
    }


    private ConnectionStore(Context context, String storage, String alias) {
        preferences = context.getSharedPreferences(storage, Context.MODE_PRIVATE);
        this.alias = alias;
    }

    String origin() {
        return preferences.getString("origin", "");
    }

    String token() throws GeneralSecurityException, IOException {
        String encrypted = preferences.getString("token", "");
        String iv = preferences.getString("iv", "");
        if (encrypted.isEmpty() || iv.isEmpty()) {
            throw new GeneralSecurityException("Der Zugangsschlüssel fehlt.");
        }
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, secretKey(false),
                new GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)));
        cipher.updateAAD(origin().getBytes(StandardCharsets.UTF_8));
        return new String(cipher.doFinal(Base64.decode(encrypted, Base64.NO_WRAP)),
                StandardCharsets.UTF_8);
    }


    synchronized void save(String origin, String token) throws GeneralSecurityException, IOException {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, secretKey(true));
        cipher.updateAAD(origin.getBytes(StandardCharsets.UTF_8));
        byte[] encrypted = cipher.doFinal(token.getBytes(StandardCharsets.UTF_8));
        boolean stored = preferences.edit().putString("origin", origin)
                .putString("iv", Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP))
                .putString("token", Base64.encodeToString(encrypted, Base64.NO_WRAP)).commit();
        if (!stored) {
            throw new IOException("Die Verbindung konnte nicht gespeichert werden.");
        }
    }

    void forget() throws IOException {
        if (!preferences.edit().clear().commit()) throw new IOException();
    }

    private SecretKey secretKey(boolean create) throws GeneralSecurityException, IOException {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        SecretKey existing = (SecretKey) store.getKey(alias, null);
        if (existing != null || !create) {
            return existing;
        }
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(alias,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return generator.generateKey();
    }
}
