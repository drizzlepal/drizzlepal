package com.drizzlepal.commons.security;

import java.util.Optional;

/**
 * 当前访问令牌上下文提供器：从请求或 RPC 上下文懒加载访问令牌并解析其载荷， 结果缓存在
 * {@link TokenContext}，同一线程内多次访问只解析一次。
 */
public class TokenContextProvider {

    private final CurrentAccessTokenProvider currentAccessTokenProvider;

    private final TokenCodec tokenCodec;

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

    public Optional<String> getUserId() {
        return get().map(AccessToken::getUserId);
    }

}
