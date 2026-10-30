package com.drizzlepal.domains.auth.domain.port;

import com.drizzlepal.domains.common.domain.port.DomainPort;

/**
 * 权限缓存端口：权限模型（用户角色/角色权限/权限资源/资源/数据权限策略）变更后，
 * 由应用层调用使权限缓存失效，保证授权判定读到最新数据。
 */
public interface PermissionCachePortDomainPort extends DomainPort {

    /**
     * 失效单个用户的权限缓存（角色集/权限集/资源集）。
     *
     * @param userId
     *        用户标识
     */
    void evictUser(String userId);

    /**
     * 失效全部权限缓存（含数据权限解析结果；权限模型全局变更时使用）。
     */
    void evictAll();

}
