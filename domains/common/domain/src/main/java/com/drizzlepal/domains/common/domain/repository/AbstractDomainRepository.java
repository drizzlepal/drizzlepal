package com.drizzlepal.domains.common.domain.repository;

/**
 * 领域仓储抽象基类。
 *
 * @param <T>
 *        聚合或实体类型
 * @param <ID>
 *        标识类型
 */
public abstract class AbstractDomainRepository<T, ID> implements DomainRepository<T, ID> { }
