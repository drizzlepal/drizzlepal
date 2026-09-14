package com.drizzlepal.domains.common.infrastructure.assembler;

/**
 * 基础设施装配器特征接口。
 *
 * <p>
 * 收敛各业务域在 infrastructure 层将领域对象/数据对象与外部传输对象互转的装配器契约。 装配器以静态方法或 Spring
 * 组件形式存在，仅表达"转换"这一基础设施职责，不含业务规则。
 * </p>
 */
public interface InfrastructureAssembler { }
