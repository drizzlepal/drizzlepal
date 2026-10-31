package com.drizzlepal.domains.auth.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/**
 * 系统备份下载解析结果（预签名链接 + 文件名）。
 *
 * @param url
 *        预签名下载链接
 * @param fileName
 *        备份文件名
 */
public record SystemBackupDownloadAppDto(String url, String fileName) implements ApplicationDto { }
