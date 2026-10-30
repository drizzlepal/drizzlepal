package com.drizzlepal.domains.port.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

/**
 * 端口分类：按功能领域划分。
 */
public enum PortCategoryDomainEnum implements DomainEnum {
    /** 密码学端口：对称加密、非对称加密、签名验签、密钥生成。 */
    CRYPTO,

    /** 编码转换端口：Base64、Hex、URL Encoding 等。 */
    ENCODING,

    /** HTTP 代理端口：出站 HTTP 调用、认证、重试、转换。 */
    HTTP,

    /** 爬虫端口：网页抓取、选择器解析、速率限制。 */
    CRAWLER
}
