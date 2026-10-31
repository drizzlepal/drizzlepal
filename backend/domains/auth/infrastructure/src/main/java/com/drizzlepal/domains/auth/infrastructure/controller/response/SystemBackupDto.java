package com.drizzlepal.domains.auth.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.time.LocalDateTime;

/**
 * 系统数据备份记录响应。
 *
 * @param id
 *        备份记录标识
 * @param fileName
 *        备份文件名称
 * @param fileSize
 *        文件字节数
 * @param tableCount
 *        表数量
 * @param rowCount
 *        总行数
 * @param objectCount
 *        对象存储对象数量
 * @param objectBytes
 *        对象存储字节总量
 * @param createdAt
 *        创建时间
 */
public record SystemBackupDto(String id, String fileName, Long fileSize, Integer tableCount, Long rowCount,
        Integer objectCount, Long objectBytes, LocalDateTime createdAt) implements InfrastructureResponse {}
