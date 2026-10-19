package com.drizzlepal.domains.port.domain.model.enums;

/**
 * 端口类型：内部工具 / 外部集成。
 */
public enum PortType {
    /** 内部工具端口：编码转换、加密解密、密钥生成等本地计算能力。 */
    INTERNAL,

    /** 外部集成端口：HTTP 代理、爬虫、第三方 API 调用等需要网络调用的能力。 */
    EXTERNAL
}