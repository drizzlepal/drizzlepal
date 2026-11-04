package com.drizzlepal.domains.content.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import java.io.InputStream;

/** 附件视图流：后端代理对象存储对象时返回的流及元数据。 */
public record AttachmentViewStreamAppDto(InputStream inputStream, String fileName, String mimeType, long sizeBytes)
        implements ApplicationDto {}
