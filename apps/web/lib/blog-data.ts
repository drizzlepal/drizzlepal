// Static sample data for the personal-blog homepage. The blog is a public,
// unauthenticated landing page, so post content lives here instead of hitting
// the (login-only) Content service.

export interface BlogPost {
  slug: string;
  title: string;
  summary: string;
  date: string;
  tags: string[];
  readingMinutes: number;
  body: string;
}

export const BLOG_AUTHOR = "Song Yu";

export const BLOG_DESCRIPTION =
  "记录工程实践、产品思考与日常随笔的个人博客";

const POSTS: BlogPost[] = [
  {
    slug: "session-expiry-design",
    title: "会话过期时间该如何设计？",
    summary:
      "一次线上问题引出的话题：当一套系统同时出现几分钟、几小时、几天、三十天的过期时间，用户感知到的“登录多久失效”其实是其中最痛的那一条。",
    date: "2026-09-08",
    tags: ["架构", "认证", "产品"],
    readingMinutes: 7,
    body: `### 从一次“设置不生效”说起

上周排查了一个问题：管理员在后台把“认证过期时间”改成 1 分钟，等了一晚上发现好像一点用处都没有。翻代码才明白，那 1 分钟只约束了后端存在 Redis 里的一条会话记录；而真正决定“要不要重新登录”的访问令牌，写死是 15 分钟，刷新令牌写死 30 天，前端浏览器 cookie 又另有自己的一套 12 小时。

> 一条设置，五六个入口，互不相通。

### 只有一个“过期”可能还不够

用户心智里只有一个概念：登录多久之后失效。但工程实现上至少拆成了三层：

- **访问令牌**：短，用于每次请求鉴权，泄露面最小；
- **刷新令牌**：长，用于静默续期，让体验连贯；
- **会话记录**：服务端状态，是续期的最终依据。

设计的关键是让“用户可感知的会话时长”成为最短泄压阀：把所有令牌的生命周期都**夹在**系统会话过期之前，而不是各自为政。

### 先统一语义，再谈细节

这次改动做了一件很朴素的事：所有令牌的到期时间，都**不得晚于**会话到期时间。默认配置下行为不变；管理员把会话调小，访问令牌、刷新令牌、浏览器 cookie 跟着一起收紧。从那以后，“认证过期时间”才算真正有了用户能看懂的含义。

### 一些值得再想的点

1. **静默续期 vs 强制重登**：停留超过访问令牌生命周期，下次操作是自动续期还是直接踢人？前者体验好，后者更安全，通常要结合“敏感度”来定。
2. **并发续期**：刷新令牌通常是一次性的，两个请求同时续期会互相作废，需要合并去重。
3. **可观测**：把“真实过期时长”算给用户看之前，先在 Metrics 里看到它为妙。`,
  },
  {
    slug: "monorepo-pitfalls",
    title: "Monorepo 里最容易踩的五个坑",
    summary:
      "从 npm workspaces 到 pnpm + Turborepo，从“反正都是第一个装包的人负责”到完整的构建缓存。踩过的坑比想象中的多。",
    date: "2026-08-27",
    tags: ["工程化", "前端", "Monorepo"],
    readingMinutes: 6,
    body: `### 1. 隐式依赖

\`app\` 里直接 import 了 \`worker\` 内部目录，而没有把 \`worker\` 声明为依赖。本地一切正常，CI 重新安装依赖后当场报错。

解法：依赖必须声明、允许 import 的面必须由包的 exports 边界控制。

### 2. 全局状态在 package 之间复制了两份

某个工具函数在不同包里被复制粘贴，某天改了 A 忘了 B，线上 B 还在用老行为。这比隐式依赖更难发现。

解法：把共用的那名儿放到一个 \`@workspace/commons\` 里，享受类型与测试。

### 3. 类型检查只管得了一个包

根目录跑完 build 觉得万事大吉，某子包的类型已经悄悄坏了。单包类型检查、lint 要进预检。

### 4. 测试只发现了本地包

\`test\` 脚本只认自己的目录，某个共享包的回归根本没人跑。解法：根工作流统一收集各包的测试并纳入门禁。

### 5. 包管理器版本漂移

有人用 npm，有人用 yarn，lock 文件互相覆盖。解法就一条：全仓锁一个工具链，靠 mise / asdf 这类版本管理器来统一。

> 同样的问题，这次就不再重复踩。`,
  },
  {
    slug: "jwt-exp-decoding-on-edge",
    title: "不验签也能读 JWT 的 exp？聊聊边缘代理的会话续期",
    summary:
      "在中间件/边缘里做自动续期时，没有私钥也能读 payload 里的过期时间。代价是信任模型的变化，值得单独说清楚。",
    date: "2026-08-11",
    tags: ["认证", "JWT", "中间件"],
    readingMinutes: 8,
    body: `### 边缘代理为什么要看 exp

一旦在网关或 Next.js 的中间件里做“过期自动续期”，就需要在不持有密钥的前提下判断令牌是否快过期。JWT 的 payload 是 base64url，谁都能解码，签名才是校验用的。于是读 exp 成了可行方案。

### 读 exp 与验签是两回事

- 读 exp：随便谁都能做，决定的是“要不要发起一次刷新”；
- 验签：只有持有密钥的服务能确认令牌没被篡改。

中间件读 exp 只做预处理，真正的鉴权交给后端——这个信任边界要守住：不能用中间件的“过期判断”替代后端的验证，篡改过的 exp 会被后端拦下。

### 续期时的并发问题

刷新令牌大多是一次性（旋转）的。两个请求同时拿着同一个刷新令牌去续，第一个成功会把第二个作废。要么在网关层面按刷新令牌合并并发，要么让续期接口本身支持并发窗口。

### 从“能读”到“该读”

读 exp 是手段，真正的目标是把“过期自动续期”做成用户无感知的体验：访问令牌即将失效时静默换新，刷新令牌失效才需要重新登录。`,
  },
  {
    slug: "daily-notes",
    title: "随手记：开发环境里那些反直觉的小事",
    summary:
      "端口 3000 被占、Redis 6379 打不开、eslint 0 error 却跑不过 CI——开发环境最容易花掉整个下午。",
    date: "2026-07-30",
    tags: ["随笔", "开发"],
    readingMinutes: 4,
    body: `### 不是 6379

“Redis 明明起了，为什么连不上？”十有八九是挂了个自定义端口。Redis Cluster 六个节点各有端口，配置文件里看的是 6379，实际跑的是 7100~7106 或者 17379~17384。先 \`redis-cli -p\` 遍历一遍，比改半天配置快。

### 端口被占用不代表进程还活着

被占用的端口可能属于一个残留的僵尸进程。\`ss -tlnp\` 看清楚 PID 再动手，不然只是同一个进程被杀两遍。

### “本地好了”和“CI 好了”不是一回事

本地开发小绿点，不代表构建能过。output standalone、E2E 才是产出物。被忽视的那一条，往往就是周五晚上。

> 开发环境的反直觉，本质是“环境差异”的反直觉。`,
  },
];

export function getAllBlogPosts(): BlogPost[] {
  return [...POSTS].sort((a, b) => (a.date < b.date ? 1 : -1));
}

export function getBlogPostBySlug(slug: string): BlogPost | undefined {
  return POSTS.find((post) => post.slug === slug);
}

export function formatBlogDate(date: string): string {
  const parsed = new Date(`${date}T00:00:00`);
  if (Number.isNaN(parsed.getTime())) return date;
  return parsed.toLocaleDateString("zh-CN", {
    year: "numeric",
    month: "long",
    day: "numeric",
  });
}