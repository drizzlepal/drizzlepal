package com.drizzlepal.domains.auth.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.drizzlepal.domains.auth.domain.model.valueobject.BackupObjectEntryDomainValueObj;
import com.drizzlepal.domains.auth.domain.port.BackupObjectStoragePortDomainPort;
import com.drizzlepal.domains.auth.infrastructure.exception.BackupObjectStorageInfraException;

import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.GetObjectResponse;
import io.minio.ListObjectsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.Result;
import io.minio.messages.Bucket;
import io.minio.messages.Item;

/**
 * 备份对象存储端口 MinIO 实现：枚举全部业务桶（排除备份存储桶自身）内对象供备份 导出打包，导入时按桶回放写入（桶不存在自动创建，存在则覆盖）。
 */
@Component
public class BackupObjectStorageInfraPort implements BackupObjectStoragePortDomainPort, InfrastructurePort {

    /** 默认内容类型。 */
    private static final String DEFAULT_CONTENT_TYPE = "application/octet-stream";

    /** MinIO 客户端。 */
    private final MinioClient minioClient;

    /** 备份存储桶名称。 */
    private final String backupBucket;

    /**
     * 构造 BackupObjectStorageInfraPort（连接配置与备份存储端口一致，配置缺失时回退内置默认值）。
     *
     * @param endpoint
     *        MinIO 服务地址
     * @param accessKey
     *        访问密钥
     * @param secretKey
     *        密钥
     * @param backupBucket
     *        备份存储桶名称（枚举业务对象时排除自身，导入时拒绝写入）
     */
    public BackupObjectStorageInfraPort(
            @Value("${drizzlepal.backup.storage.endpoint:http://127.0.0.1:19000}") String endpoint,
            @Value("${drizzlepal.backup.storage.access-key:minioadmin}") String accessKey,
            @Value("${drizzlepal.backup.storage.secret-key:minioadmin}") String secretKey,
            @Value("${drizzlepal.backup.storage.bucket:drizzlepal-backups}") String backupBucket) {
        this.backupBucket = backupBucket;
        this.minioClient = MinioClient.builder().endpoint(endpoint).credentials(accessKey, secretKey).build();
    }

    @Override
    public List<BackupObjectEntryDomainValueObj> listObjects() {
        List<BackupObjectEntryDomainValueObj> entries = new ArrayList<>();
        try {
            List<Bucket> buckets = minioClient.listBuckets();
            for (Bucket bucket : buckets) {
                if (backupBucket.equals(bucket.name())) {
                    continue;
                }
                Iterable<Result<Item>> results = minioClient
                        .listObjects(ListObjectsArgs.builder().bucket(bucket.name()).recursive(true).build());
                for (Result<Item> result : results) {
                    Item item = result.get();
                    if (item.objectName() == null || item.objectName().isBlank() || item.size() == 0) {
                        continue;
                    }
                    // 内容类型不入清单：导入回放统一 application/octet-stream，对外内容类型以数据库元数据为准
                    entries.add(
                            new BackupObjectEntryDomainValueObj(bucket.name(), item.objectName(), null, item.size()));
                }
            }
        } catch (Exception e) {
            throw new BackupObjectStorageInfraException("枚举备份对象失败: " + e.getMessage(), e);
        }
        return entries;
    }

    @Override
    public byte[] getObject(String bucket, String objectKey) {
        try (GetObjectResponse response = minioClient
                .getObject(GetObjectArgs.builder().bucket(bucket).object(objectKey).build())) {
            return response.readAllBytes();
        } catch (Exception e) {
            throw new BackupObjectStorageInfraException(
                    "下载备份对象失败 bucket=" + bucket + " objectKey=" + objectKey + " message=" + e.getMessage(), e);
        }
    }

    @Override
    public void putObject(String bucket, String objectKey, byte[] content, String contentType) {
        if (backupBucket.equals(bucket)) {
            throw new BackupObjectStorageInfraException("禁止把业务对象写入备份存储桶 bucket=" + bucket + " objectKey=" + objectKey,
                    null);
        }
        try {
            ensureBucketExists(bucket);
            String effectiveContentType = contentType == null || contentType.isBlank()
                    ? DEFAULT_CONTENT_TYPE
                    : contentType;
            minioClient.putObject(PutObjectArgs.builder().bucket(bucket).object(objectKey)
                    .stream(new ByteArrayInputStream(content), content.length, -1).contentType(effectiveContentType)
                    .build());
        } catch (Exception e) {
            throw new BackupObjectStorageInfraException(
                    "回放备份对象失败 bucket=" + bucket + " objectKey=" + objectKey + " message=" + e.getMessage(), e);
        }
    }

    private void ensureBucketExists(String bucket) throws Exception {
        boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
        if (!exists) {
            minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
        }
    }

}
