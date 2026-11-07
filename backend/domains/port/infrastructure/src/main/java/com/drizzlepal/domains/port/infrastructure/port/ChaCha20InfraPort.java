package com.drizzlepal.domains.port.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.security.SecureRandom;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import javax.crypto.Cipher;
import javax.crypto.spec.ChaCha20ParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.port.domain.exception.PortExecutionExceptionDomainException;
import com.drizzlepal.domains.port.domain.model.enums.PortCategoryDomainEnum;
import com.drizzlepal.domains.port.domain.model.enums.PortTypeDomainEnum;

/**
 * ChaCha20 对称加密端口：流密码，高性能，256 位密钥 + 96 位 nonce。
 *
 * <p>
 * 配置参数：
 * <ul>
 * <li>key: 32 字节密钥（Base64/Hex/明文，encoding 指定）</li>
 * <li>nonce: 12 字节 nonce（Base64/Hex/明文，encoding 指定，可选，加密时自动生成）</li>
 * <li>encoding: base64 | hex | plain (默认 base64，用于 key/nonce 解析)</li>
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
 * <li>nonce: 加密时使用的 nonce（outputEncoding 格式）</li>
 * </ul>
 * </p>
 */
@Component
public class ChaCha20InfraPort extends AbstractCryptoInfraPort implements InfrastructurePort {

    /**
     * ChaCha20 算法名称。
     */
    private static final String CHACHA20 = "ChaCha20";
    /**
     * 密钥长度（字节，256 位）。
     */
    private static final int KEY_LENGTH = 32;
    /**
     * Nonce 长度（字节，96 位）。
     */
    private static final int NONCE_LENGTH = 12;

    @Override
    public Map<String, Object> execute(Map<String, Object> input, Map<String, Object> config)
            throws PortExecutionExceptionDomainException {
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
            fail("CHACHA20_KEY_MISSING", "ChaCha20 密钥不能为空", null);
        }
        byte[] keyBytes = getBytesFromConfig(config, "key", keyEncoding);
        if (keyBytes.length != KEY_LENGTH) {
            fail("CHACHA20_KEY_LENGTH_INVALID", "ChaCha20 密钥长度必须为 32 字节 (256 位)", "实际长度: " + keyBytes.length);
        }
        Key key = new SecretKeySpec(keyBytes, CHACHA20);

        try {
            if ("encrypt".equalsIgnoreCase(operation)) {
                return doEncrypt(input, config, key, outputEncoding, keyEncoding);
            } else {
                return doDecrypt(input, config, key, outputEncoding, keyEncoding);
            }
        } catch (PortExecutionExceptionDomainException e) {
            throw e;
        } catch (Exception e) {
            fail("CHACHA20_EXECUTION_FAILED", "ChaCha20 执行失败: " + e.getMessage(), e.getClass().getName());
            return Collections.emptyMap();
        }
    }

    private Map<String, Object> doEncrypt(Map<String, Object> input, Map<String, Object> config, Key key,
            String outputEncoding, String keyEncoding) throws Exception {
        String dataStr = getStringFromConfig(input, "data");
        if (dataStr == null || dataStr.isBlank()) {
            fail("CHACHA20_DATA_MISSING", "待加密数据不能为空", null);
        }
        byte[] plaintext = dataStr.getBytes(StandardCharsets.UTF_8);

        byte[] nonceBytes;
        String nonceStr = getStringFromConfig(config, "nonce");
        if (nonceStr != null && !nonceStr.isBlank()) {
            nonceBytes = getBytesFromConfig(config, "nonce", keyEncoding);
        } else {
            nonceBytes = new byte[NONCE_LENGTH];
            new SecureRandom().nextBytes(nonceBytes);
        }

        if (nonceBytes.length != NONCE_LENGTH) {
            fail("CHACHA20_NONCE_LENGTH_INVALID", "ChaCha20 nonce 必须为 12 字节 (96 位)", "实际长度: " + nonceBytes.length);
        }

        Cipher cipher = Cipher.getInstance("ChaCha20");
        ChaCha20ParameterSpec spec = new ChaCha20ParameterSpec(nonceBytes, 0);
        cipher.init(Cipher.ENCRYPT_MODE, key, spec);

        byte[] ciphertext = cipher.doFinal(plaintext);

        Map<String, Object> result = new HashMap<>();
        result.put("data", outputEncoding.equalsIgnoreCase("hex") ? encodeHex(ciphertext) : encodeBase64(ciphertext));
        result.put("nonce", outputEncoding.equalsIgnoreCase("hex") ? encodeHex(nonceBytes) : encodeBase64(nonceBytes));
        return success(result);
    }

    private Map<String, Object> doDecrypt(Map<String, Object> input, Map<String, Object> config, Key key,
            String outputEncoding, String keyEncoding) throws Exception {
        String dataStr = getStringFromConfig(input, "data");
        if (dataStr == null || dataStr.isBlank()) {
            fail("CHACHA20_DATA_MISSING", "待解密数据不能为空", null);
        }
        String nonceStr = getStringFromConfig(config, "nonce");
        if (nonceStr == null || nonceStr.isBlank()) {
            fail("CHACHA20_NONCE_MISSING", "解密时 nonce 不能为空", null);
        }
        byte[] nonceBytes = getBytesFromConfig(config, "nonce", keyEncoding);
        byte[] ciphertext = outputEncoding.equalsIgnoreCase("hex") ? decodeHex(dataStr) : decodeBase64(dataStr);

        if (nonceBytes.length != NONCE_LENGTH) {
            fail("CHACHA20_NONCE_LENGTH_INVALID", "ChaCha20 nonce 必须为 12 字节 (96 位)", "实际长度: " + nonceBytes.length);
        }

        Cipher cipher = Cipher.getInstance("ChaCha20");
        ChaCha20ParameterSpec spec = new ChaCha20ParameterSpec(nonceBytes, 0);
        cipher.init(Cipher.DECRYPT_MODE, key, spec);

        byte[] plaintext = cipher.doFinal(ciphertext);
        String resultStr = new String(plaintext, StandardCharsets.UTF_8);
        return success(Collections.singletonMap("data", resultStr));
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
        return "crypto.chacha20";
    }

    @Override
    public String getName() {
        return "ChaCha20 对称加密";
    }

    @Override
    public String getDescription() {
        return "ChaCha20 流加密/解密，256 位密钥 + 96 位 nonce，高性能无硬件加速依赖";
    }

    @Override
    public String getConfigSchema() {
        return """
                {
                  "type": "object",
                  "properties": {
                    "key": { "type": "string", "description": "32 字节密钥（Base64/Hex/明文）" },
                    "nonce": { "type": "string", "description": "12 字节 nonce（可选，加密时自动生成）" },
                    "encoding": { "type": "string", "enum": ["base64", "hex",
                        "plain"], "default": "base64", "description": "密钥/nonce 编码格式" },
                    "outputEncoding": { "type": "string", "enum": ["base64", "hex"],
                        "default": "base64", "description": "输出编码格式" }
                  },
                  "required": ["key"]
                }
                """;
    }
}