package com.drizzlepal.domains.auth.application.dto;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 系统备份记录结果（供控制器 DTO 直接映射）。
 */
@AllArgsConstructor
@Data
public class SystemBackupAppDto implements ApplicationDto {

    /** 备份记录 ID。 */
    String id;

    /** 备份文件名。 */
    String fileName;

    /** 备份文件大小，单位字节。 */
    long fileSize;

    /** 表数量。 */
    int tableCount;

    /** 行总数。 */
    long rowCount;

    /** 对象数量。 */
    int objectCount;

    /** 对象总字节数。 */
    long objectBytes;

    /** 创建时间。 */
    LocalDateTime createdAt;

}
