# 前端工程实践：Next.js App Router 与 pnpm monorepo

> 归档自 `content-010`｜标签：前端开发

apps/web 最早是个首页写死在组件里的站点。真实数据接进来之后，两件事同时变得刺眼：首屏先空一帧，正文要等客户端 fetch 回来才出现；令牌存在 localStorage 里，任何一次 XSS 都能把它整个端走。

一个是体验，一个是安全，落到代码上是同一个决定：这份数据该在哪儿取。分层不回答这个，剩下的只是把目录摆整齐。

## 一、要处理的不是「要不要架构」

「前端不需要架构」和「把后端目录抄一遍就是架构」，这两个说法都省事，也都没用。真正卡人的是两条具体矛盾：

- 同一份业务要跑在三种传输形态上——SSR 直出、客户端水合、纯接口调用。各写一遍，三份迟早漂移。
- 鉴权要逐层收紧，但每层都不该替下一层做裁决。

apps/web 的目录围着这两条分。pnpm workspace 管 `apps/*`、`packages/*`、`packages/domains/*`；UI 能力在 `packages/ui`（`MarkdownPreview` 是自研块级解析加 highlight.js 高亮），业务包装在 `packages/business-ui` 与 `apps/web/components`；领域请求定义住在 `packages/domains/<domain>`；组合根住在 `apps/web/lib`。

关键约束只有一句：请求定义里不出现 `fetch`。它声明「要什么、参数是什么」，谁把 `fetch` 递进来由上层决定。

![前端分层：三种传输形态，一个组合根，一份领域定义](assets/02-layering.svg)

## 二、取数挪到服务端

首屏与详情页现在是 async 服务器组件。`serverFetch` 从 httpOnly cookie 取 access token，直连网关（`GATEWAY_BASE_URL`，默认 `http://127.0.0.1:9005`），数据随 HTML 一起出来。没有客户端首帧，也就没有水合闪烁。

令牌这一半是顺带解决的。cookie 带 `httpOnly` 和 `sameSite: "lax"`：脚本读不到，XSS 拿不到令牌，CSRF 靠 SameSite 兜底。放 localStorage 等于把「能执行脚本」升级成「能长期冒充用户」，这两种危害不在一个量级。

失效判定要单独说。后端各服务返回的状态码并不统一——401、403 甚至 400 都出现过，但消息是同一句「当前用户不存在或访问令牌无效」。所以 `serverFetch` 不认状态码，认这句话：

```ts
const TOKEN_INVALID_MESSAGE = "当前用户不存在或访问令牌无效";

function isAuthExpired(status: number, message?: string): boolean {
  return status === 401 || message === TOKEN_INVALID_MESSAGE;
}
```

命中就清掉两个 cookie，跳 `/login?reason=expired`。按消息判定不好看，但它是对着后端现状写的：等各服务的状态码口径统一了，这段应该退回按状态码判断。

## 三、三道闸门

鉴权分三层，每层只处理自己的语义，给下一层留完整的裁决空间。

| 层 | 位置 | 管什么 | 不管什么 |
| --- | --- | --- | --- |
| edge | `apps/web/proxy.ts` | `PROTECTED_PREFIXES`（auth / contents / resumes / schedules / settings / tags）命中且会话失效 → 307 回首页 | 具体资源归谁 |
| 组件 | `(dashboard)/dashboard-shell.tsx` | `canAccessAuth` 不过就 `router.replace("/")`，水合完成前返回 `null` | 单条记录能不能看 |
| 按钮 | `components/permission.tsx` | `hasResourceAccess(user, "button.x.y")` 决定渲不渲染 | 请求会不会成功 |

`/contents/<id>` 单段路径在前两层都放行——公开阅读语义，可见性交给 auth 域的匿名访客 RBAC。这条豁免不能写成前缀匹配，只能匹配「一段」：`/contents/<id>/edit` 还是要登录的，正则 `^\/contents\/[^/]+$` 正好卡住这个边界。

![鉴权三层闸门：每层只做自己的裁决](assets/02-auth-gates.svg)

## 四、组合根：传输无关靠传参，不靠抽象

`lib/content-api.ts` 的核心就两行：

```ts
"use server";
const api = createContentApi(serverFetch);
```

`createContentApi` 收一个 fetch 实现，返回一整套请求函数。换传输就是换这个参数：服务端传 `serverFetch`，测试里传假的，将来若真需要浏览器直连，再传一个带凭证的 `fetch`。业务定义一行不改。

这就是「传输无关」的全部内容，没有依赖注入容器，也没有抽象工厂。代价是每个域要写一个这样的绑定文件；收益是这份绑定是唯一知道传输的地方。

## 五、按钮显隐不是权限

`hasResourceAccess` 只读 `user.resourceIds`，客户端可改、可伪造，绕过前端就没了。所以它的语义必须写死成「要不要先显示」，而不是「允不允许」。

这里有个故意留的口子：`resourceIds` 为 `undefined` 时直接放行。原因是老会话里没有资源信息，收紧会把尚未重新登录的用户锁在门外。这是一次有意识的放宽，代价是新权限上线后，老会话有一段时间看不到正确的显隐。能接受，是因为最终裁决在后端应用层的动作级校验——前端放行了，后端照样会拒。

把它理解成在前端复刻后端职责，就误读了这一层。前端分层真正买到的，是换传输、换框架时业务零改动。

## 六、写新页面先问三句

1. 这份数据服务端取还是客户端取——能不能直出，有没有必要等水合；
2. 这个显隐是真权限还是假 UX——绕过前端之后，后端拦不拦得住；
3. 这份请求定义住 `packages/domains` 还是页面本地——会不会有第二个传输来复用它。

第三问最容易被跳过。一个只用一次、只在一个页面用的请求，放页面本地没有错；判断标准是「有没有第二个调用方」，不是「够不够整齐」。
