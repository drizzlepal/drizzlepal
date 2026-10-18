package com.drizzlepal.domains.risk.infrastructure.controller.admin;

import java.time.LocalDateTime;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.domains.audit.api.annotation.AuditLog;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.infrastructure.controller.AbstractInfrastructureController;
import com.drizzlepal.domains.risk.domain.repository.RiskBlacklistRepository;
import com.drizzlepal.domains.risk.domain.repository.RiskWhitelistRepository;
import com.drizzlepal.domains.risk.infrastructure.persistence.repository.RiskBlacklistRepositoryImpl;
import com.drizzlepal.domains.risk.infrastructure.persistence.repository.RiskWhitelistRepositoryImpl;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 黑白名单控制器：新增/删除/分页查询黑名单与白名单。
 */
@Tag(name = "黑白名单管理")
@RestController
@RequestMapping("/api/admin/risk/lists")
public class RiskListController extends AbstractInfrastructureController {

    private final RiskBlacklistRepository blacklistRepository;

    private final RiskWhitelistRepository whitelistRepository;

    private final TokenContextProvider tokenContextProvider;

    public RiskListController(RiskBlacklistRepository blacklistRepository,
            RiskWhitelistRepository whitelistRepository,
            TokenContextProvider tokenContextProvider) {
        this.blacklistRepository = blacklistRepository;
        this.whitelistRepository = whitelistRepository;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Operation(summary = "新增黑名单")
    @AuditLog(module = "risk-blacklist", action = "create", targetType = "blacklist")
    @PostMapping("/blacklist")
    public ResponseEntity<Void> addBlacklist(@RequestParam String type,
            @RequestParam String value, @RequestParam String reason,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime expiredAt) {
        LogUtils.interfaceLog("接口调用 POST /api/admin/risk/lists/blacklist type={} value={}",
                type, value);
        if (blacklistRepository.exists(type, value)) {
            throw new IllegalArgumentException("黑名单已存在: " + type + ":" + value);
        }
        String operatorId = tokenContextProvider.getUserId().orElse("system");
        com.drizzlepal.domains.risk.domain.model.RiskBlacklist blacklist =
                new com.drizzlepal.domains.risk.domain.model.RiskBlacklist(
                        java.util.UUID.randomUUID().toString().replace("-", ""), type, value,
                        reason, expiredAt, LocalDateTime.now(), operatorId, false);
        blacklistRepository.save(blacklist);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "删除黑名单")
    @AuditLog(module = "risk-blacklist", action = "delete", targetType = "blacklist")
    @DeleteMapping("/blacklist/{id}")
    public ResponseEntity<Void> deleteBlacklist(@PathVariable String id) {
        blacklistRepository.delete(id);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "新增白名单")
    @AuditLog(module = "risk-whitelist", action = "create", targetType = "whitelist")
    @PostMapping("/whitelist")
    public ResponseEntity<Void> addWhitelist(@RequestParam String type,
            @RequestParam String value, @RequestParam String reason,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime expiredAt) {
        LogUtils.interfaceLog("接口调用 POST /api/admin/risk/lists/whitelist type={} value={}",
                type, value);
        if (whitelistRepository.exists(type, value)) {
            throw new IllegalArgumentException("白名单已存在: " + type + ":" + value);
        }
        String operatorId = tokenContextProvider.getUserId().orElse("system");
        com.drizzlepal.domains.risk.domain.model.RiskWhitelist whitelist =
                new com.drizzlepal.domains.risk.domain.model.RiskWhitelist(
                        java.util.UUID.randomUUID().toString().replace("-", ""), type, value,
                        reason, expiredAt, LocalDateTime.now(), operatorId, false);
        whitelistRepository.save(whitelist);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "删除白名单")
    @AuditLog(module = "risk-whitelist", action = "delete", targetType = "whitelist")
    @DeleteMapping("/whitelist/{id}")
    public ResponseEntity<Void> deleteWhitelist(@PathVariable String id) {
        whitelistRepository.delete(id);
        return ResponseEntity.ok().build();
    }
}
