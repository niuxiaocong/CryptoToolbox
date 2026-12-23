package com.cryptotoolbox.idea.crypto;

/**
 * Lower-case hexadecimal helper. Decoding ignores whitespace and an optional 0x prefix.
 */
public final class Hex {
    private static final char[] DIGITS = "0123456789abcdef".toCharArray();

    private Hex() {
    }

    public static String encode(byte[] data) {
        if (data == null || data.length == 0) {
            return "";
        }
        char[] out = new char[data.length * 2];
        for (int i = 0; i < data.length; i++) {
            int value = data[i] & 0xff;
            out[i * 2] = DIGITS[value >>> 4];
            out[i * 2 + 1] = DIGITS[value & 0x0f];
        }
        return new String(out);
    }

    public static byte[] decode(String text) throws CryptoException {
        if (text == null) {
            return new byte[0];
        }
        String compact = text.replaceAll("\\s+", "");
        if (compact.startsWith("0x") || compact.startsWith("0X")) {
            compact = compact.substring(2);
        }
        if (compact.isEmpty()) {
            return new byte[0];
        }
        if ((compact.length() & 1) != 0) {
            throw new CryptoException("无效的 HEX 数据：十六进制字符数必须为偶数");
        }
        byte[] out = new byte[compact.length() / 2];
        for (int i = 0; i < compact.length(); i += 2) {
            int hi = Character.digit(compact.charAt(i), 16);
            int lo = Character.digit(compact.charAt(i + 1), 16);
            if (hi < 0 || lo < 0) {
                throw new CryptoException("无效的 HEX 数据：包含非十六进制字符");
            }
            out[i / 2] = (byte) ((hi << 4) | lo);
        }
        return out;
    }
}
