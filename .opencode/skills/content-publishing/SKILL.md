---
name: content-publishing
description: 产出并发布技术文章到内容管理系统：去 AI 味写作规范、draw.io 明暗主题自适应 SVG 配图标准、以及用脚本导入/更新并验证内容。当用户要求写文章/技术博客/复盘/教程、润色或去 AI 腔、给文章配图/改图/统一明暗主题 SVG、或把 doc/content/items 下的文章导入/更新到内容系统时使用。
---

# 内容生产与发布（content-publishing）

把「定选题 → 写正文 → 配图 → 校验 → 导入内容系统 → 提交推送」串成可复现的流程。工程约定同时遵守根目录 `AGENTS.md`。

参考成品：
- 正文与配图：`doc/content/items/java-memory-model-comprehensive-guide.md`（9 张图）
- 正文与配图：`doc/content/items/messaging-queue-comprehensive-guide.md`（8 张图）

## 0. 产物与目录约定

- 正文：`doc/content/items/<slug>.md`，`slug` 用小写 ASCII kebab-case。
- 配图：`doc/content/items/assets/<prefix>-<nn>-<topic>.drawio.svg`，`prefix` 与文章主题一致，`nn` 为两位序号。
- 正文只写相对路径 `![图的描述](assets/xxx.drawio.svg)`；导入脚本会改写为后端附件代理地址 `/api/contents/<id>/attachments/<aid>/raw`。
- 统一使用 `.drawio.svg`（内嵌可编辑 draw.io 源），不要产出 PNG 或手写 SVG。

### 文件头格式（导入解析器强约束）

`scripts/import-content-items.py` 按固定规则解析，不能随意改：

1. 第一行必须是一级标题 `# ...`。
2. 标题后第一个 `>` 引用行必须是元信息行，且匹配：
   `> 归档自 \`drizzlepal-tech-blog\` | 标签：标签1、标签2`
   - 标签用 `、` `,` `，` 分隔；`归档自` 部分可省略，但 `标签：` 必须有。
   - 元信息行之前不能出现其他 `>` 引用行，否则标签会解析为空。
3. 摘要自动取正文中第一个非标题、非图片、非引用、非列表、非表格、非代码块的段落（最多 160 字）。把开头第一段写成能独立成立的摘要。
4. 正文推荐结构：开头（现象/痛点 → 本文解决什么问题 → 阅读路线）→ 编号章节（`## 一、`、`### 1.1`）→ 小结/自检清单。
5. 标题层级最多 3 级（`#` / `##` / `###`），不写 `####`；同级并列不要只留一个；缩写首次出现给全称和简要解释。

## 1. 写作与去 AI 味

去 AI 味参考 qu-ai-wei 方法论（`references/pattern-catalog.md` 的八个模式族），核心原则：**改表达，保留作者对每件事的原判断；先找到一两句最像作者自己写的话，改动别处时用它们校准语气、称呼和节奏。**

### 仲裁顺序（冲突时前项优先）

1. 事实、原意、作者判断及强度、引用绑定和逻辑关系。
2. 用户指定的用途、语体、编辑范围和受保护文字。
3. 作者真实声口、判断、感受、不确定性和圈层表达。
4. 自然的简体中文表达与阅读顺序。
5. 原句式、原段序、标题和格式。

不编造事实、因果、经历、观点、例子或结果。排除一种归因，不排除其他联系。

### 先谋篇

- 动笔前定三件事：读者是谁、读完能解决什么问题、章节主线怎么递进。长篇先给大纲/结构卡片确认（用户明确要求直接成稿时除外）。
- 事实优先：版本、数字、性能、代码、日志、实测才写；不编造数据、引用、经历。不确定的内容写「待确认」或直接问用户。
- 内容不足时先补机制（是什么 → 为什么 → 怎么用 → 边界/坑），不要用形容词和排比凑长度。

### 执行完整重写（6 步）

1. **辨认不能改的意思**：把人物、时地、动作、数字、来源和术语列成信息账本；把主张与依据、反例、条件和结论配对。圈完整引文，再分句。哪句话能重说，哪句话只能改衔接，要先判定清楚。
2. **扫描八个模式族**：按下表找出值得动的段落；读来已经顺畅的段落保留。
3. **按读者的阅读顺序重组**：一处讲清一件事，下一句接住读者此刻最自然的疑问。不把疑问写成一串设问。先写具体的人和事，删去重复预告和总结；标题尽量给出答案。
4. **用作者自己的话写顺句子**：顺着前一句的话题下笔，先试着拿掉套在动作外面的那层话。让动词挨着它真正支配的对象。制度、机制、分工和技术动作保留原词。词语朴素准确就留着，不硬换，不添网语、幽默或经历。
5. **处理逻辑风险**：关键事实冲突、缺失，无法安全交稿时先问清。结论超出证据时，正文不加批注。
6. **全文复扫**：逐人对照原稿和成稿，查因果、影响方向、否定范围、优先级、先后和独立例子；最后只看成稿，哪句话还得回头找条件、停下来猜指代，就修那一句。

### 八个模式族检查表（值得动的段落）

| 模式族 | 典型结构 | 何时值得改 | 保护条件 |
|---|---|---|---|
| 内容真实性与具体性 | 同一判断换词复述；「相关领域、广泛影响」泛化；由普通事实跳到里程碑 | 删去句子后只减少篇幅，不减少事实；抽象词取代已有具体信息；评价超出原文事实支持 | 必要定义、教学分解、风险解释；原文确实只给出范围时不补造细节 |
| 证据、推论与结论强度 | 「看似 X，本质 Y」「这意味着→这说明→进一步」；时间先后写成因果 | 连接词增加但信息没推进；关系无法从原文证据推出 | 真实演绎步骤；作者明确主张属于原意，不能静默改正 |
| 篇章组织与信息推进 | 「基于你的需求」「下面将从三方面」；开头复述任务；每段同长度同首句 | 正文开始前只复述任务；分类混用尺度；段落边界服从外观 | 正式摘要、步骤、参数、责任分工、真实分类 |
| 简体中文句法与语序 | 「在……背景下/基于……」叠加修饰过载；重复「它/该/其」、连续被字句；破折号分号反复承担句法关系 | 读者需要回看才能找到谁做了什么；指代机械 | 法律/公文/技术定义中的前置条件；消歧所需专名；责任明确的被动 |
| 词汇搭配、抽象密度与语义复现 | 相邻句重复名词动词；「进行/实现/推动＋抽象名词」；「可能、或许、通常」连续叠加 | 重复不承担强调/消歧/跨段重启；行动者和动作被埋；多个限定表达同一不确定程度 | 关键术语、法律全称、刻意复沓；学术/公文/法律中的稳定术语 |
| 修辞、节奏与表现形式 | 「不是而是、并非只是」对称骨架；三个形容词动词身份整齐排列；连续句长度接近 | 结构抽象对称反复；项目近义尺度不同；阅读节奏僵硬 | 真实引用、固定定义、事实纠错、真实完整清单 |
| 受众、体裁、平台与交互残留 | 「您/你可能/大家都」机械出现；百科正文带聊天礼貌；每点「粗体标签：解释」 | 与目标受众体裁不符；格式只为显得完整不帮助检索 | 客服/教程/演讲真实互动；步骤、参数、责任矩阵、数据对照 |
| 来源、引用与事实一致性 | 知识截止声明、提示词回声、`[姓名]/XX/待补链接`；引用离开支持对象 | 单次即可处理；文内陈述和来源不再一一对应 | 教学示例变量、真实匿名标记、用户要求保留的模板槽位 |

### 禁止 / 高风险 AI 腔模式（正则自检）

以下模式必须消除或降到阈值以下；交付前用正则自检：

```bash
grep -nE '——|\*\*[^*]+\*\*：|不是.{0,25}而是|八股|速刷|必背|值得注意的是|综上所述|众所周知|不难发现|显而易见|总而言之|换句话说|本质上|让我们|随着.*发展|在当今时代|赋能|闭环|极致' doc/content/items/<slug>.md
```

| 模式 | 标准 |
| --- | --- |
| 破折号插入语 `——` 堆叠 | 近乎为 0（每千行 ≤ 1）；改用逗号、冒号或断句 |
| 段首「**加粗小标题**：解释」提纲腔 | 0；写成完整句子，加粗只用于段内关键结论 |
| 「不是 X，而是 Y」对照句 | 每篇最多 1 处，只保留真正的技术对比 |
| 应试/营销黑话（八股、速刷、必背、面试题、赋能、闭环、极致） | 0；用户明确要面试内容时除外 |
| 面试相关内容（面试题、面试准备、必背知识点等） | 禁止直接出现；必须改写为「常见问题与场景化问答」（FAQ + 场景），每条包含“问题/场景 → 分析 → 解决思路” |
| 机械枚举（首先/其次/最后连用） | 避免；用因果与递进过渡 |
| 空洞填充（值得注意的是、众所周知、不难发现、显而易见、换句话说、本质上、综上所述、总而言之、让我们……） | 0；删掉或改成具体事实 |
| 「随着……的发展」「在当今时代」式万能开头 | 0；从真实 bug、场景、数据或问题切入 |
| 全篇短句排比、对称三连、每节都强行升华/总结 | 避免；节奏有长有短，结论只在有增量时写 |
| 抽象名词化（进行/实现/推动＋抽象名词） | 避免；恢复谁做了什么 |
| 限定词串联（可能、或许、通常、相对、一定程度上） | 多个限定表达同一不确定程度时只保留一个 |

### 改稿 / 去 AI 味（只改叙述层）

- 不改：代码块、表格、标题、归档/标签行、图片引用、行内代码、技术事实与限定语。
- 保持：原有数字、版本、条件范围、作者第一人称与真实经历；不新增任何实测、数字或结论。
- 发现原文事实疑点只标注给用户，不擅自改事实。
- 改写示例：

  - 改前：`volatile` 之所以能治这个病，也不是因为它「更小心地读缓存」，而是它的语义里写明了：**每次读都必须重新从共享位置取，不能被提升、不能被合并**。
  - 改后：`volatile` 能治这个病，跟「更小心地读缓存」没有关系。它的语义里写明了：每次读都必须重新从共享位置取，不能被提升，也不能被合并。

  - 改前：从表面上看，这是一个内存可见性问题，背后却是 CPU 缓存一致性的体现。它既列出了缓存行，也写清了分拣顺序，更让交接有了依据。
  - 改后：这是内存可见性问题。它既涉及缓存行，也涉及写缓冲区，交接也有了依据。

### 排版规范

- 中文与半角英文/数字之间加一个空格；英文/数字与全角标点之间不加空格；全文统一。
- 中文用全角标点；数字用半角，千位以上加半角逗号，数字与单位间留空格。
- 一段一个主题，段间空一行，段首不留空白；同一概念只用一个叫法。
- 表格、列表只在对比/步骤/清单时使用，不要把所有推理都改成 bullet。
- 文末可给小结或自查清单，但不要重复正文原话；代码和命令必须完整可执行。

## 2. 配图标准（draw.io → 明暗主题自适应 SVG）

### 工具链（必须走 mcp-drawio）

禁止手写 SVG XML，也禁止用其他方式伪造 `.drawio.svg`。通过 `mcp-drawio` MCP 生成并导出（在带 `execute` Code Mode 的环境中为 `tools["mcp-drawio"].<tool>`）：

1. `start_session` 打开预览，读取返回的绘图指南；指南不在上下文时调用 `get_drawing_guide`。
2. 需要图标/云厂商图形时先调用 `get_shape_library`，使用它返回的精确 style 名，不要猜。
3. 用 `create_new_diagram` 创建或 `edit_diagram` 增量添加/修改节点与连线（复杂图分块画）。
4. 用 `screenshot_diagram` 检查重叠、连线穿越节点、文字溢出；有则继续修。
5. `export_diagram({ path: "doc/content/items/assets/<prefix>-<nn>-<topic>.drawio.svg", format: "drawio.svg", transparent: true })`。
6. 需要再次编辑时用 `load_diagram` 加载原 `.drawio.svg`，不要直接手改形状 XML。

### 构图与视觉规范

- 横向构图，宽度约 800～1100px；同一篇文章保持统一字号、圆角、箭头和配色。
- 一张图只讲一个机制/流程/对比/矩阵/链路；信息多就拆图；文章必须图文并茂，由 AI 判断哪些概念需要图片才能让读者更好理解，不为装饰配图但每个核心机制都应有图配合。
- 节点内只放短标签或关键伪代码，避免整段文字；标题与正文术语保持一致。
- 统一语义配色（浅底、深描边，draw.io 会自动生成对应的深色主题色）：
  - 主流程/核心概念：`#4f46e5` 配 `#eef2ff`
  - 警示/风险/等待：`#b45309` 配 `#fffbeb`
  - 成功/可见/安全路径：`#0f766e` 配 `#ecfdf5`
  - 错误/丢失/阻断：`#b91c1c` 配 `#fef2f2`
  - 中性/背景块：`#64748b`、`#94a3b8`、`#f8fafc`
- 图插在对应章节解释完概念之后，图片 alt 描述这张图讲什么，例如：
  `![可见性与有序性的硬件根源：缓存、写缓冲区与重排序](assets/jmm-01-hardware-visibility.drawio.svg)`
- 技术正文没有讲到的节点不要画进图里；图中出现的术语必须能在正文或图注中找到解释。

### 导出后处理：透明背景 + 明暗主题

站点通过 `html` 的 `.dark` class 和 `style.colorScheme = "light"/"dark"` 切换主题；Markdown 图片渲染为 `<img>`，SVG 读不到宿主页面的 `.dark` class，所以必须依赖 SVG 自己的 `color-scheme` 和 `light-dark()` 配色（不要只用 `@media (prefers-color-scheme)`，那跟不上站点手动切换；也不要用 CSS filter 反色）。

draw.io 导出的 shape fill/stroke/文字会带 `light-dark(浅色, 深色)`，但根节点默认锁成浅色并有白底矩形。每个 `.drawio.svg` 导出后执行：

```bash
python3 - <<'PY'
import pathlib, re, xml.etree.ElementTree as ET

p = pathlib.Path("doc/content/items/assets/<name>.drawio.svg")
s = p.read_text(encoding="utf-8")

s, n1 = re.subn(
    r'(<svg\b[^>]*?)style="background: #ffffff; background-color: light-dark\(#ffffff, #121212\); color-scheme: light;"',
    r'\1style="background: transparent; background-color: transparent; color-scheme: light dark;"',
    s,
)
s, n2 = re.subn(
    r'<rect fill="#ffffff" width="100%" height="100%" x="0" y="0" style="fill: light-dark\(rgb\(255, 255, 255\), rgb\(18, 18, 18\)\);"\s*/>',
    '<rect fill="none" width="100%" height="100%" x="0" y="0" style="fill: none;"/>',
    s,
)
assert n1 == 1 and n2 == 1, (p.name, n1, n2)
p.write_text(s, encoding="utf-8")

root = ET.fromstring(s)
style = root.attrib.get("style", "")
assert "color-scheme: light dark" in style
assert "background-color: transparent" in style
assert "light-dark(" in s
assert "mxfile" in root.attrib.get("content", "")
print("ok", p.name)
PY
```

批量验收全部配图：

```bash
python3 - <<'PY'
import pathlib, re, xml.etree.ElementTree as ET
for p in sorted(pathlib.Path("doc/content/items/assets").glob("*.drawio.svg")):
    s = p.read_text(encoding="utf-8")
    root = ET.fromstring(s)
    style = root.attrib.get("style", "")
    assert "color-scheme: light dark" in style and "background-color: transparent" in style, p.name
    assert "light-dark(" in s, p.name
    assert "mxfile" in root.attrib.get("content", ""), p.name
    assert not re.search(r'<rect fill="#ffffff" width="100%" height="100%"', s), p.name
print("all assets ok")
PY
```

如果检查不到 `light-dark(`，说明导出配色不对，回到 draw.io 重新导出，不要手写整份 SVG 补救。完成后用浏览器/Playwright 在明亮和暗色两种 `colorScheme` 下各看一遍，确认文字、边框和箭头都清晰且背景透出页面底色。

## 3. 导入 / 更新到内容系统

### 前置检查

```bash
# 网关存活检查；不可用时后台启动单体
curl -fsS http://127.0.0.1:9005/v3/api-docs/swagger-config >/dev/null || bash scripts/start-bootstrap.sh -d

# 只解析不发请求，核对标题/标签/摘要/图片数
python3 scripts/import-content-items.py --dry-run --only <slug>
```

- 本地开发默认账号 `admin / Admin@123456`（种子账号，仅本地使用；其他环境向用户要环境变量，不要把凭据写进文件）。
- `--only` 按文件 slug 子串过滤；`--dry-run` 不发请求。
- 确认正文中每个本地图片引用都存在，并且图片已通过上一节的主题校验。

### 新文章

```bash
IMPORT_USERNAME=admin IMPORT_PASSWORD='Admin@123456' \
  python3 scripts/import-content-items.py --only <slug> --yes --recalc-usage
```

- 脚本创建 `ARTICLE`、`MARKDOWN`、默认 `PUBLIC`；缺失标签自动创建（带颜色与描述）；上传全部图片为附件；把正文图片路径改写为 `/api/contents/<id>/attachments/<aid>/raw` 并发布。
- 只建草稿不发布加 `--no-publish`；可见性用 `--visibility`。
- 记住输出中的 `contentId`，后续更新和排障要用。

### 更新已有文章

```bash
IMPORT_USERNAME=admin IMPORT_PASSWORD='Admin@123456' \
  python3 scripts/import-content-items.py --only <slug> --update --yes --recalc-usage
```

**关键坑：** `--update` 按附件文件名复用已有活跃附件。如果同名图片内容改了（例如换配色、改图），脚本不会重新上传字节，CMS 里仍是旧图。必须先把旧附件归档，再执行 `--update`，最后清理归档附件。可直接用下面的脚本按顺序完成（`cid`、`slug` 改成实际值）：

```python
import json, os, subprocess, urllib.request

base = "http://127.0.0.1:9005"
cid = "<contentId>"
slug = "<slug>"
username = os.environ.get("IMPORT_USERNAME", "admin")
password = os.environ.get("IMPORT_PASSWORD", "Admin@123456")

def call(method, path, payload=None, token=None):
    data = json.dumps(payload).encode() if payload is not None else None
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = f"Bearer {token}"
    req = urllib.request.Request(base + path, data=data, headers=headers, method=method)
    with urllib.request.urlopen(req, timeout=30) as r:
        body = r.read()
    res = json.loads(body.decode()) if body else None
    return res.get("data", res) if isinstance(res, dict) and ("data" in res and ("success" in res or "code" in res)) else res

login = call("POST", "/api/auth/login", {
    "identifier": username, "password": password,
    "deviceType": "WEB", "deviceId": "content-import",
})
token = login["accessToken"]

# 1) 更新前：归档该内容的所有活跃附件，让导入脚本重新上传同名图片
detail = call("GET", f"/api/contents/{cid}", token=token)
for att in detail.get("attachments", []):
    if not att.get("archived"):
        call("POST", f"/api/contents/{cid}/attachments/{att['id']}/archive", token=token)
        print("archived", att["fileName"], att["id"])

# 2) 重新导入更新正文与附件
subprocess.run(
    ["python3", "scripts/import-content-items.py", "--only", slug, "--update", "--yes", "--recalc-usage"],
    check=True,
    env={**os.environ, "IMPORT_USERNAME": username, "IMPORT_PASSWORD": password},
)

# 3) 更新后：彻底删除已归档的旧附件
detail = call("GET", f"/api/contents/{cid}", token=token)
for att in detail.get("attachments", []):
    if att.get("archived"):
        call("DELETE", f"/api/contents/{cid}/attachments/{att['id']}/purge", token=token)
        print("purged", att["fileName"], att["id"])
```

不知道 `contentId` 时可按标题查：对 `GET /api/contents?page=1&size=50&keyword=<urlencode(title)>` 的返回记录按标题精确匹配，或从上次导入日志中取。

### 导入后验证

- 内容状态：`PUBLISHED`、可见性 `PUBLIC`、标签与文章元信息一致。
- 活跃附件数 = 正文图片数；正文中 `/api/contents/<id>/attachments/<aid>/raw` 引用数 = 图片数。
- 抽一个附件 `GET /api/contents/<cid>/attachments/<aid>/raw`（带 Bearer token），内容为 `image/svg+xml` 且包含 `color-scheme: light dark`、`background-color: transparent`、`light-dark(`、内嵌 `mxfile`。
- 更新图片后确认旧归档附件已 purge，没有重复活跃附件。
- 可选：前端在 `10003` 端口运行时，用浏览器切明亮/暗色主题查看文章页渲染。

### 其他常用参数与坑

- `--update` 与 `--force` 互斥；`--force` 会再建一份同名内容，正常更新不要用。
- 标题已存在且未加 `--update` 时脚本会跳过；`--update` 按标题精确匹配。
- 标签缺失自动创建并带颜色/描述；已有标签缺元信息也会补齐（`--no-create-tags` / `--no-fix-tag-meta` 可关闭）；只修标签可用 `--tags-only`。
- `--recalc-usage` 在老后端可能 404，此时改用 `bash scripts/recalc-tag-usage.sh`。
- 内容已是 `PUBLISHED` 时状态机不允许重复发布，脚本会跳过 publish；这是正常现象。
- 不要直接改数据库正文；改 `doc/content/items/` 源文件后重新导入。
- 元信息行必须是标题后的第一个 `>` 行；摘要取决于正文第一段，改开头时注意 dry-run 的摘要输出。

## 4. 提交与推送

- 提交前跑：`git diff --check`、配图批量校验、文章 dry-run、导入后验证。
- 提交信息用中文 Conventional Commit，例如：

  ```text
  docs(content): 新增 <主题> 文章与 N 张明暗主题配图

  - 正文写入 doc/content/items/<slug>.md
  - 配图导出并处理为透明、支持明暗主题的 .drawio.svg
  - 导入内容系统并验证附件与发布状态
  ```

- 执行 `git push origin main:main`。按根 `AGENTS.md` 的子树策略：仅 `doc/` 变更不需要推子树；若同时改了 `backend/`、`frontend/`、`infrastructure/`，分别执行 `bash scripts/subtree-push.sh <subtree>`。禁止切换到子树上游分支操作。

## 5. 交付前检查单

- [ ] 标题、元信息行、标签、开头摘要符合解析格式；`--dry-run` 输出正确。
- [ ] 去 AI 味自检通过：正则检查无破折号堆叠、无段首加粗提纲腔、对照句 ≤ 1、无空洞填充与应试用语；八个模式族逐条过，值改的段落已处理。
- [ ] 面试相关内容已改写：无“面试题/必背/八股”等直接出现；若原稿有面试准备内容，已改写为“常见问题与场景化问答”（问题/场景 → 分析 → 解决思路）。
- [ ] 事实、代码块、表格、标题、元信息行未被润色误改；无编造数据与经历。
- [ ] 所有配图均为 `.drawio.svg`，透明背景、`color-scheme: light dark`、`light-dark()` 配色、内嵌 mxfile，两种主题下可读且无重叠。
- [ ] 正文每个 `assets/...` 引用存在，alt 描述清晰。
- [ ] 已导入/更新并验证状态、标签、活跃附件数、正文引用、附件原始内容；无旧归档附件残留。
- [ ] 中文提交信息 + `git push origin main:main` 完成（涉及其他子树时同步推送）。
