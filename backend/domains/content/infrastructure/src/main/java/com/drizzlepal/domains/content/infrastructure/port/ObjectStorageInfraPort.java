package com.drizzlepal.domains.content.infrastructure.port;
import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.io.InputStream;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.drizzlepal.domains.content.domain.port.ObjectStoragePortDomainPort;

import io.minio.BucketExistsArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.http.Method;

/** 对象存储端口 MinIO 实现。 */
@Component
public  class ObjectStorageInfraPort implements ObjectStoragePortDomainPort, InfrastructurePort {

    private final MinioClient minioClient;

    private final String bucket;

    private final int presignedExpirySeconds;

    /**
     * 构造 ObjectStorageInfraPort。
     *
     * @param endpoint
     *        MinIO 服务地址
     * @param accessKey
     *        访问密钥
     * @param secretKey
     *        密钥
     * @param bucket
     *        存储桶名称
     * @param presignedExpirySeconds
     *        预签名链接有效期（秒）
     */
    public ObjectStorageInfraPort (@Value("${drizzlepal.content.storage.endpoint}") String endpoint,
            @Value("${drizzlepal.content.storage.access-key}") String accessKey,
            @Value("${drizzlepal.content.storage.secret-key}") String secretKey,
            @Value("${drizzlepal.content.storage.bucket}") String bucket,
            @Value("${drizzlepal.content.storage.presigned-expiry-seconds:3600}") int presignedExpirySeconds) {
        this.bucket = bucket;
        this.presignedExpirySeconds = presignedExpirySeconds;
        this.minioClient = MinioClient.builder().endpoint(endpoint).credentials(accessKey, secretKey).build();
    }

    @Override
    public void putObject(String objectKey, InputStream inputStream, long size, String contentType) {
        try {
            ensureBucketExists();
            minioClient.putObject(PutObjectArgs.builder().bucket(bucket).object(objectKey).stream(inputStream, size, -1)
                    .contentType(contentType).build());
        } catch (Exception e) {
            throw new RuntimeException("上传对象存储失败 objectKey=" + objectKey, e);
        }
    }

    @Override
    public void deleteObject(String objectKey) {
        try {
            minioClient.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(objectKey).build());
        } catch (Exception e) {
            throw new RuntimeException("删除对象存储失败 objectKey=" + objectKey, e);
        }
    }

    @Override
    public String presignedGetUrl(String objectKey) {
        try {
            ensureBucketExists();
            return minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder().method(Method.GET)
                    .bucket(bucket).object(objectKey).expiry(presignedExpirySeconds, TimeUnit.SECONDS).build());
        } catch (Exception e) {
            throw new RuntimeException("生成对象存储预签名链接失败 objectKey=" + objectKey, e);
        }
    }

    private void ensureBucketExists() throws Exception {
        boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
        if (!exists) {
            minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
        }
    }
}
