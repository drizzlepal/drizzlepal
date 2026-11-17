package com.drizzlepal.commons.web;

import java.io.IOException;
import java.time.LocalDateTime;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;

import com.drizzlepal.commons.security.AccessToken;
import com.drizzlepal.commons.security.AnonymousPrincipal;
import com.drizzlepal.commons.security.TokenContext;

/**
 * 匿名访客主体过滤器：未携带访问令牌的「只读请求」以匿名访客主体
 * （{@link AnonymousPrincipal#USER_ID}，auth 域中不可登录的真实用户记录）参与鉴权。
 *
 * <p>
 * 目的是让「给匿名访客角色授予的资源码」对未登录访问者立即生效 —— 授予了就能读，
 * 没授予照常 403（{@code 无权访问资源: api.x.y}），不需要在代码里逐个接口放行。
 * </p>
 *
 * <p>
 * <b>只对安全方法（GET/HEAD/OPTIONS）生效</b>：写接口目前并非都做了资源码校验
 * （例如内容创建只校验属主关系），若把匿名主体注入写请求，等于把写入口对全网开放。
 * 游客要写仍必须登录。
 * </p>
 *
 * <p>
 * 令牌载荷是线程级缓存，由最外层 {@link TraceIdFilter} 在请求结束时统一清理，
 * 本过滤器只负责在链内注入，不重复清理。
 * </p>
 */
public class AnonymousPrincipalFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (request instanceof HttpServletRequest httpRequest && shouldBindAnonymous(httpRequest)) {
            LocalDateTime now = LocalDateTime.now();
            TokenContext.put(new AccessToken(AnonymousPrincipal.USER_ID, "", AnonymousPrincipal.USERNAME, now,
                    now.plusHours(1)));
        }
        chain.doFilter(request, response);
    }

    /**
     * 判断是否应以匿名访客主体绑定上下文：请求没有 Authorization 头，且是只读方法。
     *
     * @param request Servlet 请求
     * @return 需要绑定匿名主体时返回 true
     */
    private boolean shouldBindAnonymous(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization != null && !authorization.isBlank()) {
            return false;
        }
        String method = request.getMethod();
        return "GET".equalsIgnoreCase(method) || "HEAD".equalsIgnoreCase(method) || "OPTIONS".equalsIgnoreCase(method);
    }

}
