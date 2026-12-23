package com.cryptotoolbox.idea.crypto;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;

/**
 * How the user's key/IV text is interpreted before being passed to the cipher.
 */
public enum KeyEncoding {
    TEXT("文本"),
    BASE64("Base64"),
    HEX("HEX");

    private final String label;

    KeyEncoding(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public byte[] decode(String text) throws CryptoException {
        if (text == null || text.isEmpty()) {
            return new byte[0];
        }
        switch (this) {
            case BASE64:
                String compact = text.replaceAll("\\s+", "");
                if (compact.isEmpty()) {
                    return new byte[0];
                }
                String normalized = compact.replace('-', '+').replace('_', '/');
                int remainder = normalized.length() % 4;
                if (remainder == 1) {
                    throw new CryptoException("密钥或 IV 不是有效的 Base64 数据");
                }
                if (remainder > 0) {
                    normalized = normalized + "=".repeat(4 - remainder);
                }
                try {
                    return Base64.getDecoder().decode(normalized);
                } catch (IllegalArgumentException e) {
                    throw new CryptoException("密钥或 IV 不是有效的 Base64 数据", e);
                }
            case HEX:
                try {
                    return Hex.decode(text);
                } catch (CryptoException e) {
                    throw new CryptoException("密钥或 IV 不是有效的十六进制（HEX）数据", e);
                }
            case TEXT:
            default:
                return text.getBytes(StandardCharsets.UTF_8);
        }
    }

    public static KeyEncoding fromLabel(String label) throws CryptoException {
        if (label != null) {
            String normalized = label.trim().toLowerCase(Locale.ROOT);
            if (normalized.equals("文本") || normalized.equals("text") || normalized.equals("utf-8") || normalized.equals("utf8")) {
                return TEXT;
            }
            if (normalized.equals("base64")) {
                return BASE64;
            }
            if (normalized.equals("hex") || normalized.equals("十六进制")) {
                return HEX;
            }
        }
        throw new CryptoException("不支持的密钥编码：" + label);
    }

    @Override
    public String toString() {
        return label;
    }
}
