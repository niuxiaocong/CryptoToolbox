package com.cryptotoolbox.idea.crypto;

import org.bouncycastle.asn1.pkcs.PrivateKeyInfo;
import org.bouncycastle.asn1.x509.SubjectPublicKeyInfo;
import org.bouncycastle.crypto.digests.SM3Digest;
import org.bouncycastle.crypto.macs.HMac;
import org.bouncycastle.crypto.params.KeyParameter;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CryptoServiceTest {

    private static final String AES_KEY_HEX = "2b7e151628aed2a6abf7158809cf4f3c";
    private static final String AES_IV_HEX = "000102030405060708090a0b0c0d0e0f";

    // ---------------------------------------------------------------- AES

    @Test
    void aesMatchesIndependentVectors() throws Exception {
        String plaintext = "Hello, Crypto Toolbox!";
        String expected = "c244d7d7d10a2e962a31698170b0c9aceed17fcc2670b3c334a300f6d875ec32";
        String ciphertext = CryptoService.symmetricEncrypt(
                Algorithm.AES, "CBC", "PKCS5Padding", AES_KEY_HEX, "HEX", AES_IV_HEX, plaintext, "HEX");
        assertEquals(expected, ciphertext);
        assertEquals(plaintext, CryptoService.symmetricDecrypt(
                Algorithm.AES, "CBC", "PKCS5Padding", AES_KEY_HEX, "HEX", AES_IV_HEX, ciphertext, "HEX"));

        String chinese = "你好，Crypto Toolbox 加解密测试！";
        String chineseCipher = CryptoService.symmetricEncrypt(
                Algorithm.AES, "CBC", "PKCS5Padding", AES_KEY_HEX, "HEX", AES_IV_HEX, chinese, "HEX");
        assertEquals("03c08d3e51f5f79e8e5ad328737397ab1db7f35b6941b5ef0473c819963675b4"
                + "9963e43ad2949850d87982c63d6b9649", chineseCipher);
        assertEquals(chinese, CryptoService.symmetricDecrypt(
                Algorithm.AES, "CBC", "PKCS5Padding", AES_KEY_HEX, "HEX", AES_IV_HEX, chineseCipher, "HEX"));

        byte[] block = Hex.decode("6bc1bee22e409f96e93d7e117393172a");
        byte[] encrypted = CryptoEngine.symmetricEncrypt(
                Algorithm.AES, "CBC", "NoPadding", Hex.decode(AES_KEY_HEX), Hex.decode(AES_IV_HEX), block);
        assertEquals("7649abac8119b246cee98e9b12e9197d", Hex.encode(encrypted));
        assertArrayEquals(block, CryptoEngine.symmetricDecrypt(
                Algorithm.AES, "CBC", "NoPadding", Hex.decode(AES_KEY_HEX), Hex.decode(AES_IV_HEX), encrypted));

        // ECB reference vector from an independent implementation.
        String ecb = CryptoService.symmetricEncrypt(
                Algorithm.AES, "ECB", "PKCS5Padding", AES_KEY_HEX, "HEX", "", plaintext, "HEX");
        assertEquals("819fd1eb960ac1fd69015b81dea4eb2088b6bb976cebd0248fad1d28fb5f31c6", ecb);
    }

    @Test
    void aesSupportsEveryModePaddingAndAutoIv() throws Exception {
        String key24 = "00112233445566778899aabbccddeeff0123456789aabbcc";
        for (String mode : CryptoEngine.supportedModes(Algorithm.AES)) {
            for (String padding : CryptoEngine.supportedPaddings(mode)) {
                boolean blockMode = mode.equals("CBC") || mode.equals("ECB");
                java.util.List<String> inputs = new java.util.ArrayList<>();
                if (!blockMode) {
                    inputs.add("AES 流模式测试 " + mode + " 🔐");
                } else if (padding.equals("NoPadding")) {
                    inputs.add("0123456789abcdef0123456789abcdef");
                } else if (padding.equals("ZeroPadding")) {
                    inputs.add("AES ZeroPadding 测试 " + mode + " 结束");
                } else {
                    inputs.add("AES 全模式测试：Crypto Toolbox 🔐");
                    inputs.add("0123456789abcdef0123456789abcdef");
                    inputs.add("");
                }
                for (boolean autoIv : new boolean[]{false, true}) {
                    if (mode.equals("ECB") && autoIv) {
                        continue;
                    }
                    String iv = autoIv ? "" : ivFor(mode);
                    for (String input : inputs) {
                        String cipher = CryptoService.symmetricEncrypt(
                                Algorithm.AES, mode, padding, key24, "HEX", iv, input, "Base64");
                        assertFalse(cipher.isEmpty(), "ciphertext should not be empty for " + mode + "/" + padding);
                        String plain = CryptoService.symmetricDecrypt(
                                Algorithm.AES, mode, padding, key24, "HEX", iv, cipher, "Base64");
                        assertEquals(input, plain, "round trip for " + mode + "/" + padding + " autoIv=" + autoIv);
                    }
                }
            }
        }
        // Empty plaintext with block padding and NoPadding stream modes (explicit IV for stream mode).
        assertArrayEquals(new byte[0], CryptoEngine.symmetricDecrypt(
                Algorithm.AES, "CFB", "NoPadding", Hex.decode(key24), new byte[16], new byte[0]));
        assertArrayEquals(new byte[0], CryptoEngine.symmetricDecrypt(
                Algorithm.AES, "ECB", "NoPadding", Hex.decode(key24), null, new byte[0]));
        // Auto IV is prefixed to the ciphertext, so decrypting with it must differ from explicit-IV output.
        String explicit = CryptoService.symmetricEncrypt(
                Algorithm.AES, "CBC", "PKCS5Padding", AES_KEY_HEX, "HEX", AES_IV_HEX, "same", "BASE64");
        String auto = CryptoService.symmetricEncrypt(
                Algorithm.AES, "CBC", "PKCS5Padding", AES_KEY_HEX, "HEX", "", "same", "BASE64");
        assertNotEquals(explicit, auto);
        assertTrue(OutputFormat.BASE64.decode(auto).length > OutputFormat.BASE64.decode(explicit).length);
        assertEquals("same", CryptoService.symmetricDecrypt(
                Algorithm.AES, "CBC", "PKCS5Padding", AES_KEY_HEX, "HEX", "", auto, "Base64"));
    }

    @Test
    void aesGcmMatchesNistVectors() throws Exception {
        byte[] key = new byte[16];
        byte[] iv = new byte[12];
        assertArrayEquals(Hex.decode("58e2fccefa7e3061367f1d57a4e7455a"),
                CryptoEngine.symmetricEncrypt(Algorithm.AES, "GCM", "NoPadding", key, iv, new byte[0]));
        byte[] expected = Hex.decode("0388dace60b6a392f328c2b971b2fe78ab6e47d42cec13bdf53a67b21257bddf");
        byte[] actual = CryptoEngine.symmetricEncrypt(Algorithm.AES, "GCM", "NoPadding", key, iv, new byte[16]);
        assertArrayEquals(expected, actual);
        assertArrayEquals(new byte[16], CryptoEngine.symmetricDecrypt(Algorithm.AES, "GCM", "NoPadding", key, iv, actual));

        byte[] tampered = actual.clone();
        tampered[tampered.length - 1] ^= 0x01;
        CryptoException error = assertThrows(CryptoException.class,
                () -> CryptoEngine.symmetricDecrypt(Algorithm.AES, "GCM", "NoPadding", key, iv, tampered));
        assertTrue(error.getMessage().contains("认证标签"));
    }

    // ------------------------------------------------------------ DES/3DES

    @Test
    void desAnd3DesMatchIndependentVectors() throws Exception {
        byte[] desKey = Hex.decode("0123456789abcdef");
        byte[] iv8 = Hex.decode("1234567890abcdef");
        byte[] block = "Now is t".getBytes(StandardCharsets.UTF_8);
        assertEquals("e5c7cdde872bf27c", Hex.encode(CryptoEngine.symmetricEncrypt(
                Algorithm.DES, "CBC", "NoPadding", desKey, iv8, block)));
        assertEquals("f85d4ab92066789e", Hex.encode(CryptoEngine.symmetricEncrypt(
                Algorithm.TRIPLE_DES, "CBC", "NoPadding",
                Hex.decode("0123456789abcdeffedcba9876543210"), iv8, block)));
        // 16-byte 3DES key (K1||K2) must be expanded to K1||K2||K1.
        assertEquals("134b98f8eeb3f607", Hex.encode(CryptoEngine.symmetricEncrypt(
                Algorithm.TRIPLE_DES, "CBC", "NoPadding",
                Hex.decode("0123456789abcdef23456789abcdef01"), iv8, block)));
    }

    @Test
    void desAnd3DesRoundTripAllModes() throws Exception {
        for (Algorithm algorithm : new Algorithm[]{Algorithm.DES, Algorithm.TRIPLE_DES}) {
            String key = algorithm == Algorithm.DES
                    ? "12345678"
                    : (algorithm == Algorithm.TRIPLE_DES ? "0123456789abcdef" : "");
            for (String mode : CryptoEngine.supportedModes(algorithm)) {
                for (String padding : CryptoEngine.supportedPaddings(mode)) {
                    String iv = mode.equals("ECB") ? "" : (mode.equals("CBC") ? "" : "12345678");
                    String input = ((mode.equals("CBC") || mode.equals("ECB")) && padding.equals("NoPadding"))
                            ? "0123456789abcdef"
                            : "DES 系列测试：" + mode + "/" + padding;
                    for (boolean autoIv : new boolean[]{false, true}) {
                        if (mode.equals("ECB") && autoIv) {
                            continue;
                        }
                        String useIv = autoIv ? "" : iv;
                        if (!mode.equals("ECB") && !autoIv && useIv.isEmpty()) {
                            // Explicit IV empty means auto IV, which the loop already covers.
                            continue;
                        }
                        String cipher = CryptoService.symmetricEncrypt(
                                algorithm, mode, padding, key, "文本", useIv, input, "Base64");
                        String plain = CryptoService.symmetricDecrypt(
                                algorithm, mode, padding, key, "文本", useIv, cipher, "Base64");
                        assertEquals(input, plain, algorithm + " " + mode + "/" + padding + " autoIv=" + autoIv);
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- SM4

    @Test
    void sm4MatchesStandardVectorsAndRoundTrips() throws Exception {
        byte[] key = Hex.decode("0123456789abcdeffedcba9876543210");
        byte[] block = key.clone();
        assertEquals("681edf34d206965e86b3e94f536e4246", Hex.encode(CryptoEngine.symmetricEncrypt(
                Algorithm.SM4, "ECB", "NoPadding", key, null, block)));
        assertArrayEquals(block, CryptoEngine.symmetricDecrypt(
                Algorithm.SM4, "ECB", "NoPadding", key, null, Hex.decode("681edf34d206965e86b3e94f536e4246")));

        String cipher = CryptoService.symmetricEncrypt(Algorithm.SM4, "CBC", "PKCS7Padding",
                "0123456789abcdeffedcba9876543210", "HEX", "000102030405060708090a0b0c0d0e0f",
                "Hello, Crypto Toolbox!", "HEX");
        assertEquals("f675f683b7ac87602489a4c01a8701ef1b91373bf7b2d09d688916e5699d4a29", cipher);
        assertEquals("Hello, Crypto Toolbox!", CryptoService.symmetricDecrypt(
                Algorithm.SM4, "CBC", "PKCS7Padding", "0123456789abcdeffedcba9876543210", "HEX",
                "000102030405060708090a0b0c0d0e0f", cipher, "HEX"));

        String sm4Key = "0123456789abcdef"; // 16 UTF-8 bytes
        for (String mode : CryptoEngine.supportedModes(Algorithm.SM4)) {
            for (String padding : CryptoEngine.supportedPaddings(mode)) {
                boolean blockMode = mode.equals("CBC") || mode.equals("ECB");
                String input = blockMode && padding.equals("NoPadding")
                        ? "0123456789abcdef"
                        : "国密 SM4 测试：" + mode + "/" + padding;
                String iv = "";
                String encrypted = CryptoService.symmetricEncrypt(
                        Algorithm.SM4, mode, padding, sm4Key, "文本", iv, input, "Base64");
                String decrypted = CryptoService.symmetricDecrypt(
                        Algorithm.SM4, mode, padding, sm4Key, "文本", iv, encrypted, "Base64");
                assertEquals(input, decrypted, "SM4 " + mode + "/" + padding);
            }
        }
    }

    // ---------------------------------------------------------- hash / HMAC

    @Test
    void hashesMatchKnownVectors() throws Exception {
        assertEquals("900150983cd24fb0d6963f7d28e17f72", CryptoService.digest(Algorithm.MD5, "abc"));
        assertEquals("a9993e364706816aba3e25717850c26c9cd0d89d", CryptoService.digest(Algorithm.SHA1, "abc"));
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                CryptoService.digest(Algorithm.SHA256, "abc"));
        assertEquals("66c7f0f462eeedd9d1f2d46bdc10e4e24167c4875cf2f7a2297da02b8f4ba8e0",
                CryptoService.digest(Algorithm.SM3, "abc"));
        assertEquals("debe9ff92275b8a138604889c18e5a4d6fdb70e5387e5765293dcba39c0c5732",
                CryptoService.digest(Algorithm.SM3, "abcd".repeat(16)));
        assertEquals("d41d8cd98f00b204e9800998ecf8427e", CryptoService.digest(Algorithm.MD5, ""));
        // UTF-8 encoding is used for non-ASCII text.
        assertEquals("900150983cd24fb0d6963f7d28e17f72", CryptoService.digest(Algorithm.MD5, "abc"));
        assertEquals(64, CryptoService.digest(Algorithm.SHA256, "中文内容").length());
        assertEquals(64, CryptoService.digest(Algorithm.SM3, "中文内容").length());
    }

    @Test
    void hmacMatchesRfc4231AndSm3Reference() throws Exception {
        String key = "0b".repeat(20);
        String data = "Hi There";
        // RFC 2202 test case 1 for HMAC-MD5 uses a 16-byte key; RFC 4231 cases use 20 bytes.
        assertEquals("9294727a3638bb1c13f48ef8158bfc9d",
                CryptoService.hmac("HmacMD5", "0b".repeat(16), "HEX", data, "HEX"));
        assertEquals("b617318655057264e28bc0b6fb378c8ef146be00",
                CryptoService.hmac("HmacSHA1", key, "HEX", data, "HEX"));
        assertEquals("b0344c61d8db38535ca8afceaf0bf12b881dc200c9833da726e9376c2e32cff7",
                CryptoService.hmac("HmacSHA256", key, "HEX", data, "HEX"));

        HMac reference = new HMac(new SM3Digest());
        byte[] sm3Key = "secret-key".getBytes(StandardCharsets.UTF_8);
        reference.init(new KeyParameter(sm3Key));
        byte[] message = "HMAC-SM3 消息认证码".getBytes(StandardCharsets.UTF_8);
        reference.update(message, 0, message.length);
        byte[] expected = new byte[reference.getMacSize()];
        reference.doFinal(expected, 0);
        assertEquals(Hex.encode(expected), CryptoService.hmac("HmacSM3", "secret-key", "文本",
                "HMAC-SM3 消息认证码", "HEX"));
    }

    // ---------------------------------------------------------------- RSA

    @Test
    void rsaInteroperatesWithPythonCryptographyFixtures() throws Exception {
        String privatePem = readResource("rsa_py_private.pem");
        String message = "Crypto Toolbox RSA interop 你好";
        assertEquals(message, CryptoService.rsaDecrypt(
                readResource("rsa_pkcs1_b64.txt"), privatePem, "PKCS1Padding", "Base64"));
        assertEquals(message, CryptoService.rsaDecrypt(
                readResource("rsa_oaep_sha256_b64.txt"), privatePem, "OAEP-SHA256", "Base64"));
        assertEquals(message, CryptoService.rsaDecrypt(
                readResource("rsa_oaep_sha256_b64.txt"), privatePem, "OAEPWithSHA-256AndMGF1Padding", "Base64"));

        // The public key produced by Python should also be accepted.
        String publicPem = readResource("rsa_py_public.pem");
        AsymmetricCrypto.parsePublicKey(publicPem, Algorithm.RSA);
        CryptoException wrongPadding = assertThrows(CryptoException.class, () -> CryptoService.rsaDecrypt(
                readResource("rsa_pkcs1_b64.txt"), privatePem, "OAEP-SHA256", "Base64"));
        assertTrue(wrongPadding.getMessage().contains("RSA 解密失败"));
    }

    @Test
    void rsaKeyFormatsAndChunkedRoundTrip() throws Exception {
        KeyPair pair = AsymmetricCrypto.generateRsaKeyPair(1024);
        KeyPair other = AsymmetricCrypto.generateRsaKeyPair(1024);
        String publicPem = AsymmetricCrypto.encodePublicKey(pair.getPublic());
        String privatePem = AsymmetricCrypto.encodePrivateKey(pair.getPrivate());

        assertTrue(publicPem.startsWith("-----BEGIN PUBLIC KEY-----"));
        assertTrue(privatePem.startsWith("-----BEGIN PRIVATE KEY-----"));
        assertTrue(publicPem.contains("\n"));
        // PEM, bare Base64 and PKCS#1 encodings must all parse.
        String publicBare = Base64.getEncoder().encodeToString(pair.getPublic().getEncoded());
        String privateBare = Base64.getEncoder().encodeToString(pair.getPrivate().getEncoded());
        AsymmetricCrypto.parsePublicKey(publicBare, Algorithm.RSA);
        AsymmetricCrypto.parsePrivateKey(privateBare, Algorithm.RSA);

        byte[] pkcs1Private = PrivateKeyInfo.getInstance(pair.getPrivate().getEncoded())
                .parsePrivateKey().toASN1Primitive().getEncoded();
        byte[] pkcs1Public = SubjectPublicKeyInfo.getInstance(pair.getPublic().getEncoded())
                .parsePublicKey().getEncoded();
        String pkcs1PrivatePem = pem("RSA PRIVATE KEY", pkcs1Private);
        String pkcs1PublicPem = pem("RSA PUBLIC KEY", pkcs1Public);
        AsymmetricCrypto.parsePrivateKey(pkcs1PrivatePem, Algorithm.RSA);
        AsymmetricCrypto.parsePublicKey(pkcs1PublicPem, Algorithm.RSA);

        String longMessage = "RSA 分段加解密测试：Crypto Toolbox 支持超过单块长度的文本。".repeat(8);
        for (RsaPadding padding : RsaPadding.values()) {
            for (String outputFormat : new String[]{"Base64", "HEX"}) {
                String cipher = CryptoService.rsaEncrypt(longMessage, publicPem, padding.getLabel(), outputFormat);
                assertEquals(longMessage, CryptoService.rsaDecrypt(cipher, privatePem, padding.getLabel(), outputFormat),
                        "RSA " + padding + " " + outputFormat);
                // PKCS#1 PEM forms should work as well.
                String cipher2 = CryptoService.rsaEncrypt(longMessage, pkcs1PublicPem, padding.getLabel(), "Base64");
                assertEquals(longMessage, CryptoService.rsaDecrypt(cipher2, pkcs1PrivatePem, padding.getLabel(), "Base64"));
            }
        }

        String cipher = CryptoService.rsaEncrypt("secret", publicPem, "PKCS1Padding", "Base64");
        String wrongPrivate = AsymmetricCrypto.encodePrivateKey(other.getPrivate());
        assertThrows(CryptoException.class, () -> CryptoService.rsaDecrypt(
                cipher, wrongPrivate, "PKCS1Padding", "Base64"));
        // Empty messages still round-trip through the engine.
        for (RsaPadding padding : RsaPadding.values()) {
            PublicKey pub = AsymmetricCrypto.parsePublicKey(publicPem, Algorithm.RSA);
            PrivateKey priv = AsymmetricCrypto.parsePrivateKey(privatePem, Algorithm.RSA);
            byte[] encrypted = AsymmetricCrypto.rsaEncrypt(new byte[0], pub, padding);
            assertEquals(128, encrypted.length);
            assertArrayEquals(new byte[0], AsymmetricCrypto.rsaDecrypt(encrypted, priv, padding));
        }
    }

    // ---------------------------------------------------------------- SM2

    @Test
    void sm2RoundTripAllModesAndKeyFormats() throws Exception {
        KeyPair pair = AsymmetricCrypto.generateSm2KeyPair();
        KeyPair other = AsymmetricCrypto.generateSm2KeyPair();
        String publicPem = AsymmetricCrypto.encodePublicKey(pair.getPublic());
        String privatePem = AsymmetricCrypto.encodePrivateKey(pair.getPrivate());
        String message = "SM2 国密非对称加密测试：Crypto Toolbox，支持长文本。".repeat(3);

        for (Sm2CipherMode mode : Sm2CipherMode.values()) {
            for (String format : new String[]{"Base64", "HEX"}) {
                String cipher = CryptoService.sm2Encrypt(message, publicPem, mode.getLabel(), format);
                byte[] raw = OutputFormat.fromLabel(format).decode(cipher);
                assertEquals(message.getBytes(StandardCharsets.UTF_8).length + 97, raw.length,
                        "SM2 ciphertext should be C1(65) + C3(32) + C2(n)");
                assertEquals(0x04, raw[0] & 0xff);
                assertEquals(message, CryptoService.sm2Decrypt(cipher, privatePem, mode.getLabel(), format),
                        "SM2 " + mode + " " + format);
            }
        }

        // SM2 (per GB/T 32918) does not define encryption of an empty message.
        for (Sm2CipherMode mode : Sm2CipherMode.values()) {
            CryptoException emptyError = assertThrows(CryptoException.class,
                    () -> CryptoService.sm2Encrypt("", publicPem, mode.getLabel(), "Base64"));
            assertTrue(emptyError.getMessage().contains("空"));
        }

        String cipher = CryptoService.sm2Encrypt(message, publicPem, "C1C3C2", "Base64");
        assertThrows(CryptoException.class, () -> CryptoService.sm2Decrypt(
                cipher, privatePem, "C1C2C3", "Base64"));
        String wrongPrivate = AsymmetricCrypto.encodePrivateKey(other.getPrivate());
        assertThrows(CryptoException.class, () -> CryptoService.sm2Decrypt(
                cipher, wrongPrivate, "C1C3C2", "Base64"));

        byte[] tampered = Base64.getDecoder().decode(cipher);
        tampered[tampered.length - 1] ^= 0x01;
        assertThrows(CryptoException.class, () -> CryptoService.sm2Decrypt(
                Base64.getEncoder().encodeToString(tampered), privatePem, "C1C3C2", "Base64"));

        // Bare Base64/PEM parsing.
        String publicBare = Base64.getEncoder().encodeToString(pair.getPublic().getEncoded());
        String privateBare = Base64.getEncoder().encodeToString(pair.getPrivate().getEncoded());
        assertEquals(message, CryptoService.sm2Decrypt(
                CryptoService.sm2Encrypt(message, publicBare, "C1C3C2", "Base64"), privateBare, "C1C3C2", "Base64"));

        // Raw point (04||X||Y) and raw private scalar (32 bytes) formats.
        PublicKey parsedPub = AsymmetricCrypto.parsePublicKey(publicPem, Algorithm.SM2);
        PrivateKey parsedPriv = AsymmetricCrypto.parsePrivateKey(privatePem, Algorithm.SM2);
        assertTrue(parsedPub instanceof ECPublicKey);
        assertTrue(parsedPriv instanceof ECPrivateKey);
        ECPublicKey ecPub = (ECPublicKey) parsedPub;
        byte[] rawPoint = new byte[65];
        rawPoint[0] = 0x04;
        writeFixed32(ecPub.getW().getAffineX(), rawPoint, 1);
        writeFixed32(ecPub.getW().getAffineY(), rawPoint, 33);
        String rawPointBase64 = Base64.getEncoder().encodeToString(rawPoint);
        String scalarBase64 = Base64.getEncoder().encodeToString(toFixed32(((ECPrivateKey) parsedPriv).getS()));
        String scalarHex = Hex.encode(toFixed32(((ECPrivateKey) parsedPriv).getS()));
        for (String pub : new String[]{rawPointBase64, Base64.getEncoder().encodeToString(java.util.Arrays.copyOfRange(rawPoint, 1, 65)), Hex.encode(rawPoint)}) {
            String c = CryptoService.sm2Encrypt("raw point test", pub, "C1C3C2", "Base64");
            assertEquals("raw point test", CryptoService.sm2Decrypt(c, privatePem, "C1C3C2", "Base64"),
                    "public key format " + pub.substring(0, Math.min(12, pub.length())));
        }
        for (String priv : new String[]{scalarBase64, scalarHex}) {
            assertEquals("raw scalar test", CryptoService.sm2Decrypt(
                    CryptoService.sm2Encrypt("raw scalar test", publicPem, "C1C3C2", "Base64"),
                    priv, "C1C3C2", "Base64"));
        }

        // Reject a non-SM2 curve key with a helpful error.
        KeyPairGenerator generator = KeyPairGenerator.getInstance("EC", CryptoEngine.PROVIDER);
        generator.initialize(new ECGenParameterSpec("secp256r1"));
        KeyPair p256 = generator.generateKeyPair();
        CryptoException curveError = assertThrows(CryptoException.class, () -> CryptoService.sm2Encrypt(
                "x", AsymmetricCrypto.encodePublicKey(p256.getPublic()), "C1C3C2", "Base64"));
        assertTrue(curveError.getMessage().contains("sm2p256v1"));
    }

    // -------------------------------------------------------------- codecs

    @Test
    void base64AndUrlCodecsWork() throws Exception {
        String text = "Crypto Toolbox 中文 + / = ?&%";
        assertEquals("Q3J5cHRvIFRvb2xib3gg5Lit5paHICsgLyA9ID8mJQ==", CryptoService.base64Encode(text));
        assertEquals(text, CryptoService.base64Decode(CryptoService.base64Encode(text)));
        assertEquals(text, CryptoService.base64Decode("Q3J5cHRvIFRvb2xib3gg5Lit5paH\nICsgLyA9ID8mJQ")); // whitespace + missing padding

        String encoded = "Crypto+Toolbox+%E4%B8%AD%E6%96%87+%2B+%2F+%3D+%3F%26%25";
        assertEquals(encoded, CryptoService.urlEncode(text));
        assertEquals(text, CryptoService.urlDecode(encoded));
        assertEquals(text, CryptoService.urlDecode(CryptoService.urlEncode(text)));
        assertEquals("中文 test", CryptoService.urlDecode("%E4%B8%AD%E6%96%87+test"));
        assertEquals("a+b", CryptoService.urlDecode("a%2Bb"));
        assertThrows(CryptoException.class, () -> CryptoService.urlDecode("%ZZ"));
        assertThrows(CryptoException.class, () -> CryptoService.base64Decode("not base64 !!!"));
    }

    // -------------------------------------------------------------- errors

    @Test
    void validationErrorsAreClear() {
        assertTrue(assertThrows(CryptoException.class, () -> CryptoService.symmetricEncrypt(
                Algorithm.AES, "CBC", "PKCS5Padding", "short", "文本", "", "data", "Base64"))
                .getMessage().contains("16、24 或 32"));
        assertTrue(assertThrows(CryptoException.class, () -> CryptoService.symmetricEncrypt(
                Algorithm.AES, "CBC", "PKCS5Padding", AES_KEY_HEX, "HEX", "0102", "data", "Base64"))
                .getMessage().contains("IV 长度必须为 16 字节"));
        assertTrue(assertThrows(CryptoException.class, () -> CryptoService.symmetricEncrypt(
                Algorithm.AES, "CBC", "PKCS5Padding", "", "文本", "", "data", "Base64"))
                .getMessage().contains("请输入密钥"));
        assertTrue(assertThrows(CryptoException.class, () -> CryptoService.symmetricEncrypt(
                Algorithm.AES, "ECB", "PKCS5Padding", AES_KEY_HEX, "HEX", "", "data", "UNSUPPORTED"))
                .getMessage().contains("输出格式"));
        assertThrows(CryptoException.class, () -> CryptoService.symmetricEncrypt(
                Algorithm.AES, "CFB", "PKCS5Padding", AES_KEY_HEX, "HEX", "", "data", "Base64"));
        assertTrue(assertThrows(CryptoException.class, () -> CryptoService.symmetricDecrypt(
                Algorithm.AES, "CBC", "PKCS5Padding", "0123456789abcdef", "文本", "", "AAAA", "Base64"))
                .getMessage().contains("长度不足"));
        assertThrows(CryptoException.class, () -> CryptoService.symmetricEncrypt(
                Algorithm.AES, "CBC", "NoPadding", AES_KEY_HEX, "HEX", AES_IV_HEX, "not aligned", "HEX"));
        assertThrows(CryptoException.class, () -> CryptoService.digest(Algorithm.AES, "abc"));
        assertThrows(CryptoException.class, () -> CryptoService.symmetricDecrypt(
                Algorithm.AES, "CBC", "PKCS5Padding", AES_KEY_HEX, "HEX", AES_IV_HEX, "   ", "Base64"));
        assertThrows(CryptoException.class, () -> CryptoService.rsaEncrypt("x", "bad key", "PKCS1Padding", "Base64"));
        assertThrows(CryptoException.class, () -> CryptoService.sm2Decrypt(
                "AAAA", "bad key", "C1C3C2", "Base64"));
        assertThrows(CryptoException.class, () -> CryptoService.hmac("HmacSHA256", "", "文本", "data", "HEX"));
    }

    // ------------------------------------------------------------- helpers

    private static String ivFor(String mode) {
        if (mode.equals("ECB")) {
            return "";
        }
        if (mode.equals("GCM")) {
            return "000102030405060708090a0b";
        }
        return AES_IV_HEX;
    }

    private static String readResource(String name) throws IOException {
        try (InputStream in = CryptoServiceTest.class.getClassLoader().getResourceAsStream(name)) {
            if (in == null) {
                throw new IOException("Missing test resource: " + name);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).trim();
        }
    }

    private static String pem(String type, byte[] der) {
        String base64 = Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII)).encodeToString(der);
        return "-----BEGIN " + type + "-----\n" + base64 + "\n-----END " + type + "-----";
    }

    private static byte[] toFixed32(BigInteger value) {
        byte[] raw = value.toByteArray();
        if (raw.length == 32) {
            return raw;
        }
        byte[] fixed = new byte[32];
        if (raw.length > 32) {
            System.arraycopy(raw, raw.length - 32, fixed, 0, 32);
        } else {
            System.arraycopy(raw, 0, fixed, 32 - raw.length, raw.length);
        }
        return fixed;
    }

    private static void writeFixed32(BigInteger value, byte[] dest, int offset) {
        System.arraycopy(toFixed32(value), 0, dest, offset, 32);
    }
}
