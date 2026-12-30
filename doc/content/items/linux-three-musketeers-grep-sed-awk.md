# Linux 三剑客全解：grep、sed、awk 文本处理实战

> 归档自 `drizzlepal-tech-blog` | 标签：Linux、Shell、grep、sed、awk、文本处理、命令行

线上排查时，最常见的动作不是写代码，而是在日志、配置文件、命令输出里找信息：哪个接口返回了 500、哪台机器的连接数异常、哪个配置项在哪些文件里出现过。打开几十 MB 的日志文件用编辑器是不现实的，这时候「Linux 三剑客」grep、sed、awk 就是首选工具——一个负责「找行」，一个负责「改行」，一个负责「切列和算数」。

本文把三个命令按「找 → 改 → 算」的顺序串起来，重点讲每个命令的核心模型、常用选项和真实场景，最后给一个日志分析的组合实战。

系列：Linux 命令行系列 · 第 3 篇

这篇文章回答四个问题：

1. **grep 怎么在海量文本里快速定位目标行？** 从基本匹配到扩展正则，再到上下文、递归、多文件搜索。
2. **sed 怎么做批量文本替换和行级编辑？** 讲清模式空间与行循环，避免「替换了不该改的行」的坑。
3. **awk 怎么做列提取、聚合统计和报表生成？** 讲清记录、字段、分隔符，以及关联数组的统计用法。
4. **三个命令怎么通过管道协同工作？** 用 Nginx 访问日志做一个完整的状态码分布统计案例。

---

## 一、grep：按模式过滤文本行

### 1.1 核心用法：匹配与输出

grep 的全称是「Globally search a Regular Expression and Print」，最基本的作用是：逐行读取文件，把与给定模式匹配的行打印出来。

```bash
grep "ERROR" app.log
```

![grep 逐行过滤模型：读取行、匹配模式、输出或读取下一行](assets/tmm-01-grep-flow.drawio.svg)

上面的命令会把 `app.log` 里所有包含 `ERROR` 的行原样打印到终端。如果文件不止一个，可以把多个文件名都列出来，或者用通配符：

```bash
grep "ERROR" app.log app.log.1 app.log.2
grep "ERROR" *.log
```

#### 常用选项

| 选项 | 含义 | 典型场景 |
|------|------|----------|
| `-i` | 忽略大小写 | `error`、`Error`、`ERROR` 都匹配 |
| `-v` | 反向匹配，只输出不包含模式的行 | 排除噪声日志，如 `grep -v "DEBUG"` |
| `-n` | 显示行号 | 定位到具体行再去编辑器打开 |
| `-C N` | 显示匹配行前后各 N 行上下文 | 排查错误前后发生了什么 |
| `-E` | 使用扩展正则表达式 | 多个模式用 `|` 分隔，如 `grep -E "500|502|503"` |
| `-e pattern` | 指定多个模式，每个 `-e` 一个 | 同时匹配多个不相关的关键词 |
| `-f file` | 从文件读取模式，每行一个 | 模式很多时维护在文件里更方便 |
| `-r` / `-R` | 递归搜索目录 | 在整个项目目录里找关键字 |
| `-l` | 只列出包含匹配的文件名，不输出行内容 | 快速知道哪些文件涉及该关键词 |
| `-c` | 只输出匹配行的数量 | 统计错误出现的次数 |
| `-o` | 只输出匹配的部分，而不是整行 | 提取 IP、版本号等片段 |
| `--color=auto` | 高亮匹配部分 | 终端直读更方便 |

#### 正则表达式基础

grep 默认使用基本正则表达式（BRE），有些元字符需要转义才生效。用 `-E` 切换到扩展正则表达式（ERE），写法更自然。

```bash
# 基本正则：+ ? | 需要转义
grep "error\+\(code\|msg\)" app.log

# 扩展正则：直接写，更易读
grep -E "error+(code|msg)" app.log
```

几个常见正则模式：

```bash
# 匹配以 "2026-12-30" 开头的行
grep "^2026-12-30" app.log

# 匹配以 "shutdown" 结尾的行
grep "shutdown$" app.log

# 匹配 IP 地址片段（粗略匹配）
grep -E "[0-9]{1,3}\.[0-9]{1,3}\.[0-9]{1,3}\.[0-9]{1,3}" access.log

# 匹配 "user=" 后面跟任意非空白字符
grep -oE "user=[^ ]+" access.log
```

#### 上下文与行号：排查错误的标准组合

线上出错时，只看到报错行往往不够，还需要知道报错前后发生了什么。`-C 3` 会显示匹配行前后各 3 行：

```bash
grep -C 3 "NullPointerException" app.log
```

如果只想看前面或后面，分别用 `-B`（Before）和 `-A`（After）：

```bash
# 只看报错行前 5 行
grep -B 5 "Connection refused" app.log

# 只看报错行后 10 行
grep -A 10 "panic:" app.log
```

加上 `-n` 带行号，方便直接用 `vim +行号 文件` 打开：

```bash
grep -n "FATAL" app.log
```

### 1.2 实战场景

**场景一：在所有日志里找 500 错误，并看上下文**

```bash
grep -C 5 " 500 " *.log | head -100
```

**场景二：排除健康检查日志，只看真实请求的 4xx/5xx**

Nginx 访问日志里大量是 `/health` 的 200 请求，容易掩盖真实错误：

```bash
grep -E " [45][0-9]{2} " access.log | grep -v "/health"
```

先用 `grep -E` 筛出 4xx/5xx 状态码，再用 `grep -v` 把健康检查行过滤掉。

**场景三：递归搜索整个项目里哪里引用了某个配置键**

```bash
grep -rn "spring.datasource.url" /opt/app/config/
```

`-r` 递归子目录，`-n` 带行号，输出会带文件名和行号，直接定位。

**场景四：从日志里提取所有请求 ID**

日志里每行都有 `req_id=xxxx`，只想提取 ID 值：

```bash
grep -oE "req_id=[A-Za-z0-9]+" access.log | sort -u
```

`-o` 只输出匹配片段（`req_id=xxxx`），再管道给 `sort -u` 去重，得到所有不同的请求 ID。

---

## 二、sed：行编辑与流式替换

### 2.1 核心模型：模式空间与行循环

sed（Stream Editor）不是交互式编辑器，它不直接修改文件，而是按行处理输入流。对每一行，sed 做以下动作：

1. 把当前行读入**模式空间**（pattern space，一个工作缓冲区）。
2. 对模式空间里的内容执行指定的编辑命令（替换、删除、打印等）。
3. 把模式空间的内容输出到标准输出。
4. 清空模式空间，处理下一行。

![sed 模式空间与行循环模型：读取、装入、编辑、输出、清空](assets/tmm-02-sed-pattern-space.drawio.svg)

理解这个「逐行循环」模型，能避免很多误解。比如新手常以为 `sed` 的 `s` 命令会一次性改掉文件里所有匹配的地方，但实际上默认只改**每行的第一处匹配**；要改全行所有匹配，需要加 `g` 标志。

### 2.2 常用操作

#### 替换：s///

这是 sed 最常用的命令，语法是 `s/查找/替换/标志`。

```bash
# 把每行第一个 "localhost" 换成 "127.0.0.1"
sed 's/localhost/127.0.0.1/' config.ini

# 把每行所有 "localhost" 都换掉（加 g 标志）
sed 's/localhost/127.0.0.1/g' config.ini

# 忽略大小写替换（加 I 标志，GNU sed 支持）
sed 's/ERROR/error/Ig' app.log

# 只替换第 3 处出现的匹配（加数字标志）
sed 's/foo/bar/3' file.txt
```

分隔符不一定是 `/`，如果内容里本身含有 `/`（比如路径），可以换成其他字符，避免反斜杠转义：

```bash
# 把 /usr/local/bin 换成 /opt/bin，用 | 作为分隔符
sed 's|/usr/local/bin|/opt/bin|' path.conf
```

#### 删除：d

```bash
# 删除所有空行
sed '/^$/d' file.txt

# 删除第 5 行
sed '5d' file.txt

# 删除第 2 行到第 5 行
sed '2,5d' file.txt

# 删除包含 "DEBUG" 的行
sed '/DEBUG/d' app.log
```

#### 打印：p 与 -n

默认 sed 会把每一行都输出。配合 `-n`（禁止自动打印）和 `p` 命令，可以只输出指定行：

```bash
# 只打印第 10 到第 20 行
sed -n '10,20p' file.txt

# 只打印包含 "WARNING" 的行
sed -n '/WARNING/p' app.log
```

这和 `grep` 的功能有重叠，但 `sed` 的优势是可以在打印前先做编辑。

#### 插入与追加：i / a

```bash
# 在第 1 行之前插入一行注释
sed '1i # 配置文件 - 2026-12-30 更新' config.ini

# 在最后一行之后追加一行
sed '$a # 尾部备注' config.ini
```

#### 地址范围

sed 的命令可以前加「地址」，限定只对某些行生效。地址可以是行号、正则，或两者组成的范围：

```bash
# 只对包含 "DEBUG" 的行做替换
sed '/DEBUG/s/true/false/' app.log

# 对第 1 到第 100 行做替换
sed '1,100s/foo/bar/g' file.txt

# 从包含 "START" 的行开始，到包含 "END" 的行结束，在这段范围内替换
sed '/START/,/END/s/temp/TEMP/g' file.txt
```

### 2.3 实战场景

**场景一：批量修改配置文件里的端口号**

把所有 `server.port=8080` 改成 `server.port=8081`，且只改第一处出现：

```bash
sed -i 's/server.port=8080/server.port=8081/' application.properties
```

`-i` 表示「就地编辑」，直接修改原文件。如果想保留备份，可以用 `-i.bak`，会生成 `application.properties.bak`。

**场景二：日志脱敏，把 IP 地址最后一段打星号**

```bash
sed -E 's/([0-9]+\.[0-9]+\.[0-9]+\.)[0-9]+/\1***/g' access.log
```

**场景三：删除配置文件里所有注释行和空行，只看有效配置**

```bash
sed -e '/^#/d' -e '/^$/d' config.ini
```

多个 `-e` 可以连续应用多个编辑命令。

**场景四：只打印日志里第 1000 到第 1010 行，用于查看特定时间段的记录**

```bash
sed -n '1000,1010p' app.log
```

对比 `head -n 1010 app.log | tail -n 11`，`sed` 的写法更直接，也不用管中间行数。

---

## 三、awk：字段切分与文本统计

### 3.1 核心模型：记录、字段、分隔符

awk 把每行输入当成一条**记录**（record），再按**字段分隔符**（field separator）把记录切成多个字段，字段用 `$1`、`$2`……引用，`$0` 表示整行。

默认字段分隔符是空白字符（空格或制表符），连续的空白算作一个分隔符。awk 的处理循环和 sed 类似：逐行读入、切分字段、执行动作、输出结果。

![awk 记录与字段切分模型：按 FS 切分为 $0 $1 $2 ... $NF](assets/tmm-03-awk-fields.drawio.svg)

```bash
# 打印 /etc/passwd 的第 1 字段（用户名）和第 7 字段（Shell）
awk -F: '{print $1, $7}' /etc/passwd
```

`-F:` 指定用冒号做分隔符，`/etc/passwd` 正好是冒号分隔的字段。

#### 常用内置变量

| 变量 | 含义 |
|------|------|
| `$0` | 当前行全部内容 |
| `$1`, `$2`, … | 第 1、2、… 个字段 |
| `NF` | 当前行的字段总数 |
| `NR` | 当前是第几行（从文件开头累计） |
| `FNR` | 当前文件是第几行（每个文件从 1 开始） |
| `FS` | 输入字段分隔符，默认空白 |
| `OFS` | 输出字段分隔符，默认空格 |
| `RS` | 输入记录分隔符，默认换行 |
| `ORS` | 输出记录分隔符，默认换行 |

### 3.2 常用操作

#### 列提取与重排

```bash
# 只输出第 1 和第 3 个字段，中间用制表符分隔
awk -F: '{OFS="\t"; print $1, $3}' /etc/passwd

# 输出每行的最后一个字段
awk '{print $NF}' access.log

# 输出倒数第二个字段
awk '{
    if (NF >= 2) print $(NF-1)
}' access.log
```

#### 条件判断

awk 可以在模式部分写条件，只有条件为真的行才执行动作：

```bash
# 只输出字段数大于 5 的行（过滤掉残缺行）
awk 'NF > 5 {print}' access.log

# 只输出第 9 字段等于 500 的行（Nginx 状态码）
awk '$9 == 500 {print}' access.log

# 输出第 1 字段以 "192.168" 开头的行
awk '$1 ~ /^192\.168/ {print}' access.log
```

#### 数值运算与聚合

awk 天然支持数值运算，适合做统计：

```bash
# 统计第 9 字段（状态码）为 200 的行数
awk '$9 == 200 {count++} END {print "200 请求数:", count}' access.log

# 计算第 10 字段（响应体大小）的总和
awk '{sum += $10} END {print "总字节数:", sum}' access.log

# 计算平均响应大小（排除空值）
awk '$10 != "-" {sum += $10; count++} END {print "平均大小:", sum/count}' access.log
```

`END` 块在所有行处理完后执行，适合输出汇总结果。还有 `BEGIN` 块在处理任何行之前执行，适合初始化变量：

```bash
awk 'BEGIN {FS=":"; OFS="|"} {print $1, $7}' /etc/passwd
```

#### 关联数组：按键分组统计

awk 的数组可以用字符串做键，非常适合做「按某个字段分组统计」：

```bash
# 按第 9 字段（状态码）分组，统计每个状态码出现的次数
awk '{count[$9]++} END {
    for (code in count) print code, count[code]
}' access.log
```

`count[$9]++` 把状态码当作键，值自增。`END` 块里用 `for (code in count)` 遍历所有键。

### 3.3 实战场景

**场景一：从 Nginx 日志提取 IP、状态码、请求路径**

假设日志格式是：`$remote_addr - $remote_user [$time_local] "$request" $status $body_bytes_sent ...`

```bash
awk '{print $1, $9, $7}' access.log | head -20
```

输出三列：客户端 IP、HTTP 状态码、请求路径。

**场景二：统计各 HTTP 状态码的出现次数**

```bash
awk '{count[$9]++} END {
    for (code in count) printf "%s: %d 次\n", code, count[code]
}' access.log | sort -rn -k2
```

`sort -rn -k2` 按第二列（次数）倒序排列，把出现最多的状态码排在前面。

**场景三：统计每个 IP 的请求次数，找出访问最频繁的前 10 个 IP**

```bash
awk '{ip[$1]++} END {
    for (i in ip) print ip[i], i
}' access.log | sort -rn | head -10
```

**场景四：统计每个状态码的响应字节总和**

```bash
awk '{bytes[$9] += $10} END {
    for (code in bytes) printf "%s: %d 字节\n", code, bytes[code]
}' access.log
```

注意 `$10` 可能是 `-`（表示无响应体），直接参与数值运算时 awk 会把非数字当成 0，通常不会报错，但如果要严谨可以加判断 `$10 ~ /^[0-9]+$/`。

**场景五：处理多个日志文件，统计总行数和出错行数**

```bash
awk '{
    total++;
    if ($9 ~ /^[45][0-9]{2}$/) errors++;
} END {
    printf "总行数: %d\n", total;
    printf "4xx/5xx 行数: %d\n", errors;
}' *.log
```

---

## 四、三剑客协同：管道组合

### 4.1 管道组合模式

三个命令各有擅长，真实场景里通常是串在一起用：

- **grep**：负责「筛行」，把海量日志缩小到相关行。
- **sed**：负责「改行」，做格式统一、脱敏、行合并。
- **awk**：负责「切列和算数」，提取字段、分组统计、生成报表。

典型管道：

```bash
grep "关键字" 文件 | sed 's/旧/新/g' | awk '{print $1, $NF}'
```

数据流向：文件 → grep 筛出相关行 → sed 做文本替换 → awk 切字段输出。

![三剑客管道协同流向：文件 → grep 筛行 → sed 改行 → awk 切列统计 → 报表](assets/tmm-04-pipeline.drawio.svg)

### 4.2 实战案例：Nginx 访问日志按状态码分组统计

假设 `access.log` 每行格式如下（简化）：

```
192.168.1.10 - - [30/Dec/2026:10:15:30 +0800] "GET /api/users HTTP/1.1" 200 1234 "-" "Mozilla/5.0"
```

目标：统计每个 HTTP 状态码的请求数，并按次数倒序显示。

```bash
awk '{count[$9]++} END {
    for (code in count) printf "%s\t%d\n", code, count[code]
}' access.log | sort -rn -k2 | column -t
```

执行输出示例：

```
200     12450
500     83
404     47
502     12
```

如果只想看错误状态码（4xx/5xx），加一层 `grep` 做前置过滤：

```bash
awk '$9 ~ /^[45][0-9]{2}$/ {count[$9]++} END {
    for (code in count) printf "%s\t%d\n", code, count[code]
}' access.log | sort -rn -k2 | column -t
```

这里 `awk` 直接在模式部分用正则 `$9 ~ /^[45][0-9]{2}$/` 过滤，省去了 `grep`。但如果日志很大、错误行很少，先用 `grep -E " [45][0-9]{2} "` 缩小数据量，再交给 `awk` 统计，通常更快：

```bash
grep -E " [45][0-9]{2} " access.log | awk '{count[$9]++} END {
    for (code in count) printf "%s\t%d\n", code, count[code]
}' | sort -rn -k2 | column -t
```

### 4.3 另一个案例：配置文件批量修改后校验

把多个环境配置文件里的 `debug=true` 改成 `debug=false`，然后校验哪些文件还没改：

```bash
sed -i 's/debug=true/debug=false/g' /opt/app/env/*.properties

grep -rl "debug=true" /opt/app/env/
```

先用 `sed -i` 批量替换，再用 `grep -rl` 递归列出仍包含 `debug=true` 的文件，如果没有输出就说明全部改完了。

---

## 五、选型与边界

| 命令 | 擅长什么 | 不太适合什么 |
|------|----------|--------------|
| **grep** | 在大量文本里快速找行、过滤、计数 | 做列提取、数值运算、复杂替换 |
| **sed** | 行级替换、删除、插入、配置文件批量改 | 做跨行复杂逻辑、字段切分、统计聚合 |
| **awk** | 列提取、分组统计、数值运算、生成报表 | 交互式编辑、做精确的行替换（sed 更直观） |

#### 性能边界

- 日志文件达到 GB 级别时，三剑客都能胜任，但建议先用 `grep` 缩小数据量，再交给 `awk` 统计，避免 `awk` 在全量数据上建立过大的关联数组。
- 如果只需要「搜索」不需要「编辑或统计」，现代替代工具 `ripgrep`（`rg`）比 `grep` 更快，且默认递归、忽略 `.gitignore` 里的文件。

#### 安全提醒

- `sed -i` 会直接修改原文件，生产环境操作前建议先备份，或先不加 `-i` 把输出重定向到新文件，确认无误后再替换。
- awk 处理的字段如果含有特殊字符，`print` 时会原样输出，注意不要把不可信内容拼进 shell 命令再执行。

---

## 小结与自检清单

**核心要点：**

- `grep` 找行：`-i/-v/-n/-C/-E/-r/-o` 是日常最高频的选项，掌握它们能覆盖绝大多数日志排查场景。
- `sed` 改行：理解「模式空间 + 逐行循环」模型，记住默认只替换每行第一处匹配，要改全行加 `g`；`-i` 就地编辑要谨慎。
- `awk` 算列：记录/字段/分隔符是核心模型，`$1`/`NF`/`NR` 是常用变量，关联数组适合做分组统计。
- 管道协同：`grep` 筛 → `sed` 改 → `awk` 算，按数据逐步缩小和结构化的原则组合。

**自检清单：**

- [ ] 能用 `grep -C 3` 把错误行及其前后上下文打印出来。
- [ ] 能用 `sed -i` 批量把配置文件里的某个字符串替换掉，并验证只改了目标行。
- [ ] 能用 `awk` 按某个字段分组统计次数，并按次数倒序排列。
- [ ] 能写出一个 `grep + awk` 组合，从访问日志里统计 4xx/5xx 状态码分布。

下一篇可以结合 `xargs` 和 `find`，讲「批量文件操作」的命令行模式。
