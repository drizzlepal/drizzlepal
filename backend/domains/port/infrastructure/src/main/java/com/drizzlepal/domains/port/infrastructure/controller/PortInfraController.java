package com.drizzlepal.domains.port.infrastructure.controller;

import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.AuditLog;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.port.application.service.PortAppService;
import com.drizzlepal.domains.port.domain.model.aggregate.PortDomainAggregate;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.annotation.Resource;

/**
 * 端口管理 REST 控制器。
 */
@Tag(name = "端口管理")
@RestController
@RequestMapping("/api/ports")
public class PortInfraController implements InfrastructureController {

    @Resource
    private PortAppService portService;

    @Operation(summary = "创建端口")
    @AuditLog(module = "port", action = "create", targetType = "port")
    @PostMapping
    public ResponseEntity<PortDomainAggregate> createPort(@RequestBody PortDomainAggregate port) {
        return ResponseEntity.ok(portService.createPort(port));
    }

    @Operation(summary = "根据 ID 获取端口")
    @GetMapping("/{id}")
    @AuditLog(module = "port", action = "getPortById", targetType = "port")
    public ResponseEntity<PortDomainAggregate> getPortById(@Parameter(description = "端口 ID") @PathVariable String id) {
        return ResponseEntity.ok(portService.getPortById(id));
    }

    /**
     * 分页查询端口。
     */
    @Operation(summary = "分页查询端口")
    @AuditLog(module = "port", action = "pagePorts", targetType = "port")
    @GetMapping
    public ResponseEntity<PageResult<PortDomainAggregate>> pagePorts(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页大小") @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "关键词") @RequestParam(required = false) String keyword,
            @Parameter(description = "类型") @RequestParam(required = false) String type,
            @Parameter(description = "分类") @RequestParam(required = false) String category,
            @Parameter(description = "启用状态") @RequestParam(required = false) Boolean enabled) {
        Pageable pageable = new Pageable(page, size);
        return ResponseEntity.ok(portService.pagePorts(pageable, keyword, type, category, enabled));
    }

    /**
     * 更新端口。
     */
    @Operation(summary = "更新端口")
    @AuditLog(module = "port", action = "update", targetType = "port")
    @PutMapping("/{id}")
    public ResponseEntity<PortDomainAggregate> updatePort(@PathVariable String id,
            @RequestBody PortDomainAggregate port) {
        port.setId(com.drizzlepal.domains.port.domain.model.valueobject.PortIdDomainValueObj.of(id));
        return ResponseEntity.ok(portService.updatePort(port));
    }

    @Operation(summary = "删除端口")
    @AuditLog(module = "port", action = "delete", targetType = "port")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePort(@PathVariable String id) {
        portService.deletePort(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * 调用端口。
     */
    @Operation(summary = "调用端口")
    @AuditLog(module = "port", action = "invoke", targetType = "port")
    @PostMapping("/{id}/invoke")
    public ResponseEntity<Map<String, Object>> invokePort(@Parameter(description = "端口 ID") @PathVariable String id,
            @RequestBody Map<String, Object> input) {
        return ResponseEntity.ok(portService.invokePort(id, input));
    }

    @Operation(summary = "按分类获取端口")
    @AuditLog(module = "port", action = "getPortsByCategory", targetType = "port")
    @GetMapping("/category/{category}")
    public ResponseEntity<List<PortDomainAggregate>> getPortsByCategory(@PathVariable String category) {
        return ResponseEntity.ok(portService.getPortsByCategory(category));
    }
}