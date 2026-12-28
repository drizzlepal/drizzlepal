package com.drizzlepal.domains.risk.infrastructure.controller;

import java.time.LocalDateTime;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.annotation.TraceLog;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.security.annotation.RequirePermission;

import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.domains.risk.domain.repository.RiskBlacklistRepositoryDomainRepository;
import com.drizzlepal.domains.risk.domain.repository.RiskWhitelistRepositoryDomainRepository;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 黑白名单控制器：新增/删除/分页查询黑名单与白名单。
 */
@Tag(name = "黑白名单管理")
@RestController
@RequestMapping("/api/admin/risk/lists")
public class RiskListInfraController implements InfrastructureController {

    /**
     * 黑名单仓储领域接口。
     */
    private final RiskBlacklistRepositoryDomainRepository blacklistRepository;

    /**
     * 白名单仓储领域接口。
     */
    private final RiskWhitelistRepositoryDomainRepository whitelistRepository;

    /**
     * 令牌上下文提供者，用于获取当前操作人。
     */
    private final TokenContextProvider tokenContextProvider;

    /** 构造黑白名单列表控制器。 */
    public RiskListInfraController(RiskBlacklistRepositoryDomainRepository blacklistRepository,
            RiskWhitelistRepositoryDomainRepository whitelistRepository, TokenContextProvider tokenContextProvider) {
        this.blacklistRepository = blacklistRepository;
        this.whitelistRepository = whitelistRepository;
        this.tokenContextProvider = tokenContextProvider;
    }

    /** 新增黑名单。 */
    @Operation(summary = "新增黑名单")
    @TraceLog
    @PostMapping("/blacklist")
    @RequirePermission("api.admin.risk.blacklist.create")
    public ResponseEntity<Void> addBlacklist(@RequestParam String type, @RequestParam String value,
            @RequestParam String reason,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime expiredAt) {

        if (blacklistRepository.exists(type, value)) {
            throw new IllegalArgumentException("黑名单已存在: " + type + ":" + value);
        }
        String operatorId = tokenContextProvider.getUserId().orElseGet(() -> "system");
        com.drizzlepal.domains.risk.domain.model.valueobject.RiskBlacklistDomainValueObj blacklist = new com.drizzlepal.domains.risk.domain.model.valueobject.RiskBlacklistDomainValueObj(
                java.util.UUID.randomUUID().toString().replace("-", ""), type, value, reason, expiredAt,
                LocalDateTime.now(), operatorId, false);
        blacklistRepository.save(blacklist);
        return ResponseEntity.ok().build();
    }

    /** 删除黑名单。 */
    @Operation(summary = "删除黑名单")
    @TraceLog
    @DeleteMapping("/blacklist/{id}")
    @RequirePermission("api.admin.risk.blacklist.delete")
    public ResponseEntity<Void> deleteBlacklist(@PathVariable String id) {
        blacklistRepository.delete(id);
        return ResponseEntity.ok().build();
    }

    /** 新增白名单。 */
    @Operation(summary = "新增白名单")
    @TraceLog
    @PostMapping("/whitelist")
    @RequirePermission("api.admin.risk.whitelist.create")
    public ResponseEntity<Void> addWhitelist(@RequestParam String type, @RequestParam String value,
            @RequestParam String reason,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime expiredAt) {

        if (whitelistRepository.exists(type, value)) {
            throw new IllegalArgumentException("白名单已存在: " + type + ":" + value);
        }
        String operatorId = tokenContextProvider.getUserId().orElseGet(() -> "system");
        com.drizzlepal.domains.risk.domain.model.valueobject.RiskWhitelistDomainValueObj whitelist = new com.drizzlepal.domains.risk.domain.model.valueobject.RiskWhitelistDomainValueObj(
                java.util.UUID.randomUUID().toString().replace("-", ""), type, value, reason, expiredAt,
                LocalDateTime.now(), operatorId, false);
        whitelistRepository.save(whitelist);
        return ResponseEntity.ok().build();
    }

    /** 删除白名单。 */
    @Operation(summary = "删除白名单")
    @TraceLog
    @DeleteMapping("/whitelist/{id}")
    @RequirePermission("api.admin.risk.whitelist.delete")
    public ResponseEntity<Void> deleteWhitelist(@PathVariable String id) {
        whitelistRepository.delete(id);
        return ResponseEntity.ok().build();
    }
}
