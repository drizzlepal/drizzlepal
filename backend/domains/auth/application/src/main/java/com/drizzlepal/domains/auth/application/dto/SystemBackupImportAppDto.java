package com.drizzlepal.domains.auth.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 系统备份导入摘要。
 */
@AllArgsConstructor
@Data
public class SystemBackupImportAppDto implements ApplicationDto {

    /** 导入表数量。 */
    int tableCount;

    /** SQL 语句数量。 */
    long statementCount;

    /** 对象数量。 */
    int objectCount;

    /** 导入耗时，单位毫秒。 */
    long durationMs;

}
