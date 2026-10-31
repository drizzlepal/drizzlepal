package com.drizzlepal.domains.common.api.command;

import java.io.Serializable;

/**
 * API 命令特征：定义对外 API 命令（入参）的特征。命令多为不可变记录，故以接口形式供其实现。 继承 {@link Serializable}
 * 以声明所有 API 命令均满足 Dubbo RPC 序列化要求。
 */
public interface RpcApiCommand extends Serializable { }
