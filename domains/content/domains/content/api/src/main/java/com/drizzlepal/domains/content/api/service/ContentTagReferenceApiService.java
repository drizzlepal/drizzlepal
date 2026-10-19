package com.drizzlepal.domains.content.api.service;

import com.drizzlepal.domains.common.api.service.ApiService;

/**
 * content 域标签引用反查/重映射门面：供标签域在删除/合并标签前查询并重定向 content 域引用。
 *
 * <p>
 * 实现须幂等：{@code countTagReferences} 重复调用返回同值；{@code remapTagReferences} 重复调用等价一次。
 * </p>
 */
public interface ContentTagReferenceApiService extends ApiService {

    /**
     * 统计 content 域对某标签的引用数（{@code content_tag}）。
     *
     * @param tagId
     *        标签标识
     * @return 引用数
     */
    long countTagReferences(String tagId);

    /**
     * 把 content 域对 {@code fromTagId} 的全部引用重映射到 {@code toTagId}。
     *
     * @param fromTagId
     *        源标签标识（被合并方）
     * @param toTagId
     *        目标标签标识（存留方）
     * @return 被重映射的引用行数
     */
    long remapTagReferences(String fromTagId, String toTagId);

}
