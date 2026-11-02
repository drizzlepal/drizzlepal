package com.drizzlepal.domains.auth.infrastructure.controller;

import com.drizzlepal.commons.logging.AuditLog;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.auth.application.dto.SystemBackupAppDto;
import com.drizzlepal.domains.auth.application.service.AuthorizationAppService;
import com.drizzlepal.domains.auth.application.service.SystemBackupAppService;
import com.drizzlepal.domains.auth.infrastructure.controller.response.SystemBackupDownloadDto;
import com.drizzlepal.domains.auth.infrastructure.controller.response.SystemBackupDto;
import com.drizzlepal.domains.auth.infrastructure.controller.response.SystemBackupImportDto;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

/**
 * 系统数据备份管理接口。
 *
 * <p>
 * 所有接口先校验操作者对对应资源的授权，再执行业务。
 * </p>
 */
@RestController
@RequestMapping("/api/admin/system-backups")
@Tag(name = "系统数据备份", description = "全库业务数据导出、下载与导入")
public class SystemBackupAdminInfraController implements InfrastructureController {

    private static final String API_EXPORT = "api.admin.system-backups.export";
    private static final String API_LIST = "api.admin.system-backups.list";
    private static final String API_IMPORT = "api.admin.system-backups.import";
    private static final String API_DELETE = "api.admin.system-backups.delete";
    private static final String RESOURCE_EXPORT = "button.admin.system-backups.export";
    private static final String RESOURCE_IMPORT = "button.admin.system-backups.import";
    private static final String RESOURCE_DELETE = "button.admin.system-backups.delete";
    private static final String DEFAULT_FILE_NAME = "backup.zip";

    private final SystemBackupAppService systemBackupService;
    private final TokenContextProvider tokenContextProvider;
    private final AuthorizationAppService authorizationService;

    /**
     * 构造系统数据备份接口。
     *
     * @param systemBackupService
     *        系统数据备份应用服务
     * @param tokenContextProvider
     *        操作者令牌上下文
     * @param authorizationService
     *        授权校验服务
     */
    public SystemBackupAdminInfraController(SystemBackupAppService systemBackupService,
            TokenContextProvider tokenContextProvider, AuthorizationAppService authorizationService) {
        this.systemBackupService = systemBackupService;
        this.tokenContextProvider = tokenContextProvider;
        this.authorizationService = authorizationService;
    }

    /**
     * 立即导出当前实例全部业务数据。
     *
     * @return 备份记录
     */
    @PostMapping
    @Operation(summary = "导出全库数据", description = "将全部非系统 schema 业务表导出为 upsert SQL 压缩包并记录备份")
    @AuditLog(module = "auth-system-backup", action = "export", targetType = "backup")
    public SystemBackupDto exportBackup() {
        String operatorId = currentOperatorId();
        authorizationService.ensureResourceGranted(operatorId, API_EXPORT);
        authorizationService.ensureResourceGranted(operatorId, RESOURCE_EXPORT);
        LogUtils.interfaceLog("接口调用 POST /api/admin/system-backups export operatorId={}", operatorId);
        return toDto(systemBackupService.exportBackup(operatorId));
    }

    /**
     * 查询备份记录列表，按创建时间倒序（最多 100 条）。
     *
     * @return 备份记录列表
     */
    @GetMapping
    @Operation(summary = "查询备份记录", description = "按创建时间倒序返回最近 100 条备份记录")
    @AuditLog(module = "auth-system-backup", action = "listBackups", targetType = "backup")
    public List<SystemBackupDto> listBackups() {
        String operatorId = currentOperatorId();
        authorizationService.ensureResourceGranted(operatorId, API_LIST);
        LogUtils.interfaceLog("接口调用 GET /api/admin/system-backups list operatorId={}", operatorId);
        return systemBackupService.listBackups(operatorId).stream().map(SystemBackupAdminInfraController::toDto)
                .toList();
    }

    /**
     * 获取指定备份的临时下载地址。
     *
     * @param id
     *        备份记录标识
     * @return 下载地址
     */
    @GetMapping("/{id}/download")
    @Operation(summary = "获取备份下载地址", description = "返回备份压缩包的临时预签名下载地址")
    @AuditLog(module = "auth-system-backup", action = "download", targetType = "backup")
    public SystemBackupDownloadDto downloadBackup(@PathVariable("id") String id) {
        String operatorId = currentOperatorId();
        authorizationService.ensureResourceGranted(operatorId, API_LIST);
        LogUtils.interfaceLog("接口调用 GET /api/admin/system-backups/{id}/download operatorId={} id={}", operatorId, id);
        var result = systemBackupService.resolveDownload(id, operatorId);
        return new SystemBackupDownloadDto(result.url(), result.fileName());
    }

    /**
     * 从本地上传的备份压缩包导入数据（纯 upsert，不删除既有数据）。
     *
     * @param file
     *        备份压缩包
     * @return 导入结果摘要
     * @throws IOException
     *         读取上传文件失败
     */
    @PostMapping("/import")
    @Operation(summary = "上传备份导入", description = "解析上传的备份压缩包并在单事务内执行 upsert 导入")
    @AuditLog(module = "auth-system-backup", action = "import", targetType = "backup")
    public SystemBackupImportDto importFromFile(@RequestParam("file") MultipartFile file) throws IOException {
        String operatorId = currentOperatorId();
        authorizationService.ensureResourceGranted(operatorId, API_IMPORT);
        authorizationService.ensureResourceGranted(operatorId, RESOURCE_IMPORT);
        String fileName = file.getOriginalFilename() == null ? DEFAULT_FILE_NAME : file.getOriginalFilename();
        LogUtils.interfaceLog("接口调用 POST /api/admin/system-backups/import operatorId={} fileName={}", operatorId,
                fileName);
        var result = systemBackupService.importFromUpload(file.getInputStream(), fileName, operatorId);
        return new SystemBackupImportDto(result.tableCount(), result.statementCount(), result.objectCount(),
                result.durationMs());
    }

    /**
     * 从已存储备份导入数据（纯 upsert，不删除既有数据）。
     *
     * @param id
     *        备份记录标识
     * @return 导入结果摘要
     */
    @PostMapping("/{id}/import")
    @Operation(summary = "从已存储备份导入", description = "按备份记录从对象存储读取压缩包并执行 upsert 导入")
    @AuditLog(module = "auth-system-backup", action = "importFromStored", targetType = "backup")
    public SystemBackupImportDto importFromStored(@PathVariable("id") String id) {
        String operatorId = currentOperatorId();
        authorizationService.ensureResourceGranted(operatorId, API_IMPORT);
        authorizationService.ensureResourceGranted(operatorId, RESOURCE_IMPORT);
        LogUtils.interfaceLog("接口调用 POST /api/admin/system-backups/{id}/import operatorId={} id={}", operatorId, id);
        var result = systemBackupService.importFromStored(id, operatorId);
        return new SystemBackupImportDto(result.tableCount(), result.statementCount(), result.objectCount(),
                result.durationMs());
    }

    /**
     * 删除备份记录及其存储对象。
     *
     * @param id
     *        备份记录标识
     * @return 204 无内容
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除备份", description = "删除备份记录并移除对象存储中的压缩包")
    @AuditLog(module = "auth-system-backup", action = "delete", targetType = "backup")
    public ResponseEntity<Void> deleteBackup(@PathVariable("id") String id) {
        String operatorId = currentOperatorId();
        authorizationService.ensureResourceGranted(operatorId, API_DELETE);
        authorizationService.ensureResourceGranted(operatorId, RESOURCE_DELETE);
        LogUtils.interfaceLog("接口调用 DELETE /api/admin/system-backups/{id} operatorId={} id={}", operatorId, id);
        systemBackupService.deleteBackup(id, operatorId);
        return ResponseEntity.noContent().build();
    }

    private String currentOperatorId() {
        return tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

    private static SystemBackupDto toDto(SystemBackupAppDto result) {
        return new SystemBackupDto(result.id(), result.fileName(), result.fileSize(), result.tableCount(),
                result.rowCount(), result.objectCount(), result.objectBytes(), result.createdAt());
    }
}
