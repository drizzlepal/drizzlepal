package com.drizzlepal.domains.agentic.api.result;

import com.drizzlepal.domains.common.api.result.AbstractApiResult;

/**
 * 跨域加解密结果：加密时承载密文（Base64），解密时承载明文。
 */
public class ApiCryptoResult extends AbstractApiResult {

    private static final long serialVersionUID = 1L;

    private final String value;

    /**
     * 构造加解密结果。
     *
     * @param value
     *        加密结果为密文（Base64），解密结果为明文
     */
    public ApiCryptoResult(String value) {
        this.value = value;
    }

    /**
     * 获取结果值。
     *
     * @return 结果值
     */
    public String getValue() {
        return value;
    }

}
