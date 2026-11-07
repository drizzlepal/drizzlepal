package com.drizzlepal.domains.port.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.port.domain.exception.PortExecutionExceptionDomainException;
import com.drizzlepal.domains.port.domain.model.enums.PortCategoryDomainEnum;
import com.drizzlepal.domains.port.domain.model.enums.PortTypeDomainEnum;

/**
 * ECDSA 椭圆曲线签名端口：支持签名/验签、密钥对生成（secp256r1/secp384r1/secp521r1）。
 *
 * <p>
 * 配置参数：
 * <ul>
 * <li>curve: secp256r1 | secp384r1 | secp521r1 (默认 secp256r1，仅生成密钥对时使用)</li>
 * <li>publicKey: 公钥 Base64 (X.509 格式，验签必填)</li>
 * <li>privateKey: 私钥 Base64 (PKCS#8 格式，签名必填)</li>
 * <li>encoding: base64 | hex (默认 base64，用于密钥解析和输出)</li>
 * </ul>
 * </p>
 *
 * <p>
 * 输入参数：
 * <ul>
 * <li>data: 待签名/验签的数据</li>
 * <li>operation: sign | verify | generateKeyPair (默认 sign)</li>
 * <li>signature: 验签时的签名值（Base64/Hex）</li>
 * </ul>
 * </p>
 *
 * <p>
 * 输出：
 * <ul>
 * <li>data: 签名值（encoding 格式）</li>
 * <li>valid: 验签时返回 true/false</li>
 * <li>publicKey: generateKeyPair 时返回公钥 Base64</li>
 * <li>privateKey: generateKeyPair 时返回私钥 Base64</li>
 * </ul>
 * </p>
 */
@Component
public class EcdsaInfraPort extends AbstractCryptoInfraPort implements InfrastructurePort {

    /**
     * 椭圆曲线算法名称。
     */
    private static final String EC = "EC";
    /**
     * 默认椭圆曲线名称。
     */
    private static final String DEFAULT_CURVE = "secp256r1";
    /**
     * 签名算法名称。
     */
    private static final String SIGNATURE_ALGO = "SHA256withECDSA";

    @Override
    public Map<String, Object> execute(Map<String, Object> input, Map<String, Object> config)
            throws PortExecutionExceptionDomainException {
        String operation = getStringFromConfig(input, "operation");
        if (operation == null) {
            operation = "sign";
        }
        String encoding = getStringFromConfig(config, "encoding");
        if (encoding == null) {
            encoding = "base64";
        }

        try {
            switch (operation.toLowerCase()) {
                case "sign" :
                    return doSign(input, config, encoding);
                case "verify" :
                    return doVerify(input, config, encoding);
                case "generatekeypair" :
                    return doGenerateKeyPair(config, encoding);
                default :
                    fail("ECDSA_OPERATION_INVALID", "不支持的操作: " + operation, "支持: sign, verify, generateKeyPair");
                    return Collections.emptyMap();
            }
        } catch (PortExecutionExceptionDomainException e) {
            throw e;
        } catch (Exception e) {
            fail("ECDSA_EXECUTION_FAILED", "ECDSA 执行失败: " + e.getMessage(), e.getClass().getName());
            return Collections.emptyMap();
        }
    }

    private Map<String, Object> doSign(Map<String, Object> input, Map<String, Object> config, String encoding)
            throws Exception {
        String dataStr = getStringFromConfig(input, "data");
        if (dataStr == null || dataStr.isBlank()) {
            fail("ECDSA_DATA_MISSING", "待签名数据不能为空", null);
        }
        String privateKeyStr = getStringFromConfig(config, "privateKey");
        if (privateKeyStr == null || privateKeyStr.isBlank()) {
            fail("ECDSA_PRIVATE_KEY_MISSING", "签名需要私钥", null);
        }

        byte[] privateKeyBytes = encoding.equalsIgnoreCase("hex")
                ? decodeHex(privateKeyStr)
                : decodeBase64(privateKeyStr);
        PrivateKey privateKey = KeyFactory.getInstance(EC).generatePrivate(new PKCS8EncodedKeySpec(privateKeyBytes));

        Signature signature = Signature.getInstance(SIGNATURE_ALGO);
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
            fail("ECDSA_DATA_MISSING", "待验签数据不能为空", null);
        }
        String sigStr = getStringFromConfig(input, "signature");
        if (sigStr == null || sigStr.isBlank()) {
            fail("ECDSA_SIGNATURE_MISSING", "签名值不能为空", null);
        }
        String publicKeyStr = getStringFromConfig(config, "publicKey");
        if (publicKeyStr == null || publicKeyStr.isBlank()) {
            fail("ECDSA_PUBLIC_KEY_MISSING", "验签需要公钥", null);
        }

        byte[] publicKeyBytes = encoding.equalsIgnoreCase("hex") ? decodeHex(publicKeyStr) : decodeBase64(publicKeyStr);
        PublicKey publicKey = KeyFactory.getInstance(EC).generatePublic(new X509EncodedKeySpec(publicKeyBytes));
        byte[] sig = encoding.equalsIgnoreCase("hex") ? decodeHex(sigStr) : decodeBase64(sigStr);

        Signature signature = Signature.getInstance(SIGNATURE_ALGO);
        signature.initVerify(publicKey);
        signature.update(dataStr.getBytes(StandardCharsets.UTF_8));
        boolean valid = signature.verify(sig);

        return success(new HashMap<>(Map.of("valid", valid)));
    }

    private Map<String, Object> doGenerateKeyPair(Map<String, Object> config, String encoding) throws Exception {
        String curve = getStringFromConfig(config, "curve");
        if (curve == null || curve.isBlank()) {
            curve = DEFAULT_CURVE;
        }
        if (!curve.equals("secp256r1") && !curve.equals("secp384r1") && !curve.equals("secp521r1")) {
            fail("ECDSA_CURVE_INVALID", "不支持的曲线: " + curve, "支持: secp256r1, secp384r1, secp521r1");
        }

        KeyPairGenerator kpg = KeyPairGenerator.getInstance(EC);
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
        return "crypto.ecdsa";
    }

    @Override
    public String getName() {
        return "ECDSA 椭圆曲线签名";
    }

    @Override
    public String getDescription() {
        return "ECDSA 签名/验签、密钥对生成，支持 secp256r1/secp384r1/secp521r1 曲线";
    }

    @Override
    public String getConfigSchema() {
        return """
                {
                  "type": "object",
                  "properties": {
                    "curve": { "type": "string", "enum": ["secp256r1", "secp384r1",
                        "secp521r1"], "default": "secp256r1", "description": "椭圆曲线" },
                    "publicKey": { "type": "string", "description": "公钥 Base64 (X.509)" },
                    "privateKey": { "type": "string", "description": "私钥 Base64 (PKCS#8)" },
                    "encoding": { "type": "string", "enum": ["base64", "hex"],
                        "default": "base64", "description": "密钥/输出编码" }
                  }
                }
                """;
    }
}