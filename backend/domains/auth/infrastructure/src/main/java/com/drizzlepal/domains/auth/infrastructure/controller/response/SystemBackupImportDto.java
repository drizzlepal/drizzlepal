package com.drizzlepal.domains.auth.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 系统数据备份导入结果响应。
 */
@Data
@AllArgsConstructor
public class SystemBackupImportDto implements InfrastructureResponse {

    /**
     * 导入表数量。
     */
    int tableCount;

    /**
     * 导入语句数量。
     */
    long statementCount;

    /**
     * 导入对象数量。
     */
    int objectCount;

    /**
     * 导入耗时（毫秒）。
     */
    long durationMs;

}
