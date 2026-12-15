package com.drizzlepal.commons.web.exception;

/**
 * 错误类型分类：标识异常所属的层次或业务品类，随统一错误响应返回给调用方。
 *
 * <p>
 * 类型值稳定，前端可据此做差异化提示；新增类型需同步评估前端处理逻辑。
 * </p>
 */
public enum ErrorType {

    /**
     * 领域规则校验失败：由 {@code DomainException} 及其子类表达。
     */
    DOMAIN,

    /**
     * 应用层用例执行失败：由 {@code ApplicationException} 及其子类表达。
     */
    APPLICATION,

    /**
     * 请求参数校验失败：绑定、约束校验或请求体解析失败。
     */
    VALIDATION,

    /**
     * 认证授权失败：令牌无效或权限不足。
     */
    AUTHORIZATION,

    /**
     * 资源不存在：业务资源或请求路径未命中。
     */
    NOT_FOUND,

    /**
     * 请求本身不合法：方法不支持、媒体类型不支持等。
     */
    REQUEST,

    /**
     * 服务端系统错误：未预期异常兜底。
     */
    SYSTEM,

    /**
     * 基础设施故障：数据库、缓存、外部服务调用失败。
     */
    INFRASTRUCTURE;

}
