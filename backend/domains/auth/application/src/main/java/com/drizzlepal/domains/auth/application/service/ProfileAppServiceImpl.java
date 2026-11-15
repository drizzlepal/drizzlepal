package com.drizzlepal.domains.auth.application.service;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.drizzlepal.domains.auth.application.dto.ProfileAppDto;
import com.drizzlepal.domains.auth.application.dto.SessionAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateProfileAppDto;
import com.drizzlepal.domains.auth.application.exception.EntityNotFoundAppException;
import com.drizzlepal.domains.auth.application.exception.InvalidOperationAppException;
import com.drizzlepal.domains.auth.domain.model.aggregate.SessionDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.aggregate.UserDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.port.AvatarStorageDomainPort;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoderDomainPort;
import com.drizzlepal.domains.auth.domain.repository.SessionRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.UserRepositoryDomainRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;

/** 个人中心应用服务实现：资料自助维护 + 密码修改 + 会话管理 + 头像上传。 */
public class ProfileAppServiceImpl implements ProfileAppService {

    /** DTO 时间字段格式（ISO-8601，前端直接解析渲染）。 */
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    /** 用户仓储。 */
    private final UserRepositoryDomainRepository userRepository;

    /** 会话仓储（单体 Redis / 测试 DB 两种实现由装配决定）。 */
    private final SessionRepositoryDomainRepository sessionRepository;

    /** 密码编码器。 */
    private final PasswordEncoderDomainPort passwordEncoder;

    /** 头像存储端口。 */
    private final AvatarStorageDomainPort avatarStorage;

    /** 领域日志。 */
    private final DomainLogger domainLogger;

    /**
     * 构造个人中心应用服务。
     *
     * @param userRepository    用户仓储
     * @param sessionRepository 会话仓储
     * @param passwordEncoder   密码编码器
     * @param avatarStorage     头像存储端口
     * @param domainLogger      领域日志
     */
    public ProfileAppServiceImpl(UserRepositoryDomainRepository userRepository,
            SessionRepositoryDomainRepository sessionRepository, PasswordEncoderDomainPort passwordEncoder,
            AvatarStorageDomainPort avatarStorage, DomainLogger domainLogger) {
        this.userRepository = userRepository;
        this.sessionRepository = sessionRepository;
        this.passwordEncoder = passwordEncoder;
        this.avatarStorage = avatarStorage;
        this.domainLogger = domainLogger;
    }

    @Override
    public ProfileAppDto getProfile(String userId) {
        return toResult(loadUser(userId));
    }

    @Override
    public ProfileAppDto updateProfile(String userId, UpdateProfileAppDto command) {
        long start = System.currentTimeMillis();
        UserDomainAggregate user = loadUser(userId);
        user.updateProfile(command.getNickname(), command.getEmail(), command.getMobile(), command.getBio());
        userRepository.save(user);
        domainLogger.trace(start, "更新个人资料", Map.of("userId", userId));
        return toResult(user);
    }

    @Override
    public void changePassword(String userId, String currentSessionId, String oldPassword, String newPassword) {
        long start = System.currentTimeMillis();
        UserDomainAggregate user = loadUser(userId);
        // 旧密码不正确时聚合抛 InvalidPasswordExceptionDomainException（全局处理器映射 400）
        user.changePassword(oldPassword, newPassword, passwordEncoder);
        userRepository.save(user);
        // 吊销除当前会话外的所有活跃会话：改密后其他设备强制重新登录
        sessionRepository.findActiveByUserId(new UserIdDomainValueObj(userId)).stream()
                .filter(session -> !Objects.equals(session.getId().getValue(), currentSessionId))
                .forEach(session -> sessionRepository.revokeById(session.getId()));
        domainLogger.info("修改密码 userId={} 其他会话已吊销", userId);
        domainLogger.trace(start, "修改密码并吊销其他会话", Map.of("userId", userId));
    }

    @Override
    public List<SessionAppDto> listSessions(String userId, String currentSessionId) {
        return sessionRepository.findActiveByUserId(new UserIdDomainValueObj(userId)).stream()
                .map(session -> toSessionResult(session, currentSessionId))
                .sorted((a, b) -> nullsLast(b.getLastAccessAt()).compareTo(nullsLast(a.getLastAccessAt())))
                .toList();
    }

    @Override
    public void revokeSession(String userId, String currentSessionId, String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            throw new InvalidOperationAppException("会话 ID 不能为空");
        }
        if (Objects.equals(sessionId, currentSessionId)) {
            throw new InvalidOperationAppException("不能吊销当前登录会话，请使用退出登录");
        }
        SessionDomainAggregate session = sessionRepository.findById(new SessionIdDomainValueObj(sessionId))
                .orElseThrow(() -> new EntityNotFoundAppException("会话不存在"));
        if (!Objects.equals(session.getUserId().getValue(), userId)) {
            throw new InvalidOperationAppException("无权吊销他人会话");
        }
        sessionRepository.revokeById(new SessionIdDomainValueObj(sessionId));
        domainLogger.info("吊销会话 userId={} revokedSessionId={}", userId, sessionId);
    }

    @Override
    public ProfileAppDto updateAvatar(String userId, String fileName, String contentType, InputStream content,
            long size) {
        long start = System.currentTimeMillis();
        UserDomainAggregate user = loadUser(userId);
        String avatarUrl = avatarStorage.upload(userId, fileName, contentType, content, size);
        user.changeAvatar(avatarUrl);
        userRepository.save(user);
        domainLogger.trace(start, "更新头像", Map.of("userId", userId, "avatarUrl", avatarUrl));
        return toResult(user);
    }

    /** 加载用户聚合，缺失时抛应用异常。 */
    private UserDomainAggregate loadUser(String userId) {
        return userRepository.findById(new UserIdDomainValueObj(userId))
                .orElseThrow(() -> new EntityNotFoundAppException("用户不存在"));
    }

    /** 聚合转资料 DTO。 */
    private static ProfileAppDto toResult(UserDomainAggregate user) {
        return new ProfileAppDto(user.getId().getValue(), user.getUsername(), user.getNickname(), user.getEmail(),
                user.getMobile(), user.getAvatarUrl(), user.getBio(), user.getCreatedAt());
    }

    /** 会话聚合转 DTO（ISO 时间串便于前端直接渲染）。 */
    private static SessionAppDto toSessionResult(SessionDomainAggregate session, String currentSessionId) {
        String sessionId = session.getId().getValue();
        return new SessionAppDto(sessionId, session.getDeviceType(), session.getDeviceId(), session.getClientIp(),
                session.getUserAgent(), Objects.equals(sessionId, currentSessionId), format(session.getIssuedAt()),
                format(session.getLastAccessAt()), format(session.getExpiresAt()));
    }

    /** null 排后的比较串。 */
    private static String nullsLast(String value) {
        return value == null ? "" : value;
    }

    /** 时间格式化（null 安全）。 */
    private static String format(LocalDateTime time) {
        return time == null ? null : TIME_FORMATTER.format(time);
    }

}
