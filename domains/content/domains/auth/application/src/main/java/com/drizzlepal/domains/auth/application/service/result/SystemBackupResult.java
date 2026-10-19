package com.drizzlepal.domains.auth.application.service.result;

import java.time.LocalDateTime;

/**
 * 系统备份记录结果（供控制器 DTO 直接映射）。
 *
 * @param id
 *        备份ID
 * @param fileName
 *        备份文件名
 * @param fileSize
 *        文件大小（字节）
 * @param tableCount
 *        备份表数量
 * @param rowCount
 *        备份行总数
 * @param createdAt
 *        创建时间
 */
public record SystemBackupResult(String id, String fileName, long fileSize, int tableCount, long rowCount,
        LocalDateTime createdAt) { }
