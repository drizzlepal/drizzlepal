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
     * @return 归属地结果，未知时返回 {@link IpLocation#unknown()}
     */
    IpLocation resolve(String clientIp);

    /**
     * IP 归属地值（各分项可为 null 表示未知）。
     */
    record IpLocation(String country, String province, String city) {

        /** 构造未知归属地。 */
        public static IpLocation unknown() {
            return new IpLocation(null, null, null);
        }

        /** 是否解析出有效地域（任一分项非空即视为已知）。 */
        public boolean known() {
            return country != null || province != null || city != null;
        }
    }
}
