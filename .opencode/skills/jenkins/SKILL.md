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

## 端口速查

`8080` 无 · `13000` web · `13001` ui-docs · `13010` med-go · `13011` 前端统一入口 nginx · `13080` Gitea · `18081` Nexus UI/API · `18082` Nexus Docker · `18880` **Jenkins** · `9005` 后端单体
