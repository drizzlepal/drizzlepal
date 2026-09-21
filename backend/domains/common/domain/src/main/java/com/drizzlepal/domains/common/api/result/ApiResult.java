package com.drizzlepal.domains.common.api.result;

import java.io.Serializable;

/**
 * API 结果特征：定义对外 API 结果（出参）的特征。结果多为不可变记录，故以接口形式供其实现。 继承 {@link Serializable}
 * 以声明所有 API 结果均满足 Dubbo RPC 序列化要求。
 */
public interface ApiResult extends Serializable { }
