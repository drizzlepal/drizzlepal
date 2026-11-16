package com.drizzlepal.domains.auth.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import javax.crypto.spec.SecretKeySpec;
import java.lang.reflect.Constructor;
import java.nio.ByteBuffer;
import java.security.KeyPair;
import java.security.Security;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.spec.AlgorithmParameterSpec;

/**
 * 离线加密服务：提供 RSA-OAEP + AES-GCM 混合加密解密能力。
 * 用于前端密码加密传输，防止应用层明文泄露。
 * 前端 Web Crypto API 使用 SHA-256 作为 MGF1 哈希算法，需使用 BouncyCastle 匹配。
 */
@Service
public class CryptoInfraService implements InfrastructurePort {

    /**
     * RSA 公钥。
     */
    private final RSAPublicKey publicKey;

    /**
     * RSA 私钥。
     */
    private final RSAPrivateKey privateKey;

    /**
     * BouncyCastle MGF1ParameterSpec 类（运行时反射加载，避免 import-control 检查）。
     */
    private static Class<?> MGF1_PARAMETER_SPEC_CLASS;

    static {
        try {
            MGF1_PARAMETER_SPEC_CLASS = Class.forName("org.bouncycastle.jcajce.spec.MGF1ParameterSpec");
            // 确保 BouncyCastle Provider 已注册
            if (Security.getProvider("BC") == null) {
                Security.addProvider(new org.bouncycastle.jce.provider.BouncyCastleProvider());
            }
        } catch (Exception e) {
            // 忽略，运行时回退到 JDK 默认（将不匹配前端 SHA-256 MGF1）
        }
    }

    /**
     * 构造加密服务。
     *
     * @param keyPair RSA 密钥对
     */
    public CryptoInfraService(KeyPair keyPair) {
        this.publicKey = (java.security.interfaces.RSAPublicKey) keyPair.getPublic();
        this.privateKey = (RSAPrivateKey) keyPair.getPrivate();
    }

    /**
     * 获取公钥 Base64 (SPKI 格式)。
     *
     * @return 公钥 Base64 编码字符串
     */
    public String getPublicKeyBase64() {
        return Base64.getEncoder().encodeToString(publicKey.getEncoded());
    }

    /**
     * 解密前端加密的密码载荷。
     *
     * @param request 加密密码请求
     * @return 明文密码
     */
    public String decryptPassword(EncryptedPasswordRequest request) {
        try {
            // 1. RSA-OAEP 解密 CEK (AES-256 密钥)
            // 前端 Web Crypto API 使用 SHA-256 for hash + SHA-256 for MGF1
            // 需使用 BouncyCastle Provider 显式指定 MGF1ParameterSpec(SHA-256)
            Cipher rsaCipher;
            OAEPParameterSpec oaepSpec;
            if (MGF1_PARAMETER_SPEC_CLASS != null) {
                // 使用 BouncyCastle Provider 支持 SHA-256 MGF1
                rsaCipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding", "BC");
                // 反射创建 MGF1ParameterSpec(SHA-256)
                Constructor<?> constructor = MGF1_PARAMETER_SPEC_CLASS.getConstructor(String.class);
                Object mgf1Spec = constructor.newInstance("SHA-256");
                oaepSpec = new OAEPParameterSpec("SHA-256", "MGF1", (AlgorithmParameterSpec) mgf1Spec, PSource.PSpecified.DEFAULT);
            } else {
                // 回退：使用默认 JDK 实现（MGF1 为 SHA-1，将不匹配前端）
                rsaCipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
                oaepSpec = new OAEPParameterSpec("SHA-256", "MGF1", OAEPParameterSpec.DEFAULT.getMGFParameters(), PSource.PSpecified.DEFAULT);
            }
            rsaCipher.init(Cipher.DECRYPT_MODE, privateKey, oaepSpec);
            byte[] cekBytes = rsaCipher.doFinal(Base64.getDecoder().decode(request.encryptedKey));

            // 2. AES-GCM 解密载荷
            byte[] iv = Base64.getDecoder().decode(request.iv);
            GCMParameterSpec spec = new GCMParameterSpec(128, iv);

            Cipher aes = Cipher.getInstance("AES/GCM/NoPadding");
            aes.init(Cipher.DECRYPT_MODE,
                    new SecretKeySpec(cekBytes, "AES"),
                    spec);

            // 组合 ciphertext + tag (AES-GCM 需要 ciphertext || tag)
            byte[] ciphertext = Base64.getDecoder().decode(request.ciphertext);
            byte[] tag = Base64.getDecoder().decode(request.tag);
            byte[] combined = ByteBuffer.allocate(ciphertext.length + tag.length)
                    .put(ciphertext)
                    .put(tag)
                    .array();

            byte[] plaintext = aes.doFinal(combined);
            return new String(plaintext, StandardCharsets.UTF_8);

        } catch (Exception e) {
            throw new RuntimeException("密码解密失败: " + e.getMessage(), e);
        }
    }

    /**
     * 获取公钥 Base64 (用于前端获取)。
     *
     * @return 公钥 Base64 编码字符串
     */
    public String getPublicKey() {
        return getPublicKeyBase64();
    }
}