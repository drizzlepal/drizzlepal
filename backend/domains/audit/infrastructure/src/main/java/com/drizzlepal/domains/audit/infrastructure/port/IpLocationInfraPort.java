package com.drizzlepal.domains.audit.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

/**
 * IP 归属地解析端口：按客户端 IP 解析国家/省/市，用于审计日志地域聚合。
 *
 * <p>
 * 解析失败（超时、限流、无外网、内网地址）返回 {@link IpLocation#unknown()}，不得阻塞审计采集链路。
 * </p>
 */
public interface IpLocationInfraPort extends InfrastructurePort {

    /**
     * 解析 IP 归属地（国家/省/市）。
     *
     * @param clientIp
     *        客户端 IP（IPv4/IPv6）
     * @return 归属地结果，未知时返回 {@link IpLocationResultInfraPort#unknown()}
     */
    IpLocationResultInfraPort resolve(String clientIp);
}
