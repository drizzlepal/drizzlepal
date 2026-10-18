---
name: jenkins
description: Operate this repo's Jenkins — REST API access (crumb + cookie jar), triggering jobs, polling build results, reading console logs, checking credentials, and fixing Jenkinsfile/Groovy pipeline errors. Use when the user mentions Jenkins, Jenkinsfile, 发版/部署流水线, buildWithParameters, crumb, consoleText, pipeline NotSerializableException, or asks to run/verify backend-release-*, frontend-release-*, deploy-*, *-ci, backend-sonar jobs.
---

# Jenkins 操作

本仓库的 Jenkins 是**宿主服务**，不是容器。只有 `sudo` 启动/重启需要人工，其余全部可脚本化。

## 环境事实

| 项 | 值 |
|---|---|
| URL | `http://127.0.0.1:18880` |
| 启动 | `sudo /etc/init.d/jenkins start`（**需要用户手动执行**，AI 没有可用 sudo 密码，不要反复试） |
| JENKINS_HOME | `infrastructure/docker/developments/data/jenkins` |
| war | `/usr/share/java/jenkins.war` |
| executors | 2（并行触发多个 job 会排队） |
| 用户名/密码 | 见 `infrastructure/jenkins/setup-host-jenkins.sh` |

Job 体系（44 个）：`<stack>-ci-<app>` → `<stack>-release-<app>` → `deploy-<stack>-<app>`，其中 `stack ∈ {backend, frontend}`，外加 `backend-sonar`、`drizzlepal-backend`。

## 一、API 访问：认证 + crumb（最容易错）

POST 类操作（触发、停止）必须带 **CSRF crumb**，且 crumb 与 POST 必须用**同一个 cookie jar**，否则 403 `No valid crumb`。

```bash
J=http://127.0.0.1:18880; JAR=/tmp/opencode/.jpw; rm -f "$JAR"
CRUMB=$(curl -s -c "$JAR" -u admin:PASS \
  "$J/crumbIssuer/api/xml?xpath=concat(//crumbRequestField,%22:%22,//crumb)")
# 触发时同时带 -b 和 -c 指向同一个 jar
curl -s -b "$JAR" -c "$JAR" -u admin:PASS -H "$CRUMB" \
  -X POST "$J/job/<name>/buildWithParameters" -o /dev/null -w "%{http_code}"
```

- 凭据查询：`GET /credentials/store/system/domain/_/api/json?tree=credentials\[id\]`
- 本仓库引用的 credential id：`gitea-scm`、`nexus-docker`、`sonar-token`
- 密码用完删掉 cookie jar 文件

## 二、触发：`/build` vs `/buildWithParameters`

**参数化任务用 `/build` 会返回 400**。判定方式：先看 job 是否参数化，

```bash
curl -s -u admin:PASS "$J/job/<name>/api/json?tree=property\[parameterDefinitions\[name\]\]"
```

只要返回里有 `parameterDefinitions`，就必须用 `buildWithParameters`；无参数的任务用 `/build`。成功返回 **201**。

触发后 **`lastBuild` 不会立刻变**——201 只代表入队。要先看队列，等它派发：

```bash
curl -s -u admin:PASS "$J/queue/api/json?tree=items\[id,task\[name\]\]"
# 此时 lastBuild 仍是旧的，别据此判断触发失败
```

### 触发后的构建号定位（**不要用 `nextBuildNumber`**）

实测（2026-10-18）：触发后立即读 `nextBuildNumber` 得到 58，但实际创建的构建是 **#57**——`nextBuildNumber` 触发后含义是"下一个"（构建已创建时 = 目标号+1；还在队列时 = 目标号），**两种情况都不能直接当构建号用**。拿它当构建号去查 → 404 → 全是 HTML 页 → 误判"流水线都报错了"。

正确流程：

```bash
# 1) 触发前记住当前 lastBuild 号
PREV=$(curl -s -u admin:PASS "$J/job/<name>/lastBuild/api/json" | python3 -c "import sys,json;print(json.load(sys.stdin)['number'])")
# 2) 触发（201）
# 3) 目标构建号 = PREV+1，直接轮询它
curl -s -u admin:PASS "$J/job/<name>/$((PREV+1))/api/json?tree=building,result,duration"
# HTTP 200 + building:true → 已在跑；HTTP 404 → 还在队列没创建号（继续等）
# 4) 保险：等出结果后 grep consoleText 里的版本号（如 1.5.6）确认参数没触发错
```

## 三、轮询到结束

读 JSON 的 `building` 字段，**不要**用日志关键字或 HTTP 状态判断：

```bash
curl -s -u admin:PASS "$J/job/<name>/<n>/api/json?tree=building,result,duration"
# building:true → 还在跑；building:false 时 result 才有效（SUCCESS/FAILURE/ABORTED）
```

多 job 并行轮询的模板（`<name>:<buildNumber>` 成对）：

```bash
for spec in "backend-release-bootstrap:22" "frontend-release-web:29"; do
  b="${spec%%:*}"; n="${spec##*:}"
  r=$(curl -s -u admin:PASS "$J/job/$b/$n/api/json?tree=building,result")
  echo "$b [$r]"
done
```

`result` 只在 `building:false` 时出现，脚本里别对 `building:true` 的响应取 `result`。

**轮询脚本必须 fail-fast，不许吞错空转**（2026-10-18 实测教训）：

- 不要在循环里 `2>/dev/null` 吞掉 curl/解析错误再 `sleep`——有一次错误被吞、60 轮全空转 20 分钟，屏幕上看起来还像"全报错"。
- 每轮先 `-w "%{http_code}"` 拿状态码；**非 200 立即 break** 重新定位（多半是构建号错了，回看上一节的 `PREV+1` 口径）。
- 构建号不存在时 Jenkins 返回 **`HTTP 404 + 完整 HTML 404 页面`**（内含海量 SVG path 数据）；`api/json` 对不存在的构建也返回 HTML 而非 JSON。看到 `<!DOCTYPE html>` 就该意识到构建号/资源不对，**不要去 grep 这段 HTML**（SVG 路径数据里有 "version" 等假阳性匹配，纯噪音）。
- `?tree=` 的嵌套参数在某些 shell 引号嵌套下会返回**空 body（200）**。状态类轮询直接用不带 tree 的 `api/json` 全量解析最稳；非要 tree 时整个 URL 用单引号包住。

## 四、读日志

```bash
curl -s -u admin:PASS "$J/job/<name>/<n>/consoleText"
```

常用 grep 集（发版/部署通用）：

```bash
grep -E "版本来源|==> commit|==> 镜像|幂等|已创建并推送标签|digest: sha256|Pushed|FAILURE|ERROR|Started Drizzlepal"
```

## 五、发版 job 的约定

版本来源与标签规范（**已与 Maven / package.json 对齐**）：

| 栈 | 版本字段 | 去 `-SNAPSHOT` | git tag | 额外镜像 tag |
|---|---|---|---|---|
| backend | `backend/pom.xml` `<revision>` | 是 | `<app>-v<version>` | `sha-<短7位>` |
| frontend | `frontend/apps/<app>/package.json` `version` | 不适用 | `<app>-v<version>` | `sha-<短7位>` |

镜像三 tag：`<version>` / `sha-<commit7>` / `latest`，五个 OCI label：`title`、`version`、`revision`、`source`、`ref.name`（`ref.name` = git tag）。

**幂等语义**：tag 已存在且指向同一 commit → 打印 `标签 xxx 已存在且指向同一 commit，幂等跳过（继续推镜像）` 并继续 push；指向不同 commit 则会失败。这是有意设计，**重跑 job 是安全的**，可用于验证幂等分支。

一个 job 里通常只会走两条分支之一（tag 已存在 vs `已创建并推送标签`），要覆盖两条分支得跑两个不同版本的 job。

### 写 Jenkinsfile 时必踩的两个 Groovy 坑

1. **`NotSerializableException: java.util.regex.Matcher`**
   在带 `sh`/`step` 调用的闭包里调 `=~` / `find()` / `group()`，Matcher 被捕获进 CPS 序列化快照就炸。
   **修法**：把正则解析抽成一个**不含任何 step 调用**的纯方法，只传字符串进、返回值出。

   ```groovy
   // ✗ 错
   def v = sh(script: "cat pom.xml", returnStdout: true)
   def m = v =~ /<revision>(.+)<\/revision>/   // step 之后立刻用正则 → 可能中招
   // ✓ 对
   def pomRevision(String xml) { def m = xml =~ /<revision>(.+)<\/revision>/; m ? m[0][1] : "" }
   ```

2. **Groovy 位置参数与命名参数不能混用**
   `readFile file: 'x', encoding: 'UTF-8'` 这类写法在某些上下文会报参数解析错误。
   **修法**：先 `def t = readFile file: '...'` 再把 `t` 作为位置参数传给自定义方法，方法签名用普通形参。

3. **提交前过一遍 linter**——上述两类问题 linter 都能抓出来。改完 Jenkinsfile 必须 lint 再提交，不要靠跑一次真构建去发现语法/序列化错误（一次构建要几分钟）。

## 六、跑完后验证产物

tag 校验要取**peeled commit**（Gitea 返回的是 annotated tag 对象 sha，不是 commit）：

```bash
# 1) ref → tag 对象 sha
curl -s "http://127.0.0.1:13080/api/v1/repos/drizzlepal/<repo>/git/refs/tags/<tag>" \
 | grep -oE '"sha":"[0-9a-f]{40}"' | head -1
# 2) tag 对象 → commit sha（用上一步的结果）
curl -s "http://127.0.0.1:13080/api/v1/repos/drizzlepal/<repo>/git/tags/<tag_object_sha>" \
 | grep -oE '"sha":"[0-9a-f]{40}"' | tail -1
```

镜像标签列表：`GET http://127.0.0.1:18082/v2/<namespace>/<name>/tags/list`（带 Nexus basic auth）。

**OCI label 要走三层**：manifest 实际是 `image.index.v1+json`（多架构），直接 grep manifest 拿不到 label；必须 index → amd64 manifest → config blob。本机**没有 `jq`、没有 `python3`**，有 `node`，用它：

```bash
NW=$(grep -oE "^NEXUS_ADMIN_PASSWORD=.*" infrastructure/docker/developments/.env | cut -d= -f2- | tr -d '"'"'"'\r')
export A="admin:$NW"
node -e '
const h="Basic "+Buffer.from(process.env.A).toString("base64");
const B="http://127.0.0.1:18082/v2/drizzlepal/";
const get=async(u,a)=>(await fetch(u,{headers:{authorization:h,...(a?{accept:a}:{})}})).json();
(async()=>{
  for(const [name,tag] of [["bootstrap","1.0.0"],["web","2.0.0"]]){
    const idx=await get(B+name+"/manifests/"+tag);
    const man=await get(B+name+"/manifests/"+idx.manifests.find(m=>m.platform?.architecture==="amd64").digest);
    const cfg=await get(B+name+"/blobs/"+man.config.digest);
    console.log(name,tag,cfg.config.Labels);
  }
})()'
```

## 七、跑 job 前的前置检查

按顺序确认，**缺哪个就先补哪个**：

1. Jenkins 18880 → `/login` 200（不通 → 让用户 `sudo /etc/init.d/jenkins start`）
2. Nexus：UI/API 口 **18081** `/service/rest/v1/status` 200；Docker 口 **18082** `/v2/` 401 是正常的
   （`18082` 是 Docker connector，直连 REST API 返回 `400 Not a Docker request` **是预期行为，不是故障**）
3. Gitea **13080** `/api/v1/version` 200
4. 目标 job `lastBuild.building == false`，`queue` 为空
5. 若 job 会跑测试/部署：先按基础设施健康逐项检查（见 `infrastructure/AGENTS.md`）

## 八、部署后数据验证：PG 直连与 auth RBAC 缓存坑

### PG 直连口径（发版后查 seed/数据落库用）

| 项 | 值 |
|---|---|
| 容器 | `dev-pg18-ha-node1`（备 `dev-pg18-ha-node2`，容器内端口 **15440**；宿主经 haproxy VIP 口 **15450**，backend JDBC URL 里写的 15450/`currentSchema=auth` **与实际不符**）|
| 库/表位置 | `postgres` 库的 **`public` schema**（users/roles/permissions/resources/user_roles/role_permissions/contents 等都在 public，别按 env 里的 `currentSchema=auth` 去查 auth schema）|
| 密码 | `.env` 的 `POSTGRES18_PASSWORD=DevPg@123456` |

```bash
docker exec dev-pg18-ha-node1 sh -c \
  'PGPASSWORD="DevPg@123456" psql -h 127.0.0.1 -p 15440 -U devuser -d postgres -tAc "SELECT 1"'
```

宿主机没有 psql；注意 5432/5433 全部不是 PG（ listen 15440），别浪费时间试常规端口。

### auth RBAC 权限缓存：**改 SQL 不生效，要重启**

`CachingAuthQueryRepository` / `CachingAuthorizationService` 用进程内 `LocalCacheManager`（ConcurrentMap）按用户缓存角色/权限/资源集合与最终判定。实测：DELETE `role_permissions` 里匿名角色的绑定后，后续请求**仍然 200**（缓存命中）；`docker restart drizzlepal-backend-bootstrap` 后立刻变 403 `AccessDenied`。

- 黑盒验证 RBAC 开关：改 SQL → **重启后端** → 验证；恢复 SQL → 再重启。
- 运营态切换权限：走认证中心 UI/API（内部有 `PermissionCachePortImpl` 缓存失效），**不要直连改库**。

（顺带：验证匿名读时可以用 `docker restart` 触发缓存失效，全程无需代码变更。）

## Liquibase 5.0.1 seed 语法三坑（都真实翻过车）

1. **`<sql>` 体禁用命名 dollar-quote（`$md$…$md$`）**：PG JDBC `replaceProcessing` 只认 `$$`，命名 tag 直接 `Unterminated dollar quote … Expected terminating $$` → 启动失败。正文类长文本一律用普通单引号字符串，且正文里避免 ASCII 撇号（`''` 转义易错）。
2. **`runOnError` 属性不被 allowed**：`cvc-complex-type.3.2.2: Attribute 'runOnError' is not allowed`（xsi 校验严格）。changeset 属性只用白名单里的（id/author/failOnError 等）。解析失败发生在执行前，库未动，文件可原地修（但镜像 tag 已占用仍要 bump 版本重发）。
3. **changeset 文件合并惯例（2026-10）**：每域 changelog 收敛为 master/schema/seed 三文件。旧文件的 changeset 搬入 schema（DDL）/seed（数据）时 id/author 原样保留；若存在已执行环境，必须补 `logicalFilePath="<旧文件路径>"`，否则旧环境按 (id, author, filename) 识别为**新变更会重跑一遍**；配合整库重建（删 PG 数据目录再 deploy）可免。
4. **整库重建验证配方**：`dev.sh down postgres-18-ha` → 用一次性 postgres 容器删数据目录（`docker run --rm -v <abs>/developments/data/pg18-ha:/d postgres:18.1 rm -rf /d/node1 /d/node2`；目录 root 属主，宿主无 sudo 时用容器删）→ `dev.sh up postgres-18-ha`（node1 initdb 自动建 replicator；node2 standby 脚本 basebackup；haproxy RW 15450 / RO 15451）→ deploy bootstrap（就绪闸门=全量 Liquibase 回放验收）。连通性验证：haproxy 容器内无 psql，用 `docker exec dev-pg18-ha-node1 psql -h 127.0.0.1 -p 15450`。删库重放后 admin 登录=种子 `admin/Admin@123456`。
3. **写完后必须事务内预检**：把 `<sql>` 文本抽出来，`BEGIN; …statements…; ROLLBACK;` 过一遍 psql（容器直连 15440），同时用脚本扫「SQL 撇号奇偶 + 语句分隔符 `;` 数量」（正文里出现 ASCII 分号会被 Liquibase 切成多条语句导致伪 SQL 片段入库）。XML 校验用 ElementTree 只查良构不查 schema——schema 级错误只能靠启动时的报错或预检兜住。

## 端口速查

`8080` 无 · `13000` web · `13001` ui-docs · `13010` med-go · `13011` 前端统一入口 nginx · `13080` Gitea · `15440` PG node 直连（容器内）/`15450` PG haproxy（宿主） · `18081` Nexus UI/API · `18082` Nexus Docker · `18880` **Jenkins** · `9005` 后端单体
