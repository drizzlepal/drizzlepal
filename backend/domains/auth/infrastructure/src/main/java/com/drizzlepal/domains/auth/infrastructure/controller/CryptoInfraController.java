package com.drizzlepal.domains.auth.infrastructure.controller;

import com.drizzlepal.commons.logging.annotation.TraceLog;
import com.drizzlepal.commons.security.crypto.EncryptedPayload;
import com.drizzlepal.commons.security.crypto.HybridCryptoService;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

/**
 * 加密服务控制器。
 * 提供获取公钥、解密前端加密载荷等接口。
 */
@Tag(name = "加密服务", description = "应用层加密相关接口：获取公钥、解密前端加密载荷")
@RestController
@RequestMapping("/api/crypto")
public class CryptoInfraController implements InfrastructureController {

    /**
     * 加密服务。
     */
    private final HybridCryptoService cryptoService;

    /**
     * 构造函数。
     *
     * @param cryptoService 加密服务
     */
    public CryptoInfraController(HybridCryptoService cryptoService) {
        this.cryptoService = cryptoService;
    }

    /**
     * 获取 RSA 公钥 (SPKI 格式, Base64)。
     *
     * @return 公钥响应
     */
    @Operation(summary = "获取 RSA 公钥 (SPKI 格式, Base64)")
    @TraceLog
    @GetMapping("/public-key")
    public ResponseEntity<com.drizzlepal.commons.security.crypto.PublicKeyResponse> getPublicKey() {
        String publicKey = cryptoService.getPublicKeyBase64();
        return ResponseEntity.ok(new com.drizzlepal.commons.security.crypto.PublicKeyResponse(publicKey));
    }

    /**
     * 解密前端加密载荷 (内部使用，调试用)。
     *
     * @param request 加密密码请求
     * @return 明文密码
     */
    @Operation(summary = "解密前端加密载荷 (内部使用，调试用)")
    @TraceLog
    @PostMapping("/decrypt")
    public ResponseEntity<String> decrypt(@Valid @RequestBody EncryptedPayload request) {
        String plaintext = cryptoService.decryptPassword(
                request.encryptedKey(), request.iv(), request.ciphertext(), request.tag());
        return ResponseEntity.ok(plaintext);
    }

    /**
     * 健康检查。
     *
     * @return 健康状态
     */
    @Operation(summary = "健康检查")
    @TraceLog
    @GetMapping("/health")
    public ResponseEntity<java.util.Map<String, String>> health() {
        return ResponseEntity.ok(java.util.Map.of("status", "UP", "service", "crypto"));
    }
}