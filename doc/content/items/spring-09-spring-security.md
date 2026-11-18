# Spring Security：从过滤器链到 OAuth2 与 JWT 的完整认证授权链路

> 标签：Spring、Spring Security、过滤器链、AuthenticationManager、OAuth2、JWT

Spring Security 的核心是一条过滤器链。请求进来，按顺序经过十几个过滤器，每个过滤器只做一件事：建立安全上下文、认证、授权、CSRF、CORS、会话、Remember Me、OAuth2 令牌解析。下面顺着链往下走：先看 `SecurityFilterChain` 怎么装配、顺序为什么不能乱，再看 `AuthenticationManager` 与 `ProviderManager` 怎么分发认证、`UserDetailsService` 和 `PasswordEncoder` 各管哪一半，然后是授权决策、方法安全的 `@PreAuthorize/@Secured`、CSRF 与 CORS、OAuth2 的客户端与资源服务器两端、JWT 解析与刷新、会话管理和 Remember Me。文中的类名都能在 `org.springframework.security` 包里找到，代码按 Boot 3 的写法给出。

---

## 一、SecurityFilterChain：过滤器链的装配与顺序

Spring Boot 3.x 用 `SecurityFilterChain` Bean 替掉了 `WebSecurityConfigurerAdapter`，一个 `@Bean` 方法就把整条链配完。链里每个过滤器只承担一件事，顺序由框架写死；`addFilterBefore/After` 只能相对某个已有过滤器插位，没法整体重排。

```java
@Configuration
@EnableWebSecurity
class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.ignoringRequestMatchers("/api/public/**"))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/login", "/oauth2/**").permitAll()
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()))
            .sessionManagement(sess -> sess.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .addFilterBefore(new CustomHeaderFilter(), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
```

关键过滤器（按执行顺序）：

| 过滤器类 | 顺序 | 职责 |
|----------|------|------|
| `DisableEncodeUrlFilter` | 1 | 禁用 URL 重写（防会话 ID 泄露） |
| `WebAsyncManagerIntegrationFilter` | 2 | 异步请求传播 `SecurityContext` |
| `SecurityContextHolderFilter` | 3 | 从 `SecurityContextRepository` 恢复/保存上下文 |
| `HeaderWriterFilter` | 4 | 写入安全响应头（HSTS、X-Frame-Options） |
| `CsrfFilter` | 5 | 验证 CSRF Token（同源策略） |
| `LogoutFilter` | 6 | 处理 `/logout`，清理上下文与会话 |
| `UsernamePasswordAuthenticationFilter` | 7 | 表单登录认证（`/login`） |
| `DefaultLoginPageGeneratingFilter` | 8 | 自动生成登录页 |
| `BasicAuthenticationFilter` | 9 | HTTP Basic 认证头解析 |
| `RequestCacheAwareFilter` | 10 | 认证后恢复原请求 |
| `SecurityContextHolderAwareRequestFilter` | 11 | 包装 `HttpServletRequest`（`getUserPrincipal` 等） |
| `AnonymousAuthenticationFilter` | 12 | 未认证时注入 `AnonymousAuthenticationToken` |
| `SessionManagementFilter` | 13 | 会话固定保护、并发会话控制 |
| `ExceptionTranslationFilter` | 14 | 捕获 `AccessDeniedException`/`AuthenticationException`，发起登录或 403 |
| `FilterSecurityInterceptor` | 15 | **授权决策点**，调用 `AccessDecisionManager` |
| `OAuth2AuthorizationRequestRedirectFilter` | 16 | OAuth2 授权码模式重定向到授权服务器 |
| `OAuth2AuthorizationCodeGrantFilter` | 17 | 处理回调，换取 Token |
| `BearerTokenAuthenticationFilter` | 18 | **JWT/Opaque Token 解析**，建立认证 |
| `AuthorizationFilter` | 19 | 方法安全 `@PreAuthorize` 的 AOP 切面入口（非过滤器，靠 `AuthorizationInterceptor`） |

`SecurityFilterChain` 构建时，`HttpSecurity` 按过滤器自身的 `Order` 排序注册，自定义过滤器用 `addFilterBefore/After` 相对已有过滤器插位。表里的 `FilterSecurityInterceptor` 和 `AuthorizationFilter` 其实是同一件事的新旧写法：`FilterSecurityInterceptor` 属于 `authorizeRequests()` 那条老路径，Boot 3 默认的 `authorizeHttpRequests()` 走 `AuthorizationFilter`，两者都在链尾拿 `Authentication` 做最终放行判断，区别在后一个用的是 `AuthorizationManager` 而不是 `AccessDecisionManager`。

多链路是另一个容易配错的地方：不同路径前缀各给一个 `SecurityFilterChain` Bean，`@Order` 值小的优先匹配，第一个 `securityMatcher` 命中的链生效，后面的不再进入。

```java
@Bean @Order(1)
SecurityFilterChain apiChain(HttpSecurity http) throws Exception {
    http.securityMatcher("/api/**")
        .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()))
        .sessionManagement(sess -> sess.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
    return http.build();
}

@Bean @Order(2)
SecurityFilterChain webChain(HttpSecurity http) throws Exception {
    http.securityMatcher("/web/**")
        .formLogin(Customizer.withDefaults())
        .sessionManagement(sess -> sess.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED));
    return http.build();
}
```

`FilterChainProxy` 本身不在链里，它是所有链的入口：内部持有 `List<SecurityFilterChain>`，`doFilterInternal` 从头遍历，第一个 `securityMatcher` 匹配上的链拿去执行。一个都没匹配上就把请求原样放过去，不报错；除非另配了兜底链，这类路径的接口就安静地不需要登录了。

---

## 二、AuthenticationManager 与 ProviderManager：认证的多路分发

`AuthenticationManager` 只有一个方法 `authenticate(Authentication)`，实现类 `ProviderManager` 持有 `List<AuthenticationProvider>`，按顺序一个个试：返回非 null 就用它的结果，返回 null 或抛 `AuthenticationException` 就换下一个。全都失败时抛出最后那个异常；一个 Provider 都不认这种 `Authentication` 类型，才会走到 `ProviderNotFoundException`。

```java
@Bean
AuthenticationManager authManager(AuthenticationConfiguration config) throws Exception {
    return config.getAuthenticationManager();
}

// 典型 Provider 链
// 1. DaoAuthenticationProvider -> UserDetailsService + PasswordEncoder（表单/HTTP Basic）
// 2. JwtAuthenticationProvider   -> 解析 JWT，验证签名/过期/claims
// 3. OpaqueTokenAuthenticationProvider -> 远程 Introspection 端点验证
// 4. OAuth2AuthorizationCodeAuthenticationProvider -> 回调 code 换 token
```

`DaoAuthenticationProvider` 逻辑：
```java
public Authentication authenticate(Authentication authentication) {
    String username = authentication.getName();
    String password = authentication.getCredentials().toString();
    UserDetails user = userDetailsService.loadUserByUsername(username); // 抛 UsernameNotFoundException
    passwordEncoder.matches(password, user.getPassword());              // 抛 BadCredentialsException
    return new UsernamePasswordAuthenticationToken(user, password, user.getAuthorities());
}
```

自定义 Provider 只需实现 `AuthenticationProvider`，注册为 Bean 会被 `AuthenticationConfiguration` 自动收集进 `ProviderManager`。

`ProviderManager` 有两个开关值得先知道：
- `eraseCredentialsAfterAuthentication`：认证后是否清空凭证（默认 true），OAuth2 场景需保留 access_token 可设 false
- `parentAuthenticationManager`：父子链，子链全失败再回退父链，用于多租户/多认证体系回退

短信验证码登录写出来大概是这样：

```java
@Component
class SmsCodeAuthenticationProvider implements AuthenticationProvider {
    private final RedisTemplate<String, String> redis;
    @Override public Authentication authenticate(Authentication auth) {
        SmsCodeToken token = (SmsCodeToken) auth;
        String code = redis.opsForValue().get("sms:" + token.getPhone());
        if (code == null || !code.equals(token.getCode())) {
            throw new BadCredentialsException("验证码错误");
        }
        UserDetails user = userDetailsService.loadUserByUsername(token.getPhone());
        return new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
    }
    @Override public boolean supports(Class<?> auth) {
        return SmsCodeToken.class.isAssignableFrom(auth);
    }
}
```

---

## 三、UserDetailsService 与 PasswordEncoder：认证的数据与加密边界

`UserDetailsService` 只做一件事：**按用户名查询用户详情**，返回 `UserDetails`（含密码、权限、账号状态）。不负责比对密码，比对在 `DaoAuthenticationProvider` 里由 `PasswordEncoder` 完成。

```java
@Service
class CustomUserDetailsService implements UserDetailsService {
    private final UserRepository repo;
    public UserDetails loadUserByUsername(String username) {
        return repo.findByUsername(username)
            .map(u -> User.withUsername(u.getUsername())
                .password(u.getPassword())
                .authorities(u.getRoles().stream().map(Role::getCode).toArray(String[]::new))
                .accountExpired(u.isExpired())
                .accountLocked(u.isLocked())
                .credentialsExpired(u.isCredentialsExpired())
                .disabled(!u.isEnabled())
                .build())
            .orElseThrow(() -> new UsernameNotFoundException("用户不存在: " + username));
    }
}
```

`PasswordEncoder` 选择：
- `BCryptPasswordEncoder`：默认，强度 10，输出 `$2a$10$...`，自带盐
- `Pbkdf2PasswordEncoder`：PBKDF2WithHmacSHA256，可配迭代次数
- `Argon2PasswordEncoder`：Argon2id，抗 GPU 破解，需 BouncyCastle
- `DelegatingPasswordEncoder`：**存量密码迁移神器**，前缀标识算法：`{bcrypt}$2a$10$...`、`{pbkdf2}...`、`{noop}plain`（仅测试）

```java
@Bean
PasswordEncoder passwordEncoder() {
    String idForEncode = "bcrypt";
    Map<String, PasswordEncoder> encoders = Map.of(
        "bcrypt", new BCryptPasswordEncoder(),
        "pbkdf2", new Pbkdf2PasswordEncoder(),
        "noop", NoOpPasswordEncoder.getInstance()
    );
    return new DelegatingPasswordEncoder(idForEncode, encoders);
}
```

升级策略：新用户用 `bcrypt`，老用户登录时 `matches` 成功后检查 `encoder.upgradeEncoding(matchedPassword)`，若真则重新 `encode` 入库。

密码这块要补的通常是下面几件事，都很琐碎：
- 登录限流：`AuthenticationFailureBadCredentialsEvent` 监听器记录失败次数，结合 Redis 滑动窗口限流
- 密码历史：存最近 N 个密码哈希，修改密码时检查不重复
- 强度校验：注册/改密时前后端双校验（长度、字符类型、非常用弱密码）
- 迁移脚本：历史 MD5/SHA1 密码批量改前缀 `{md5}`/`{sha}`，登录时自动升级为 bcrypt

---

## 四、认证流程：从请求到 SecurityContext 的完整路径

以表单登录为例：

1. `UsernamePasswordAuthenticationFilter.attemptAuthentication()` 从 `request.getParameter("username"/"password")` 构建 `UsernamePasswordAuthenticationToken(unauthenticated)`
2. 委托 `AuthenticationManager.authenticate(token)` → `ProviderManager` 遍历 Provider
3. `DaoAuthenticationProvider` 调 `UserDetailsService.loadUserByUsername()` → `PasswordEncoder.matches()`
4. 成功返回 `UsernamePasswordAuthenticationToken(authenticated, authorities)`，失败抛 `AuthenticationException`
5. `UsernamePasswordAuthenticationFilter.successfulAuthentication()` 调 `SecurityContextHolder.getContext().setAuthentication(result)`
6. `SecurityContextRepository.saveContext(context, request, response)` —— 默认 `HttpSessionSecurityContextRepository` 存入 Session，或 `NullSecurityContextRepository`（无状态）
7. `SessionAuthenticationStrategy.onAuthentication()` —— 会话固定保护（迁移/新建 Session）、并发会话控制

无状态 JWT 场景：
- `BearerTokenAuthenticationFilter` 从 `Authorization: Bearer <token>` 解析
- `JwtAuthenticationProvider` / `JwtDecoder` 验证签名、过期、claims
- 成功构建 `JwtAuthenticationToken`（实现 `Authentication`），放入 `SecurityContext`
- **每请求必走完整链**，无 Session 依赖，`SecurityContextHolder` 用 `ThreadLocal` 隔离（或 `ReactiveSecurityContextHolder` 用 `Context`）

想知道谁在什么时候登录失败，不用改认证流程，挂个事件监听器就行：

```java
@Component
class AuthEventListener {
    @EventListener
    void onSuccess(AuthenticationSuccessEvent e) {
        log.info("登录成功: {}", e.getAuthentication().getName());
        // 记录审计、发送通知、更新最后登录时间
    }
    @EventListener
    void onFailure(AbstractAuthenticationFailureEvent e) {
        log.warn("登录失败: {} - {}", e.getAuthentication().getName(), e.getException().getMessage());
        // 限流计数、告警
    }
}
```

认证失败的原因分得很细，异常类和最终 HTTP 状态可以对着查：
| 异常 | 来源 | HTTP 状态 | 典型场景 |
|------|------|-----------|----------|
| `BadCredentialsException` | `DaoAuthenticationProvider` | 401 | 密码错 |
| `UsernameNotFoundException` | `UserDetailsService` | 401 | 用户不存在 |
| `LockedException` | `UserDetails` 检查 | 401 | 账号锁定 |
| `DisabledException` | `UserDetails` 检查 | 401 | 账号禁用 |
| `AccountExpiredException` | `UserDetails` 检查 | 401 | 账号过期 |
| `CredentialsExpiredException` | `UserDetails` 检查 | 401 | 密码过期 |
| `InsufficientAuthenticationException` | `ExceptionTranslationFilter` | 401 | 未认证访问受保护资源 |
| `AccessDeniedException` | `AccessDecisionManager` | 403 | 认证了但无权限 |

---

## 五、授权决策：AccessDecisionManager 与 AccessDecisionVoter

`FilterSecurityInterceptor` 拿到 `Authentication` 后，调用 `AccessDecisionManager.decide(auth, object, configAttributes)`。老路径的默认实现是 `AffirmativeBased`：**只要有一个 Voter 投赞成票即通过**，全弃权或有否决票则拒绝。

三类内置 Voter：
- `RoleVoter`：检查 `ROLE_` 前缀权限（`hasRole("ADMIN")` 对应 `ROLE_ADMIN`）
- `AuthenticatedVoter`：检查认证状态（`IS_AUTHENTICATED_FULLY`、`REMEMBER_ME`、`ANONYMOUS`）
- `WebExpressionVoter`：SpEL 表达式（`hasAuthority('perm:read')`、`@bean.method()`、`request.mvcPath('/admin/**')`）

```java
@Bean
AuthorizationManager<RequestAuthorizationContext> authManager() {
    return (auth, ctx) -> {
        var authObj = auth.get();
        return authObj.getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().startsWith("PERM_"))
                ? AuthorizationDecision.allow()
                : AuthorizationDecision.deny();
    };
}
```

Spring Boot 3 推荐 `AuthorizationManager`（函数式接口）替代老 `AccessDecisionManager`，`authorizeHttpRequests` 里的 `.access(...)` 直接接受 Lambda。

Voter 也可以自己写，比如只放行固定的来源 IP：

```java
@Component
class IpWhitelistVoter implements AccessDecisionVoter<FilterInvocation> {
    private final Set<String> whitelist = Set.of("10.0.0.1", "192.168.1.100");
    @Override public boolean supports(ConfigAttribute attr) { return true; }
    @Override public boolean supports(Class<?> clazz) { return FilterInvocation.class.isAssignableFrom(clazz); }
    @Override public int vote(Authentication auth, FilterInvocation fi, Collection<ConfigAttribute> attrs) {
        String ip = fi.getRequest().getRemoteAddr();
        return whitelist.contains(ip) ? ACCESS_GRANTED : ACCESS_ABSTAIN;
    }
}
```

**投票结果常量**：
- `ACCESS_GRANTED = 1`：赞成
- `ACCESS_DENIED = -1`：反对（一票否决制下直接拒绝）
- `ACCESS_ABSTAIN = 0`：弃权

谁来汇总这些票由 `AccessDecisionManager` 的实现决定，三种策略的差别在否决权上：
- `AffirmativeBased`：有一票赞成即通过（默认）
- `ConsensusBased`：赞成多于反对通过，平票时 `allowIfEqualGrantedDeniedDecisions` 决定
- `UnanimousBased`：全员赞成或弃权才通过，任一反对即拒绝

---

## 六、方法安全：@PreAuthorize、@Secured、@PostAuthorize、@PreFilter、@PostFilter

启用：`@EnableMethodSecurity(prePostEnabled = true, securedEnabled = true, jsr250Enabled = true)`

| 注解 | 执行时机 | 典型用法 |
|------|----------|----------|
| `@PreAuthorize` | 方法**前** | `@PreAuthorize("hasRole('ADMIN') or @orderService.isOwner(#id, authentication.name)")` |
| `@PostAuthorize` | 方法**后** | `@PostAuthorize("returnObject.owner == authentication.name")` |
| `@PreFilter` | 进入前过滤集合参数 | `@PreFilter("filterObject.status == 'PUBLIC'")` |
| `@PostFilter` | 返回后过滤集合 | `@PostFilter("filterObject.visibleTo.contains(authentication.name)")` |
| `@Secured` | 方法前（仅角色） | `@Secured({"ROLE_ADMIN", "ROLE_MANAGER"})` |
| `@RolesAllowed` | JSR-250 标准 | `@RolesAllowed("ADMIN")` |

实现原理：`AuthorizationInterceptor`（AOP 切面）拦截调用，构建 `MethodInvocation`，委托 `PrePostAnnotationSecurityMetadataSource` 解析注解表达式，交给 `ExpressionBasedPreInvocationAdvice` 评估。SpEL 上下文变量：`authentication`、`principal`、`returnObject`、`filterObject`、方法参数 `#paramName`。

方法安全有几个坑，踩过一次就记住了：
- 默认 `proxyTargetClass = false`（JDK 动态代理），`@PreAuthorize` 在接口方法上才生效；实现类方法需 `proxyTargetClass = true`（CGLIB）或接口定义注解
- `@Transactional` 与 `@PreAuthorize` 同在实现类方法上，**代理顺序决定谁先执行**；`@EnableMethodSecurity(order = Ordered.HIGHEST_PRECEDENCE)` 让授权先于事务
- 内部方法互调（`this.method()`）不走代理，**授权失效**，需自注入或拆 Service
- `@PreFilter`/`@PostFilter` 对大集合性能差，建议在 Repository 层用 Specification/Query 过滤

**SpEL 表达式常用函数**：

| 表达式 | 含义 |
|--------|------|
| `hasRole('ADMIN')` | 拥有 ROLE_ADMIN |
| `hasAuthority('perm:read')` | 拥有精确权限 |
| `hasAnyRole('ADMIN','MANAGER')` | 拥有任一角色 |
| `isAuthenticated()` | 已认证（非匿名） |
| `isFullyAuthenticated()` | 完全认证（非 Remember Me） |
| `isAnonymous()` | 匿名用户 |
| `isRememberMe()` | Remember Me 登录 |
| `@bean.method(args)` | 调用 Spring Bean 方法 |
| `#paramName` | 方法参数 |
| `principal.property` | Principal 对象属性 |

---

## 七、CSRF 与 CORS：浏览器安全的两道防线

### CSRF：同源策略的补丁

`CsrfFilter` 对 `POST/PUT/DELETE/PATCH` 校验 `_csrf` 参数或 `X-CSRF-TOKEN` 头。默认 `HttpSessionCsrfTokenRepository` 存 Session，前端需读取并回传。

```java
// 前后端分离 + JWT 无状态：关闭 CSRF
http.csrf(CsrfConfigurer::disable());

// 传统表单 + Session：开启，前端从 <meta name="_csrf" content="${_csrf.token}"> 读取
http.csrf(csrf -> csrf
    .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse()) // 存 Cookie，JS 可读
    .ignoringRequestMatchers("/api/webhook/**") // 回调接口豁免
);
```

SameSite 属性比 CSRF token 省事得多：把 `SessionCookieConfig.setSameSite("Strict")` 或 `"Lax"` 交给容器，浏览器自动阻止跨站携带 Cookie，再关掉 CSRF 就更简洁。

```java
@Bean
WebServerFactoryCustomizer<TomcatServletWebServerFactory> cookieCustomizer() {
    return factory -> factory.addContextCustomizers(context -> {
        context.getSessionCookieConfig().setSameSite("Strict");
        context.getSessionCookieConfig().setSecure(true);
        context.getSessionCookieConfig().setHttpOnly(true);
    });
}
```

### CORS：跨域资源共享

`CorsFilter`（`OrderOrdered.HIGHEST_PRECEDENCE + 100`）在 `SecurityContextHolderFilter` 前拦截 `OPTIONS` 预检，写入 `Access-Control-Allow-*` 头。

```java
@Bean
CorsConfigurationSource corsSource() {
    CorsConfiguration cfg = new CorsConfiguration();
    cfg.setAllowedOrigins(List.of("https://app.example.com"));
    cfg.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
    cfg.setAllowedHeaders(List.of("*"));
    cfg.setAllowCredentials(true); // 允许 Cookie/Authorization 头
    cfg.setMaxAge(3600L);
    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", cfg);
    return source;
}

http.cors(cors -> cors.configurationSource(corsSource()));
```

注意：`allowCredentials=true` 时 `allowedOrigins` **不能用 `*`**，必须显式列域名。Spring Security 的 `CorsFilter` 比 `WebMvcConfigurer.addCorsMappings` 更早生效，优先用 Security 统一配置。

多租户按域名动态放行的话，把 `CorsConfigurationSource` 换成自己的实现，从数据库或配置中心读白名单即可。

---

## 八、OAuth2 Resource Server：JWT 与 Opaque Token 的验证入口

`oauth2ResourceServer()` 配置资源服务器，核心是 `BearerTokenAuthenticationFilter` → `AuthenticationManager` → Provider 验证。

### JWT：本地验签，无网络调用

```java
@Bean
SecurityFilterChain apiChain(HttpSecurity http) throws Exception {
    http
        .oauth2ResourceServer(oauth2 -> oauth2
            .jwt(jwt -> jwt
                .decoder(jwtDecoder())           // JwtDecoder Bean
                .authenticationConverter(customConverter()) // 自定义 Authority 映射
            )
        );
    return http.build();
}

@Bean
JwtDecoder jwtDecoder() {
    // 对称密钥
    // return NimbusJwtDecoder.withSecretKey(secretKey).macAlgorithm(MacAlgorithm.HS256).build();
    // 非对称：JWK Set URI（Keycloak/Auth0/自建）
    return JwtDecoders.fromIssuerLocation("https://auth.example.com");
}

@Bean
JwtAuthenticationConverter customConverter() {
    JwtAuthenticationConverter conv = new JwtAuthenticationConverter();
    conv.setJwtGrantedAuthoritiesConverter(jwt -> {
        // 从 realm_access.roles 或自定义 claim 映射
        var roles = jwt.getClaimAsMap("realm_access").get("roles");
        return ((List<String>) roles).stream()
            .map(r -> new SimpleGrantedAuthority("ROLE_" + r.toUpperCase()))
            .collect(Collectors.toList());
    });
    conv.setPrincipalClaimName("preferred_username"); // Authentication.getName() 返回该 claim
    return conv;
}
```

`NimbusJwtDecoder` 内部用 `NimbusJwtDecoderJwtDecoder`（Nimbus JOSE JWT 库）验签，缓存 JWK Set（默认 5 分钟），支持键轮换。`JwtDecoder` 抛 `JwtException` → `BearerTokenAuthenticationFilter` 捕获转 `AuthenticationEntryPoint` 返回 401。

JWK Set 缓存是另一处容易想当然的地方，看着能配，其实没有入口：

```java
@Bean
JwtDecoder jwtDecoder(OAuth2ResourceServerProperties props) {
    NimbusJwtDecoder decoder = (NimbusJwtDecoder) JwtDecoders.fromIssuerLocation(props.getJwt().getIssuerUri());
    // 自定义缓存：10 分钟，最大 100 个 key
    decoder.setJwkSetUri(props.getJwt().getJwkSetUri());
    // NimbusJwtDecoder 内部用 DefaultJWTProcessor，缓存策略不可直接配置，需自行实现 JwtDecoder 包装
    return decoder;
}
```

### Opaque Token：远程 Introspection 端点

```java
@Bean
SecurityFilterChain opaqueChain(HttpSecurity http) throws Exception {
    http.oauth2ResourceServer(oauth2 -> oauth2
        .opaqueToken(opaque -> opaque
            .introspectionUri("https://auth.example.com/oauth2/introspect")
            .introspectionClientCredentials("client-id", "secret")
        )
    );
    return http.build();
}
```

每请求发 HTTP 调用验证，**高并发需自建缓存或网关层聚合**，否则成瓶颈。

给它套一层缓存是最省事的做法，五分钟足够：

```java
@Bean
OpaqueTokenIntrospector cachedIntrospector(OpaqueTokenIntrospector delegate) {
    return token -> {
        String cacheKey = "introspect:" + token;
        return cache.get(cacheKey, () -> delegate.introspect(token), Duration.ofMinutes(5));
    };
}
```

---

## 九、OAuth2 Client：授权码模式与 Token 刷新

Spring Security 客户端支持 `authorization_code`、`client_credentials`、`refresh_token`，配合 `OAuth2AuthorizedClientManager` 管理 Token 生命周期。

```yaml
spring:
  security:
    oauth2:
      client:
        registration:
          keycloak:
            provider: keycloak
            client-id: my-app
            client-secret: ${OAUTH2_SECRET}
            authorization-grant-type: authorization_code
            redirect-uri: "{baseUrl}/login/oauth2/code/{registrationId}"
            scope: openid,profile,email
        provider:
          keycloak:
            issuer-uri: https://auth.example.com/realms/myrealm
```

流程：
1. 用户访问受保护资源 → `ExceptionTranslationFilter` 重定向 `/oauth2/authorization/keycloak`
2. `OAuth2AuthorizationRequestRedirectFilter` 构造授权请求，重定向到 Keycloak 登录页
3. 用户登录授权 → Keycloak 回调 `/login/oauth2/code/keycloak?code=xxx&state=yyy`
4. `OAuth2AuthorizationCodeGrantFilter` 拿 `code` 换 `access_token`+`refresh_token`+`id_token`
5. `OAuth2AuthorizedClientRepository`（默认 `HttpSessionOAuth2AuthorizedClientRepository`）存入 Session
6. 后续请求 `OAuth2AuthorizedClientManager` 从仓库取 `OAuth2AuthorizedClient`，自动判断过期并用 `refresh_token` 刷新

刷新的位置在这两个 manager 的 `authorize()` 里：`AuthorizedClientServiceOAuth2AuthorizedClientManager` 或 `DefaultOAuth2AuthorizedClientManager` 发现 `accessTokenExpired()`，就去调 `refreshToken(token)`，更新仓库后返回新的 `OAuth2AuthorizedClient`。

多租户/多客户端场景：`OAuth2AuthorizedClientManager` 可按 `registrationId` 区分，`@RegisteredOAuth2AuthorizedClient("keycloak")` 注入方法参数。

服务之间互相调用走 `client_credentials`，没有用户参与：

```java
@Bean
OAuth2AuthorizedClientManager clientManager(
        ClientRegistrationRepository clients,
        OAuth2AuthorizedClientRepository repo) {
    DefaultOAuth2AuthorizedClientManager mgr = new DefaultOAuth2AuthorizedClientManager(clients, repo);
    mgr.setAuthorizedClientProvider(OAuth2AuthorizedClientProviderBuilder.builder()
        .clientCredentials() // 支持 client_credentials
        .build());
    return mgr;
}

// 使用
@Service
class RemoteService {
    private final OAuth2AuthorizedClientManager mgr;
    public String callApi() {
        var client = mgr.authorize(OAuth2AuthorizeRequest.withClientRegistrationId("service-client").principal("internal").build());
        return client.getAccessToken().getTokenValue();
    }
}
```

移动端和单页应用还要防授权码被劫持，PKCE（Proof Key for Code Exchange）就是干这个的。Spring Security 默认开启，`authorizationCodeGrant()` 不用额外配置。

---

## 十、JWT 解析细节：签名算法、Claims 校验、时钟偏移

`NimbusJwtDecoder` 默认校验：
- `exp`（过期时间）、`nbf`（生效时间）、`iat`（签发时间）
- `iss`（签发者）匹配配置的 issuer-uri
- `aud`（受众）若配置了 `jwt.audience` 则校验

```java
@Bean
JwtDecoder jwtDecoder(JwtDecoderProperties props) {
    NimbusJwtDecoder decoder = JwtDecoders.fromIssuerLocation(props.getIssuerUri());
    // 自定义校验器
    OAuth2TokenValidator<Jwt> validator = new DelegatingOAuth2TokenValidator<>(
        JwtTimestampValidator.withClockSkew(Duration.ofSeconds(60)), // 允许 60s 时钟偏移
        new JwtIssuerValidator(props.getIssuerUri()),
        new JwtClaimValidator<List<String>>("scope", scopes -> scopes.contains("api.read"))
    );
    decoder.setJwtValidator(validator);
    return decoder;
}
```

签名算法分三族，选哪个主要看密钥怎么管、能不能轮换：
- RS256/RS512：非对称，私钥签名、公钥验签，**推荐生产**，支持密钥轮换（JWK Set）
- HS256/HS512：对称，同一密钥签验，**密钥泄露即全盘失效**，仅内部微服务通信可用
- ES256/ES512：椭圆曲线，密钥更短、签名更快，需 BouncyCastle

刷新令牌不进 JWT，这一点决定了它必须单独存：放数据库或 Redis，存哈希，撤销时删记录。`access_token` 短时效（15-30min），`refresh_token` 长时效（7-30 天），每次刷新发新的、旧的作废。

多租户系统往往还要校自定义 claim，比如 `tenant_id` 和当前上下文是否对得上：

```java
@Component
class CustomClaimValidator implements OAuth2TokenValidator<Jwt> {
    @Override public OAuth2TokenValidatorResult validate(Jwt token) {
        String tenantId = token.getClaim("tenant_id");
        if (!tenantContext.matches(tenantId)) {
            return OAuth2TokenValidatorResult.failure(new InvalidTokenException("租户不匹配"));
        }
        return OAuth2TokenValidatorResult.success();
    }
}
```

有些场景不走过滤器链，比如内部任务拿到一个令牌只想取出 subject，注入 `JwtDecoder` 直接解就行：

```java
@Component
class JwtUtil {
    private final JwtDecoder decoder;
    public Jwt parse(String token) {
        return decoder.decode(token);
    }
    public String getSubject(String token) {
        return parse(token).getSubject();
    }
}
```

---

## 十一、会话管理：Session Fixation、并发控制、无状态

会话策略、并发上限、过期跳转，一条链上就能配完：

```java
http.sessionManagement(sess -> sess
    .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED) // 默认：需要时创建
    .maximumSessions(1)                    // 同用户最多 1 个并发会话
    .maxSessionsPreventsLogin(false)       // true=新登录挤掉旧，false=新登录被拒
    .expiredUrl("/login?expired")          // 被挤掉后重定向
    .sessionRegistry(sessionRegistry())    // 自定义 SessionRegistry（Redis 共享）
);
```

- `SessionCreationPolicy.ALWAYS`：每请求必创 Session（不推荐）
- `NEVER`：不创建，已有则用（配合 Remember Me）
- `STATELESS`：**不创建、不使用 Session**，`SecurityContextRepository` 用 `NullSecurityContextRepository`，JWT/OAuth2 无状态模式必选

会话固定攻击的防线在登录那一刻，换不换 Session ID 由 `sessionFixation()` 的策略决定。Boot 3 跑在 Servlet 3.1+ 的容器上，默认是 `changeSessionId`：不新建 Session，只让容器把 ID 换掉，属性原样留着。另外两种是 `migrateSession`（新建 Session、把属性全部拷过去，Servlet 3.0 及更早容器的默认策略）和 `newSession`（新建干净 Session，只保留 Spring Security 自己的属性）。

单机时 `maximumSessions` 好用，多实例之后就不作数了：默认的 `SessionRegistry` 是进程内的，A 节点的登录 B 节点看不见。换成 `Spring Session` + Redis，让 `SessionRegistry` 去实现 `FindByIndexNameSessionRepository`（`SpringSessionBackedSessionRegistry` 就是这么做的），`maximumSessions` 才跨实例生效。`SessionDestroyedEvent` 是异步发布的，过期后事件会晚一步到，集群下延迟更明显，拿它做实时统计得留出这个时间差。

```java
@Bean
SessionRegistry sessionRegistry(RedisOperationsSessionRepository repo) {
    return new SpringSessionBackedSessionRegistry(repo);
}
```

这一串动作发生在认证成功之后：`ConcurrentSessionControlAuthenticationStrategy` 先查 `SessionRegistry.getAllSessions(principal, false).size()`，超限就按 `maxSessionsPreventsLogin` 处理：默认 false，让最老的会话过期；设成 true 则直接拒绝这次登录。分布式下必须共用同一个 `SessionRegistry`，否则每个节点各算各的。

---

## 十二、Remember Me：长期登录的两种实现

### Token Based（默认）：签名 Token 存 Cookie

```java
http.rememberMe(rm -> rm
    .key("my-remember-me-secret")           // 签名密钥
    .tokenValiditySeconds(1209600)          // 14 天
    .userDetailsService(userDetailsService) // 验证时再查一次用户状态
    .rememberMeParameter("remember-me")     // 登录表单勾选框 name
    .useSecureCookie(true)                  // 仅 HTTPS 发送
    .alwaysRemember(false)                  // 勾选时才生效
);
```

Token 格式：`base64(username:expirationTime:signature)`，签名 `MD5(username + expirationTime + password + key)`。**风险**：密码不变、Token 不轮换、被窃取即长期有效。`userDetailsService.loadUserByUsername` 验证时会检查账号是否锁定/过期，但无法感知密码修改。

### Persistent Token：数据库存系列 Token，支持撤销

```java
@Bean
PersistentTokenRepository tokenRepo(DataSource ds) {
    JdbcTokenRepositoryImpl repo = new JdbcTokenRepositoryImpl();
    repo.setDataSource(ds);
    // repo.setCreateTableOnStartup(true); // 首次建表
    return repo;
}

http.rememberMe(rm -> rm
    .tokenRepository(tokenRepo(dataSource))
    .key("persistent-key")
);
```

表结构：`series (PK)`, `username`, `token (hashed)`, `last_used`。登录生成新系列，Cookie 存 `series:token`，验证时查系列、比对哈希、更新 `last_used`。用户改密/登出/管理员撤销 → 删系列，**单设备单系列**，换设备新系列，原设备自动失效。

下一次请求带着 Cookie 回来，链路是这样走的：
1. 请求到达 `SecurityContextHolderFilter`
2. `HttpSessionSecurityContextRepository` 无 Session 上下文
3. `RememberMeAuthenticationFilter` 读取 Cookie，解析 Token
4. 调 `PersistentTokenBasedRememberMeServices.processAutoLoginCookie()` 验证
5. 成功构建 `RememberMeAuthenticationToken`，放入 `SecurityContext`
6. 后续过滤器链正常走授权

---

## 十三、响应式栈：WebFlux + Spring Security Reactive

响应式链用 `SecurityWebFilterChain`，过滤器对应关系：

| Servlet 过滤器 | Reactive 过滤器 |
|----------------|-----------------|
| `SecurityContextHolderFilter` | `SecurityContextServerWebExchangeWebFilter` |
| `AuthenticationFilter` | `AuthenticationWebFilter` |
| `ExceptionTranslationFilter` | `ExceptionTranslationWebFilter` |
| `FilterSecurityInterceptor` | `AuthorizationWebFilter` |
| `BearerTokenAuthenticationFilter` | `ServerBearerTokenAuthenticationFilter` |

核心差异：`SecurityContext` 存在 `Reactor Context`（`Mono.subscriberContext()`），用 `ReactiveSecurityContextHolder.getContext()` 取。`AuthenticationManager` 变 `ReactiveAuthenticationManager`（返回 `Mono<Authentication>`），`AccessDecisionManager` 变 `ReactiveAuthorizationManager`。

```java
@Bean
SecurityWebFilterChain webChain(ServerHttpSecurity http) {
    http
        .csrf(ServerCsrfConfigurer::disable)
        .authorizeExchange(ex -> ex.pathMatchers("/api/public/**").permitAll().anyExchange().authenticated())
        .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()));
    return http.build();
}
```

响应式的 `AuthenticationManager` 和阻塞版差在返回值上：

```java
@Component
class ReactiveAuthManager implements ReactiveAuthenticationManager {
    private final UserDetailsReactiveRepository repo;
    private final PasswordEncoder encoder;
    @Override
    public Mono<Authentication> authenticate(Authentication auth) {
        return repo.findByUsername(auth.getName())
            .filter(u -> encoder.matches(auth.getCredentials().toString(), u.getPassword()))
            .map(u -> new UsernamePasswordAuthenticationToken(u, null, u.getAuthorities()));
    }
}
```

---

## 十四、调试与排查：看见过滤器链与决策细节

```yaml
logging:
  level:
    org.springframework.security: DEBUG
    org.springframework.security.web.FilterChainProxy: DEBUG  # 打印每个过滤器通过/拦截
    org.springframework.security.access: DEBUG  # 投票详情
    org.springframework.security.oauth2: DEBUG  # JWT 解析、Introspection 调用
```

关键日志：
- `FilterChainProxy`：`Securing GET /api/xxx` → 过滤器链名单
- `AffirmativeBased`：`Voter: RoleVoter, returned: 1` / `-1` / `0`
- `BearerTokenAuthenticationFilter`：`Found JWT token` / `Failed to authenticate: Jwt expired`
- `OAuth2AuthorizedClientManager`：`Authorized client not found, redirecting to authorization` / `Refreshing access token`

生产排查建议：接入 `micrometer-tracing` + Zipkin，给每个过滤器加 Span，看耗时分布；`FilterChainProxy` 耗时高通常在 `FilterSecurityInterceptor`（授权复杂）或 `BearerTokenAuthenticationFilter`（JWK Set 远程调用未命中缓存）。

测试或脚本里要绕过表单直接认证，用注入的 `AuthenticationManager` 就行：

```java
@Autowired AuthenticationManager authManager;
public Authentication login(String username, String password) {
    return authManager.authenticate(new UsernamePasswordAuthenticationToken(username, password));
}
```

---

![Spring Security 过滤器链与认证授权链路](assets/spring-09-security-chain.svg)

---

_Spring 系列 09｜基于 Spring Framework 6.x / Spring Boot 3.x，JDK 17 起_