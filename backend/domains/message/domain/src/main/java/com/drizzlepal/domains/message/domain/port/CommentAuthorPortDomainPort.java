package com.drizzlepal.domains.message.domain.port;

import com.drizzlepal.domains.common.domain.port.DomainPort;
import java.util.Collection;
import java.util.Map;

/**
 * 评论作者展示名端口：批量把用户 ID 解析为展示用户名。
 */
public interface CommentAuthorPortDomainPort extends DomainPort {

    /**
     * 批量解析用户展示名。
     *
     * @param userIds
     *        用户 ID 集合
     * @return 用户 ID 到用户名的映射（未命中的 ID 不出现在映射里）
     */
    Map<String, String> displayNames(Collection<String> userIds);

}
