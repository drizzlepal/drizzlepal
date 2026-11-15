package com.drizzlepal.domains.auth.infrastructure.port;

import java.io.InputStream;
import java.util.Locale;
import java.util.Set;

import com.drizzlepal.domains.auth.domain.port.AvatarStorageDomainPort;
import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;
import com.drizzlepal.domains.auth.infrastructure.exception.AvatarStorageInfraException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;

/** 头像对象存储端口 MinIO 实现：同一 MinIO 集群独立头像桶，键形如 {@code avatars/{userId}/avatar.png}。 */
@Component
public class MinioAvatarStorageInfraPort implements AvatarStorageDomainPort, InfrastructurePort {

    /** 允许的图片媒体类型。 */
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/jpeg", "image/png", "image/webp", "image/gif");

    /** 单个头像文件大小上限（2MB）。 */
    private static final long MAX_SIZE_BYTES = 2L * 1024 * 1024;

    /** MinIO 客户端。 */
    private final MinioClient minioClient;

    /** 头像桶名称。 */
    private final String bucket;

    /** 公开访问地址（生成 URL 的 host，缺省回退内部 endpoint）。 */
    private final String publicEndpoint;

    /**
     * 构造头像存储 MinIO 实现。
     *
     * @param endpoint       MinIO 服务地址
     * @param publicEndpoint 公开访问地址（可空回退 endpoint）
     * @param accessKey      访问密钥
     * @param secretKey      秘密密钥
     * @param bucket         头像桶名称
     */
    public MinioAvatarStorageInfraPort(@Value("${drizzlepal.auth.avatar.storage.endpoint:http://127.0.0.1:19000}") String endpoint,
            @Value("${drizzlepal.auth.avatar.storage.public-endpoint:}") String publicEndpoint,
            @Value("${drizzlepal.auth.avatar.storage.access-key:minioadmin}") String accessKey,
            @Value("${drizzlepal.auth.avatar.storage.secret-key:minioadmin}") String secretKey,
            @Value("${drizzlepal.auth.avatar.storage.bucket:drizzlepal-avatars}") String bucket) {
        this.minioClient = MinioClient.builder().endpoint(endpoint).credentials(accessKey, secretKey).build();
        this.bucket = bucket;
        this.publicEndpoint = publicEndpoint == null || publicEndpoint.isBlank() ? endpoint : publicEndpoint;
    }

    @Override
    public String upload(String userId, String fileName, String contentType, InputStream content, long size) {
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new AvatarStorageInfraException("头像仅支持 JPG/PNG/WEBP/GIF 图片", null);
        }
        if (size <= 0 || size > MAX_SIZE_BYTES) {
            throw new AvatarStorageInfraException("头像文件不能超过 2MB", null);
        }
        try {
            ensureBucket();
            String extension = resolveExtension(fileName, contentType);
            String objectKey = "avatars/" + userId + "/avatar" + extension;
            minioClient.putObject(PutObjectArgs.builder().bucket(bucket).object(objectKey)
                    .stream(content, size, -1).contentType(contentType).build());
            return publicEndpoint + "/" + bucket + "/" + objectKey;
        } catch (Exception e) {
            throw new AvatarStorageInfraException("上传头像失败", e);
        }
    }

    /** 桶不存在时创建（幂等）。 */
    private void ensureBucket() {
        try {
            if (!minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            }
        } catch (Exception e) {
            throw new AvatarStorageInfraException("初始化头像桶失败", e);
        }
    }

    /** 按原始文件名/媒体类型推导安全的对象扩展名。 */
    private static String resolveExtension(String fileName, String contentType) {
        if (fileName != null) {
            int dot = fileName.lastIndexOf('.');
            if (dot >= 0 && dot < fileName.length() - 1) {
                String ext = fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
                if (ext.matches("[a-z0-9]{2,5}")) {
                    return "." + ext;
                }
            }
        }
        String type = contentType.toLowerCase(Locale.ROOT);
        return switch (type) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> ".gif";
        };
    }

}
