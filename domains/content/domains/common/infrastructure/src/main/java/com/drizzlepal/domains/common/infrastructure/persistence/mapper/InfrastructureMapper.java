package com.drizzlepal.domains.common.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.drizzlepal.domains.common.infrastructure.component.InfrastructureComponent;

/**
 * 持久化 Mapper 契约（泛型化）。
 *
 * <p>
 * 收敛各业务域 Mapper 对 MyBatis-Plus {@link BaseMapper} 与基础设施组件标记
 * {@link InfrastructureComponent} 的双重继承：以单个泛型参数表达所映射的数据对象类型， 业务 Mapper 只需
 * {@code extends InfrastructureMapper<XxxDO>}，即可同时获得 {@link BaseMapper} 的 CRUD
 * 能力与基础设施组件身份。
 * </p>
 *
 * @param <D>
 *        数据对象类型
 */
public interface InfrastructureMapper<D> extends InfrastructureComponent, BaseMapper<D> { }
