package com.drizzlepal.domains.canvas.infrastructure.port;

import java.io.InputStream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.drizzlepal.domains.canvas.domain.port.CanvasStoragePortDomainPort;
import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;

/** 画布对象存储端口 MinIO 实现。 */
@Component
public class CanvasObjectStorageInfraPort implements CanvasStoragePortDomainPort, InfrastructurePort {

    /** MinIO 客户端。 */
    private final MinioClient minioClient;

    /** 存储桶名称。 */
    private final String bucket;

    /** 资产代理访问基础路径。 */
    private final String assetProxyBaseUrl;

    /**
     * 构造画布对象存储端口。
     *
     * @param endpoint         MinIO 服务地址
     * @param assetProxyBaseUrl 资产代理访问基础路径
     * @param accessKey        访问密钥
     * @param secretKey        密钥
     * @param bucket           存储桶名称
     */
    public CanvasObjectStorageInfraPort(@Value("${drizzlepal.canvas.storage.endpoint}") String endpoint,
            @Value("${drizzlepal.canvas.storage.asset-proxy-base-url:/api/canvases}") String assetProxyBaseUrl,
            @Value("${drizzlepal.canvas.storage.access-key}") String accessKey,
            @Value("${drizzlepal.canvas.storage.secret-key}") String secretKey,
            @Value("${drizzlepal.canvas.storage.bucket}") String bucket) {
        this.bucket = bucket;
        this.minioClient = MinioClient.builder().endpoint(endpoint).credentials(accessKey, secretKey).build();
        this.assetProxyBaseUrl = assetProxyBaseUrl == null || assetProxyBaseUrl.isBlank() ? "/api/canvases"
                : assetProxyBaseUrl.endsWith("/") ? assetProxyBaseUrl.substring(0, assetProxyBaseUrl.length() - 1)
                        : assetProxyBaseUrl;
    }

    @Override
    public void putObject(String objectKey, InputStream inputStream, long size, String contentType) {
        try {
            ensureBucketExists();
            minioClient.putObject(PutObjectArgs.builder().bucket(bucket).object(objectKey)
                    .stream(inputStream, size, -1).contentType(contentType).build());
        } catch (Exception e) {
            throw new RuntimeException("上传画布对象存储失败 objectKey=" + objectKey, e);
        }
    }

    @Override
    public InputStream getObject(String objectKey) {
        try {
            ensureBucketExists();
            return minioClient.getObject(GetObjectArgs.builder().bucket(bucket).object(objectKey).build());
        } catch (Exception e) {
            throw new RuntimeException("读取画布对象存储失败 objectKey=" + objectKey, e);
        }
    }

    @Override
    public String buildAssetProxyUrl(String assetId) {
        return assetProxyBaseUrl + "/assets/" + assetId + "/raw";
    }

    private void ensureBucketExists() throws Exception {
        boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
        if (!exists) {
            minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
        }
    }

}
