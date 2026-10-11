package com.drizzlepal.domains.auth.api.service;

import com.drizzlepal.domains.auth.api.result.ApiAuthTagReferenceCountResult;
import com.drizzlepal.domains.common.api.service.ApiService;

/**
 * auth 域标签引用反查/重映射门面：供标签域在删除/合并标签前查询并重定向 auth 域引用。
 *
 * <p>
 * 实现须幂等：{@code countTagReferences} 重复调用返回同值；{@code remapTagReferences} 重复调用等价一次。
 * </p>
 */
public interface AuthTagReferenceApiService extends ApiService {

    /**
     * 统计 auth 域对某标签的引用总数（资源标签 + 组织标签 + 数据权限策略）。
     *
     * @param tagId
     *        标签标识
     * @return auth 域引用计数结果
     */
    ApiAuthTagReferenceCountResult countTagReferences(String tagId);

    /**
     * 把 auth 域对 {@code fromTagId} 的全部引用重映射到 {@code toTagId}。
     *
     * @param fromTagId
     *        源标签标识（被合并方）
     * @param toTagId
     *        目标标签标识（存留方）
     * @return 被重映射的引用行数
     */
    long remapTagReferences(String fromTagId, String toTagId);

}
