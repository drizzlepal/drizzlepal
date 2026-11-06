package com.drizzlepal.domains.auth.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 系统备份下载解析结果（预签名链接 + 文件名）。
 */
@AllArgsConstructor
@Data
public class SystemBackupDownloadAppDto implements ApplicationDto {

    /** 预签名下载链接。 */
    String url;

    /** 备份文件名。 */
    String fileName;

}
