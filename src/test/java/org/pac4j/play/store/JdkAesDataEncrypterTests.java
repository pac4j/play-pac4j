package org.pac4j.play.store;

import lombok.val;
import org.junit.Test;
import org.pac4j.core.exception.TechnicalException;
import org.pac4j.test.util.TestsConstants;

import javax.crypto.AEADBadTagException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.Assert.*;

/**
 * Tests the {@link JdkAesDataEncrypter}
 *
 * @author Rahul Malawadkar
 * @since 6.1.0
 */
public class JdkAesDataEncrypterTests implements TestsConstants {

    private final JdkAesDataEncrypter encrypter = new JdkAesDataEncrypter();

    @Test
    public void testCanUseKey0xAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA() {
        final byte[] key = new byte[16];
        Arrays.fill(key, (byte) 0xAA);

        final JdkAesDataEncrypter cryptoEngine = new JdkAesDataEncrypter(key);

        final byte[] plaintext = new byte[256];
        for (int i = 0; i < plaintext.length; ++i) {
            plaintext[i] = (byte) i;
        }

        final byte[] ciphertext = cryptoEngine.encrypt(plaintext);
        // Don't mutate the key after constructing the encrypter; kept line for parity with old test.
        final byte[] roundTripPlaintext = cryptoEngine.decrypt(ciphertext);

        assertArrayEquals(plaintext, roundTripPlaintext);
    }

    @Test
    public void testOK() {
        final byte[] encrypted = encrypter.encrypt(VALUE.getBytes(StandardCharsets.UTF_8));
        final byte[] decrypted = encrypter.decrypt(encrypted);
        assertEquals(VALUE, new String(decrypted, StandardCharsets.UTF_8));
    }

    @Test
    public void testFreshIvForIdenticalPlaintext() {
        val plaintext = new byte[32];
        val first = encrypter.encrypt(plaintext);
        val second = encrypter.encrypt(plaintext);
        assertFalse(Arrays.equals(first, 0, 12, second, 0, 12));
        assertArrayEquals(plaintext, encrypter.decrypt(first));
        assertArrayEquals(plaintext, encrypter.decrypt(second));
    }

    @Test
    public void testRejectsModifiedIvCiphertextAndTag() {
        val encrypted = encrypter.encrypt(new byte[32]);
        for (final int index : new int[]{0, 12, encrypted.length - 1}) {
            val modified = encrypted.clone();
            modified[index] ^= 1;
            val error = assertThrows(TechnicalException.class, () -> encrypter.decrypt(modified));
            assertTrue(error.getCause() instanceof AEADBadTagException);
        }
    }

    @Test
    public void testEmptyPlaintextAndTruncatedInput() {
        val encrypted = encrypter.encrypt(new byte[0]);
        assertEquals(12 + 16, encrypted.length);
        assertArrayEquals(new byte[0], encrypter.decrypt(encrypted));
        assertThrows(TechnicalException.class, () -> encrypter.decrypt(Arrays.copyOf(encrypted, encrypted.length - 1)));
    }

    @Test
    @SuppressWarnings("deprecation")
    public void testShiroDelegateUsesSameAuthenticatedFormat() {
        val key = new byte[16];
        val shiro = new ShiroAesDataEncrypter(key);
        val jdk = new JdkAesDataEncrypter(key);
        val plaintext = VALUE.getBytes(StandardCharsets.UTF_8);
        assertArrayEquals(plaintext, jdk.decrypt(shiro.encrypt(plaintext)));
        val encrypted = jdk.encrypt(plaintext);
        assertArrayEquals(plaintext, shiro.decrypt(encrypted));
        encrypted[encrypted.length - 1] ^= 1;
        assertThrows(TechnicalException.class, () -> shiro.decrypt(encrypted));
    }

    @Test
    public void testSupportsNull() {
        assertNull(encrypter.encrypt(null));
        assertNull(encrypter.decrypt(null));
    }
}
