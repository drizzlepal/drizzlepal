package com.drizzlepal.domains.canvas.application.service;

import java.io.InputStream;

import com.drizzlepal.domains.canvas.application.dto.CanvasAppDto;
import com.drizzlepal.domains.canvas.application.dto.CanvasAssetAppDto;
import com.drizzlepal.domains.canvas.application.dto.CanvasAssetViewStreamAppDto;
import com.drizzlepal.domains.canvas.application.dto.UpdateCanvasAppDto;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/** 共享画布应用服务。 */
public interface CanvasAppService extends ApplicationService {

    /**
     * 查看共享画布内容。
     *
     * @return 画布内容
     */
    CanvasAppDto get();

    /**
     * 写入共享画布内容（乐观锁）。
     *
     * @param command 写入命令
     * @return 写入后的画布内容
     */
    CanvasAppDto save(UpdateCanvasAppDto command);

    /**
     * 上传画布图片资产。
     *
     * @param fileName    文件名
     * @param contentType MIME 类型
     * @param sizeBytes   文件大小
     * @param inputStream 文件流
     * @return 资产信息
     */
    CanvasAssetAppDto uploadAsset(String fileName, String contentType, long sizeBytes, InputStream inputStream);

    /**
     * 读取画布图片资产字节流。
     *
     * @param assetId 资产 ID
     * @return 字节流视图
     */
    CanvasAssetViewStreamAppDto openAsset(String assetId);

}
