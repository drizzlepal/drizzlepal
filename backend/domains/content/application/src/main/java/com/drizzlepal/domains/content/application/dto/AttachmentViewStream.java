package com.drizzlepal.domains.content.application.dto;

import java.io.InputStream;

/** 附件视图流：后端代理对象存储对象时返回的流及元数据。 */
public record AttachmentViewStream(InputStream inputStream, String fileName, String mimeType, long sizeBytes) {}
