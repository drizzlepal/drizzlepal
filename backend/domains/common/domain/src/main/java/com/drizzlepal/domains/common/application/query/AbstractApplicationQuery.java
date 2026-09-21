package com.drizzlepal.domains.common.application.query;

/**
 * 应用查询抽象基类：实现 {@link ApplicationQuery} 特征，供各业务域应用查询继承。
 *
 * @param <T>
 *        查询结果类型
 */
public abstract class AbstractApplicationQuery<T> implements ApplicationQuery<T> { }