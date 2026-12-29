package com.ironvault.merchants.adapter.out.persistence;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;

/**
 * Criptografa os tokens dos lojistas com AES-256-GCM antes de irem para o banco.
 * O merchantId entra na conta: um token copiado para outro lojista não abre.
 */
@Component
public class TokenCipher {

    static final String PREFIX = "v1:";
    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;

    private final SecureRandom random = new SecureRandom();
    private final SecretKey key;

    public TokenCipher(@Value("${app.credentials.encryption-key}") String base64Key) {
        byte[] bytes = Base64.getDecoder().decode(base64Key);
        if (bytes.length != 32) {
            throw new IllegalStateException("CREDENTIALS_ENCRYPTION_KEY must be 32 bytes encoded in Base64");
        }
        this.key = new SecretKeySpec(bytes, "AES");
    }

    public String encrypt(String plainText, UUID merchantId) {
        if (plainText == null) {
            return null;
        }
        byte[] iv = new byte[IV_BYTES];
        random.nextBytes(iv);
        byte[] encrypted = run(Cipher.ENCRYPT_MODE, iv, merchantId, plainText.getBytes(StandardCharsets.UTF_8));
        byte[] all = ByteBuffer.allocate(iv.length + encrypted.length).put(iv).put(encrypted).array();
        return PREFIX + Base64.getEncoder().encodeToString(all);
    }

    public String decrypt(String stored, UUID merchantId) {
        if (!isEncrypted(stored)) {
            return stored; // gravado antes da criptografia existir
        }
        ByteBuffer all = ByteBuffer.wrap(Base64.getDecoder().decode(stored.substring(PREFIX.length())));
        byte[] iv = new byte[IV_BYTES];
        all.get(iv);
        byte[] encrypted = new byte[all.remaining()];
        all.get(encrypted);
        return new String(run(Cipher.DECRYPT_MODE, iv, merchantId, encrypted), StandardCharsets.UTF_8);
    }

    public boolean isEncrypted(String value) {
        return value != null && value.startsWith(PREFIX);
    }

    private byte[] run(int mode, byte[] iv, UUID merchantId, byte[] input) {
        try {
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(mode, key, new GCMParameterSpec(TAG_BITS, iv));
            cipher.updateAAD(merchantId.toString().getBytes(StandardCharsets.UTF_8));
            return cipher.doFinal(input);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Could not process merchant credentials", ex);
        }
    }
}
