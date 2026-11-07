package com.drizzlepal.domains.agentic.api.command;

import com.drizzlepal.domains.common.api.command.RpcApiCommand;

/**
 * 跨域对称解密命令：以 agentic 域统一密钥解密 {@link EncryptSecretRpcApiCommand} 产出的密文。
 */
public class DecryptSecretRpcApiCommand implements RpcApiCommand {

    private static final long serialVersionUID = 1L;

    /**
     * 待解密密文（Base64）
     */
    private final String ciphertext;

    /**
     * 构造解密命令。
     *
     * @param ciphertext
     *        待解密密文（Base64）
     */
    public DecryptSecretRpcApiCommand(String ciphertext) {
        this.ciphertext = ciphertext;
    }

    /**
     * 获取待解密密文。
     *
     * @return 密文（Base64）
     */
    public String getCiphertext() {
        return ciphertext;
    }

}
