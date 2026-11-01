package com.drizzlepal.domains.content.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.concurrent.TimeUnit;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.drizzlepal.domains.content.domain.port.ObjectStoragePortDomainPort;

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
public class ObjectStorageInfraPort implements ObjectStoragePortDomainPort, InfrastructurePort {

    private final MinioClient minioClient;

    private final String bucket;

    private final int presignedExpirySeconds;

    private final DataSource dataSource;

    /** 公开访问 host 的环境变量默认值（生成预签名 URL 时替换内部 endpoint 的 host，避免 localhost 导致前端无法访问）。 */
    private final String publicEndpointAuthorityFromEnv;

    /**
     * 构造 ObjectStorageInfraPort。
     *
     * @param endpoint
     *        MinIO 服务地址（内部连接用）
     * @param publicEndpoint
     *        公开访问地址（生成预签名 URL 时的 host，如 http://127.0.0.1:19000 或 https://media.drizzlepal.space；
     *        若系统设置表中已配置 content.storage.public-endpoint，则以系统设置为优先）
     * @param accessKey
     *        访问密钥
     * @param secretKey
     *        密钥
     * @param bucket
     *        存储桶名称
     * @param presignedExpirySeconds
     *        预签名链接有效期（秒）
     * @param dataSource
     *        数据源，用于读取系统设置表中的公开访问地址
     */
    public ObjectStorageInfraPort(@Value("${drizzlepal.content.storage.endpoint}") String endpoint,
            @Value("${drizzlepal.content.storage.public-endpoint}") String publicEndpoint,
            @Value("${drizzlepal.content.storage.access-key}") String accessKey,
            @Value("${drizzlepal.content.storage.secret-key}") String secretKey,
            @Value("${drizzlepal.content.storage.bucket}") String bucket,
            @Value("${drizzlepal.content.storage.presigned-expiry-seconds:3600}") int presignedExpirySeconds,
            DataSource dataSource) {
        this.bucket = bucket;
        this.presignedExpirySeconds = presignedExpirySeconds;
        this.minioClient = MinioClient.builder().endpoint(endpoint).credentials(accessKey, secretKey).build();
        this.dataSource = dataSource;
        this.publicEndpointAuthorityFromEnv = extractAuthority(publicEndpoint);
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

    /**
     * 解析应使用的公开访问 host：优先使用系统设置表中的
     * {@code content.storage.public-endpoint}，若未配置则回退到环境变量
     * {@code MINIO_PUBLIC_ENDPOINT}（即 {@link #publicEndpointAuthorityFromEnv}）。
     */
    private String resolvePublicEndpointAuthority() {
        String sql = """
            SELECT sv.value FROM public.setting_value sv
            JOIN public.setting s ON sv.setting_id = s.id
            WHERE s.code = 'content.storage.public-endpoint'
              AND sv.scope_type = 'SYSTEM' AND sv.scope_id IS NULL
              AND sv.deleted = false AND s.deleted = false
            ORDER BY sv.updated_at DESC LIMIT 1
            """;
        try (Connection conn = dataSource.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                String value = rs.getString("value");
                if (value != null && !value.isEmpty()) {
                    return extractAuthority(value);
                }
            }
        } catch (SQLException e) {
            // 系统设置表未初始化或查询失败，忽略并回退到环境变量默认值
        }
        return publicEndpointAuthorityFromEnv;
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
            String authority = resolvePublicEndpointAuthority();
            if (authority != null) {
                url = replaceUrlHost(url, authority);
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
}
