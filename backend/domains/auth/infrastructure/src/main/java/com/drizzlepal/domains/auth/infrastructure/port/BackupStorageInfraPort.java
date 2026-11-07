package com.drizzlepal.domains.auth.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.drizzlepal.domains.auth.domain.port.BackupStoragePortDomainPort;
import com.drizzlepal.domains.auth.infrastructure.exception.BackupStorageInfraException;

import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.GetObjectResponse;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.http.Method;

/** 备份对象存储端口 MinIO 实现（桶首次使用时自动创建，配置缺失时回退内置默认值）。 */
@Component
public class BackupStorageInfraPort implements BackupStoragePortDomainPort, InfrastructurePort {

    /** MinIO 客户端。 */
    private final MinioClient minioClient;

    /** 备份存储桶名称。 */
    private final String bucket;

    /** 预签名链接有效期（秒）。 */
    private final int presignedExpirySeconds;

    /**
     * 构造 BackupStorageInfraPort。
     *
     * @param endpoint
     *        MinIO 服务地址
     * @param accessKey
     *        访问密钥
     * @param secretKey
     *        密钥
     * @param bucket
     *        备份存储桶名称
     * @param presignedExpirySeconds
     *        预签名链接有效期（秒）
     */
    public BackupStorageInfraPort(
            @Value("${drizzlepal.backup.storage.endpoint:http://127.0.0.1:19000}") String endpoint,
            @Value("${drizzlepal.backup.storage.access-key:minioadmin}") String accessKey,
            @Value("${drizzlepal.backup.storage.secret-key:minioadmin}") String secretKey,
            @Value("${drizzlepal.backup.storage.bucket:drizzlepal-backups}") String bucket,
            @Value("${drizzlepal.backup.storage.presigned-expiry-seconds:3600}") int presignedExpirySeconds) {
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
            throw new BackupStorageInfraException("上传备份对象失败 objectKey=" + objectKey + " message=" + e.getMessage(), e);
        }
    }

    @Override
    public byte[] getObject(String objectKey) {
        try (GetObjectResponse response = minioClient
                .getObject(GetObjectArgs.builder().bucket(bucket).object(objectKey).build())) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            response.transferTo(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new BackupStorageInfraException("下载备份对象失败 objectKey=" + objectKey + " message=" + e.getMessage(), e);
        }
    }

    @Override
    public String presignedGetUrl(String objectKey) {
        try {
            ensureBucketExists();
            return minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder().method(Method.GET)
                    .bucket(bucket).object(objectKey).expiry(presignedExpirySeconds, TimeUnit.SECONDS).build());
        } catch (Exception e) {
            throw new BackupStorageInfraException("生成备份预签名链接失败 objectKey=" + objectKey + " message=" + e.getMessage(),
                    e);
        }
    }

    @Override
    public void deleteObject(String objectKey) {
        try {
            minioClient.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(objectKey).build());
        } catch (Exception e) {
            throw new BackupStorageInfraException("删除备份对象失败 objectKey=" + objectKey + " message=" + e.getMessage(), e);
        }
    }

    private void ensureBucketExists() throws Exception {
        boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
        if (!exists) {
            minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
        }
    }

}
