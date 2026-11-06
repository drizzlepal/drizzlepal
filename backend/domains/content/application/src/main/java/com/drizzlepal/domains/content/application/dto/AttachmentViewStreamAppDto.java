package com.drizzlepal.domains.content.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import java.io.InputStream;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 附件视图流：后端代理对象存储对象时返回的流及元数据。 */
@AllArgsConstructor
@Data
public class AttachmentViewStreamAppDto implements ApplicationDto {

    /**
     * 附件对象存储对象的输入流
     */
    InputStream inputStream;

    /**
     * 附件文件名
     */
    String fileName;

    /**
     * 附件 MIME 类型
     */
    String mimeType;

    /**
     * 附件大小，单位字节
     */
    long sizeBytes;

}
