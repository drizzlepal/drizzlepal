package com.drizzlepal.domains.tag.infrastructure.config;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;
import com.drizzlepal.domains.tag.application.service.TagAppService;

/**
 * 标签使用次数重算调度器。
 *
 * <p>
 * {@code tag.usage_count} 是冗余列，写入路径分散在 auth/content/schedule/tool 四个引用域，
 * 各域绑定或解绑标签时并不会回写该列，因此每日按引用域聚合一次，保证展示的「使用次数」不漂移。
 * 重算走 {@link com.drizzlepal.domains.tag.application.port.TagReferenceAppPort}，
 * 由各引用域的 Dubbo 门面提供计数，不做跨域直连查表。
 * </p>
 */
@Component
public class TagUsageRecalcSchedulerInfraConfig implements InfrastructureConfig {

    /**
     * 标签管理应用服务。
     */
    private final TagAppService tagAppService;

    /**
     * 构造标签使用次数重算调度器。
     *
     * @param tagAppService
     *        标签管理应用服务
     */
    public TagUsageRecalcSchedulerInfraConfig(TagAppService tagAppService) {
        this.tagAppService = tagAppService;
    }

    /**
     * 每日重算标签使用次数（默认 03:40，排在审计日志清理之后，可用
     * {@code drizzlepal.tag.usage-recalc-cron} 覆盖）。
     */
    @Scheduled(cron = "${drizzlepal.tag.usage-recalc-cron:0 40 3 * * *}")
    public void recalcUsageCounts() {
        try {
            int corrected = tagAppService.recalcUsageCounts(null);
            if (corrected > 0) {
                LogUtils.audit("标签使用次数重算完成 corrected={}", corrected);
            } else {
                LogUtils.debug("标签使用次数重算完成，无差异");
            }
        } catch (RuntimeException exception) {
            LogUtils.error(exception, "标签使用次数重算失败");
        }
    }

}
