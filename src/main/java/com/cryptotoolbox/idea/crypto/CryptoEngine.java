package com.cryptotoolbox.idea.crypto;

import org.bouncycastle.jce.provider.BouncyCastleProvider;

import javax.crypto.AEADBadTagException;
import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayOutputStream;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.Provider;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Byte-oriented implementation of the symmetric, digest and HMAC algorithms.
 * Bouncy Castle is passed explicitly as the JCE provider, so no global provider is registered.
 */
public final class CryptoEngine {
    public static final Provider PROVIDER = new BouncyCastleProvider();

    public static final String MODE_CBC = "CBC";
    public static final String MODE_ECB = "ECB";
    public static final String MODE_CFB = "CFB";
    public static final String MODE_OFB = "OFB";
    public static final String MODE_CTR = "CTR";
    public static final String MODE_GCM = "GCM";

    public static final String PAD_PKCS5 = "PKCS5Padding";
    public static final String PAD_PKCS7 = "PKCS7Padding";
    public static final String PAD_ZERO = "ZeroPadding";
    public static final String PAD_NONE = "NoPadding";

    private static final List<String> BLOCK_PADDINGS = List.of(PAD_PKCS5, PAD_PKCS7, PAD_ZERO, PAD_NONE);
    private static final List<String> STREAM_PADDINGS = List.of(PAD_NONE);
    private static final SecureRandom RANDOM = new SecureRandom();

    private CryptoEngine() {
    }

    public static List<String> supportedModes(Algorithm algorithm) {
        switch (algorithm) {
            case AES:
            case SM4:
                return List.of(MODE_CBC, MODE_ECB, MODE_CFB, MODE_OFB, MODE_CTR, MODE_GCM);
            case DES:
            case TRIPLE_DES:
                return List.of(MODE_CBC, MODE_ECB, MODE_CFB, MODE_OFB, MODE_CTR);
            default:
                return List.of();
        }
    }

    public static List<String> supportedPaddings(String mode) {
        String normalized = normalizeMode(mode);
        if (MODE_CBC.equals(normalized) || MODE_ECB.equals(normalized)) {
            return BLOCK_PADDINGS;
        }
        return STREAM_PADDINGS;
    }

    public static int blockSize(Algorithm algorithm) {
        switch (algorithm) {
            case AES:
            case SM4:
                return 16;
            case DES:
            case TRIPLE_DES:
                return 8;
            default:
                throw new IllegalArgumentException("Not a symmetric algorithm: " + algorithm);
        }
    }

    /**
     * Expected IV/Nonce length in bytes. ECB needs none; GCM uses a 12-byte nonce; other modes use one block.
     */
    public static int ivLength(Algorithm algorithm, String mode) {
        String normalized = normalizeMode(mode);
        if (MODE_ECB.equals(normalized)) {
            return 0;
        }
        if (MODE_GCM.equals(normalized)) {
            return 12;
        }
        return blockSize(algorithm);
    }

    public static String ivLabel(String mode) {
        return MODE_GCM.equals(normalizeMode(mode)) ? "Nonce" : "IV";
    }

    public static byte[] symmetricEncrypt(Algorithm algorithm, String mode, String padding,
                                          byte[] key, byte[] iv, byte[] plaintext) throws CryptoException {
        String normalizedMode = validateSymmetric(algorithm, mode);
        String normalizedPadding = validatePadding(normalizedMode, padding);
        SecretKeySpec keySpec = createSymmetricKey(algorithm, key);
        int blockSize = blockSize(algorithm);
        boolean needsIv = !MODE_ECB.equals(normalizedMode);
        boolean blockMode = isBlockMode(normalizedMode);
        byte[] data = plaintext == null ? new byte[0] : plaintext;

        byte[] usedIv = null;
        boolean ivPrepended = false;
        if (needsIv) {
            int expectedIvLength = ivLength(algorithm, normalizedMode);
            if (iv == null || iv.length == 0) {
                usedIv = new byte[expectedIvLength];
                RANDOM.nextBytes(usedIv);
                ivPrepended = true;
            } else {
                validateIv(algorithm, normalizedMode, iv);
                usedIv = iv;
            }
        }

        byte[] prepared = blockMode ? addPadding(data, normalizedPadding, blockSize) : data;
        try {
            Cipher cipher = createCipher(algorithm, normalizedMode, Cipher.ENCRYPT_MODE, keySpec, usedIv);
            byte[] ciphertext = cipher.doFinal(prepared);
            if (ivPrepended) {
                byte[] combined = new byte[usedIv.length + ciphertext.length];
                System.arraycopy(usedIv, 0, combined, 0, usedIv.length);
                System.arraycopy(ciphertext, 0, combined, usedIv.length, ciphertext.length);
                return combined;
            }
            return ciphertext;
        } catch (GeneralSecurityException e) {
            throw new CryptoException("加密失败，请检查密钥、模式、填充方式和 IV 是否正确", e);
        }
    }

    public static byte[] symmetricDecrypt(Algorithm algorithm, String mode, String padding,
                                          byte[] key, byte[] iv, byte[] ciphertext) throws CryptoException {
        String normalizedMode = validateSymmetric(algorithm, mode);
        String normalizedPadding = validatePadding(normalizedMode, padding);
        SecretKeySpec keySpec = createSymmetricKey(algorithm, key);
        int blockSize = blockSize(algorithm);
        boolean needsIv = !MODE_ECB.equals(normalizedMode);
        boolean blockMode = isBlockMode(normalizedMode);
        boolean gcm = MODE_GCM.equals(normalizedMode);
        byte[] body = ciphertext == null ? new byte[0] : ciphertext;
        byte[] usedIv = null;

        if (needsIv) {
            int expectedIvLength = ivLength(algorithm, normalizedMode);
            if (iv == null || iv.length == 0) {
                if (body.length < expectedIvLength) {
                    throw new CryptoException("密文长度不足，无法读取前置的 " + ivLabel(normalizedMode)
                            + "；请填写 " + ivLabel(normalizedMode) + " 或检查密文是否完整");
                }
                usedIv = Arrays.copyOfRange(body, 0, expectedIvLength);
                body = Arrays.copyOfRange(body, expectedIvLength, body.length);
            } else {
                validateIv(algorithm, normalizedMode, iv);
                usedIv = iv;
            }
        }

        if (gcm && body.length < 16) {
            throw new CryptoException("GCM 密文不完整：缺少 16 字节认证标签");
        }
        if (blockMode) {
            if (body.length == 0) {
                if (PAD_NONE.equals(normalizedPadding) || PAD_ZERO.equals(normalizedPadding)) {
                    return new byte[0];
                }
                throw new CryptoException("密文为空或已损坏，无法解密");
            }
            if (body.length % blockSize != 0) {
                throw new CryptoException("密文长度不是 " + blockSize + " 字节的整数倍，请检查密钥、模式、填充或密文是否完整");
            }
        }

        byte[] raw;
        try {
            Cipher cipher = createCipher(algorithm, normalizedMode, Cipher.DECRYPT_MODE, keySpec, usedIv);
            raw = cipher.doFinal(body);
        } catch (AEADBadTagException e) {
            throw new CryptoException("GCM 解密失败：认证标签校验失败，请检查密钥、Nonce 或密文是否完整", e);
        } catch (BadPaddingException e) {
            String reason = gcm
                    ? "GCM 解密失败：认证标签校验失败，请检查密钥、Nonce 或密文是否完整"
                    : "解密失败：密钥、IV 或填充不正确，请检查参数和密文";
            throw new CryptoException(reason, e);
        } catch (GeneralSecurityException e) {
            throw new CryptoException("解密失败，请检查密钥、模式、填充方式、IV 和密文是否正确", e);
        }

        if (blockMode && (PAD_PKCS5.equals(normalizedPadding) || PAD_PKCS7.equals(normalizedPadding))) {
            return removePkcsPadding(raw, blockSize);
        }
        if (blockMode && PAD_ZERO.equals(normalizedPadding)) {
            return removeZeroPadding(raw);
        }
        return raw;
    }

    public static byte[] digest(Algorithm algorithm, byte[] input) throws CryptoException {
        String jcaName;
        switch (algorithm) {
            case MD5:
                jcaName = "MD5";
                break;
            case SHA1:
                jcaName = "SHA-1";
                break;
            case SHA256:
                jcaName = "SHA-256";
                break;
            case SM3:
                jcaName = "SM3";
                break;
            default:
                throw new CryptoException(algorithm.getDisplayName() + " 不是摘要算法");
        }
        try {
            MessageDigest digest = MessageDigest.getInstance(jcaName, PROVIDER);
            return digest.digest(input == null ? new byte[0] : input);
        } catch (NoSuchAlgorithmException e) {
            throw new CryptoException("当前环境不支持 " + algorithm.getDisplayName() + " 算法", e);
        }
    }

    public static byte[] hmac(String macAlgorithm, byte[] key, byte[] input) throws CryptoException {
        String normalized = normalizeHmacAlgorithm(macAlgorithm);
        if (key == null || key.length == 0) {
            throw new CryptoException("请输入 HMAC 密钥");
        }
        try {
            Mac mac = Mac.getInstance(normalized, PROVIDER);
            mac.init(new SecretKeySpec(key, normalized));
            return mac.doFinal(input == null ? new byte[0] : input);
        } catch (NoSuchAlgorithmException e) {
            throw new CryptoException("当前环境不支持 " + normalized + " 算法", e);
        } catch (GeneralSecurityException e) {
            throw new CryptoException("HMAC 计算失败，请检查密钥是否正确", e);
        }
    }

    public static List<String> supportedHmacAlgorithms() {
        return List.of("HmacMD5", "HmacSHA1", "HmacSHA256", "HmacSM3");
    }

    public static String normalizeHmacAlgorithm(String algorithm) throws CryptoException {
        if (algorithm != null) {
            for (String supported : supportedHmacAlgorithms()) {
                if (supported.equalsIgnoreCase(algorithm.trim())) {
                    return supported;
                }
            }
        }
        throw new CryptoException("不支持的 HMAC 算法：" + algorithm);
    }

    private static String validateSymmetric(Algorithm algorithm, String mode) throws CryptoException {
        if (algorithm == null || !algorithm.isSymmetric()) {
            throw new CryptoException(algorithm == null ? "未选择算法" : algorithm.getDisplayName() + " 不是对称加密算法");
        }
        String normalized = normalizeMode(mode);
        if (!supportedModes(algorithm).contains(normalized)) {
            throw new CryptoException(algorithm.getDisplayName() + " 不支持 " + mode + " 模式");
        }
        return normalized;
    }

    private static String validatePadding(String mode, String padding) throws CryptoException {
        String normalized = padding == null ? "" : padding.trim();
        List<String> allowed = supportedPaddings(mode);
        if (!allowed.contains(normalized)) {
            throw new CryptoException(mode + " 模式不支持 " + (padding == null || padding.isEmpty() ? "未知" : padding) + " 填充");
        }
        return normalized;
    }

    private static String normalizeMode(String mode) {
        return mode == null ? "" : mode.trim().toUpperCase(Locale.ROOT);
    }

    private static boolean isBlockMode(String mode) {
        return MODE_CBC.equals(mode) || MODE_ECB.equals(mode);
    }

    private static void validateIv(Algorithm algorithm, String mode, byte[] iv) throws CryptoException {
        int expected = ivLength(algorithm, mode);
        if (iv.length != expected) {
            throw new CryptoException(mode + " 模式的 " + ivLabel(mode) + " 长度必须为 " + expected
                    + " 字节（当前 " + iv.length + " 字节）");
        }
    }

    private static SecretKeySpec createSymmetricKey(Algorithm algorithm, byte[] key) throws CryptoException {
        if (key == null || key.length == 0) {
            throw new CryptoException("请输入密钥");
        }
        switch (algorithm) {
            case AES:
                if (key.length != 16 && key.length != 24 && key.length != 32) {
                    throw new CryptoException("AES 密钥长度必须为 16、24 或 32 字节（当前 " + key.length + " 字节）");
                }
                return new SecretKeySpec(key, "AES");
            case DES:
                if (key.length != 8) {
                    throw new CryptoException("DES 密钥长度必须为 8 字节（当前 " + key.length + " 字节）");
                }
                return new SecretKeySpec(key, "DES");
            case TRIPLE_DES:
                if (key.length == 16) {
                    byte[] expanded = new byte[24];
                    System.arraycopy(key, 0, expanded, 0, 16);
                    System.arraycopy(key, 0, expanded, 16, 8);
                    return new SecretKeySpec(expanded, "DESede");
                }
                if (key.length != 24) {
                    throw new CryptoException("3DES 密钥长度必须为 16 或 24 字节（当前 " + key.length + " 字节）");
                }
                return new SecretKeySpec(key, "DESede");
            case SM4:
                if (key.length != 16) {
                    throw new CryptoException("SM4 密钥长度必须为 16 字节（当前 " + key.length + " 字节）");
                }
                return new SecretKeySpec(key, "SM4");
            default:
                throw new CryptoException(algorithm.getDisplayName() + " 不是对称加密算法");
        }
    }

    private static Cipher createCipher(Algorithm algorithm, String normalizedMode, int opMode,
                                       SecretKeySpec key, byte[] iv) throws GeneralSecurityException {
        String base;
        switch (algorithm) {
            case AES:
                base = "AES";
                break;
            case DES:
                base = "DES";
                break;
            case TRIPLE_DES:
                base = "DESede";
                break;
            case SM4:
                base = "SM4";
                break;
            default:
                throw new IllegalArgumentException("Unsupported symmetric algorithm: " + algorithm);
        }
        Cipher cipher = Cipher.getInstance(base + "/" + normalizedMode + "/NoPadding", PROVIDER);
        if (MODE_ECB.equals(normalizedMode)) {
            cipher.init(opMode, key);
        } else if (MODE_GCM.equals(normalizedMode)) {
            cipher.init(opMode, key, new GCMParameterSpec(128, iv));
        } else {
            cipher.init(opMode, key, new IvParameterSpec(iv));
        }
        return cipher;
    }

    private static byte[] addPadding(byte[] data, String padding, int blockSize) throws CryptoException {
        switch (padding) {
            case PAD_PKCS5:
            case PAD_PKCS7: {
                int padLength = blockSize - (data.length % blockSize);
                byte[] out = Arrays.copyOf(data, data.length + padLength);
                Arrays.fill(out, data.length, out.length, (byte) padLength);
                return out;
            }
            case PAD_ZERO: {
                int remainder = data.length % blockSize;
                if (remainder == 0) {
                    return data.clone();
                }
                return Arrays.copyOf(data, data.length + (blockSize - remainder));
            }
            case PAD_NONE:
                if (data.length % blockSize != 0) {
                    throw new CryptoException("NoPadding 要求明文长度为 " + blockSize + " 字节的整数倍（当前 "
                            + data.length + " 字节），请换用 PKCS5Padding 或调整明文长度");
                }
                return data.clone();
            default:
                throw new CryptoException("不支持的填充方式：" + padding);
        }
    }

    private static byte[] removePkcsPadding(byte[] data, int blockSize) throws CryptoException {
        if (data.length == 0) {
            throw new CryptoException("解密失败：密钥、IV 或填充不正确（密文为空）");
        }
        int padLength = data[data.length - 1] & 0xff;
        if (padLength < 1 || padLength > blockSize || padLength > data.length) {
            throw new CryptoException("解密失败：密钥、IV 或填充不正确（PKCS 填充校验失败）");
        }
        for (int i = data.length - padLength; i < data.length; i++) {
            if ((data[i] & 0xff) != padLength) {
                throw new CryptoException("解密失败：密钥、IV 或填充不正确（PKCS 填充校验失败）");
            }
        }
        return Arrays.copyOf(data, data.length - padLength);
    }

    private static byte[] removeZeroPadding(byte[] data) {
        int end = data.length;
        while (end > 0 && data[end - 1] == 0) {
            end--;
        }
        return end == data.length ? data : Arrays.copyOf(data, end);
    }

    public static byte[] concat(byte[] a, byte[] b) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(a.length + b.length);
        out.write(a, 0, a.length);
        out.write(b, 0, b.length);
        return out.toByteArray();
    }
}
