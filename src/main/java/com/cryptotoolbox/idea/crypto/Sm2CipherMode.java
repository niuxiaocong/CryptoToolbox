package com.cryptotoolbox.idea.crypto;

/**
 * Order of the C1/C2/C3 parts in an SM2 ciphertext.
 */
public enum Sm2CipherMode {
    C1C3C2("C1C3C2"),
    C1C2C3("C1C2C3");

    private final String label;

    Sm2CipherMode(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static Sm2CipherMode fromLabel(String label) throws CryptoException {
        if (label != null) {
            String normalized = label.trim();
            if (normalized.equalsIgnoreCase("C1C3C2")) {
                return C1C3C2;
            }
            if (normalized.equalsIgnoreCase("C1C2C3")) {
                return C1C2C3;
            }
        }
        throw new CryptoException("不支持的 SM2 密文顺序：" + label);
    }

    @Override
    public String toString() {
        return label;
    }
}
