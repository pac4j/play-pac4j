package org.pac4j.play.store;

/**
 * Delegates to {@link JdkAesDataEncrypter} and uses the same AES-GCM format.
 *
 * @author Jerome Leleu
 * @since 6.1.0
 * @deprecated Use {@link JdkAesDataEncrypter} directly.
 */
@Deprecated
public class ShiroAesDataEncrypter implements DataEncrypter {
    private final JdkAesDataEncrypter delegate;

    public ShiroAesDataEncrypter(byte[] key) {
        this.delegate = new JdkAesDataEncrypter(key);
    }

    public ShiroAesDataEncrypter() {
        this.delegate = new JdkAesDataEncrypter();
    }

    @Override
    public byte[] encrypt(byte[] rawBytes) {
        return delegate.encrypt(rawBytes);
    }

    @Override
    public byte[] decrypt(byte[] encryptedBytes) {
        return delegate.decrypt(encryptedBytes);
    }
}
