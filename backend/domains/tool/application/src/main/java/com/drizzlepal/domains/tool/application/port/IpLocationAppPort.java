package com.drizzlepal.domains.tool.application.port;

import com.drizzlepal.domains.common.application.port.ApplicationPort;
import com.drizzlepal.commons.geoip.GeoIpResult;

/**
 * IP 归属地解析应用端口：供其他领域（如 audit）调用，底层复用 commons/geoip 离线库。
 *
 * <p>该端口不依赖工具执行器框架，直接提供纯函数式的 IP 解析能力，便于跨领域复用。</p>
 */
public interface IpLocationAppPort extends ApplicationPort {

    /**
     * 解析 IP 归属地（离线，零公网依赖）。
     *
     * @param clientIp 客户端 IP（IPv4/IPv6）
     * @return 归属地结果，未知时返回 {@link GeoIpResult#unknown()}
     */
    GeoIpResult resolve(String clientIp);

    /**
     * 解析 IP 归属地（离线），带开关控制。
     *
     * @param clientIp 客户端 IP
     * @param enabled  是否启用解析（false 时直接返回 unknown）
     * @return 归属地结果
     */
    GeoIpResult resolve(String clientIp, boolean enabled);
}