package com.drizzlepal.domains.auth.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/**
 * 系统数据备份下载响应。
 *
 * @param url
 *        临时下载地址
 * @param fileName
 *        备份文件名称
 */
public record SystemBackupDownloadDto(String url, String fileName) implements InfrastructureResponse { }
