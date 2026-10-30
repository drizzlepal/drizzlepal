package com.drizzlepal.domains.tag.domain.port;

import com.drizzlepal.domains.common.domain.port.DomainPort;

/**
 * 标签缓存端口：标签/标签类别变更后由应用层调用使读缓存失效（标签树、类别树、标签单项）。
 */
public interface TagCachePortDomainPort extends DomainPort {

    /**
     * 失效全部标签读缓存（两棵树与标签单项；标签数据变更影响全量树结构）。
     */
    void evictAll();

}
