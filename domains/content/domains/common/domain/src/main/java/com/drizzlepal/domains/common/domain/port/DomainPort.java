package com.drizzlepal.domains.common.domain.port;

/**
 * 领域端口特征接口（六边形架构的端口契约）。
 *
 * <p>
 * 所有领域端口（如标识符生成、密码编码、跨域查询端口、日志端口）都应继承本接口，
 * 表达其作为领域对外部能力（基础设施或其他域）的抽象依赖。{@link DomainLogger} 作为领域日志端口，已继承本接口。
 * </p>
 */
public interface DomainPort { }
