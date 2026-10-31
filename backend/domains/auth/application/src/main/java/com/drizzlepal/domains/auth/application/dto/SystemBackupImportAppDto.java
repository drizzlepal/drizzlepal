package com.drizzlepal.domains.auth.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/**
 * 系统备份导入摘要。
 *
 * @param tableCount
 *        执行的脚本文件（表）数
 * @param statementCount
 *        执行的 SQL 语句数
 * @param objectCount
 *        回放写入的对象存储对象数
 * @param durationMs
 *        导入耗时（毫秒）
 */
public record SystemBackupImportAppDto(int tableCount, long statementCount, int objectCount,
        long durationMs) implements ApplicationDto {}
