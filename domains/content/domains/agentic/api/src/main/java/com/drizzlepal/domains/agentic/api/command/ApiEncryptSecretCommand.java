package com.drizzlepal.domains.agentic.api.command;

import com.drizzlepal.domains.common.api.command.AbstractApiCommand;

/**
 * 跨域对称加密命令：以 agentic 域统一密钥加密明文（如各域需要落库的第三方凭据）。
 */
public class ApiEncryptSecretCommand extends AbstractApiCommand {

    private static final long serialVersionUID = 1L;

    private final String plaintext;

    /**
     * 构造加密命令。
     *
     * @param plaintext
     *        待加密明文
     */
    public ApiEncryptSecretCommand(String plaintext) {
        this.plaintext = plaintext;
    }

    /**
     * 获取待加密明文。
     *
     * @return 明文
     */
    public String getPlaintext() {
        return plaintext;
    }

}
