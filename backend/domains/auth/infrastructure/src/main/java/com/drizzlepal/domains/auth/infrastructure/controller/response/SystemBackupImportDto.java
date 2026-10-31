package com.drizzlepal.domains.auth.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/**
 * 系统数据备份导入结果响应。
 *
 * @param tableCount
 *        涉及表数量
 * @param statementCount
 *        执行语句数量
 * @param objectCount
 *        回放对象存储对象数量
 * @param durationMs
 *        执行耗时毫秒
 */
public record SystemBackupImportDto(int tableCount, long statementCount, int objectCount,
        long durationMs) implements InfrastructureResponse {}
