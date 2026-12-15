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

import com.drizzlepal.commons.logging.annotation.TraceLog;
import com.drizzlepal.commons.security.annotation.RequirePermission;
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

    /**
     * 端口应用服务。
     */
    @Resource
    private PortAppService portService;
    /** 创建端口。 */

    @Operation(summary = "创建端口")
    @TraceLog
    @RequirePermission("api.admin.port.create")
    @PostMapping
    public ResponseEntity<PortDomainAggregate> createPort(@RequestBody PortDomainAggregate port) {
        return ResponseEntity.ok(portService.createPort(port));
    }
    /** 按ID获取端口。 */

    @Operation(summary = "根据 ID 获取端口")
    @GetMapping("/{id}")
    @TraceLog
    @RequirePermission("api.admin.port.detail")
    public ResponseEntity<PortDomainAggregate> getPortById(@Parameter(description = "端口 ID") @PathVariable String id) {
        return ResponseEntity.ok(portService.getPortById(id));
    }

    /**
     * 分页查询端口。
     */
    @Operation(summary = "分页查询端口")
    @TraceLog
    @RequirePermission("api.admin.port.page")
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
    @TraceLog
    @RequirePermission("api.admin.port.update")
    @PutMapping("/{id}")
    public ResponseEntity<PortDomainAggregate> updatePort(@PathVariable String id,
            @RequestBody PortDomainAggregate port) {
        port.setId(com.drizzlepal.domains.port.domain.model.valueobject.PortIdDomainValueObj.of(id));
        return ResponseEntity.ok(portService.updatePort(port));
    }
    /** 删除端口。 */

    @Operation(summary = "删除端口")
    @TraceLog
    @RequirePermission("api.admin.port.delete")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePort(@PathVariable String id) {
        portService.deletePort(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * 调用端口。
     */
    @Operation(summary = "调用端口")
    @TraceLog
    @RequirePermission("api.admin.port.invoke")
    @PostMapping("/{id}/invoke")
    public ResponseEntity<Map<String, Object>> invokePort(@Parameter(description = "端口 ID") @PathVariable String id,
            @RequestBody Map<String, Object> input) {
        return ResponseEntity.ok(portService.invokePort(id, input));
    }
    /** 按类别获取端口列表。 */

    @Operation(summary = "按分类获取端口")
    @TraceLog
    @RequirePermission("api.admin.port.page")
    @GetMapping("/category/{category}")
    public ResponseEntity<List<PortDomainAggregate>> getPortsByCategory(@PathVariable String category) {
        return ResponseEntity.ok(portService.getPortsByCategory(category));
    }
}