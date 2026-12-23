package com.cryptotoolbox.idea.crypto;

/**
 * All tools shown in the sidebar, in display order.
 */
public enum Algorithm {
    AES("AES", Kind.SYMMETRIC, "AES 对称加密", IconKind.LOCK),
    DES("DES", Kind.SYMMETRIC, "DES 对称加密", IconKind.LOCK),
    TRIPLE_DES("3DES", Kind.SYMMETRIC, "3DES 对称加密", IconKind.LOCK),
    RSA("RSA", Kind.ASYMMETRIC, "RSA 非对称加密", IconKind.KEY),
    SM2("SM2", Kind.ASYMMETRIC, "SM2 非对称加密", IconKind.KEY),
    SM3("SM3", Kind.HASH, "SM3 消息摘要", IconKind.HASH),
    SM4("SM4", Kind.SYMMETRIC, "SM4 对称加密", IconKind.LOCK),
    MD5("MD5", Kind.HASH, "MD5 消息摘要", IconKind.HASH),
    SHA1("SHA-1", Kind.HASH, "SHA-1 消息摘要", IconKind.HASH),
    SHA256("SHA-256", Kind.HASH, "SHA-256 消息摘要", IconKind.HASH),
    HMAC("HMAC", Kind.HMAC, "HMAC 消息认证码", IconKind.HMAC),
    BASE64("Base64", Kind.CODEC, "Base64 编码", IconKind.BASE64),
    URL_ENCODE("URL Encode", Kind.CODEC, "URL 编码", IconKind.URL_ENCODE),
    URL_DECODE("URL Decode", Kind.CODEC, "URL 解码", IconKind.URL_DECODE);

    public enum Kind {
        SYMMETRIC, ASYMMETRIC, HASH, HMAC, CODEC
    }

    public enum IconKind {
        LOCK, KEY, HASH, HMAC, BASE64, URL_ENCODE, URL_DECODE
    }

    private final String displayName;
    private final Kind kind;
    private final String title;
    private final IconKind iconKind;

    Algorithm(String displayName, Kind kind, String title, IconKind iconKind) {
        this.displayName = displayName;
        this.kind = kind;
        this.title = title;
        this.iconKind = iconKind;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Kind getKind() {
        return kind;
    }

    public String getTitle() {
        return title;
    }

    public IconKind getIconKind() {
        return iconKind;
    }

    public boolean isSymmetric() {
        return kind == Kind.SYMMETRIC;
    }

    public boolean isAsymmetric() {
        return kind == Kind.ASYMMETRIC;
    }

    public boolean isHash() {
        return kind == Kind.HASH;
    }

    public boolean isHmac() {
        return kind == Kind.HMAC;
    }

    public boolean isCodec() {
        return kind == Kind.CODEC;
    }

    public boolean supportsOutputFormat() {
        return kind == Kind.SYMMETRIC || kind == Kind.ASYMMETRIC || kind == Kind.HMAC;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
