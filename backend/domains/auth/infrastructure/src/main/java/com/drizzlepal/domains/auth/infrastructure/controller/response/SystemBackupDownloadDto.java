package com.drizzlepal.domains.auth.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 系统数据备份下载响应。
 */
@Data
@AllArgsConstructor
public class SystemBackupDownloadDto implements InfrastructureResponse {

    /**
     * 备份文件下载 URL。
     */
    String url;

    /**
     * 备份文件名。
     */
    String fileName;

}
