package com.cryptotoolbox.idea.crypto;

import org.bouncycastle.asn1.ASN1Primitive;
import org.bouncycastle.asn1.DERNull;
import org.bouncycastle.asn1.gm.GMNamedCurves;
import org.bouncycastle.asn1.gm.GMObjectIdentifiers;
import org.bouncycastle.asn1.pkcs.PKCSObjectIdentifiers;
import org.bouncycastle.asn1.pkcs.PrivateKeyInfo;
import org.bouncycastle.asn1.pkcs.RSAPrivateKey;
import org.bouncycastle.asn1.pkcs.RSAPublicKey;
import org.bouncycastle.asn1.sec.ECPrivateKey;
import org.bouncycastle.asn1.x509.AlgorithmIdentifier;
import org.bouncycastle.asn1.x509.SubjectPublicKeyInfo;
import org.bouncycastle.asn1.x9.X9ECParameters;
import org.bouncycastle.asn1.x9.X9ObjectIdentifiers;
import org.bouncycastle.crypto.CipherParameters;
import org.bouncycastle.crypto.InvalidCipherTextException;
import org.bouncycastle.crypto.engines.SM2Engine;
import org.bouncycastle.crypto.params.ECDomainParameters;
import org.bouncycastle.crypto.params.ECPrivateKeyParameters;
import org.bouncycastle.crypto.params.ECPublicKeyParameters;
import org.bouncycastle.crypto.params.ParametersWithRandom;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import java.io.ByteArrayOutputStream;
import java.math.BigInteger;
import java.security.GeneralSecurityException;
import java.security.Key;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.interfaces.ECPublicKey;
import java.security.interfaces.RSAKey;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECParameterSpec;
import java.security.spec.MGF1ParameterSpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * RSA and SM2 key handling, encryption and decryption.
 */
public final class AsymmetricCrypto {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Pattern PEM_PATTERN = Pattern.compile(
            "-----BEGIN ([A-Z0-9 ]+)-----(.*?)-----END \\1-----", Pattern.DOTALL);
    private static final Pattern HEX_PATTERN = Pattern.compile("[0-9a-fA-F]+");
    private static final X9ECParameters SM2_CURVE = GMNamedCurves.getByName("sm2p256v1");
    private static final ECDomainParameters SM2_DOMAIN = new ECDomainParameters(
            SM2_CURVE.getCurve(), SM2_CURVE.getG(), SM2_CURVE.getN(), SM2_CURVE.getH());
    private static final OAEPParameterSpec OAEP_SHA256 = new OAEPParameterSpec(
            "SHA-256", "MGF1", MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT);
    private static final int RSA_PKCS1_OVERHEAD = 11;
    private static final int RSA_OAEP_SHA256_OVERHEAD = 66;

    private AsymmetricCrypto() {
    }

    public static KeyPair generateRsaKeyPair(int keyBits) throws CryptoException {
        if (keyBits != 1024 && keyBits != 2048 && keyBits != 3072 && keyBits != 4096) {
            throw new CryptoException("RSA 密钥长度仅支持 1024、2048、3072 或 4096 位");
        }
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA", CryptoEngine.PROVIDER);
            generator.initialize(keyBits, RANDOM);
            return generator.generateKeyPair();
        } catch (GeneralSecurityException e) {
            throw new CryptoException("RSA 密钥对生成失败", e);
        }
    }

    public static KeyPair generateSm2KeyPair() throws CryptoException {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("EC", CryptoEngine.PROVIDER);
            generator.initialize(new ECGenParameterSpec("sm2p256v1"), RANDOM);
            return generator.generateKeyPair();
        } catch (GeneralSecurityException e) {
            throw new CryptoException("SM2 密钥对生成失败", e);
        }
    }

    public static String encodePublicKey(PublicKey key) {
        return toPem("PUBLIC KEY", key.getEncoded());
    }

    public static String encodePrivateKey(PrivateKey key) {
        return toPem("PRIVATE KEY", key.getEncoded());
    }

    public static PublicKey parsePublicKey(String text, Algorithm algorithm) throws CryptoException {
        if (algorithm != Algorithm.RSA && algorithm != Algorithm.SM2) {
            throw new CryptoException("不支持的密钥算法：" + algorithm);
        }
        KeyData data = readKeyData(text, true);
        if (data.pemType != null && data.pemType.toUpperCase().contains("PRIVATE")) {
            throw new CryptoException("当前需要公钥，但输入的是私钥，请粘贴公钥");
        }
        Exception lastError = null;

        if (algorithm == Algorithm.RSA) {
            try {
                PublicKey key = KeyFactory.getInstance("RSA", CryptoEngine.PROVIDER)
                        .generatePublic(new X509EncodedKeySpec(data.der));
                if (key instanceof java.security.interfaces.RSAPublicKey) {
                    return key;
                }
            } catch (GeneralSecurityException e) {
                lastError = e;
            }
            // PKCS#1 RSAPublicKey (PEM header "RSA PUBLIC KEY" or raw DER)
            try {
                RSAPublicKey pkcs1 = RSAPublicKey.getInstance(ASN1Primitive.fromByteArray(data.der));
                SubjectPublicKeyInfo spki = new SubjectPublicKeyInfo(
                        new AlgorithmIdentifier(PKCSObjectIdentifiers.rsaEncryption, DERNull.INSTANCE), pkcs1);
                return KeyFactory.getInstance("RSA", CryptoEngine.PROVIDER)
                        .generatePublic(new X509EncodedKeySpec(spki.getEncoded()));
            } catch (Exception e) {
                lastError = e;
            }
            throw new CryptoException("公钥格式无效：请提供 X.509 / PEM 格式的 RSA 公钥", lastError);
        }

        // SM2: standard X.509 SubjectPublicKeyInfo first.
        try {
            PublicKey key = KeyFactory.getInstance("EC", CryptoEngine.PROVIDER)
                    .generatePublic(new X509EncodedKeySpec(data.der));
            if (key instanceof ECPublicKey) {
                ensureSm2Curve(((ECPublicKey) key).getParams(), true);
                return key;
            }
        } catch (CryptoException e) {
            throw e;
        } catch (GeneralSecurityException e) {
            lastError = e;
        }

        // Raw EC point: 04 || X || Y (65 bytes), X || Y (64 bytes), or compressed 02/03 || X (33 bytes).
        byte[] rawPoint = null;
        if (data.der.length == 65 && (data.der[0] == 0x04)) {
            rawPoint = data.der;
        } else if (data.der.length == 64) {
            rawPoint = new byte[65];
            rawPoint[0] = 0x04;
            System.arraycopy(data.der, 0, rawPoint, 1, 64);
        } else if (data.der.length == 33 && (data.der[0] == 0x02 || data.der[0] == 0x03)) {
            rawPoint = data.der;
        }
        if (rawPoint == null && data.hexCandidate != null) {
            try {
                byte[] hexBytes = Hex.decode(data.hexCandidate);
                if (hexBytes.length == 65 && hexBytes[0] == 0x04) {
                    rawPoint = hexBytes;
                }
            } catch (CryptoException ignored) {
                // handled by the generic error below
            }
        }
        if (rawPoint != null) {
            try {
                SubjectPublicKeyInfo spki = new SubjectPublicKeyInfo(
                        new AlgorithmIdentifier(X9ObjectIdentifiers.id_ecPublicKey, GMObjectIdentifiers.sm2p256v1),
                        rawPoint);
                return KeyFactory.getInstance("EC", CryptoEngine.PROVIDER)
                        .generatePublic(new X509EncodedKeySpec(spki.getEncoded()));
            } catch (Exception e) {
                lastError = e;
            }
        }
        throw new CryptoException(
                "公钥格式无效：请提供 X.509 / PEM 格式的 SM2 公钥（sm2p256v1 曲线），也支持未压缩点 04||X||Y 的 Base64/HEX",
                lastError);
    }

    public static PrivateKey parsePrivateKey(String text, Algorithm algorithm) throws CryptoException {
        if (algorithm != Algorithm.RSA && algorithm != Algorithm.SM2) {
            throw new CryptoException("不支持的密钥算法：" + algorithm);
        }
        KeyData data = readKeyData(text, false);
        if (data.pemType != null && data.pemType.toUpperCase().contains("PUBLIC")) {
            throw new CryptoException("当前需要私钥，但输入的是公钥，请粘贴私钥");
        }
        Exception lastError = null;

        if (algorithm == Algorithm.RSA) {
            boolean pkcs1Hint = data.pemType != null && data.pemType.toUpperCase().contains("RSA PRIVATE");
            if (!pkcs1Hint) {
                try {
                    PrivateKey key = KeyFactory.getInstance("RSA", CryptoEngine.PROVIDER)
                            .generatePrivate(new PKCS8EncodedKeySpec(data.der));
                    if (key instanceof java.security.interfaces.RSAPrivateKey) {
                        return key;
                    }
                } catch (GeneralSecurityException e) {
                    lastError = e;
                }
            }
            // PKCS#1 RSAPrivateKey, wrapped into PKCS#8 for the key factory.
            try {
                RSAPrivateKey pkcs1 = RSAPrivateKey.getInstance(ASN1Primitive.fromByteArray(data.der));
                PrivateKeyInfo info = new PrivateKeyInfo(
                        new AlgorithmIdentifier(PKCSObjectIdentifiers.rsaEncryption, DERNull.INSTANCE), pkcs1);
                return KeyFactory.getInstance("RSA", CryptoEngine.PROVIDER)
                        .generatePrivate(new PKCS8EncodedKeySpec(info.getEncoded()));
            } catch (Exception e) {
                lastError = e;
            }
            if (pkcs1Hint) {
                // Fall through to the common error with the PKCS#8 attempt also recorded if possible.
                try {
                    return KeyFactory.getInstance("RSA", CryptoEngine.PROVIDER)
                            .generatePrivate(new PKCS8EncodedKeySpec(data.der));
                } catch (GeneralSecurityException ignored) {
                    // keep PKCS#1 error as cause
                }
            }
            throw new CryptoException("私钥格式无效：请提供 PKCS#8 / PKCS#1（PEM 或 Base64）格式的 RSA 私钥", lastError);
        }

        // SM2: standard PKCS#8 first.
        try {
            PrivateKey key = KeyFactory.getInstance("EC", CryptoEngine.PROVIDER)
                    .generatePrivate(new PKCS8EncodedKeySpec(data.der));
            if (key instanceof java.security.interfaces.ECPrivateKey) {
                ensureSm2Curve(((java.security.interfaces.ECPrivateKey) key).getParams(), false);
                return key;
            }
        } catch (CryptoException e) {
            throw e;
        } catch (GeneralSecurityException e) {
            lastError = e;
        }

        // SEC#1 ECPrivateKey (PEM "EC PRIVATE KEY") uses the same curve as SM2 in this tool.
        try {
            ECPrivateKey sec1 = ECPrivateKey.getInstance(ASN1Primitive.fromByteArray(data.der));
            BigInteger d = sec1.getKey();
            if (d.signum() > 0 && d.compareTo(SM2_CURVE.getN()) < 0) {
                PrivateKeyInfo info = new PrivateKeyInfo(
                        new AlgorithmIdentifier(X9ObjectIdentifiers.id_ecPublicKey, GMObjectIdentifiers.sm2p256v1),
                        new ECPrivateKey(256, d));
                return KeyFactory.getInstance("EC", CryptoEngine.PROVIDER)
                        .generatePrivate(new PKCS8EncodedKeySpec(info.getEncoded()));
            }
        } catch (Exception e) {
            lastError = e;
        }

        // Raw 32-byte scalar (Base64/HEX) or 64-char HEX private key.
        byte[] scalar = null;
        if (data.der.length == 32) {
            scalar = data.der;
        } else if (data.hexCandidate != null && data.hexCandidate.length() == 64
                && HEX_PATTERN.matcher(data.hexCandidate).matches()) {
            try {
                scalar = Hex.decode(data.hexCandidate);
            } catch (CryptoException ignored) {
                // fall through to error
            }
        }
        if (scalar != null) {
            try {
                BigInteger d = new BigInteger(1, scalar);
                if (d.signum() > 0 && d.compareTo(SM2_CURVE.getN()) < 0) {
                    PrivateKeyInfo info = new PrivateKeyInfo(
                            new AlgorithmIdentifier(X9ObjectIdentifiers.id_ecPublicKey, GMObjectIdentifiers.sm2p256v1),
                            new ECPrivateKey(256, d));
                    return KeyFactory.getInstance("EC", CryptoEngine.PROVIDER)
                            .generatePrivate(new PKCS8EncodedKeySpec(info.getEncoded()));
                }
            } catch (Exception e) {
                lastError = e;
            }
        }
        throw new CryptoException(
                "私钥格式无效：请提供 PKCS#8 / SEC1（PEM 或 Base64）格式的 SM2 私钥（sm2p256v1 曲线），也支持 32 字节原始私钥的 Base64/HEX",
                lastError);
    }

    public static byte[] rsaEncrypt(byte[] plaintext, PublicKey publicKey, RsaPadding padding) throws CryptoException {
        if (!(publicKey instanceof java.security.interfaces.RSAPublicKey)) {
            throw new CryptoException("RSA 加密需要 RSA 公钥");
        }
        byte[] data = plaintext == null ? new byte[0] : plaintext;
        int modulusBytes = modulusBytes((RSAKey) publicKey);
        int overhead = padding == RsaPadding.PKCS1 ? RSA_PKCS1_OVERHEAD : RSA_OAEP_SHA256_OVERHEAD;
        int maxChunk = modulusBytes - overhead;
        if (maxChunk < 1) {
            throw new CryptoException("RSA 密钥长度过短，无法使用 " + padding.getLabel() + " 进行加密");
        }
        try {
            Cipher cipher = createRsaCipher(Cipher.ENCRYPT_MODE, publicKey, padding);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            if (data.length == 0) {
                byte[] block = cipher.doFinal(data);
                out.write(block, 0, block.length);
            } else {
                for (int offset = 0; offset < data.length; offset += maxChunk) {
                    int length = Math.min(maxChunk, data.length - offset);
                    byte[] block = cipher.doFinal(data, offset, length);
                    out.write(block, 0, block.length);
                }
            }
            return out.toByteArray();
        } catch (GeneralSecurityException e) {
            throw new CryptoException("RSA 加密失败，请检查公钥和填充方式是否正确", e);
        }
    }

    public static byte[] rsaDecrypt(byte[] ciphertext, PrivateKey privateKey, RsaPadding padding) throws CryptoException {
        if (!(privateKey instanceof java.security.interfaces.RSAPrivateKey)) {
            throw new CryptoException("RSA 解密需要 RSA 私钥");
        }
        byte[] data = ciphertext == null ? new byte[0] : ciphertext;
        if (data.length == 0) {
            throw new CryptoException("请输入要解密的密文");
        }
        int modulusBytes = modulusBytes((RSAKey) privateKey);
        if (data.length % modulusBytes != 0) {
            throw new CryptoException("RSA 密文长度不正确（应为 " + modulusBytes
                    + " 字节的整数倍），请检查密文、输出格式或填充方式");
        }
        try {
            Cipher cipher = createRsaCipher(Cipher.DECRYPT_MODE, privateKey, padding);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            for (int offset = 0; offset < data.length; offset += modulusBytes) {
                byte[] block = cipher.doFinal(data, offset, modulusBytes);
                out.write(block, 0, block.length);
            }
            return out.toByteArray();
        } catch (BadPaddingException e) {
            throw new CryptoException("RSA 解密失败：私钥不匹配、填充方式不一致或密文已损坏", e);
        } catch (GeneralSecurityException e) {
            throw new CryptoException("RSA 解密失败：私钥不匹配或密文已损坏", e);
        }
    }

    public static byte[] sm2Encrypt(byte[] plaintext, PublicKey publicKey, Sm2CipherMode mode) throws CryptoException {
        if (!(publicKey instanceof ECPublicKey)) {
            throw new CryptoException("SM2 加密需要 SM2 公钥");
        }
        ECPublicKey ecKey = (ECPublicKey) publicKey;
        ensureSm2Curve(ecKey.getParams(), true);
        byte[] data = plaintext == null ? new byte[0] : plaintext;
        if (data.length == 0) {
            throw new CryptoException("请输入要加密的内容（SM2 不支持加密空内容）");
        }
        try {
            ECPublicKeyParameters keyParameters = new ECPublicKeyParameters(
                    SM2_CURVE.getCurve().createPoint(ecKey.getW().getAffineX(), ecKey.getW().getAffineY()),
                    SM2_DOMAIN);
            SM2Engine engine = new SM2Engine(toEngineMode(mode));
            CipherParameters parameters = new ParametersWithRandom(keyParameters, RANDOM);
            engine.init(true, parameters);
            return engine.processBlock(data, 0, data.length);
        } catch (InvalidCipherTextException | RuntimeException e) {
            throw new CryptoException("SM2 加密失败，请检查公钥是否正确", e);
        }
    }

    public static byte[] sm2Decrypt(byte[] ciphertext, PrivateKey privateKey, Sm2CipherMode mode) throws CryptoException {
        if (!(privateKey instanceof java.security.interfaces.ECPrivateKey)) {
            throw new CryptoException("SM2 解密需要 SM2 私钥");
        }
        java.security.interfaces.ECPrivateKey ecKey = (java.security.interfaces.ECPrivateKey) privateKey;
        ensureSm2Curve(ecKey.getParams(), false);
        byte[] data = ciphertext == null ? new byte[0] : ciphertext;
        if (data.length < 97) {
            throw new CryptoException("SM2 密文长度不足或已损坏，请检查密文和输出格式");
        }
        try {
            ECPrivateKeyParameters keyParameters = new ECPrivateKeyParameters(ecKey.getS(), SM2_DOMAIN);
            SM2Engine engine = new SM2Engine(toEngineMode(mode));
            engine.init(false, keyParameters);
            return engine.processBlock(data, 0, data.length);
        } catch (InvalidCipherTextException e) {
            throw new CryptoException("SM2 解密失败：私钥不匹配、密文顺序不一致或密文已损坏", e);
        } catch (RuntimeException e) {
            throw new CryptoException("SM2 解密失败：私钥不匹配、密文顺序不一致或密文已损坏", e);
        }
    }

    private static SM2Engine.Mode toEngineMode(Sm2CipherMode mode) {
        return mode == Sm2CipherMode.C1C2C3 ? SM2Engine.Mode.C1C2C3 : SM2Engine.Mode.C1C3C2;
    }

    private static Cipher createRsaCipher(int opMode, Key key, RsaPadding padding)
            throws GeneralSecurityException {
        if (padding == RsaPadding.PKCS1) {
            Cipher cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding", CryptoEngine.PROVIDER);
            cipher.init(opMode, key);
            return cipher;
        }
        Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPPadding", CryptoEngine.PROVIDER);
        cipher.init(opMode, key, OAEP_SHA256);
        return cipher;
    }

    private static int modulusBytes(RSAKey key) {
        return (key.getModulus().bitLength() + 7) / 8;
    }

    private static void ensureSm2Curve(ECParameterSpec params, boolean publicKey) throws CryptoException {
        if (params == null || params.getOrder() == null || !SM2_CURVE.getN().equals(params.getOrder())) {
            throw new CryptoException((publicKey ? "公钥" : "私钥")
                    + "不是 SM2 密钥（需要 sm2p256v1 曲线），请检查密钥类型");
        }
    }

    private static String toPem(String type, byte[] der) {
        String base64 = Base64.getEncoder().encodeToString(der);
        StringBuilder body = new StringBuilder();
        for (int i = 0; i < base64.length(); i += 64) {
            if (i > 0) {
                body.append('\n');
            }
            body.append(base64, i, Math.min(i + 64, base64.length()));
        }
        return "-----BEGIN " + type + "-----\n" + body + "\n-----END " + type + "-----";
    }

    private static KeyData readKeyData(String text, boolean publicKey) throws CryptoException {
        String label = publicKey ? "公钥" : "私钥";
        if (text == null || text.trim().isEmpty()) {
            throw new CryptoException("请输入" + label);
        }
        String trimmed = text.trim();
        String pemType = null;
        String body = trimmed;
        Matcher matcher = PEM_PATTERN.matcher(trimmed);
        if (matcher.find()) {
            pemType = matcher.group(1).trim();
            body = matcher.group(2);
        }
        String compact = body.replaceAll("\\s+", "");
        if (compact.isEmpty()) {
            throw new CryptoException(label + "内容为空，请粘贴 Base64 或 PEM 格式的" + label);
        }
        byte[] der;
        try {
            der = Base64.getDecoder().decode(compact);
        } catch (IllegalArgumentException e) {
            // Try HEX as a convenience for raw SM2 keys; DER keys are almost always Base64/PEM.
            try {
                der = Hex.decode(compact);
            } catch (CryptoException hexError) {
                throw new CryptoException(label + "格式无效：需要 Base64 或 PEM 编码，请检查是否复制完整", e);
            }
        }
        return new KeyData(der, pemType, compact);
    }

    private static final class KeyData {
        final byte[] der;
        final String pemType;
        final String hexCandidate;

        KeyData(byte[] der, String pemType, String hexCandidate) {
            this.der = der;
            this.pemType = pemType;
            this.hexCandidate = hexCandidate;
        }
    }
}
