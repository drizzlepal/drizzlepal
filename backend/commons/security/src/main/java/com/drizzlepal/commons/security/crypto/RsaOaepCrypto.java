package com.drizzlepal.commons.security.crypto;

import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import java.lang.reflect.Constructor;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Security;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Base64;
import java.security.spec.AlgorithmParameterSpec;

/**
 * RSA-OAEP 非对称加密工具。
 * 支持 SHA-256 + MGF1-SHA-256 (需 BouncyCastle)。
 */
@Component
public class RsaOaepCrypto {

    /** BouncyCastle MGF1ParameterSpec 类（运行时反射加载）。 */
    private static Class<?> MGF1_PARAMETER_SPEC_CLASS;

    static {
        if (Security.getProvider("BC") == null) {
            try {
                Security.addProvider((java.security.Provider) Class.forName("org.bouncycastle.jce.provider.BouncyCastleProvider").getDeclaredConstructor().newInstance());
            } catch (Exception e) {
                // 忽略，运行时回退
            }
        }
        try {
            MGF1_PARAMETER_SPEC_CLASS = Class.forName("org.bouncycastle.jcajce.spec.MGF1ParameterSpec");
        } catch (Exception e) {
            // 运行时回退
        }
    }

    /**
     * 生成 RSA 密钥对。
     *
     * @param keySize 密钥位数 (建议 2048 或 3072)
     * @return 密钥对
     */
    public KeyPair generateKeyPair(int keySize) {
        try {
            KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA", "BC");
            kpg.initialize(keySize);
            return kpg.generateKeyPair();
        } catch (Exception e) {
            throw new CryptoException("生成 RSA 密钥对失败", e);
        }
    }

    /**
     * 获取公钥 SPKI Base64。
     *
     * @param publicKey 公钥
     * @return 公钥 Base64
     */
    public String getPublicKeyBase64(RSAPublicKey publicKey) {
        return Base64.getEncoder().encodeToString(publicKey.getEncoded());
    }

    /**
     * 从 SPKI Base64 还原公钥。
     *
     * @param spkiBase64 SPKI Base64
     * @return 公钥
     */
    public RSAPublicKey restorePublicKey(String spkiBase64) {
        try {
            byte[] der = Base64.getDecoder().decode(spkiBase64);
            java.security.spec.X509EncodedKeySpec spec = new java.security.spec.X509EncodedKeySpec(der);
            java.security.KeyFactory kf = java.security.KeyFactory.getInstance("RSA", "BC");
            return (RSAPublicKey) kf.generatePublic(spec);
        } catch (Exception e) {
            throw new CryptoException("还原公钥失败", e);
        }
    }

    /**
     * 从 PKCS#8 Base64 还原私钥。
     *
     * @param pkcs8Base64 PKCS#8 Base64
     * @return 私钥
     */
    public RSAPrivateKey restorePrivateKey(String pkcs8Base64) {
        try {
            byte[] der = Base64.getDecoder().decode(pkcs8Base64);
            java.security.spec.PKCS8EncodedKeySpec spec = new java.security.spec.PKCS8EncodedKeySpec(der);
            java.security.KeyFactory kf = java.security.KeyFactory.getInstance("RSA", "BC");
            return (RSAPrivateKey) kf.generatePrivate(spec);
        } catch (Exception e) {
            throw new CryptoException("还原私钥失败", e);
        }
    }

    /**
     * RSA-OAEP-SHA256 加密 (用于加密 CEK)。
     *
     * @param publicKey 公钥
     * @param plaintext 明文 (CEK)
     * @return 密文 Base64
     */
    public String encrypt(RSAPublicKey publicKey, byte[] plaintext) {
        try {
            Cipher cipher;
            OAEPParameterSpec oaepSpec;
            if (MGF1_PARAMETER_SPEC_CLASS != null) {
                cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding", "BC");
                Constructor<?> constructor = MGF1_PARAMETER_SPEC_CLASS.getConstructor(String.class);
                Object mgf1Spec = constructor.newInstance("SHA-256");
                oaepSpec = new OAEPParameterSpec("SHA-256", "MGF1", (AlgorithmParameterSpec) mgf1Spec, PSource.PSpecified.DEFAULT);
            } else {
                cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
                oaepSpec = new OAEPParameterSpec("SHA-256", "MGF1", OAEPParameterSpec.DEFAULT.getMGFParameters(), PSource.PSpecified.DEFAULT);
            }
            cipher.init(Cipher.ENCRYPT_MODE, publicKey, oaepSpec);
            byte[] encrypted = cipher.doFinal(plaintext);
            return Base64.getEncoder().encodeToString(encrypted);
        } catch (Exception e) {
            throw new CryptoException("RSA-OAEP 加密失败", e);
        }
    }

    /**
     * RSA-OAEP-SHA256 解密 (用于解密 CEK)。
     *
     * @param privateKey 私钥
     * @param ciphertextBase64 密文 Base64
     * @return 明文 (CEK)
     */
    public byte[] decrypt(RSAPrivateKey privateKey, String ciphertextBase64) {
        try {
            Cipher cipher;
            OAEPParameterSpec oaepSpec;
            if (MGF1_PARAMETER_SPEC_CLASS != null) {
                cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding", "BC");
                Constructor<?> constructor = MGF1_PARAMETER_SPEC_CLASS.getConstructor(String.class);
                Object mgf1Spec = constructor.newInstance("SHA-256");
                oaepSpec = new OAEPParameterSpec("SHA-256", "MGF1", (AlgorithmParameterSpec) mgf1Spec, PSource.PSpecified.DEFAULT);
            } else {
                cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
                oaepSpec = new OAEPParameterSpec("SHA-256", "MGF1", OAEPParameterSpec.DEFAULT.getMGFParameters(), PSource.PSpecified.DEFAULT);
            }
            cipher.init(Cipher.DECRYPT_MODE, privateKey, oaepSpec);
            byte[] ciphertext = Base64.getDecoder().decode(ciphertextBase64);
            return cipher.doFinal(ciphertext);
        } catch (Exception e) {
            throw new CryptoException("RSA-OAEP 解密失败", e);
        }
    }

    /**
     * 加密异常。
     */
    public static class CryptoException extends RuntimeException {
        /**
         * 构造加密异常。
         *
         * @param message 异常消息
         * @param cause   原因
         */
        public CryptoException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}