package com.drizzlepal.domains.auth.domain.port;

import java.io.InputStream;

import com.drizzlepal.domains.common.domain.port.DomainPort;

/** 头像对象存储端口：上传头像文件并返回可公开访问的 URL。 */
public interface AvatarStorageDomainPort extends DomainPort {

    /**
     * 上传头像对象。
     *
     * @param userId      用户 ID（作为对象键前缀，覆盖旧头像）
     * @param fileName    原始文件名（仅用于推导扩展名）
     * @param contentType 请求方声明的媒体类型（需为图片）
     * @param content     头像二进制流（调用方负责关闭）
     * @param size        字节大小
     * @return 可访问的头像 URL
     */
    String upload(String userId, String fileName, String contentType, InputStream content, long size);

}
