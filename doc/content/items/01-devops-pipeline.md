# DevOps 工具链：Jenkins 三级流水线与制品治理

> 归档自 `content-011`｜标签：工程实践、运维排障

发版这件事，最怕的不是失败，是「说不清」。同一个版本号，昨天构建出来的镜像和今天的不一样；绿色 SUCCESS 的流水线，部署起来却启动不了；生产上没人敢按下 deploy 键，因为没人能回答「这次到底上了什么」。本仓的 Jenkins 有 44 个 job，我把它们收敛成 ci → release → deploy 三级，就是想把这三个「说不清」变成可判定的事实。

## 一、三级各自承诺什么

流水线分级不是排版偏好，是三种性质不同的承诺必须分开承重。

**ci 承诺「代码可检」**：lint、单元测试、编译、Checkstyle/PMD/SpotBugs、JaCoCo 覆盖率门禁。它的产物只有结论，没有制品——这里失败，说明代码还没资格变成可部署的东西。

**release 承诺「制品可复现」**：版本源、git tag、镜像指纹、漏洞阈值。它产出的是能长期存在、且能对应回某一 commit 的镜像。

**deploy 承诺「服务可就绪」**：按镜像重建容器，然后等就绪检查通过。

这三层最典型的越界是「在 deploy 里补测试」。一旦允许，deploy 的语义就从「部署」退化成「碰运气的部署」，而且它每补一次，ci 的可信度就掉一格——反正后面还有一层会挡。级与级的边界，是用「谁负责在失败时喊停」来划的，不是用阶段数量来划的。

| 栈 | 版本唯一来源 | git tag | 镜像 |
| --- | --- | --- | --- |
| backend | `backend/pom.xml` 的 `<revision>`（flatten 插件固化到产物 pom） | `<svc>-v<version>` | `drizzlepal/<svc>` |
| frontend | `apps/<app>/package.json` 的 `version` | `<app>-v<version>` | 同口径 |

根 `package.json` 的版本只是参考值，不作为发版依据——一个 monorepo 里十几个 app 共用一个根版本，等于没有版本。

![Jenkins 三级流水线与门禁](assets/01-pipeline.svg)

## 二、三类翻车，三条纪律

这条流水线上的每条纪律，都是被某次事故按着头写下来的。

**镜像 tag 被占用。** 版本号是可变引用，同一串字符可以被推两次。如果第二次推的 commit 不一样，历史环境重拉一次就变成面目全非的镜像，而且没有任何日志会告诉你「镜像变了」。所以约定：tag 冲突宁可再 bump 一个版本，绝不覆盖。要做到这一点，release 里必须显式判定，而不是依赖 registry 的默认行为：

```bash
# 已存在且指向同一 commit → 跳过打 tag，继续推镜像（重跑 job 必须 safe）
# 已存在但指向不同 commit → 直接失败
existing=$(git rev-parse -q --verify "refs/tags/${TAG}" || true)
if [ -n "$existing" ] && [ "$existing" != "$GIT_COMMIT" ]; then
  echo "tag ${TAG} 已指向 ${existing}，与本次 ${GIT_COMMIT} 不一致，拒绝覆盖"; exit 1
fi
```

**增量编译的假 SUCCESS。** 有一次改完资源文件，构建全绿，服务启动即失败——增量编译留下了旧的 class 或旧资源。所以关键变更一律 `clean` 全量验证。代价是每次多花几分钟，收益是「绿了就真的绿」。

**Liquibase 语法坑。** dollar-quote（`$$`）和非法 changeset 属性，都能让容器起来、应用起不来。这类问题必须在就绪闸门处被拦下，而不是留在生产里安静腐烂。

三条纪律指向同一句话：**工具链的职责，是把团队惯例升级成可判定的机器事实。**

## 三、制品治理四件套

release 这一段是整个工具链最值得打磨的地方，它做四件事：

1. **版本只从源文件读。** 参数化触发只允许补必要的运行时变量，版本号由 `pom.xml` 的 `revision` 或 `package.json` 的 `version` 决定，禁止手工传入——手输的版本号迟早会和工作区里的代码对不上。
2. **tag 幂等。** 见上一节：同 commit 重跑安全，不同 commit 直接失败。
3. **三 tag + 五 label。** 镜像同时打 `<version>`、`sha-<commit7>`、`latest`；OCI label 写 `title`、`version`、`revision`、`source`、`ref.name`。三个 tag 各有职责：`<version>` 供人读，`sha-<commit>` 供机器定位到唯一 commit，`latest` 只用于本地体验。要真正钉住镜像，生产里该用 digest（`image@sha256:...`）而不是 tag——tag 可以重写，digest 不能。
4. **漏洞阈值阻断。** Trivy 扫 CRITICAL 并阻断构建，`--ignore-unfixed` 跳过「官方还没修」的漏洞，避免团队被无法处理的问题长期卡住；漏洞库经 Nexus 缓存，CI 不裸连公网。

deploy 按 `IMAGE_TAG` 重建容器，然后验收就绪：后端 9005 起来了但健康检查未达成就判 FAILURE。这个闸门是流水线最后的良心——「容器在跑」和「服务能用」是两件事，前者机器能看，后者只有探针能看。

![release 制品治理：版本、tag、指纹与阈值](assets/01-release-gate.svg)

## 四、这笔账怎么算

「绝不覆盖 tag」常让人不舒服：版本号没赶上，还得再 bump 一次。但把两边的代价摆在一起就清楚了——滥用 tag 的自由，兑换的是某天三小时的环境追查；再 bump 一次的成本是几秒钟的决定。

确定性是有价的，而且它通常便宜得惊人。

## 五、每次发版三查

1. 版本源改了吗（`pom.xml` 的 `revision` / `package.json` 的 `version`）；
2. 目标 tag 指向的 commit 对不对；
3. 子树推了吗——先推子树、再触发 job、最后看就绪。

第三条是本仓最容易被忽略的：主仓提交了，子树没推，Jenkins 拉到的还是旧代码，于是流水线红得莫名其妙。它是 release 失败排查的第一死因。
