package com.drizzlepal.domains.port.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.security.SecureRandom;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.port.domain.exception.PortExecutionExceptionDomainException;
import com.drizzlepal.domains.port.domain.model.enums.PortCategoryDomainEnum;
import com.drizzlepal.domains.port.domain.model.enums.PortTypeDomainEnum;

/**
 * AES 对称加密端口：支持 CBC/GCM 模式、PKCS5Padding、密钥与 IV 可配置 Base64/Hex/明文。
 *
 * <p>
 * 配置参数：
 * <ul>
 * <li>mode: CBC | GCM (默认 GCM)</li>
 * <li>key: 密钥（Base64/Hex/明文，encoding 指定）</li>
 * <li>iv: 初始向量（Base64/Hex/明文，encoding 指定，CBC 必填 16 字节，GCM 建议 12 字节）</li>
 * <li>encoding: base64 | hex | plain (默认 base64，用于 key/iv 解析)</li>
 * <li>outputEncoding: base64 | hex (默认 base64，用于输出密文/明文)</li>
 * </ul>
 * </p>
 *
 * <p>
 * 输入参数：
 * <ul>
 * <li>data: 待加密/解密的数据（明文/密文字符串，outputEncoding 指定格式）</li>
 * <li>operation: encrypt | decrypt (默认 encrypt)</li>
 * </ul>
 * </p>
 *
 * <p>
 * 输出：
 * <ul>
 * <li>data: 加密后的密文或解密后的明文（outputEncoding 格式）</li>
 * <li>iv: 若 GCM 模式加密时自动生成 IV，返回使用的 IV（outputEncoding 格式）</li>
 * </ul>
 * </p>
 */
@Component
public class AesInfraPort extends AbstractCryptoInfraPort implements InfrastructurePort {

    /**
     * AES 算法名称。
     */
    private static final String AES = "AES";
    /**
     * GCM 模式标签长度（位）。
     */
    private static final int GCM_TAG_LENGTH = 128;
    /**
     * GCM 模式 IV 长度（字节）。
     */
    private static final int GCM_IV_LENGTH = 12;
    /**
     * CBC 模式 IV 长度（字节）。
     */
    private static final int CBC_IV_LENGTH = 16;

    @Override
    public Map<String, Object> execute(Map<String, Object> input, Map<String, Object> config)
            throws PortExecutionExceptionDomainException {
        String mode = getStringFromConfig(config, "mode");
        if (mode == null) {
            mode = "GCM";
        }
        String operation = getStringFromConfig(input, "operation");
        if (operation == null) {
            operation = "encrypt";
        }
        String outputEncoding = getStringFromConfig(config, "outputEncoding");
        if (outputEncoding == null) {
            outputEncoding = "base64";
        }
        String keyEncoding = getStringFromConfig(config, "encoding");
        if (keyEncoding == null) {
            keyEncoding = "base64";
        }

        // 解析密钥
        String keyStr = getStringFromConfig(config, "key");
        if (keyStr == null || keyStr.isBlank()) {
            fail("AES_KEY_MISSING", "AES 密钥不能为空", null);
        }
        byte[] keyBytes = getBytesFromConfig(config, "key", keyEncoding);
        if (keyBytes.length != 16 && keyBytes.length != 24 && keyBytes.length != 32) {
            fail("AES_KEY_LENGTH_INVALID", "AES 密钥长度必须为 16/24/32 字节", "实际长度: " + keyBytes.length);
        }
        Key key = new SecretKeySpec(keyBytes, AES);

        try {
            if ("encrypt".equalsIgnoreCase(operation)) {
                return doEncrypt(input, config, mode, key, outputEncoding, keyEncoding);
            } else {
                return doDecrypt(input, config, mode, key, outputEncoding, keyEncoding);
            }
        } catch (PortExecutionExceptionDomainException e) {
            throw e;
        } catch (Exception e) {
            fail("AES_EXECUTION_FAILED", "AES 执行失败: " + e.getMessage(), e.getClass().getName());
            return Collections.emptyMap(); // unreachable
        }
    }

    private Map<String, Object> doEncrypt(Map<String, Object> input, Map<String, Object> config, String mode, Key key,
            String outputEncoding, String keyEncoding) throws Exception {
        String dataStr = getStringFromConfig(input, "data");
        if (dataStr == null || dataStr.isBlank()) {
            fail("AES_DATA_MISSING", "待加密数据不能为空", null);
        }
        byte[] plaintext = dataStr.getBytes(StandardCharsets.UTF_8);

        byte[] ivBytes;
        String ivStr = getStringFromConfig(config, "iv");
        if (ivStr != null && !ivStr.isBlank()) {
            ivBytes = getBytesFromConfig(config, "iv", keyEncoding);
        } else {
            // 自动生成 IV
            ivBytes = new byte["GCM".equalsIgnoreCase(mode) ? GCM_IV_LENGTH : CBC_IV_LENGTH];
            new SecureRandom().nextBytes(ivBytes);
        }

        Cipher cipher = Cipher.getInstance(buildTransformation(mode));
        if ("GCM".equalsIgnoreCase(mode)) {
            GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, ivBytes);
            cipher.init(Cipher.ENCRYPT_MODE, key, spec);
        } else {
            if (ivBytes.length != CBC_IV_LENGTH) {
                fail("AES_CBC_IV_LENGTH_INVALID", "CBC 模式 IV 必须为 16 字节", "实际长度: " + ivBytes.length);
            }
            javax.crypto.spec.IvParameterSpec spec = new javax.crypto.spec.IvParameterSpec(ivBytes);
            cipher.init(Cipher.ENCRYPT_MODE, key, spec);
        }

        byte[] ciphertext = cipher.doFinal(plaintext);

        Map<String, Object> result = new HashMap<>();
        result.put("data", outputEncoding.equalsIgnoreCase("hex") ? encodeHex(ciphertext) : encodeBase64(ciphertext));
        result.put("iv", outputEncoding.equalsIgnoreCase("hex") ? encodeHex(ivBytes) : encodeBase64(ivBytes));
        return success(result);
    }

    private Map<String, Object> doDecrypt(Map<String, Object> input, Map<String, Object> config, String mode, Key key,
            String outputEncoding, String keyEncoding) throws Exception {
        String dataStr = getStringFromConfig(input, "data");
        if (dataStr == null || dataStr.isBlank()) {
            fail("AES_DATA_MISSING", "待解密数据不能为空", null);
        }
        String ivStr = getStringFromConfig(config, "iv");
        if (ivStr == null || ivStr.isBlank()) {
            fail("AES_IV_MISSING", "解密时 IV 不能为空", null);
        }
        byte[] ivBytes = getBytesFromConfig(config, "iv", keyEncoding);
        byte[] ciphertext = outputEncoding.equalsIgnoreCase("hex") ? decodeHex(dataStr) : decodeBase64(dataStr);

        Cipher cipher = Cipher.getInstance(buildTransformation(mode));
        if ("GCM".equalsIgnoreCase(mode)) {
            GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, ivBytes);
            cipher.init(Cipher.DECRYPT_MODE, key, spec);
        } else {
            if (ivBytes.length != CBC_IV_LENGTH) {
                fail("AES_CBC_IV_LENGTH_INVALID", "CBC 模式 IV 必须为 16 字节", "实际长度: " + ivBytes.length);
            }
            javax.crypto.spec.IvParameterSpec spec = new javax.crypto.spec.IvParameterSpec(ivBytes);
            cipher.init(Cipher.DECRYPT_MODE, key, spec);
        }

        byte[] plaintext = cipher.doFinal(ciphertext);
        String resultStr = new String(plaintext, StandardCharsets.UTF_8);
        return success(Collections.singletonMap("data", resultStr));
    }

    private String buildTransformation(String mode) {
        if ("GCM".equalsIgnoreCase(mode)) {
            return "AES/GCM/NoPadding";
        }
        return "AES/CBC/PKCS5Padding";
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
        return "crypto.aes";
    }

    @Override
    public String getName() {
        return "AES 对称加密";
    }

    @Override
    public String getDescription() {
        return "AES 对称加密/解密，支持 CBC/GCM 模式，密钥长度 128/192/256 位";
    }

    @Override
    public String getConfigSchema() {
        return """
                {
                  "type": "object",
                  "properties": {
                    "mode": { "type": "string", "enum": ["CBC", "GCM"],
                        "default": "GCM", "description": "加密模式" },
                    "key": { "type": "string", "description": "密钥（Base64/Hex/明文）" },
                    "iv": { "type": "string", "description": "初始向量（可选，加密时自动生成）" },
                    "encoding": { "type": "string", "enum": ["base64", "hex",
                        "plain"], "default": "base64", "description": "密钥/IV 编码格式" },
                    "outputEncoding": { "type": "string", "enum": ["base64", "hex"],
                        "default": "base64", "description": "输出编码格式" }
                  },
                  "required": ["key"]
                }
                """;
    }
}