package com.drizzlepal.domains.content.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.io.InputStream;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.drizzlepal.domains.content.domain.port.ContentObjectStoragePortDomainPort;

import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.http.Method;

/** 对象存储端口 MinIO 实现。 */
@Component
public class ObjectStorageInfraPort implements ContentObjectStoragePortDomainPort, InfrastructurePort {

    /** MinIO 客户端。 */
    private final MinioClient minioClient;

    /** 存储桶名称。 */
    private final String bucket;

    /** 预签名链接有效期（秒）。 */
    private final int presignedExpirySeconds;

    /** 公开访问 host 的环境变量默认值（生成预签名 URL 时替换内部 endpoint 的 host，避免 localhost 导致前端无法访问）。 */
    private final String publicEndpointAuthorityFromEnv;

    /** 附件后端代理访问路径前缀（相对路径，如 /api/contents，不含协议/host/端口，前端基于当前页面域名自动补全）。 */
    private final String attachmentProxyBaseUrl;

    /**
     * 构造 ObjectStorageInfraPort。
     *
     * @param endpoint
     *        MinIO 服务地址（内部连接用）
     * @param publicEndpoint
     *        公开访问地址（生成预签名 URL 时的 host，如 http://127.0.0.1:19000 或 https://media.drizzlepal.space）
     * @param attachmentProxyBaseUrl
     *        附件后端代理访问路径前缀（相对路径，如 /api/contents，不含协议/host/端口）
     * @param accessKey
     *        访问密钥
     * @param secretKey
     *        密钥
     * @param bucket
     *        存储桶名称
     * @param presignedExpirySeconds
     *        预签名链接有效期（秒）
     */
    public ObjectStorageInfraPort(@Value("${drizzlepal.content.storage.endpoint}") String endpoint,
            @Value("${drizzlepal.content.storage.public-endpoint}") String publicEndpoint,
            @Value("${drizzlepal.content.storage.attachment-proxy-base-url:/api/contents}") String attachmentProxyBaseUrl,
            @Value("${drizzlepal.content.storage.access-key}") String accessKey,
            @Value("${drizzlepal.content.storage.secret-key}") String secretKey,
            @Value("${drizzlepal.content.storage.bucket}") String bucket,
            @Value("${drizzlepal.content.storage.presigned-expiry-seconds:3600}") int presignedExpirySeconds) {
        this.bucket = bucket;
        this.presignedExpirySeconds = presignedExpirySeconds;
        this.minioClient = MinioClient.builder().endpoint(endpoint).credentials(accessKey, secretKey).build();
        this.publicEndpointAuthorityFromEnv = extractAuthority(publicEndpoint);
        this.attachmentProxyBaseUrl = attachmentProxyBaseUrl == null ? "/api/contents"
                : attachmentProxyBaseUrl.endsWith("/") ? attachmentProxyBaseUrl.substring(0, attachmentProxyBaseUrl.length() - 1)
                        : attachmentProxyBaseUrl;
    }

    /**
     * 从完整 URL 中提取 authority（host:port）。
     */
    private static String extractAuthority(String url) {
        if (url == null || url.isEmpty()) {
            return null;
        }
        int schemeEnd = url.indexOf("://");
        String rest = schemeEnd >= 0 ? url.substring(schemeEnd + 3) : url;
        int pathStart = rest.indexOf('/');
        if (pathStart >= 0) {
            rest = rest.substring(0, pathStart);
        }
        return rest.isEmpty() ? null : rest;
    }

    /**
     * 替换 URL 中的 host:port。
     */
    private static String replaceUrlHost(String url, String newAuthority) {
        int schemeEnd = url.indexOf("://");
        if (schemeEnd < 0) {
            return url;
        }
        int pathStart = url.indexOf('/', schemeEnd + 3);
        if (pathStart < 0) {
            return url;
        }
        return url.substring(0, schemeEnd + 3) + newAuthority + url.substring(pathStart);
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
            String url = minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder().method(Method.GET)
                    .bucket(bucket).object(objectKey).expiry(presignedExpirySeconds, TimeUnit.SECONDS).build());
            // 替换预签名 URL 中的 host 为公开访问地址，避免生成 localhost:19000 导致前端无法访问
            if (publicEndpointAuthorityFromEnv != null) {
                url = replaceUrlHost(url, publicEndpointAuthorityFromEnv);
            }
            return url;
        } catch (Exception e) {
            throw new RuntimeException("生成对象存储预签名链接失败 objectKey=" + objectKey, e);
        }
    }

    @Override
    public InputStream getObject(String objectKey) {
        try {
            ensureBucketExists();
            return minioClient.getObject(
                    GetObjectArgs.builder().bucket(bucket).object(objectKey).build());
        } catch (Exception e) {
            throw new RuntimeException("读取对象存储对象失败 objectKey=" + objectKey, e);
        }
    }

    private void ensureBucketExists() throws Exception {
        boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
        if (!exists) {
            minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
        }
    }

    @Override
    public String buildAttachmentProxyUrl(String contentId, String attachmentId) {
        // 返回相对路径，前端浏览器基于当前页面域名自动补全协议/host/端口，不写死 IP:端口
        return attachmentProxyBaseUrl + "/" + contentId + "/attachments/" + attachmentId + "/raw";
    }
}
