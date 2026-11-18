package com.drizzlepal.domains.auth.infrastructure.port;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.drizzlepal.domains.auth.application.port.LoginIpPolicyAppPort;
import com.drizzlepal.domains.auth.domain.model.valueobject.LoginIpWhitelistDomainValueObj;
import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import org.springframework.stereotype.Component;

/**
 * 登录 IP 准入策略端口实现。
 *
 * <p>
 * 白名单文本来自系统设置（{@code auth.security.loginIpWhitelist}）或用户设置，
 * 形如 {@code 10.0.0.0/8, 192.168.1.10, 2001:db8::/32, 172.16.0.1-172.16.255.254}。
 * 解析结果按配置原文缓存：设置在用户管理页改动后，文本变化会自然命中新的缓存键，
 * 无需重启或显式失效。
 * </p>
 */
@Component
public class LoginIpWhitelistInfraPort implements LoginIpPolicyAppPort, InfrastructurePort {

    /** 白名单解析缓存：键为配置原文，值为解析后的值对象。 */
    private final Map<String, LoginIpWhitelistDomainValueObj> cache = new ConcurrentHashMap<>();

    @Override
    public boolean isAllowed(String clientIp, String spec) {
        return resolve(spec == null ? "" : spec).allows(clientIp);
    }

    @Override
    public boolean isConfigured(String spec) {
        return spec != null && !spec.isBlank() && !resolve(spec).isEmpty();
    }

    private LoginIpWhitelistDomainValueObj resolve(String spec) {
        return cache.computeIfAbsent(spec, LoginIpWhitelistDomainValueObj::parse);
    }

}
