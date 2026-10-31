package com.drizzlepal.domains.port.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.SecureRandom;
import java.security.spec.ECGenParameterSpec;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.port.domain.exception.PortExecutionExceptionDomainException;
import com.drizzlepal.domains.port.domain.model.enums.PortCategoryDomainEnum;
import com.drizzlepal.domains.port.domain.model.enums.PortTypeDomainEnum;

/**
 * 密钥生成端口：支持对称密钥、RSA 密钥对、ECDSA 密钥对生成，可选 Base64/Hex 输出。
 *
 * <p>
 * 配置参数：
 * <ul>
 * <li>algorithm: AES | DESede | HmacSHA256 | RSA | EC (默认 AES)</li>
 * <li>keySize: 对称密钥长度（AES: 128/192/256，DESede: 168，HmacSHA256: 256），RSA:
 * 1024/2048/4096，EC: 忽略（用 curve）</li>
 * <li>curve: secp256r1 | secp384r1 | secp521r1 (EC 算法时使用，默认 secp256r1)</li>
 * <li>encoding: base64 | hex (默认 base64，输出密钥编码)</li>
 * </ul>
 * </p>
 *
 * <p>
 * 输入参数：
 * <ul>
 * <li>operation: generateKey | generateKeyPair (默认 generateKey)</li>
 * <li>count: 生成密钥数量（仅 generateKey，默认 1）</li>
 * </ul>
 * </p>
 *
 * <p>
 * 输出：
 * <ul>
 * <li>key: 对称密钥（单个生成时）</li>
 * <li>keys: 密钥数组（count > 1 时）</li>
 * <li>publicKey: 公钥（密钥对生成时）</li>
 * <li>privateKey: 私钥（密钥对生成时）</li>
 * </ul>
 * </p>
 */
@Component
public class KeyGenInfraPort extends AbstractCryptoInfraPort implements InfrastructurePort {

    @Override
    public Map<String, Object> execute(Map<String, Object> input, Map<String, Object> config)
            throws PortExecutionExceptionDomainException {
        String algorithm = getStringFromConfig(config, "algorithm");
        if (algorithm == null) {
            algorithm = "AES";
        }
        String encoding = getStringFromConfig(config, "encoding");
        if (encoding == null) {
            encoding = "base64";
        }
        String operation = getStringFromConfig(input, "operation");
        if (operation == null) {
            operation = "generateKey";
        }

        try {
            switch (algorithm.toUpperCase()) {
                case "AES" :
                case "DESEDE" :
                case "HMAСSHA256" :
                case "HMACSHA256" :
                    return doGenerateSymmetricKey(input, config, algorithm, encoding);
                case "RSA" :
                    return doGenerateRsaKeyPair(config, encoding);
                case "EC" :
                case "ECDSA" :
                    return doGenerateEcKeyPair(config, encoding);
                default :
                    fail("KEYGEN_ALGORITHM_INVALID", "不支持的算法: " + algorithm, "支持: AES, DESede, HmacSHA256, RSA, EC");
                    return Collections.emptyMap();
            }
        } catch (PortExecutionExceptionDomainException e) {
            throw e;
        } catch (Exception e) {
            fail("KEYGEN_EXECUTION_FAILED", "密钥生成失败: " + e.getMessage(), e.getClass().getName());
            return Collections.emptyMap();
        }
    }

    private Map<String, Object> doGenerateSymmetricKey(Map<String, Object> input, Map<String, Object> config,
            String algorithm, String encoding) throws Exception {
        String keySizeStr = getStringFromConfig(config, "keySize");
        int keySize;
        if (keySizeStr != null && !keySizeStr.isBlank()) {
            keySize = Integer.parseInt(keySizeStr);
        } else {
            switch (algorithm.toUpperCase()) {
                case "AES" :
                    keySize = 256;
                    break;
                case "DESEDE" :
                    keySize = 168;
                    break;
                case "HMAСSHA256" :
                case "HMACSHA256" :
                    keySize = 256;
                    break;
                default :
                    keySize = 256;
            }
        }

        // 验证密钥长度
        if ("AES".equalsIgnoreCase(algorithm) && keySize != 128 && keySize != 192 && keySize != 256) {
            fail("KEYGEN_AES_KEY_SIZE_INVALID", "AES 密钥长度必须为 128/192/256", "实际值: " + keySize);
        }
        if ("DESEDE".equalsIgnoreCase(algorithm) && keySize != 168) {
            fail("KEYGEN_DESEDE_KEY_SIZE_INVALID", "DESede 密钥长度必须为 168", "实际值: " + keySize);
        }
        if (("HMAСSHA256".equalsIgnoreCase(algorithm) || "HMACSHA256".equalsIgnoreCase(algorithm)) && keySize != 256) {
            fail("KEYGEN_HMAC_KEY_SIZE_INVALID", "HmacSHA256 密钥长度必须为 256", "实际值: " + keySize);
        }

        String operation = getStringFromConfig(input, "operation");
        int count = 1;
        if ("generateKey".equalsIgnoreCase(operation)) {
            String countStr = getStringFromConfig(input, "count");
            if (countStr != null && !countStr.isBlank()) {
                try {
                    count = Integer.parseInt(countStr);
                } catch (NumberFormatException ignored) {
                }
            }
        }

        KeyGenerator kg = KeyGenerator.getInstance(algorithm);
        kg.init(keySize, new SecureRandom());

        if (count <= 1) {
            SecretKey key = kg.generateKey();
            String keyStr = encoding.equalsIgnoreCase("hex")
                    ? encodeHex(key.getEncoded())
                    : encodeBase64(key.getEncoded());
            return success(Collections.singletonMap("key", keyStr));
        } else {
            Map<String, Object> result = new HashMap<>();
            String[] keys = new String[count];
            for (int i = 0; i < count; i++) {
                SecretKey key = kg.generateKey();
                keys[i] = encoding.equalsIgnoreCase("hex")
                        ? encodeHex(key.getEncoded())
                        : encodeBase64(key.getEncoded());
            }
            result.put("keys", keys);
            return success(result);
        }
    }

    private Map<String, Object> doGenerateRsaKeyPair(Map<String, Object> config, String encoding) throws Exception {
        String keySizeStr = getStringFromConfig(config, "keySize");
        int keySize = 2048;
        if (keySizeStr != null && !keySizeStr.isBlank()) {
            keySize = Integer.parseInt(keySizeStr);
        }
        if (keySize != 1024 && keySize != 2048 && keySize != 4096) {
            fail("KEYGEN_RSA_KEY_SIZE_INVALID", "RSA 密钥长度必须为 1024/2048/4096", "实际值: " + keySize);
        }

        KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
        kpg.initialize(keySize, new SecureRandom());
        KeyPair kp = kpg.generateKeyPair();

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

    private Map<String, Object> doGenerateEcKeyPair(Map<String, Object> config, String encoding) throws Exception {
        String curve = getStringFromConfig(config, "curve");
        if (curve == null || curve.isBlank()) {
            curve = "secp256r1";
        }
        if (!curve.equals("secp256r1") && !curve.equals("secp384r1") && !curve.equals("secp521r1")) {
            fail("KEYGEN_EC_CURVE_INVALID", "不支持的曲线: " + curve, "支持: secp256r1, secp384r1, secp521r1");
        }

        KeyPairGenerator kpg = KeyPairGenerator.getInstance("EC");
        kpg.initialize(new ECGenParameterSpec(curve), new SecureRandom());
        KeyPair kp = kpg.generateKeyPair();

        String pubKey = encoding.equalsIgnoreCase("hex")
                ? encodeHex(kp.getPublic().getEncoded())
                : encodeBase64(kp.getPublic().getEncoded());
        String priKey = encoding.equalsIgnoreCase("hex")
                ? encodeHex(kp.getPrivate().getEncoded())
                : encodeBase64(kp.getPrivate().getEncoded());

        Map<String, Object> result = new HashMap<>();
        result.put("publicKey", pubKey);
        result.put("privateKey", priKey);
        result.put("curve", curve);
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
        return "crypto.keygen";
    }

    @Override
    public String getName() {
        return "密钥生成";
    }

    @Override
    public String getDescription() {
        return "生成对称密钥 (AES/DESede/HmacSHA256)、RSA 密钥对、ECDSA 密钥对，可配置长度/曲线";
    }

    @Override
    public String getConfigSchema() {
        return """
                {
                  "type": "object",
                  "properties": {
                    "algorithm": { "type": "string", "enum": ["AES", "DESede",
                        "HmacSHA256", "RSA", "EC"], "default": "AES",
                        "description": "算法类型" },
                    "keySize": { "type": "integer", "description":
                        "密钥长度（AES:128/192/256, DESede:168, HmacSHA256:256, RSA:1024/2048/4096）" },
                    "curve": { "type": "string", "enum": ["secp256r1",
                        "secp384r1", "secp521r1"], "default": "secp256r1",
                        "description": "EC 算法的曲线" },
                    "encoding": { "type": "string", "enum": ["base64", "hex"],
                        "default": "base64", "description": "输出编码" }
                  },
                  "required": ["algorithm"]
                }
                """;
    }
}