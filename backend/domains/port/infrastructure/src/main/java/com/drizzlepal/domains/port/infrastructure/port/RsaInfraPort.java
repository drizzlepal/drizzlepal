package com.drizzlepal.domains.port.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import javax.crypto.Cipher;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.port.domain.exception.PortExecutionExceptionDomainException;
import com.drizzlepal.domains.port.domain.model.enums.PortCategoryDomainEnum;
import com.drizzlepal.domains.port.domain.model.enums.PortTypeDomainEnum;

/**
 * RSA 非对称加密/签名端口：支持加密/解密、签名/验签，密钥对生成。
 *
 * <p>
 * 配置参数：
 * <ul>
 * <li>algorithm: RSA | RSA/ECB/OAEPWithSHA-256AndMGF1Padding (默认
 * RSA/ECB/OAEPWithSHA-256AndMGF1Padding)</li>
 * <li>keySize: 1024 | 2048 | 4096 (默认 2048，仅生成密钥对时使用)</li>
 * <li>publicKey: 公钥 Base64 (X.509 格式，加密/验签必填)</li>
 * <li>privateKey: 私钥 Base64 (PKCS#8 格式，解密/签名必填)</li>
 * <li>encoding: base64 | hex (默认 base64，用于密钥解析和输出)</li>
 * </ul>
 * </p>
 *
 * <p>
 * 输入参数：
 * <ul>
 * <li>data: 待处理数据（明文/密文/签名数据，encoding 指定格式）</li>
 * <li>operation: encrypt | decrypt | sign | verify | generateKeyPair (默认
 * encrypt)</li>
 * </ul>
 * </p>
 *
 * <p>
 * 输出：
 * <ul>
 * <li>data: 处理结果（加密后密文/解密后明文/签名值，encoding 格式）</li>
 * <li>valid: 验签时返回 true/false</li>
 * <li>publicKey: generateKeyPair 时返回公钥 Base64</li>
 * <li>privateKey: generateKeyPair 时返回私钥 Base64</li>
 * </ul>
 * </p>
 */
@Component
public class RsaInfraPort extends AbstractCryptoInfraPort implements InfrastructurePort {

    /**
     * RSA 算法名称。
     */
    private static final String RSA = "RSA";
    /**
     * 默认密钥长度（位）。
     */
    private static final int DEFAULT_KEY_SIZE = 2048;

    @Override
    public Map<String, Object> execute(Map<String, Object> input, Map<String, Object> config)
            throws PortExecutionExceptionDomainException {
        String operation = getStringFromConfig(input, "operation");
        if (operation == null) {
            operation = "encrypt";
        }
        String encoding = getStringFromConfig(config, "encoding");
        if (encoding == null) {
            encoding = "base64";
        }
        String algorithm = getStringFromConfig(config, "algorithm");
        if (algorithm == null) {
            algorithm = "RSA/ECB/OAEPWithSHA-256AndMGF1Padding";
        }

        try {
            switch (operation.toLowerCase()) {
                case "encrypt" :
                    return doEncrypt(input, config, encoding, algorithm);
                case "decrypt" :
                    return doDecrypt(input, config, encoding, algorithm);
                case "sign" :
                    return doSign(input, config, encoding);
                case "verify" :
                    return doVerify(input, config, encoding);
                case "generatekeypair" :
                    return doGenerateKeyPair(config);
                default :
                    fail("RSA_OPERATION_INVALID", "不支持的操作: " + operation,
                            "支持: encrypt, decrypt, sign, verify, generateKeyPair");
                    return Collections.emptyMap();
            }
        } catch (PortExecutionExceptionDomainException e) {
            throw e;
        } catch (Exception e) {
            fail("RSA_EXECUTION_FAILED", "RSA 执行失败: " + e.getMessage(), e.getClass().getName());
            return Collections.emptyMap();
        }
    }

    private Map<String, Object> doEncrypt(Map<String, Object> input, Map<String, Object> config, String encoding,
            String algorithm) throws Exception {
        String dataStr = getStringFromConfig(input, "data");
        if (dataStr == null || dataStr.isBlank()) {
            fail("RSA_DATA_MISSING", "待加密数据不能为空", null);
        }
        String publicKeyStr = getStringFromConfig(config, "publicKey");
        if (publicKeyStr == null || publicKeyStr.isBlank()) {
            fail("RSA_PUBLIC_KEY_MISSING", "加密需要公钥", null);
        }

        byte[] publicKeyBytes = encoding.equalsIgnoreCase("hex") ? decodeHex(publicKeyStr) : decodeBase64(publicKeyStr);
        PublicKey publicKey = KeyFactory.getInstance(RSA).generatePublic(new X509EncodedKeySpec(publicKeyBytes));

        Cipher cipher = Cipher.getInstance(algorithm);
        cipher.init(Cipher.ENCRYPT_MODE, publicKey);
        byte[] dataBytes = dataStr.getBytes(StandardCharsets.UTF_8);
        byte[] ciphertext = cipher.doFinal(dataBytes);

        return success(Collections.singletonMap("data",
                encoding.equalsIgnoreCase("hex") ? encodeHex(ciphertext) : encodeBase64(ciphertext)));
    }

    private Map<String, Object> doDecrypt(Map<String, Object> input, Map<String, Object> config, String encoding,
            String algorithm) throws Exception {
        String dataStr = getStringFromConfig(input, "data");
        if (dataStr == null || dataStr.isBlank()) {
            fail("RSA_DATA_MISSING", "待解密数据不能为空", null);
        }
        String privateKeyStr = getStringFromConfig(config, "privateKey");
        if (privateKeyStr == null || privateKeyStr.isBlank()) {
            fail("RSA_PRIVATE_KEY_MISSING", "解密需要私钥", null);
        }

        byte[] privateKeyBytes = encoding.equalsIgnoreCase("hex")
                ? decodeHex(privateKeyStr)
                : decodeBase64(privateKeyStr);
        PrivateKey privateKey = KeyFactory.getInstance(RSA).generatePrivate(new PKCS8EncodedKeySpec(privateKeyBytes));

        Cipher cipher = Cipher.getInstance(algorithm);
        cipher.init(Cipher.DECRYPT_MODE, privateKey);
        byte[] ciphertext = encoding.equalsIgnoreCase("hex") ? decodeHex(dataStr) : decodeBase64(dataStr);
        byte[] plaintext = cipher.doFinal(ciphertext);

        return success(Collections.singletonMap("data", new String(plaintext, StandardCharsets.UTF_8)));
    }

    private Map<String, Object> doSign(Map<String, Object> input, Map<String, Object> config, String encoding)
            throws Exception {
        String dataStr = getStringFromConfig(input, "data");
        if (dataStr == null || dataStr.isBlank()) {
            fail("RSA_DATA_MISSING", "待签名数据不能为空", null);
        }
        String privateKeyStr = getStringFromConfig(config, "privateKey");
        if (privateKeyStr == null || privateKeyStr.isBlank()) {
            fail("RSA_PRIVATE_KEY_MISSING", "签名需要私钥", null);
        }

        byte[] privateKeyBytes = encoding.equalsIgnoreCase("hex")
                ? decodeHex(privateKeyStr)
                : decodeBase64(privateKeyStr);
        PrivateKey privateKey = KeyFactory.getInstance(RSA).generatePrivate(new PKCS8EncodedKeySpec(privateKeyBytes));

        java.security.Signature signature = java.security.Signature.getInstance("SHA256withRSA");
        signature.initSign(privateKey);
        signature.update(dataStr.getBytes(StandardCharsets.UTF_8));
        byte[] sig = signature.sign();

        return success(Collections.singletonMap("data",
                encoding.equalsIgnoreCase("hex") ? encodeHex(sig) : encodeBase64(sig)));
    }

    private Map<String, Object> doVerify(Map<String, Object> input, Map<String, Object> config, String encoding)
            throws Exception {
        String dataStr = getStringFromConfig(input, "data");
        if (dataStr == null || dataStr.isBlank()) {
            fail("RSA_DATA_MISSING", "待验签数据不能为空", null);
        }
        String sigStr = getStringFromConfig(input, "signature");
        if (sigStr == null || sigStr.isBlank()) {
            fail("RSA_SIGNATURE_MISSING", "签名值不能为空", null);
        }
        String publicKeyStr = getStringFromConfig(config, "publicKey");
        if (publicKeyStr == null || publicKeyStr.isBlank()) {
            fail("RSA_PUBLIC_KEY_MISSING", "验签需要公钥", null);
        }

        byte[] publicKeyBytes = encoding.equalsIgnoreCase("hex") ? decodeHex(publicKeyStr) : decodeBase64(publicKeyStr);
        PublicKey publicKey = KeyFactory.getInstance(RSA).generatePublic(new X509EncodedKeySpec(publicKeyBytes));
        byte[] sig = encoding.equalsIgnoreCase("hex") ? decodeHex(sigStr) : decodeBase64(sigStr);

        java.security.Signature signature = java.security.Signature.getInstance("SHA256withRSA");
        signature.initVerify(publicKey);
        signature.update(dataStr.getBytes(StandardCharsets.UTF_8));
        boolean valid = signature.verify(sig);

        return success(new HashMap<>(Map.of("valid", valid)));
    }

    private Map<String, Object> doGenerateKeyPair(Map<String, Object> config) throws Exception {
        int keySize = DEFAULT_KEY_SIZE;
        String keySizeStr = getStringFromConfig(config, "keySize");
        if (keySizeStr != null && !keySizeStr.isBlank()) {
            try {
                keySize = Integer.parseInt(keySizeStr);
            } catch (NumberFormatException ignored) {
            }
        }
        if (keySize != 1024 && keySize != 2048 && keySize != 4096) {
            fail("RSA_KEY_SIZE_INVALID", "密钥长度必须为 1024/2048/4096", "实际值: " + keySize);
        }

        KeyPairGenerator kpg = KeyPairGenerator.getInstance(RSA);
        kpg.initialize(keySize, new SecureRandom());
        KeyPair kp = kpg.generateKeyPair();

        String encoding = getStringFromConfig(config, "encoding");
        if (encoding == null) {
            encoding = "base64";
        }

        String pubKey = encoding.equalsIgnoreCase("hex")
                ? encodeHex(kp.getPublic().getEncoded())
                : encodeBase64(kp.getPublic().getEncoded());
        String priKey = encoding.equalsIgnoreCase("hex")
                ? encodeHex(kp.getPrivate().getEncoded())
                : encodeBase64(kp.getPrivate().getEncoded());

        Map<String, Object> result = new HashMap<>();
        result.put("publicKey", pubKey);
        result.put("privateKey", priKey);
        result.put("keySize", keySize);
        return success(result);
    }

    @Override
    public PortCategoryDomainEnum getCategory() {
        return PortCategoryDomainEnum.CRYPTO;
    }

    @Override
    public PortTypeDomainEnum getType() {
        return PortTypeDomainEnum.INTERNAL;
    }

    @Override
    public String getCode() {
        return "crypto.rsa";
    }

    @Override
    public String getName() {
        return "RSA 非对称加密/签名";
    }

    @Override
    public String getDescription() {
        return "RSA 加密/解密、签名/验签、密钥对生成，支持 OAEP SHA-256，密钥 1024/2048/4096 位";
    }

    @Override
    public String getConfigSchema() {
        return """
                {
                  "type": "object",
                  "properties": {
                    "algorithm": { "type": "string", "default":
                        "RSA/ECB/OAEPWithSHA-256AndMGF1Padding", "description": "加密算法" },
                    "keySize": { "type": "integer", "enum": [1024, 2048, 4096],
                        "default": 2048, "description": "生成密钥对时的密钥长度" },
                    "publicKey": { "type": "string", "description": "公钥 Base64 (X.509)" },
                    "privateKey": { "type": "string", "description": "私钥 Base64 (PKCS#8)" },
                    "encoding": { "type": "string", "enum": ["base64", "hex"],
                        "default": "base64", "description": "密钥/输出编码" }
                  }
                }
                """;
    }
}