package com.drizzlepal.domains.canvas.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/** 画布图片资产响应。 */
public class CanvasAssetInfraResult implements InfrastructureResponse {

    /** 资产 ID。 */
    private final String id;

    /** 文件名。 */
    private final String fileName;

    /** MIME 类型。 */
    private final String mimeType;

    /** 文件大小（字节）。 */
    private final long sizeBytes;

    /** 代理访问路径。 */
    private final String url;

    /**
     * 构造画布图片资产响应。
     *
     * @param id        资产 ID
     * @param fileName  文件名
     * @param mimeType  MIME 类型
     * @param sizeBytes 文件大小（字节）
     * @param url       代理访问路径
     */
    public CanvasAssetInfraResult(String id, String fileName, String mimeType, long sizeBytes, String url) {
        this.id = id;
        this.fileName = fileName;
        this.mimeType = mimeType;
        this.sizeBytes = sizeBytes;
        this.url = url;
    }

    /** 获取资产 ID。 */
    public String getId() {
        return id;
    }

    /** 获取文件名。 */
    public String getFileName() {
        return fileName;
    }

    /** 获取 MIME 类型。 */
    public String getMimeType() {
        return mimeType;
    }

    /** 获取文件大小（字节）。 */
    public long getSizeBytes() {
        return sizeBytes;
    }

    /** 获取代理访问路径。 */
    public String getUrl() {
        return url;
    }

}
