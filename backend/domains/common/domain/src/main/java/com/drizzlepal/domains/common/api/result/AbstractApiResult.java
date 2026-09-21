package com.drizzlepal.domains.common.api.result;

import java.io.Serializable;

/**
 * API 结果抽象基类：供各业务域 API 结果继承。实现 {@link Serializable} 以统一满足 Dubbo RPC 传输要求。
 */
public abstract class AbstractApiResult implements Serializable { }
