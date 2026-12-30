package com.drizzlepal.domains.canvas.application.dto;

import java.io.InputStream;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 画布图片资产字节流视图。 */
public class CanvasAssetViewStreamAppDto implements ApplicationDto {

    /** 对象输入流。 */
    private final InputStream inputStream;

    /** MIME 类型。 */
    private final String mimeType;

    /** 文件名。 */
    private final String fileName;

    /** 文件大小（字节）。 */
    private final long sizeBytes;

    /**
     * 构造画布图片资产字节流视图。
     *
     * @param inputStream 对象输入流
     * @param mimeType    MIME 类型
     * @param fileName    文件名
     * @param sizeBytes   文件大小（字节）
     */
    public CanvasAssetViewStreamAppDto(InputStream inputStream, String mimeType, String fileName,
            long sizeBytes) {
        this.inputStream = inputStream;
        this.mimeType = mimeType;
        this.fileName = fileName;
        this.sizeBytes = sizeBytes;
    }

    /** 获取对象输入流。 */
    public InputStream getInputStream() {
        return inputStream;
    }

    /** 获取 MIME 类型。 */
    public String getMimeType() {
        return mimeType;
    }

    /** 获取文件名。 */
    public String getFileName() {
        return fileName;
    }

    /** 获取文件大小（字节）。 */
    public long getSizeBytes() {
        return sizeBytes;
    }

}
