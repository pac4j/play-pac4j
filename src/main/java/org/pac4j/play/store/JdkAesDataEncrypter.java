package org.pac4j.play.store;

import lombok.val;
import org.pac4j.core.exception.TechnicalException;
import org.pac4j.core.util.CommonHelper;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;

/**
 * AES-GCM encryption with a 12-byte random IV followed by the ciphertext and a 16-byte authentication tag.
 *
 * @author Rahul Malawadkar
 */
public final class JdkAesDataEncrypter implements DataEncrypter {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final SecretKeySpec key;

    public JdkAesDataEncrypter(final byte[] key) {
        CommonHelper.assertNotNull("key", key);
        if (key.length != 16) {
            throw new IllegalArgumentException("AES key must be 16 bytes");
        }
        this.key = new SecretKeySpec(key, "AES");
    }

    public JdkAesDataEncrypter() {
        this(randomBytes(16));
    }

    private static byte[] randomBytes(final int length) {
        val bytes = new byte[length];
        RANDOM.nextBytes(bytes);
        return bytes;
    }

    @Override
    public byte[] decrypt(final byte[] encryptedBytes) {
        if (encryptedBytes == null) {
            return null;
        }
        if (encryptedBytes.length < IV_BYTES + TAG_BITS / Byte.SIZE) {
            throw new TechnicalException("Truncated AES-GCM data");
        }
        try {
            val cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, encryptedBytes, 0, IV_BYTES));
            return cipher.doFinal(encryptedBytes, IV_BYTES, encryptedBytes.length - IV_BYTES);
        } catch (final GeneralSecurityException e) {
            throw new TechnicalException("AES decryption error", e);
        }
    }

    @Override
    public byte[] encrypt(final byte[] rawBytes) {
        if (rawBytes == null) {
            return null;
        }
        try {
            val iv = randomBytes(IV_BYTES);
            val cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            val result = Arrays.copyOf(iv, IV_BYTES + cipher.getOutputSize(rawBytes.length));
            cipher.doFinal(rawBytes, 0, rawBytes.length, result, IV_BYTES);
            return result;
        } catch (final GeneralSecurityException e) {
            throw new TechnicalException("AES encryption error", e);
        }
    }
}
