package com.drizzlepal.domains.port.domain.port;

import java.util.Map;

import com.drizzlepal.domains.common.domain.port.DomainPort;
import com.drizzlepal.domains.port.domain.exception.PortExecutionExceptionDomainException;

/**
 * 端口 SPI 接口：统一的内部/外部能力调用契约。
 *
 * <p>
 * 所有端口实现需实现 {@link #execute(Map, Map)} 方法，入参为业务输入与配置，出参为执行结果。 配置来源于持久化的
 * {@code Port.configJson} 反序列化后的 Map。
 * </p>
 */
public interface PortDomainPort extends DomainPort {

    /**
     * 执行端口能力。
     *
     * @param input
     *        业务输入参数，键值对形式
     * @param config
     *        端口配置参数，来源于持久化 configJson
     * @return 执行结果，键值对形式（约定包含 success、data/error 等字段）
     * @throws PortExecutionExceptionDomainException
     *         执行失败时抛出，包含错误码与详情
     */
    Map<String, Object> execute(Map<String, Object> input, Map<String, Object> config)
            throws PortExecutionExceptionDomainException;

    /**
     * 端口分类，用于注册表分组与前端筛选。
     */
    com.drizzlepal.domains.port.domain.model.enums.PortCategoryDomainEnum getCategory();

    /**
     * 端口类型（内部/外部）。
     */
    com.drizzlepal.domains.port.domain.model.enums.PortTypeDomainEnum getType();

    /**
     * 端口唯一代码，建议格式：{category}.{name}，如 crypto.aes。
     */
    String getCode();

    /**
     * 端口显示名称。
     */
    String getName();

    /**
     * 端口描述。
     */
    String getDescription();

    /**
     * 配置 JSON Schema，供前端表单渲染与校验使用。
     */
    String getConfigSchema();
}