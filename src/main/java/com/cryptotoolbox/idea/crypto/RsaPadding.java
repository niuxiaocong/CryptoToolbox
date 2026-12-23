package com.cryptotoolbox.idea.crypto;

/**
 * RSA padding choices exposed in the UI.
 */
public enum RsaPadding {
    PKCS1("PKCS1Padding"),
    OAEP_SHA256("OAEP-SHA256");

    private final String label;

    RsaPadding(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static RsaPadding fromLabel(String label) throws CryptoException {
        if (label != null) {
            String normalized = label.trim().toLowerCase();
            if (normalized.equals("pkcs1padding") || normalized.equals("pkcs1") || normalized.equals("pkcs#1")) {
                return PKCS1;
            }
            if (normalized.startsWith("oaep")) {
                return OAEP_SHA256;
            }
        }
        throw new CryptoException("不支持的 RSA 填充方式：" + label);
    }

    @Override
    public String toString() {
        return label;
    }
}
