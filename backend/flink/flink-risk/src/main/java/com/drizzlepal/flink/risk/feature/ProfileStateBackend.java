package com.drizzlepal.flink.risk.feature;

import com.drizzlepal.flink.risk.config.RiskEngineConfig;
import org.apache.flink.api.common.state.MapStateDescriptor;
import org.apache.flink.api.common.state.StateTtlConfig;
import org.apache.flink.api.common.state.ValueStateDescriptor;
import org.apache.flink.api.common.typeinfo.Types;

import java.io.Serializable;
import java.time.Duration;

/**
 * 画像状态后端：集中构建带 TTL 的用户 / 设备 / IP 画像状态描述符。
 *
 * <p>三类画像的存活时间来自 {@code flink.risk.state.ttl} 配置（用户 24h、设备 7 天、IP 3 天），
 * 统一采用 {@code OnCreateAndWrite + NeverReturnExpired + 增量清理} 的 TTL 策略：
 * 写入即续期、过期数据永不返回、堆内与 RocksDB 后端都能增量清理。
 */
public class ProfileStateBackend implements Serializable {

    /** 序列化版本号。 */
    private static final long serialVersionUID = 1L;

    /** 用户画像 TTL（毫秒）。 */
    private static final long DEFAULT_USER_TTL_MS = 86_400_000L;

    /** 设备画像 TTL（毫秒）。 */
    private static final long DEFAULT_DEVICE_TTL_MS = 604_800_000L;

    /** IP 画像 TTL（毫秒）。 */
    private static final long DEFAULT_IP_TTL_MS = 259_200_000L;

    /** 规则缓存 TTL（毫秒）。 */
    private static final long DEFAULT_RULE_CACHE_TTL_MS = 3_600_000L;

    /** TTL 增量清理的条目数上限。 */
    private static final int CLEANUP_BATCH_SIZE = 1000;

    /** 用户画像 TTL（毫秒）。 */
    private final long userProfileTtlMs;

    /** 设备画像 TTL（毫秒）。 */
    private final long deviceProfileTtlMs;

    /** IP 画像 TTL（毫秒）。 */
    private final long ipProfileTtlMs;

    /** 规则缓存 TTL（毫秒）。 */
    private final long ruleCacheTtlMs;

    /**
     * 构造画像状态后端。
     *
     * @param userProfileTtlMs   用户画像 TTL（毫秒）
     * @param deviceProfileTtlMs 设备画像 TTL（毫秒）
     * @param ipProfileTtlMs     IP 画像 TTL（毫秒）
     * @param ruleCacheTtlMs     规则缓存 TTL（毫秒）
     */
    public ProfileStateBackend(long userProfileTtlMs, long deviceProfileTtlMs,
                               long ipProfileTtlMs, long ruleCacheTtlMs) {
        this.userProfileTtlMs = positiveOr(userProfileTtlMs, DEFAULT_USER_TTL_MS);
        this.deviceProfileTtlMs = positiveOr(deviceProfileTtlMs, DEFAULT_DEVICE_TTL_MS);
        this.ipProfileTtlMs = positiveOr(ipProfileTtlMs, DEFAULT_IP_TTL_MS);
        this.ruleCacheTtlMs = positiveOr(ruleCacheTtlMs, DEFAULT_RULE_CACHE_TTL_MS);
    }

    /**
     * 从引擎配置构建画像状态后端；配置缺失时使用内置默认时长。
     *
     * @param config 风控引擎配置
     * @return 画像状态后端
     */
    public static ProfileStateBackend from(RiskEngineConfig config) {
        RiskEngineConfig.RiskConfig risk = config == null || config.getFlink() == null
                ? null : config.getFlink().getRisk();
        RiskEngineConfig.StateConfig state = risk == null ? null : risk.getState();
        RiskEngineConfig.TtlConfig ttl = state == null ? null : state.getTtl();
        if (ttl == null) {
            return new ProfileStateBackend(DEFAULT_USER_TTL_MS, DEFAULT_DEVICE_TTL_MS,
                    DEFAULT_IP_TTL_MS, DEFAULT_RULE_CACHE_TTL_MS);
        }
        return new ProfileStateBackend(ttl.getUserProfile(), ttl.getDeviceProfile(),
                ttl.getIpProfile(), ttl.getRuleCache());
    }

    /**
     * 用户画像 TTL 配置。
     *
     * @return 用户画像 TTL
     */
    public StateTtlConfig userProfileTtl() {
        return ttl(userProfileTtlMs);
    }

    /**
     * 设备画像 TTL 配置。
     *
     * @return 设备画像 TTL
     */
    public StateTtlConfig deviceProfileTtl() {
        return ttl(deviceProfileTtlMs);
    }

    /**
     * IP 画像 TTL 配置。
     *
     * @return IP 画像 TTL
     */
    public StateTtlConfig ipProfileTtl() {
        return ttl(ipProfileTtlMs);
    }

    /**
     * 规则缓存 TTL 配置（动态规则热加载场景使用）。
     *
     * @return 规则缓存 TTL
     */
    public StateTtlConfig ruleCacheTtl() {
        return ttl(ruleCacheTtlMs);
    }

    /**
     * 用户维度登录次数状态：分钟桶 → 次数。
     *
     * @return 带 TTL 的 MapState 描述符
     */
    public MapStateDescriptor<Long, Integer> loginCountDescriptor() {
        return bucketDescriptor("risk-user-login-count", userProfileTtl());
    }

    /**
     * 用户维度登录失败次数状态：分钟桶 → 次数。
     *
     * @return 带 TTL 的 MapState 描述符
     */
    public MapStateDescriptor<Long, Integer> loginFailCountDescriptor() {
        return bucketDescriptor("risk-user-login-fail-count", userProfileTtl());
    }

    /**
     * 用户维度登录成功次数状态：分钟桶 → 次数。
     *
     * @return 带 TTL 的 MapState 描述符
     */
    public MapStateDescriptor<Long, Integer> loginSuccessCountDescriptor() {
        return bucketDescriptor("risk-user-login-success-count", userProfileTtl());
    }

    /**
     * 用户最近一次事件时间状态。
     *
     * @return 带 TTL 的 ValueState 描述符
     */
    public ValueStateDescriptor<Long> lastSeenDescriptor() {
        ValueStateDescriptor<Long> descriptor = new ValueStateDescriptor<>("risk-user-last-seen", Types.LONG);
        descriptor.enableTimeToLive(userProfileTtl());
        return descriptor;
    }

    /**
     * IP 画像状态：IP → 最近出现时间（按 IP 画像 TTL 过期）。
     *
     * @return 带 TTL 的 MapState 描述符
     */
    public MapStateDescriptor<String, Long> ipProfileDescriptor() {
        MapStateDescriptor<String, Long> descriptor =
                new MapStateDescriptor<>("risk-ip-recent", Types.STRING, Types.LONG);
        descriptor.enableTimeToLive(ipProfileTtl());
        return descriptor;
    }

    /**
     * 设备画像状态：设备指纹 → 最近出现时间（按设备画像 TTL 过期）。
     *
     * @return 带 TTL 的 MapState 描述符
     */
    public MapStateDescriptor<String, Long> deviceProfileDescriptor() {
        MapStateDescriptor<String, Long> descriptor =
                new MapStateDescriptor<>("risk-device-recent", Types.STRING, Types.LONG);
        descriptor.enableTimeToLive(deviceProfileTtl());
        return descriptor;
    }

    /**
     * 获取用户画像状态 TTL（毫秒）。
     * @return userProfileTtlMs
     */
    public long getUserProfileTtlMs() {
        return userProfileTtlMs;
    }

    /**
     * 获取设备画像状态 TTL（毫秒）。
     * @return deviceProfileTtlMs
     */
    public long getDeviceProfileTtlMs() {
        return deviceProfileTtlMs;
    }

    /**
     * 获取 IP 画像状态 TTL（毫秒）。
     * @return ipProfileTtlMs
     */
    public long getIpProfileTtlMs() {
        return ipProfileTtlMs;
    }

    /**
     * 获取规则缓存状态 TTL（毫秒）。
     * @return ruleCacheTtlMs
     */
    public long getRuleCacheTtlMs() {
        return ruleCacheTtlMs;
    }

    /**
     * 构建分钟桶计数状态描述符。
     *
     * @param name 状态名称
     * @param ttl  状态 TTL 配置
     * @return 带 TTL 的 MapState 描述符
     */
    private static MapStateDescriptor<Long, Integer> bucketDescriptor(String name, StateTtlConfig ttl) {
        MapStateDescriptor<Long, Integer> descriptor =
                new MapStateDescriptor<>(name, Types.LONG, Types.INT);
        descriptor.enableTimeToLive(ttl);
        return descriptor;
    }

    /**
     * 构建统一 TTL 配置。
     *
     * @param ttlMs TTL（毫秒）
     * @return TTL 配置
     */
    private static StateTtlConfig ttl(long ttlMs) {
        return StateTtlConfig.newBuilder(Duration.ofMillis(ttlMs))
                .setUpdateType(StateTtlConfig.UpdateType.OnCreateAndWrite)
                .setStateVisibility(StateTtlConfig.StateVisibility.NeverReturnExpired)
                .cleanupIncrementally(CLEANUP_BATCH_SIZE, true)
                .build();
    }

    /**
     * 校验 TTL 合法性：非正数时回退到默认值。
     *
     * @param value        配置值
     * @param defaultValue 默认值
     * @return 合法的 TTL
     */
    private static long positiveOr(long value, long defaultValue) {
        return value > 0L ? value : defaultValue;
    }
}
