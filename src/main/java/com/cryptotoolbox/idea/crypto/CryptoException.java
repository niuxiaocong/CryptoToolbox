package com.cryptotoolbox.idea.crypto;

/**
 * User-facing failure raised by the crypto layer. Messages are safe to show in the tool window.
 */
public class CryptoException extends Exception {
    public CryptoException(String message) {
        super(message);
    }

    public CryptoException(String message, Throwable cause) {
        super(message, cause);
    }
}
