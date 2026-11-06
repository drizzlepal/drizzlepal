package com.drizzlepal.domains.auth.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 系统数据备份记录响应。
 */
@Data
@AllArgsConstructor
public class SystemBackupDto implements InfrastructureResponse {

    /**
     * 备份记录 ID。
     */
    String id;

    /**
     * 备份文件名。
     */
    String fileName;

    /**
     * 备份文件大小（字节）。
     */
    Long fileSize;

    /**
     * 备份表数量。
     */
    Integer tableCount;

    /**
     * 备份行数。
     */
    Long rowCount;

    /**
     * 备份对象数量。
     */
    Integer objectCount;

    /**
     * 备份对象字节数。
     */
    Long objectBytes;

    /**
     * 创建时间。
     */
    LocalDateTime createdAt;

}
