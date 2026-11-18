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
 * 匿名访客主体过滤器：未携带访问令牌的请求以匿名访客主体
 * （{@link AnonymousPrincipal#USER_ID}，auth 域中不可登录的真实用户记录）参与鉴权。
 *
 * <p>
 * 目的是让「给匿名访客角色授予的资源码」对未登录访问者立即生效 —— 授予了就能用，
 * 没授予照常 403（{@code 无权访问资源: api.x.y}）。<b>不按请求方法区别对待</b>：
 * 能不能读/能不能写由 RBAC 的资源码决定，而不是由 GET/POST 决定，
 * 否则会再次出现「菜单能看见、点开工具却报当前用户不存在」这种割裂。
 * </p>
 *
 * <p>
 * 由此带来的约束：写接口必须自带资源码校验（内容域 {@code api.contents.*}、
 * 标签域 {@code api.admin.tags.*}、工具域 {@code api.admin.tools.*} 等）。
 * 没有资源码校验的写接口在匿名主体下等同于对全网开放，新增写接口时必须补码。
 * </p>
 *
 * <p>
 * 带了令牌但解析失败（过期/伪造）时不注入匿名主体，仍按未认证处理，
 * 避免旧令牌被静默降级成访客身份。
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
     * 判断是否应以匿名访客主体绑定上下文：请求完全没有 Authorization 头。
     *
     * @param request Servlet 请求
     * @return 需要绑定匿名主体时返回 true
     */
    private boolean shouldBindAnonymous(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        return authorization == null || authorization.isBlank();
    }

}
