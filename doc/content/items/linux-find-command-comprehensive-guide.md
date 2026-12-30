# Linux find 命令全解：查找文件与目录的实战指南

> 归档自 `drizzlepal-tech-blog` | 标签：Linux、Shell、find、文件查找、命令行

线上排查时，经常要在成千上万个文件里找一个特定的日志文件、配置文件或临时文件。`ls` 配合通配符只能处理当前目录，一旦要跨子目录、按文件大小、修改时间、权限或归属来筛选，就得用 `find`。本文把 `find` 按「路径 → 测试条件 → 动作」的模型拆开，讲常用选项、时间与大小条件、`-exec` 与 `xargs` 的协作，最后给几个生产环境的组合案例。

系列：Linux 命令行系列 · 第 4 篇

这篇文章回答四个问题：

1. **find 的核心模型是什么？** 路径、测试条件、动作三部分怎么组合。
2. **怎么按名字、类型、大小、时间、权限、归属查找？** 最常用的测试条件及其边界。
3. **找到文件后怎么做后续处理？** `-print`、`-delete`、`-exec` 与 `xargs` 的区别和选型。
4. **生产环境有哪些组合案例？** 清理过期日志、查大文件、批量修改权限等真实场景。

---

## 一、核心模型：路径 → 测试条件 → 动作

`find` 的基本语法是：

```bash
find 路径 [测试条件...] [动作...]
```

它的执行可以拆成三步：先确定从哪个目录开始遍历，再对遍历到的每一个文件逐一做测试条件判断，最后对通过测试的文件执行动作。如果不写动作，默认就是 `-print`，把文件路径打印到标准输出。

最简单的用法是只给路径，列出该目录下的所有文件和子目录：

```bash
find /var/log
```

![find 的核心执行模型：遍历路径、逐个文件做测试条件判断、通过的文件执行动作](assets/find-01-core-model.drawio.svg)

测试条件和动作可以写多个，`find` 会按从左到右的顺序求值。两个测试条件之间默认是「与」关系，即文件必须同时满足所有条件才会被选中。

一个常见的误区是把 `find` 当成 `ls` 的升级版用。`ls` 主要展示目录下的条目，`find` 的本质是「遍历文件树并过滤」，擅长跨层级的条件查找，而不是格式化显示文件属性。

---

## 二、起始路径与遍历深度

路径参数决定 `find` 从哪里开始遍历。常用的几种写法：

```bash
find .                    # 从当前目录开始
find /var/log             # 从指定目录开始
find /var/log /tmp        # 多个起始路径，遍历结果会合并输出
```

如果省略路径，GNU find 默认使用 `.`（当前目录）。

### 2.1 控制遍历深度：`-maxdepth` 与 `-mindepth`

`find` 默认会递归遍历所有子目录，有时候只想限制在某几层以内：

| 选项 | 含义 | 典型场景 |
|------|------|----------|
| `-maxdepth N` | 只遍历到第 N 层子目录 | 只搜索当前目录及直接子目录 |
| `-mindepth N` | 跳过前 N-1 层，从第 N 层开始输出 | 不输出起始路径本身 |

例子：只找当前目录下（不进入子目录）的普通文件：

```bash
find . -maxdepth 1 -type f
```

例子：找 `/etc` 下至少两层深的配置文件，但不搜索太深：

```bash
find /etc -mindepth 2 -maxdepth 4 -name "*.conf"
```

`-maxdepth` 与 `-mindepth` 是全局选项，紧跟在起始路径后面写最稳妥；放到测试条件后面，GNU find 会给出警告。

---

## 三、按条件查找：最常用的测试条件

测试条件决定「哪些文件会被选中」。下面按使用频率介绍最常用的几类。

### 3.1 按文件名匹配：`-name` 与 `-iname`

`-name` 支持 shell 风格的通配符，`*` 匹配任意字符串，`?` 匹配单个字符，`[]` 匹配字符集。通配符要加引号，避免被 shell 提前展开：

```bash
find /var/log -name "*.log"
find /app -name "error-2026-*.log"
find /etc -iname "*.CONF"       # -iname 忽略大小写，*.conf 和 *.CONF 都匹配
```

注意：`-name` 只匹配文件名本身，不包含路径前缀。想匹配完整路径，用 `-path`：

```bash
find /var/log -path "*/nginx/*error*"
```

### 3.2 按文件类型：`-type`

| 类型字母 | 含义 |
|----------|------|
| `f` | 普通文件 |
| `d` | 目录 |
| `l` | 符号链接 |
| `s` | 套接字 |
| `b` | 块设备 |
| `c` | 字符设备 |
| `p` | 管道 |

例子：只找目录：

```bash
find /opt/app -type d -name "logs"
```

只找普通文件，排除目录和链接：

```bash
find /var/log -type f -name "*.log"
```

### 3.3 按文件大小：`-size`

`-size` 的数值可以带单位：默认单位是 512 字节的块（`b`，可省略），常用的还有 `c`（字节）、`k`（KiB）、`M`（MiB）、`G`（GiB）。前面的符号表示比较方向：

- `N`：恰好等于 N
- `-N`：小于 N（严格小于）
- `+N`：大于 N（严格大于）

例子：找大于 100 MiB 的文件：

```bash
find /var/log -type f -size +100M
```

找小于 1 KiB 的文件（按字节精确比较）：

```bash
find /tmp -type f -size -1024c
```

大小按单位向上取整：默认块单位下，一个 600 字节的文件算 2 块；按 `k` 判断时它也会取整成 1k，不满足「小于 1k」。所以要按字节精确比较就用 `c` 单位，把 `-size` 当粗筛而不是精确计量。

### 3.4 按时间：`-mtime`、`-atime`、`-ctime`

三个时间字段的含义：

- `-mtime`：文件内容最后修改时间（modification time），排查「哪天改过」最常用。
- `-atime`：文件最后访问时间（access time），文件系统挂载选项可能关闭 atime 更新，结果不一定准确。
- `-ctime`：元数据最后变更时间（change time，如权限、所有者、重命名），不是「创建时间」。

时间按 24 小时一个周期取整：`-N` 匹配年龄不足 N 个周期的文件，`N` 匹配恰好第 N 个周期，`+N` 匹配超过 N 个周期。更精细的粒度用对应的分钟版：`-mmin`、`-amin`、`-cmin`。

![find 时间条件的区间语义：-mtime -7 匹配不足 7 个 24 小时周期的文件，-mtime 7 匹配恰好第 7 个周期，-mtime +7 匹配更旧的文件](assets/find-02-time-ranges.drawio.svg)

例子：找最近 7 天内修改过的日志文件：

```bash
find /var/log -type f -name "*.log" -mtime -7
```

找超过 30 天没修改的旧日志（可候选清理）：

```bash
find /var/log -type f -name "*.log" -mtime +30
```

找最后 60 分钟内修改过的文件：

```bash
find /tmp -type f -mmin -60
```

### 3.5 按权限、归属与其他条件

| 选项 | 含义 | 例子 |
|------|------|------|
| `-perm 模式` | 文件权限精确匹配 | `-perm 644` |
| `-perm -模式` | 包含指定权限位即可 | `-perm -u+x`（属主可执行） |
| `-user 用户名` | 文件属主 | `-user www` |
| `-group 组名` | 文件所属组 | `-group www` |
| `-empty` | 空文件或空目录 | `-empty` |

例子：找属主可执行的脚本：

```bash
find /opt/bin -type f -perm -u+x
```

找属于 `www` 用户的文件：

```bash
find /var/www -type f -user www
```

找空目录（可候选清理）：

```bash
find /tmp -type d -empty
```

### 3.6 组合条件：`-o`（或）、`-a`（与）、`!`（非）

多个测试条件默认是「与」关系。显式组合时：

```bash
# 找 .log 或 .tmp 后缀的文件
find /var/log -type f \( -name "*.log" -o -name "*.tmp" \)

# 找不是 .log 后缀的普通文件
find /var/log -type f ! -name "*.log"

# 找大于 10M 且属于 root 的文件
find /var -type f -size +10M -user root
```

括号在 shell 里有特殊含义，要用 `\(` `\)` 转义，并加空格与周围条件分开。

---

## 四、遍历控制：不进入特定目录

遍历整个文件系统时，往往不想进入 `/proc`、`/sys`、`.git`、`node_modules` 等目录，既浪费时间又可能报「权限不足」。用 `-prune` 跳过：

```bash
# 不进入 /var/log/archive，其余目录正常遍历
find /var/log -path "/var/log/archive" -prune -o -type f -name "*.log" -print
```

`-prune` 的配套模式是：`-path <要跳过的目录> -prune -o <真正想找的条件>`。读作「碰到这个目录就剪掉，否则执行后面的条件」。

![-prune 剪枝示意：命中 -path 的 archive 目录整棵子树不再遍历，其余目录照常匹配](assets/find-03-prune-tree.drawio.svg)

如果只想列出被跳过的目录本身而不深入，把 `-print` 加到 `-prune` 后面：

```bash
find /var/log -path "/var/log/archive" -prune -print
```

---

## 五、对找到的文件做动作

测试条件筛出文件后，默认动作 `-print` 只是打印路径。真实场景里通常要进一步处理，常用的动作有：

| 动作 | 含义 | 典型场景 |
|------|------|----------|
| `-print` | 输出路径，换行分隔 | 默认动作，适合人工阅读 |
| `-print0` | 输出路径，空字符分隔 | 路径含空格时配合 `xargs -0` |
| `-delete` | 删除找到的文件 | 清理临时文件、过期日志 |
| `-exec 命令 {} \;` | 对每个文件单独执行命令 | 文件少、每个文件要单独处理 |
| `-exec 命令 {} +` | 把多个文件一次性传给命令 | 文件多，命令支持多文件参数 |
| `-ok 命令 {} \;` | 像 `-exec` 但每次提示确认 | 生产环境删除前先确认 |

### 5.1 `-exec` 的两种调用方式

`-exec 命令 {} \;` 中的 `{}` 会被替换成找到的文件路径，`\;` 表示命令结束。每个文件都单独启动一次命令进程，文件多时开销大：

```bash
# 每个文件单独 chmod，文件一万个就启动一万次 chmod
find /var/log -type f -name "*.log" -exec chmod 644 {} \;
```

`-exec 命令 {} +` 会把多个路径一次性拼到命令末尾，减少进程启动次数：

```bash
# 把找到的所有日志文件一次性交给 chmod
find /var/log -type f -name "*.log" -exec chmod 644 {} +
```

并非所有场景都适合 `+`：命令必须支持一次接收多个文件参数，需要逐文件交互的命令只能用 `\;`。

### 5.2 与 `xargs` 协作

`find` 找到文件后交给 `xargs` 再处理，更灵活，也能加中间过滤：

```bash
# 把找到的大文件路径交给 xargs，再用 du 看大小
find /var/log -type f -size +100M -print0 | xargs -0 du -h
```

`-print0` 配合 `xargs -0` 用空字符分隔路径，能安全处理文件名里含空格、换行或特殊字符的情况。生产环境脚本里优先用这对组合。

![-exec 逐文件起进程、-exec 拼批量与 -print0 接 xargs -0 管道三种方式的对比](assets/find-04-action-pipeline.drawio.svg)

如果只想看结果而不做改动，先只用 `-print` 或 `-print0 | xargs -0 echo` 把命令打印出来，确认无误再加真正的动作。

---

## 六、生产环境组合案例

### 6.1 清理超过 30 天的旧日志

```bash
find /var/log/app -type f -name "*.log" -mtime +30 -delete
```

执行前建议先不加 `-delete`，只打印出来确认要删哪些文件：

```bash
find /var/log/app -type f -name "*.log" -mtime +30
```

### 6.2 找出占用空间最大的前 20 个文件

```bash
find /var -type f -printf "%s\t%p\n" | sort -rn | head -20
```

`-printf "%s\t%p\n"` 输出文件大小和路径，再用 `sort -rn` 按大小倒序，`head -20` 取前 20 个。`-printf` 是 GNU find 的扩展，macOS 和 BSD 的 find 没有这个参数。

### 6.3 批量把网站目录下的文件权限改安全值

```bash
find /var/www/html -type f -exec chmod 644 {} +
find /var/www/html -type d -exec chmod 755 {} +
```

文件和目录的合适权限不同，分两条 `find` 分别处理更稳妥。

### 6.4 找出最近 2 小时内修改过的配置文件，排除备份目录

```bash
find /etc -path "/etc/backup" -prune -o -type f \( -name "*.conf" -o -name "*.cfg" \) -mmin -120 -print
```

### 6.5 删除空目录（深度优先）

```bash
find /tmp -type d -empty -delete
```

`-delete` 会自动深度优先处理，子目录先空再删父目录，不会因为目录非空而失败。

---

## 七、选型与边界

| 工具 | 擅长什么 | 不太适合什么 |
|------|----------|--------------|
| `find` | 跨目录递归、按属性（大小/时间/权限/归属）筛选、执行后续动作 | 只在当前目录做简单的名字匹配（`ls` 或通配符更快） |
| `locate` / `mlocate` | 基于数据库的极速全盘文件名查找 | 数据库未更新时找不到新文件，且不支持按属性筛选 |
| shell 通配符（`*.log`） | 当前目录或单层的简单模式匹配 | 不能递归、不能按大小时间权限筛选 |

### 性能与安全提醒

- 在根目录 `/` 或大盘符上跑 `find` 会遍历大量文件，尽量指定具体的起始路径，并加 `-maxdepth` 限制深度。
- `-delete` 和 `-exec rm` 具有破坏性，生产环境先只打印不执行，确认无误再加动作；重要目录优先用 `-ok` 逐个确认。
- 文件名含空格、换行或特殊字符时，配合 `-print0` 与 `xargs -0`，避免路径被错误拆分。
- `-perm` 精确匹配时容易漏掉其他权限位，想查「属主可执行」用 `-perm -u+x` 而非 `-perm 755`。

---

## 小结与自检清单

**核心要点：**

- `find` 按「路径 → 测试条件 → 动作」执行，不写动作默认 `-print`。
- 按名字用 `-name`（区分大小写）或 `-iname`（忽略大小写），通配符加引号；按完整路径匹配用 `-path`。
- 按大小用 `-size +N/-N`，单位向上取整，精确比较用 `c`；按时间用 `-mtime`（修改时间）、`-atime`、`-ctime`，24 小时一个周期，更细用对应的分钟版。
- 多个条件默认「与」关系，用 `-o`/`!`/`\(` `\)` 组合；不进入某目录用 `-prune`。
- 动作选型：`-print` 看结果，`-delete` 删除，`-exec {} +` 批量处理，`-exec {} \;` 逐个处理，`-ok` 生产环境确认。
- 路径含特殊字符时，`-print0` 配合 `xargs -0` 最安全。

**自检清单：**

- [ ] 能用 `find /var/log -type f -name "*.log" -mtime +30` 找出 30 天前的旧日志。
- [ ] 能用 `-maxdepth 1` 限制只搜索当前目录，不进入子目录。
- [ ] 能用 `-path "*/.git/*" -prune -o` 排除 `.git` 目录。
- [ ] 能用 `-print0 | xargs -0` 安全处理文件名含空格的情况。
- [ ] 能写出先打印确认、再加 `-delete` 的安全清理命令。

结合上一篇的三剑客：`find` 负责找出文件，grep、sed、awk 负责处理文件内容，拼起来就是一条完整的文件级排查链路。
