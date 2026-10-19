package com.drizzlepal.domains.auth.application.service.result;

/**
 * 系统备份导入摘要。
 *
 * @param tableCount
 *        执行的脚本文件（表）数
 * @param statementCount
 *        执行的 SQL 语句数
 * @param durationMs
 *        导入耗时（毫秒）
 */
public record SystemBackupImportResult(int tableCount, long statementCount, long durationMs) { }
