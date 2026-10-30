package com.drizzlepal.domains.content.domain.port;

import com.drizzlepal.domains.common.domain.port.DomainPort;
import java.util.Collection;
import java.util.Map;

/**
 * 内容作者展示名端口：批量把用户 ID 解析为展示用户名（公开口径内容需要标注作者）。
 */
public interface ContentAuthorPortDomainPort extends DomainPort {

    /**
     * 批量解析用户展示名。
     *
     * @param userIds
     *        用户 ID 集合
     * @return 用户 ID 到用户名的映射（未命中的 ID 不出现在映射里）
     */
    Map<String, String> displayNames(Collection<String> userIds);

}
