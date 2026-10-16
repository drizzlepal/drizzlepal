package com.drizzlepal.domains.auth.application.service;

import java.io.InputStream;
import java.util.List;

import com.drizzlepal.domains.auth.application.service.result.SystemBackupDownloadResult;
import com.drizzlepal.domains.auth.application.service.result.SystemBackupImportResult;
import com.drizzlepal.domains.auth.application.service.result.SystemBackupResult;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/**
 * 系统备份服务接口：导出本 PG 实例全部非系统 schema 表为 zip、历史列表、预签名下载、 导入（纯 upsert 逆放）与删除。权限校验由
 * 控制器按动作级资源统一执行。
 */
public interface SystemBackupService extends ApplicationService {

    /**
     * 导出全部非系统 schema 的 BASE TABLE 为备份 zip，上传对象存储并登记备份记录。
     *
     * @param operatorId
     *        操作人ID
     * @return 备份记录结果
     */
    SystemBackupResult exportBackup(String operatorId);

    /**
     * 查询最近备份记录（按 created_at 倒序，最多 100 条）。
     *
     * @param operatorId
     *        操作人ID
     * @return 备份记录结果列表
     */
    List<SystemBackupResult> listBackups(String operatorId);

    /**
     * 解析备份下载：返回对象存储预签名链接与文件名。
     *
     * @param id
     *        备份ID
     * @param operatorId
     *        操作人ID
     * @return 下载结果（预签名链接 + 文件名）
     */
    SystemBackupDownloadResult resolveDownload(String id, String operatorId);

    /**
     * 从已登记的备份记录导入（下载 zip 后单事务 upsert 逆放）。
     *
     * @param id
     *        备份ID
     * @param operatorId
     *        操作人ID
     * @return 导入摘要
     */
    SystemBackupImportResult importFromStored(String id, String operatorId);

    /**
     * 从上传的 zip 导入（单事务 upsert 逆放，只补齐/覆盖，不删除库中多余数据）。
     *
     * @param zipStream
     *        上传的 zip 内容流
     * @param originalName
     *        上传文件原始名（仅记录日志）
     * @param operatorId
     *        操作人ID
     * @return 导入摘要
     */
    SystemBackupImportResult importFromUpload(InputStream zipStream, String originalName, String operatorId);

    /**
     * 删除备份记录及其对象存储文件。
     *
     * @param id
     *        备份ID
     * @param operatorId
     *        操作人ID
     */
    void deleteBackup(String id, String operatorId);

}
