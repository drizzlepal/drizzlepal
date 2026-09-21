package com.drizzlepal.domains.common.application.repository;

/**
 * 应用仓储抽象基类：实现 {@link ApplicationRepository} 特征，供各业务域应用仓储端口继承。
 *
 * @param <T>
 *        模型类型
 * @param <ID>
 *        标识类型
 */
public abstract class AbstractApplicationRepository<T, ID> implements ApplicationRepository<T, ID> { }
