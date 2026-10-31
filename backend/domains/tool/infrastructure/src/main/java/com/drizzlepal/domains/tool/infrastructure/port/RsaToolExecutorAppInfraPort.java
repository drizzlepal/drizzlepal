package com.drizzlepal.domains.tool.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Map;

import javax.crypto.Cipher;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.tool.application.port.ToolExecutorAppPort;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/** RSA 非对称加解密工具执行器（支持密钥生成/加密/解密，填充 PKCS1/OAEP，密钥 Base64）。 */
@Component
public class RsaToolExecutorAppInfraPort implements ToolExecutorAppPort, InfrastructurePort {

    @Override
    public String code() {
        return "rsa";
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> params) {
        String action = ExecutorParamsDomainInfraPort.action(params, "keygen");
        Base64.Encoder encoder = Base64.getEncoder();
        Base64.Decoder decoder = Base64.getDecoder();
        try {
            if ("keygen".equals(action)) {
                int keySize = ExecutorParamsDomainInfraPort.intVal(params, "keySize", 2048);
                KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
                generator.initialize(keySize);
                KeyPair keyPair = generator.generateKeyPair();
                return Map.of("publicKey", encoder.encodeToString(keyPair.getPublic().getEncoded()), "privateKey",
                        encoder.encodeToString(keyPair.getPrivate().getEncoded()));
            }
            String text = ExecutorParamsDomainInfraPort.requireStr(params, "text", "文本");
            String padding = ExecutorParamsDomainInfraPort.choice(params, "padding", "PKCS1", "PKCS1", "OAEP");
            String transform = "RSA/ECB/" + ("OAEP".equals(padding) ? "OAEPWithSHA-1AndMGF1Padding" : "PKCS1Padding");
            if ("encrypt".equals(action)) {
                String publicKeyBase64 = ExecutorParamsDomainInfraPort.requireStr(params, "publicKey", "公钥");
                PublicKey publicKey = KeyFactory.getInstance("RSA")
                        .generatePublic(new X509EncodedKeySpec(decoder.decode(publicKeyBase64)));
                Cipher cipher = Cipher.getInstance(transform);
                cipher.init(Cipher.ENCRYPT_MODE, publicKey);
                return Map.of("result", encoder.encodeToString(cipher.doFinal(text.getBytes(StandardCharsets.UTF_8))));
            }
            if ("decrypt".equals(action)) {
                String privateKeyBase64 = ExecutorParamsDomainInfraPort.requireStr(params, "privateKey", "私钥");
                PrivateKey privateKey = KeyFactory.getInstance("RSA")
                        .generatePrivate(new PKCS8EncodedKeySpec(decoder.decode(privateKeyBase64)));
                Cipher cipher = Cipher.getInstance(transform);
                cipher.init(Cipher.DECRYPT_MODE, privateKey);
                return Map.of("result", new String(cipher.doFinal(decoder.decode(text)), StandardCharsets.UTF_8));
            }
            throw new ToolExecutionExceptionDomainException("不支持的动作: " + action);
        } catch (ToolExecutionExceptionDomainException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ToolExecutionExceptionDomainException("RSA 操作失败", ex);
        }
    }

}
