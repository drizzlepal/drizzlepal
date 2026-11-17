# 内容可见性：把「公开」从一句 if 挪到一行 RBAC 数据

> 归档自 `content-003`｜标签：工程实践、权限设计

内容中心接真实数据之前，首页是硬编码的静态数据：文章和代码同库同生死，改一句摘要要联调三端。接上 API 之后，第一个卡住的不是分页也不是检索，而是「游客凭什么能看」——如果答案只能写在代码里，那它就永远需要发版。

这篇复盘这条链路的实现形态：从浏览器到 SQL 一共经过几行，其中哪一行决定了「关掉游客可见性」不用改代码。

## 一、四种做法，只有一种把开关交出去

「公开」在系统里至少有两种语义，混着写就会把权限做成一锅粥：一种是代码里写死的公开，某个分支放行，改一次语义发一次版；另一种是运营可关闭的公开，可见性是一行 RBAC 数据，摘掉绑定，游客即刻不可见。

当时把四条路都摆出来比过：

| 方案 | 做法 | 结论 |
| --- | --- | --- |
| A | 全局匿名上下文（往 TokenContext 注入一个游客主体） | 否。认证语义被全域改写，审计与 Dubbo envelope 全受影响，回归面太大 |
| B | 匿名实体 + 读端点收口 | 采用。匿名用户落 auth 域 RBAC，content 三个只读端点降级，写端点不变 |
| C | content 域硬编码公开读 | 否。可见性写死在代码里，运营态切不了 |
| D | 复用 Share 分享机制 | 否。share token 7 天过期且要预生成，语义是临时分享，不是公开可见 |

四个方案的实质分歧不是技术难度，是「公开」这个词该由谁拥有：认证公共层（A 会殃及全平台）、内容域自己（C 把权限藏进代码）、还是分享票据（D 是另一件事）。B 把答案交回本家——匿名主体落在 auth 域，作为 RBAC 数据存在。

## 二、链路上真正改动的只有三处

第一处在前端。proxy 只放行单段的详情路径：

```ts
// frontend/apps/web/proxy.ts:26-29
// 匿名公开只读路径：内容详情页（/contents/<id> 单段）放行，
// 内容可见性由 auth 域「匿名访客」RBAC（api.content.public.read）控制。
if (/^\/contents\/[^/]+$/.test(pathname)) {
  return false;
}
```

`/contents` 列表本身仍在 `PROTECTED_PREFIXES` 里，正则只匹配「斜杠后一段」，所以 `/contents/<id>/edit` 这类子路径照旧要求登录。这一行做的是别把游客拦在门口，不是替后端判权限。

第二处在 controller。未登录不是「拒绝」，而是「换一个主体」：

```java
// ContentInfraController.java:461-463
private String currentReaderId() {
    return tokenContextProvider.getUserId().orElseGet(() -> AuthConstantsDomainValueObj.ANONYMOUS_USER_ID);
}
```

同一个类里还有另一个方法，写端点用的：

```java
private String currentUserId() {
    return tokenContextProvider.getUserId().orElseThrow(CurrentUserNotFoundAppException::new);
}
```

两个方法并排放在一个文件里，只差一个名字：读端点降级成匿名主体，写端点直接抛。这就是「只收缩、不越权」的实现形态——没有开关，只有两个入口，谁调错了在 review 里一眼能看见。

第三处在 application。三个读方法（`findById` / `page` / `search`）的首行都是同一个判断：

```java
// ContentAppServiceImpl.java:164-168
public ContentAppDto findById(String id, String ownerId) {
    if (AuthConstantsDomainValueObj.ANONYMOUS_USER_ID.equals(ownerId)) {
        ensureAnonymousReadGranted(ownerId);
        return detailWithAuthor(requirePublicContent(id));
    }
    // ...
```

匿名分支只有两句：先授权，再按公开语义取数。授权走端口，端口背后是 auth 域的门面；取数的过滤条件写死在这一段：

```java
// ContentAppServiceImpl.java:622-627
private ContentDomainAggregate requirePublicContent(String id) {
    return contentRepository.findById(new ContentIdDomainValueObj(id))
            .filter(c -> c.getStatus() == ContentStatusDomainEnum.PUBLISHED
                    && c.getVisibility() == VisibilityDomainEnum.PUBLIC)
            .orElseThrow(() -> new ContentNotFoundExceptionDomainException(id));
}
```

检索那一路稍微绕。匿名请求带标签过滤时直接走数据库（标签关联表在 content 库里）；不带标签时走索引，把 `publicOnly` 置 true，索引侧只加 `visibility.keyword = PUBLIC` 一个条件；索引抛异常就降级回公开分页。早先的设计记录里写的是「匿名搜索不进 ES」，现在的实现是「能进，但只按公开口径进，失败就退」。这个差别在运维时很实在：ES 挂了，游客看到的是慢一点的分页，不是空白页。

![匿名公开读链路：一行 orElseGet 把「没令牌」变成「匿名主体」](assets/16-anonymous-read.svg)

## 三、auth 域扩权：一个不能登录的账号

方案 B 的分工是一张反向的授权表：auth 域扩大管辖（新增匿名主体），content 域相应收缩（只保留降级语义）。

匿名主体是一条完整的 RBAC 链，写在 auth 域的种子里：

```sql
-- auth-seed.xml:952-983（节选）
INSERT INTO users (...) VALUES ('anonymous.user', 'anonymous', ..., 'INACTIVE', true, false, ...);
INSERT INTO roles (...) VALUES ('anonymous', '匿名访客', 'ACTIVE', true, false, ...);
INSERT INTO user_roles VALUES ('anonymous.user', 'anonymous', ...);
INSERT INTO role_permissions VALUES ('anonymous', 'anonymous.permission', ...);
INSERT INTO resources VALUES ('api.content.public.read', 'API', '内容公开只读', 't-api', true, false, ...);
INSERT INTO permission_resources VALUES ('anonymous.permission', 'api.content.public.read', ...);
```

两点值得说。账号状态是 `INACTIVE`：它能被 RBAC 解析，但不能登录——「有没有权限」和「能不能登录」是两件事，这里正好用上。关闭游客可见性的操作也只有一个：删掉最后那条 `permission_resources`。删完，content 域一行代码不用动，下一次请求就会在授权端口被拒。

端口这边的失败姿态是 fail-closed：

```java
// AuthContentAuthorizationInfraPort.java:34-42
public boolean isResourceGranted(String userId, String resourceId) {
    try {
        ResourceAccessRpcApiResult result = authApiService
                .resolveResourceAccess(new ResolveResourceAccessRpcApiCommand(userId, resourceId));
        return result != null && result.isGranted();
    } catch (Exception e) {
        return false;
    }
}
```

catch 里返回 false，而不是放行。授权服务不可用时把游客挡在外面，代价是故障期间游客读不到内容；反过来放行，代价是一次越权。这个取舍没什么好犹豫的。

## 四、403 与「不存在」之间，还差一个异常继承

这套链路里我最想留下的一段，是错误码的诚实度。

游客读一篇 PRIVATE 草稿，`requirePublicContent` 的 filter 不通过，抛 `ContentNotFoundExceptionDomainException`——语义上选的是「不存在」，不是「无权限」。理由很直接：403 等于告诉探测者「这个 id 存在，只是你进不来」；「不存在」才是白名单读取，它不在你的世界里，就当整个世界没有它。

但这里有个我原先写错的细节，得纠正：它返回的不是 404，是 400。

```java
// GlobalExceptionHandler.java:37-41
@ExceptionHandler(DomainException.class)
public ResponseEntity<ErrorResponse> handleDomainException(DomainException ex) {
    return build(HttpStatus.BAD_REQUEST, "DOMAIN", ex.getErrorCode(), ex.getMessage());
}

// GlobalExceptionHandler.java:46-49
@ExceptionHandler(NotFoundException.class)
public ResponseEntity<ErrorResponse> handleNotFoundException(NotFoundException ex) {
    return build(HttpStatus.NOT_FOUND, "NOT_FOUND", ex.getErrorCode(), ex.getMessage());
}
```

`ContentNotFoundExceptionDomainException` 继承的是 `DomainException`，不是 `NotFoundException`，所以被第一个 handler 接走，状态码 400，错误码 `ContentNotFound`。

也就是说：掩蔽在错误码层面成立了，在 HTTP 状态码层面没成立。要补上这一步，只需要让这个异常改继承 `NotFoundException`，授权逻辑一行都不用动；前端目前按 errorCode 判断，改状态码得一起改客户端，所以我没动。记在这里，免得下次有人照着旧稿以为「已经是 404 了」。

![两道判定与三种结局：403 说「你不能」，400 ContentNotFound 说「它不在你的世界里」](assets/16-visibility-outcomes.svg)

## 五、缓存不认 SQL

RBAC 开关双向实测时踩到一条：权限缓存的删改不随 SQL 生效。

auth 域把「用户 → 角色/权限/资源」三份集合按 userId 缓存（`auth-role-ids` / `auth-permission-ids` / `auth-resource-ids`），读路径先查缓存再回填。所以直连数据库删掉一条 `permission_resources`，接口照样放行——缓存里那份集合还是旧的。

失效只有一个正确入口：

```java
// PermissionCacheInfraPort.java:37-40
public void evictUser(String userId) {
    cachingAuthQueryRepository.evictUser(userId);   // 三份集合按 userId 精确失效
    resourceAccessCache.clear();                    // 这份区域目前只有 clear，没有 put
}
```

当时的实测是双向的：摘掉绑定、重启后端 → 匿名读返回 403（`无权访问资源: api.content.public.read`）；恢复绑定、重启 → 200。重启是黑盒验证的必要动作，不是运维习惯——它验证的是「数据里到底是什么」，绕开缓存才看得见。

结论一句：直连改库的便利，是用真实性换来的自欺。运营要切开关，走认证中心的 API，让它触发 `evictUser`。

## 六、下次先问：这个语义写在什么介质上

现在的状态是：游客可浏览、会员可管理、运营可关闭，而鉴权公共层没有多出一条分支代码。

下次设计「公开」这类能力，我会先问一句：这个语义将写在什么介质上——是代码里的一个条件，还是权限域里的一行数据。答案不同，之后每一次修改的成本就不同。这次选后者，代价是多了一条种子数据和一个端口；换来的是运营不必等发版。
