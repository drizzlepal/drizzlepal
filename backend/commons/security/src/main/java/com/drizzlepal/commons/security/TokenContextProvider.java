package com.drizzlepal.commons.security;

import java.util.Optional;

/**
 * 当前访问令牌上下文提供器：从请求或 RPC 上下文懒加载访问令牌并解析其载荷， 结果缓存在
 * {@link TokenContext}，同一线程内多次访问只解析一次。
 */
public class TokenContextProvider {

    /**
     * 当前访问令牌提供器，用于从请求或 RPC 上下文获取令牌字符串。
     */
    private final CurrentAccessTokenProvider currentAccessTokenProvider;

    /**
     * 访问令牌编解码器，用于解析令牌字符串为载荷。
     */
    private final TokenCodec tokenCodec;

    /**
     * 构造当前访问令牌上下文提供器。
     *
     * @param currentAccessTokenProvider 当前访问令牌提供器
     * @param tokenCodec                 访问令牌编解码器
     */
    public TokenContextProvider(CurrentAccessTokenProvider currentAccessTokenProvider, TokenCodec tokenCodec) {
        this.currentAccessTokenProvider = currentAccessTokenProvider;
        this.tokenCodec = tokenCodec;
    }

    /**
     * 获取当前访问令牌载荷，优先从线程缓存读取，否则从请求/RPC 上下文懒加载并解析。
     *
     * @return 访问令牌载荷；若上下文中无令牌或解析失败则返回空
     */
    public Optional<AccessToken> get() {
        AccessToken cached = TokenContext.get();
        if (cached != null) {
            return Optional.of(cached);
        }
        String accessToken = currentAccessTokenProvider.getAccessToken();
        if (accessToken == null) {
            return Optional.empty();
        }
        try {
            AccessToken token = tokenCodec.decode(accessToken);
            TokenContext.put(token);
            return Optional.of(token);
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /**
     * 获取当前访问令牌载荷中的用户 ID。
     *
     * @return 用户 ID；若无令牌或解析失败则返回空
     */
    public Optional<String> getUserId() {
        return get().map(AccessToken::getUserId);
    }

}
