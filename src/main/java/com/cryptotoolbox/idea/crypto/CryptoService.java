package com.cryptotoolbox.idea.crypto;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.PrivateKey;
import java.security.PublicKey;

/**
 * String-oriented facade used by the tool window and by tests.
 * Plaintext is always UTF-8 encoded/decoded.
 */
public final class CryptoService {
    private CryptoService() {
    }

    public static String symmetricEncrypt(Algorithm algorithm, String mode, String padding,
                                          String keyText, String keyEncodingLabel, String ivText,
                                          String plaintext, String outputFormatLabel) throws CryptoException {
        byte[] key = decodeSymmetricKey(keyText, keyEncodingLabel);
        byte[] iv = decodeIv(ivText, keyEncodingLabel);
        OutputFormat format = OutputFormat.fromLabel(outputFormatLabel);
        byte[] ciphertext = CryptoEngine.symmetricEncrypt(algorithm, mode, padding, key, iv, utf8(plaintext));
        return format.encode(ciphertext);
    }

    public static String symmetricDecrypt(Algorithm algorithm, String mode, String padding,
                                          String keyText, String keyEncodingLabel, String ivText,
                                          String ciphertextText, String outputFormatLabel) throws CryptoException {
        requireCiphertext(ciphertextText);
        byte[] key = decodeSymmetricKey(keyText, keyEncodingLabel);
        byte[] iv = decodeIv(ivText, keyEncodingLabel);
        OutputFormat format = OutputFormat.fromLabel(outputFormatLabel);
        byte[] ciphertext = format.decode(ciphertextText);
        byte[] plaintext = CryptoEngine.symmetricDecrypt(algorithm, mode, padding, key, iv, ciphertext);
        return new String(plaintext, StandardCharsets.UTF_8);
    }

    public static String digest(Algorithm algorithm, String plaintext) throws CryptoException {
        byte[] digest = CryptoEngine.digest(algorithm, utf8(plaintext));
        return Hex.encode(digest);
    }

    public static String hmac(String algorithm, String keyText, String keyEncodingLabel,
                              String plaintext, String outputFormatLabel) throws CryptoException {
        String normalizedAlgorithm = CryptoEngine.normalizeHmacAlgorithm(algorithm);
        byte[] key = KeyEncoding.fromLabel(keyEncodingLabel).decode(keyText);
        OutputFormat format = OutputFormat.fromLabel(outputFormatLabel);
        byte[] mac = CryptoEngine.hmac(normalizedAlgorithm, key, utf8(plaintext));
        return format.encode(mac);
    }

    public static String rsaEncrypt(String plaintext, String publicKeyText, String paddingLabel,
                                    String outputFormatLabel) throws CryptoException {
        PublicKey publicKey = AsymmetricCrypto.parsePublicKey(publicKeyText, Algorithm.RSA);
        RsaPadding padding = RsaPadding.fromLabel(paddingLabel);
        OutputFormat format = OutputFormat.fromLabel(outputFormatLabel);
        byte[] ciphertext = AsymmetricCrypto.rsaEncrypt(utf8(plaintext), publicKey, padding);
        return format.encode(ciphertext);
    }

    public static String rsaDecrypt(String ciphertextText, String privateKeyText, String paddingLabel,
                                    String outputFormatLabel) throws CryptoException {
        requireCiphertext(ciphertextText);
        PrivateKey privateKey = AsymmetricCrypto.parsePrivateKey(privateKeyText, Algorithm.RSA);
        RsaPadding padding = RsaPadding.fromLabel(paddingLabel);
        OutputFormat format = OutputFormat.fromLabel(outputFormatLabel);
        byte[] ciphertext = format.decode(ciphertextText);
        byte[] plaintext = AsymmetricCrypto.rsaDecrypt(ciphertext, privateKey, padding);
        return new String(plaintext, StandardCharsets.UTF_8);
    }

    public static String sm2Encrypt(String plaintext, String publicKeyText, String cipherModeLabel,
                                    String outputFormatLabel) throws CryptoException {
        PublicKey publicKey = AsymmetricCrypto.parsePublicKey(publicKeyText, Algorithm.SM2);
        Sm2CipherMode cipherMode = Sm2CipherMode.fromLabel(cipherModeLabel);
        OutputFormat format = OutputFormat.fromLabel(outputFormatLabel);
        byte[] ciphertext = AsymmetricCrypto.sm2Encrypt(utf8(plaintext), publicKey, cipherMode);
        return format.encode(ciphertext);
    }

    public static String sm2Decrypt(String ciphertextText, String privateKeyText, String cipherModeLabel,
                                    String outputFormatLabel) throws CryptoException {
        requireCiphertext(ciphertextText);
        PrivateKey privateKey = AsymmetricCrypto.parsePrivateKey(privateKeyText, Algorithm.SM2);
        Sm2CipherMode cipherMode = Sm2CipherMode.fromLabel(cipherModeLabel);
        OutputFormat format = OutputFormat.fromLabel(outputFormatLabel);
        byte[] ciphertext = format.decode(ciphertextText);
        byte[] plaintext = AsymmetricCrypto.sm2Decrypt(ciphertext, privateKey, cipherMode);
        return new String(plaintext, StandardCharsets.UTF_8);
    }

    public static String base64Encode(String plaintext) {
        return OutputFormat.BASE64.encode(utf8(plaintext));
    }

    public static String base64Decode(String text) throws CryptoException {
        try {
            return new String(OutputFormat.BASE64.decode(text), StandardCharsets.UTF_8);
        } catch (CryptoException e) {
            throw new CryptoException("Base64 解码失败：输入不是有效的 Base64 数据", e);
        }
    }

    public static String urlEncode(String plaintext) throws CryptoException {
        try {
            return URLEncoder.encode(plaintext == null ? "" : plaintext, StandardCharsets.UTF_8.name());
        } catch (UnsupportedEncodingException e) {
            throw new CryptoException("当前环境不支持 UTF-8 编码", e);
        }
    }

    public static String urlDecode(String text) throws CryptoException {
        try {
            return URLDecoder.decode(text == null ? "" : text, StandardCharsets.UTF_8.name());
        } catch (IllegalArgumentException | UnsupportedEncodingException e) {
            throw new CryptoException("URL 解码失败：输入包含无效的百分号转义序列（例如 %ZZ）", e);
        }
    }

    private static byte[] decodeSymmetricKey(String keyText, String keyEncodingLabel) throws CryptoException {
        KeyEncoding encoding = KeyEncoding.fromLabel(keyEncodingLabel);
        byte[] key = encoding.decode(keyText);
        if (key.length == 0) {
            throw new CryptoException("请输入密钥");
        }
        return key;
    }

    private static byte[] decodeIv(String ivText, String keyEncodingLabel) throws CryptoException {
        if (ivText == null || ivText.isEmpty()) {
            return new byte[0];
        }
        KeyEncoding encoding = KeyEncoding.fromLabel(keyEncodingLabel);
        return encoding.decode(ivText);
    }

    private static void requireCiphertext(String ciphertextText) throws CryptoException {
        if (ciphertextText == null || ciphertextText.trim().isEmpty()) {
            throw new CryptoException("请输入要解密的内容");
        }
    }

    private static byte[] utf8(String text) {
        return (text == null ? "" : text).getBytes(StandardCharsets.UTF_8);
    }
}
