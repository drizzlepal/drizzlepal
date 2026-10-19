package com.drizzlepal.domains.common.api.command;

import java.io.Serializable;

/**
 * API 命令抽象基类：供各业务域 API 命令继承。实现 {@link Serializable} 以统一满足 Dubbo RPC 传输要求。
 */
public abstract class AbstractApiCommand implements Serializable { }
