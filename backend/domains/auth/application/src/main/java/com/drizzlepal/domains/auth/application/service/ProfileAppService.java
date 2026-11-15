package com.drizzlepal.domains.auth.application.service;

import java.io.InputStream;
import java.util.List;

import com.drizzlepal.domains.auth.application.dto.ProfileAppDto;
import com.drizzlepal.domains.auth.application.dto.SessionAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateProfileAppDto;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/** 个人中心应用服务：当前登录用户自助资料/安全/会话管理。 */
public interface ProfileAppService extends ApplicationService {

    /** 查询当前用户个人资料。 */
    ProfileAppDto getProfile(String userId);

    /** 更新个人资料（昵称/邮箱/手机号/简介）。 */
    ProfileAppDto updateProfile(String userId, UpdateProfileAppDto command);

    /**
     * 修改密码：校验旧密码，更新为新密码，并吊销除当前会话外的所有会话。
     *
     * @param userId           用户 ID
     * @param currentSessionId 当前登录会话 ID（保留，不吊销）
     * @param oldPassword      旧明文密码
     * @param newPassword      新明文密码
     */
    void changePassword(String userId, String currentSessionId, String oldPassword, String newPassword);

    /** 列出当前用户全部活跃会话（标记当前会话）。 */
    List<SessionAppDto> listSessions(String userId, String currentSessionId);

    /** 吊销指定会话（仅限本人会话，且不能吊销当前会话）。 */
    void revokeSession(String userId, String currentSessionId, String sessionId);

    /**
     * 上传头像并更新用户头像 URL。
     *
     * @param userId      用户 ID
     * @param fileName    原始文件名
     * @param contentType 媒体类型
     * @param content     头像二进制流
     * @param size        字节大小
     * @return 更新后的个人资料
     */
    ProfileAppDto updateAvatar(String userId, String fileName, String contentType, InputStream content, long size);

}
