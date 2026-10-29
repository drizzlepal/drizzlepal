package com.drizzlepal.domains.tag.application.port;

import com.drizzlepal.domains.common.application.port.ApplicationPort;

/**
 * 标签跨域引用端口：聚合统计/重映射各引用域（auth/content/schedule）对标签的引用。
 *
 * <p>
 * 删除前引用检查与合并重定向都依赖该端口。实现须幂等：{@link #count} 重复调用返回同值，
 * {@link #remap} 重复调用等价一次。
 * </p>
 */
public interface TagReferenceAppPort extends ApplicationPort {

    /**
     * 统计指定标签在全部引用域的引用总数。
     *
     * @param tagId
     *        标签标识
     * @return 引用总数
     */
    long count(String tagId);

    /**
     * 把全部引用域对 {@code fromTagId} 的引用重映射到 {@code toTagId}（合并场景）。
     *
     * @param fromTagId
     *        源标签标识（被合并方）
     * @param toTagId
     *        目标标签标识（存留方）
     * @return 被重映射的引用行数
     */
    long remap(String fromTagId, String toTagId);

}
