package com.cryptotoolbox.idea.crypto;

import java.util.Base64;
import java.util.Locale;

/**
 * Encoding for binary results (ciphertext, MAC) and for ciphertext input when decrypting.
 */
public enum OutputFormat {
    BASE64("Base64"),
    HEX("HEX");

    private final String label;

    OutputFormat(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public String encode(byte[] data) {
        if (this == HEX) {
            return Hex.encode(data);
        }
        return Base64.getEncoder().encodeToString(data);
    }

    public byte[] decode(String text) throws CryptoException {
        if (text == null) {
            return new byte[0];
        }
        if (this == HEX) {
            return Hex.decode(text);
        }
        String compact = text.replaceAll("\\s+", "");
        if (compact.isEmpty()) {
            return new byte[0];
        }
        String normalized = compact.replace('-', '+').replace('_', '/');
        int remainder = normalized.length() % 4;
        if (remainder == 1) {
            throw new CryptoException("无效的 Base64 数据：长度不合法，请检查密文或切换输出格式");
        }
        if (remainder > 0) {
            normalized = normalized + "=".repeat(4 - remainder);
        }
        try {
            return Base64.getDecoder().decode(normalized);
        } catch (IllegalArgumentException e) {
            throw new CryptoException("无效的 Base64 数据，请检查输入内容或输出格式", e);
        }
    }

    public static OutputFormat fromLabel(String label) throws CryptoException {
        if (label != null) {
            String normalized = label.trim().toLowerCase(Locale.ROOT);
            if (normalized.equals("base64")) {
                return BASE64;
            }
            if (normalized.equals("hex") || normalized.equals("十六进制")) {
                return HEX;
            }
        }
        throw new CryptoException("不支持的输出格式：" + label);
    }

    public static OutputFormat fromLabelOrDefault(String label, OutputFormat fallback) {
        try {
            return fromLabel(label);
        } catch (CryptoException ignored) {
            return fallback;
        }
    }

    @Override
    public String toString() {
        return label;
    }

}
