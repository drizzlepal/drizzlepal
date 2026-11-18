package com.drizzlepal.domains.auth.application.port;

import com.drizzlepal.domains.common.application.port.ApplicationPort;

/**
 * 登录 IP 准入策略端口。
 *
 * <p>
 * 白名单内容完全来自配置数据（系统设置 / 用户设置），应用层把待判定的配置文本传进来，
 * 端口只负责解析与匹配，不持有任何启动期配置。
 * </p>
 */
public interface LoginIpPolicyAppPort extends ApplicationPort {

    /**
     * 判断客户端 IP 是否命中给定白名单。
     *
     * @param clientIp 客户端 IP（可为空）
     * @param spec     白名单配置（逗号分隔的 IP / CIDR / IPv4 区间）；空白表示不限制
     * @return 命中或未配置白名单时为 true
     */
    boolean isAllowed(String clientIp, String spec);

    /**
     * 判断给定白名单配置是否有效（非空白且至少解析出一条规则）。
     *
     * @param spec 白名单配置
     * @return 有效为 true
     */
    boolean isConfigured(String spec);

}
