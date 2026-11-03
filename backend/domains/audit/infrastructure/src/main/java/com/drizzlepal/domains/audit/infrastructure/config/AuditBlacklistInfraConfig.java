package com.drizzlepal.domains.audit.infrastructure.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 操作审计黑名单：对高频轮询/探针类管理端接口（如站长大屏取数）做静默丢弃或限流记录，
 * 避免前端自动刷新产生大量无意义的操作审计日志。
 *
 * <p>
 * 配置项 {@code drizzlepal.audit.blacklist-paths} 为逗号分隔的路径列表，每项形如
 * {@code /api/admin/logs/stats=drop} 或 {@code /api/admin/logs/stats/region=rateLimit:60000}：
 * {@code drop} 表示完全不记录；{@code rateLimit:<间隔ms>} 表示该间隔内只记录一次。
 * 默认关闭站长大屏取数接口（{@code /api/admin/logs/stats}、{@code /api/admin/logs/stats/region}、
 * {@code /api/admin/logs/operations}）的审计记录。
 */
@Component
public class AuditBlacklistInfraConfig implements InfrastructureConfig {

    private static final String DEFAULT_PATHS = "/api/admin/logs/stats=drop,"
            + "/api/admin/logs/stats/region=drop,/api/admin/logs/operations=drop,"
            + "/api/admin/logs/runtime=drop";

    private final boolean enabled;
    private final long defaultIntervalMs;
    private final Map<String, AuditBlacklistEntryInfraConfig> entries = new ConcurrentHashMap<>();
    private final Map<String, Long> lastRecordTime = new ConcurrentHashMap<>();

    /**
     * 构造审计黑名单配置。
     *
     * @param enabled
     *        黑名单总开关（drizzlepal.audit.blacklist-enabled）
     * @param paths
     *        黑名单路径规则（drizzlepal.audit.blacklist-paths）
     * @param defaultIntervalMs
     *        默认限流间隔毫秒（drizzlepal.audit.blacklist-rate-limit-interval-ms）
     */
    public AuditBlacklistInfraConfig(
            @Value("${drizzlepal.audit.blacklist-enabled:true}") boolean enabled,
            @Value("${drizzlepal.audit.blacklist-paths:" + DEFAULT_PATHS + "}") String paths,
            @Value("${drizzlepal.audit.blacklist-rate-limit-interval-ms:60000}") long defaultIntervalMs) {
        this.enabled = enabled;
        this.defaultIntervalMs = defaultIntervalMs;
        if (paths != null && !paths.isBlank()) {
            for (String item : paths.split(",")) {
                String trimmed = item.trim();
                if (trimmed.isBlank()) {
                    continue;
                }
                String[] kv = trimmed.split("=", 2);
                String path = kv[0].trim();
                boolean prefix = path.endsWith("*");
                String matchPath = prefix ? path.substring(0, path.length() - 1) : path;
                AuditBlacklistModeInfraConfig mode = AuditBlacklistModeInfraConfig.DROP;
                long interval = defaultIntervalMs;
                if (kv.length > 1) {
                    String spec = kv[1].trim();
                    if (spec.startsWith("rateLimit")) {
                        mode = AuditBlacklistModeInfraConfig.RATE_LIMIT;
                        String[] parts = spec.split(":", 2);
                        if (parts.length > 1) {
                            try {
                                interval = Long.parseLong(parts[1].trim());
                            } catch (NumberFormatException ignored) {
                                // 保留默认间隔
                            }
                        }
                    } else if ("drop".equalsIgnoreCase(spec)) {
                        mode = AuditBlacklistModeInfraConfig.DROP;
                    }
                }
                entries.put(matchPath, new AuditBlacklistEntryInfraConfig(prefix, mode, interval));
            }
        }
    }

    /**
     * 该请求路径是否应当记录操作审计。未启用、路径为空或未命中黑名单时返回 {@code true}；
     * 命中 {@code drop} 返回 {@code false}；命中 {@code rateLimit} 在间隔内返回 {@code false}。
     *
     * @param path 请求路径（如 {@code /api/admin/logs/stats}），允许 {@code null}
     */
    public boolean shouldRecord(String path) {
        if (!enabled || path == null || path.isBlank()) {
            return true;
        }
        AuditBlacklistEntryInfraConfig entry = entries.get(path);
        if (entry == null) {
            for (Map.Entry<String, AuditBlacklistEntryInfraConfig> e : entries.entrySet()) {
                String key = e.getKey();
                if (key != null && path.startsWith(key)) {
                    entry = e.getValue();
                    break;
                }
            }
        }
        if (entry == null) {
            return true;
        }
        if (entry.mode() == AuditBlacklistModeInfraConfig.DROP) {
            return false;
        }
        // rateLimit：间隔内只记录一次
        long now = System.currentTimeMillis();
        Long last = lastRecordTime.get(path);
        if (last != null && now - last < entry.intervalMs()) {
            return false;
        }
        lastRecordTime.put(path, now);
        return true;
    }
}
