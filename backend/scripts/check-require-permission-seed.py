#!/usr/bin/env python3
"""校验 @RequirePermission 注解引用的资源码是否都有 auth.resources seed。

背景：@RequirePermission 的 value / permissions 里写的是资源码（如 api.admin.users.page），
运行期由权限切面拿当前用户的资源集合做校验；资源码本身必须存在于 Liquibase seed
（INSERT INTO auth.resources）里，否则除超级管理员外的角色永远无法被授予该资源，接口形同虚设。

本脚本做三件事：
  1. 扫描 backend/**/src/main/java 中所有 @RequirePermission 注解（剥离注释，避免 Javadoc 示例误报），
     解析 value / permissions 与位置参数，支持字符串字面量、同文件常量、静态导入、跨类常量引用；
  2. 从 backend/**/src/main/resources/db/changelog/**/*.xml 提取 INSERT INTO auth.resources 的 id 集合；
  3. 比对两者，输出「注解引用了但 seed 缺失」与「无法解析的常量」清单，
     并附 seed 中未被注解引用的资源统计（菜单 / 前端按钮不挂注解，仅供参考）。

用法：
    python3 backend/scripts/check-require-permission-seed.py [--include-tests] [--verbose]

退出码：0 = 生产代码全部通过；1 = 存在缺失或无法解析的引用；2 = 参数错误。
--include-tests 时测试代码中的引用仅作展示（测试夹具常用虚构资源码，不计入退出码）。
"""
from __future__ import annotations

import argparse
import os
import re
import sys
from collections import defaultdict
from dataclasses import dataclass, field

ANNOTATION = "@RequirePermission"
AMBIGUOUS = object()

SKIP_DIRS = {".git", ".idea", "target", "build", "node_modules", "out"}
CONST_DECL_RE = re.compile(r'\bString\s+([A-Za-z_]\w*)\s*=\s*"((?:[^"\\]|\\.)*)"\s*;')
CLASS_DECL_RE = re.compile(r"\b(?:class|interface|enum|record)\s+([A-Za-z_]\w*)")
STATIC_IMPORT_RE = re.compile(r"\bimport\s+static\s+([\w.]+)\s*;")
SEED_INSERT_RE = re.compile(r"INSERT\s+INTO\s+auth\.resources\b")
SEED_VALUES_RE = re.compile(r"\bVALUES\b")
IDENT_RE = re.compile(r"^[A-Za-z_]\w*(?:\.[A-Za-z_]\w*)*$")


# --------------------------------------------------------------------------- #
# Java 源码处理
# --------------------------------------------------------------------------- #

def strip_comments(text: str) -> str:
    """把 // 与 /* */ 注释内容替换为空白（保留换行），字符串与字符字面量原样保留。

    替换而非删除，保证行号与原文一致，注释里的注解示例（如 RequirePermission 的 Javadoc）
    不会被误当作代码。
    """
    out = list(text)
    n = len(text)
    i = 0
    state = "code"  # code | line | block | string | char
    while i < n:
        c = text[i]
        nxt = text[i + 1] if i + 1 < n else ""
        if state == "code":
            if c == "/" and nxt == "/":
                state = "line"
                out[i] = out[i + 1] = " "
                i += 2
                continue
            if c == "/" and nxt == "*":
                state = "block"
                out[i] = out[i + 1] = " "
                i += 2
                continue
            if c == '"':
                state = "string"
                i += 1
                continue
            if c == "'":
                state = "char"
                i += 1
                continue
            i += 1
        elif state == "line":
            if c == "\n":
                state = "code"
                i += 1
            else:
                out[i] = " "
                i += 1
        elif state == "block":
            if c == "*" and nxt == "/":
                out[i] = out[i + 1] = " "
                state = "code"
                i += 2
            else:
                if c != "\n":
                    out[i] = " "
                i += 1
        elif state == "string":
            if c == "\\":
                i += 2
                continue
            if c == '"':
                state = "code"
            i += 1
        elif state == "char":
            if c == "\\":
                i += 2
                continue
            if c == "'":
                state = "code"
            i += 1
    return "".join(out)


def extract_args(cleaned: str, open_idx: int) -> tuple[str, int] | None:
    """从 '(' 的下标开始做括号配平，返回注解内部实参文本。"""
    depth = 0
    i = open_idx
    n = len(cleaned)
    quote = None
    while i < n:
        c = cleaned[i]
        if quote:
            if c == "\\":
                i += 2
                continue
            if c == quote:
                quote = None
            i += 1
            continue
        if c in ('"', "'"):
            quote = c
            i += 1
            continue
        if c == "(":
            depth += 1
        elif c == ")":
            depth -= 1
            if depth == 0:
                return cleaned[open_idx + 1:i], i
        i += 1
    return None


def split_top_level(s: str) -> list[str]:
    """按顶层逗号切分，忽略括号/花括号内与字符串内的逗号。"""
    parts = []
    buf = []
    depth = 0
    quote = None
    i = 0
    n = len(s)
    while i < n:
        c = s[i]
        if quote:
            buf.append(c)
            if c == "\\" and i + 1 < n:
                buf.append(s[i + 1])
                i += 2
                continue
            if c == quote:
                quote = None
            i += 1
            continue
        if c in ('"', "'"):
            quote = c
            buf.append(c)
            i += 1
            continue
        if c in "([{":
            depth += 1
            buf.append(c)
            i += 1
            continue
        if c in ")]}":
            depth -= 1
            buf.append(c)
            i += 1
            continue
        if c == "," and depth == 0:
            parts.append("".join(buf))
            buf = []
            i += 1
            continue
        buf.append(c)
        i += 1
    parts.append("".join(buf))
    return parts


def split_name_expr(part: str) -> tuple[str | None, str]:
    """切出注解实参的 name=expr；无 '=' 时返回 (None, expr)。"""
    depth = 0
    quote = None
    for i, c in enumerate(part):
        if quote:
            if c == "\\":
                continue
            if c == quote:
                quote = None
            continue
        if c in ('"', "'"):
            quote = c
            continue
        if c in "([{":
            depth += 1
            continue
        if c in ")]}":
            depth -= 1
            continue
        if c == "=" and depth == 0:
            prev = part[i - 1] if i > 0 else ""
            nxt = part[i + 1] if i + 1 < len(part) else ""
            if prev in "=!<>+-*/%" or nxt == "=":
                continue
            return part[:i].strip(), part[i + 1:].strip()
    return None, part.strip()


def unescape(s: str) -> str:
    return s.replace('\\"', '"').replace("\\\\", "\\")


# --------------------------------------------------------------------------- #
# 数据模型
# --------------------------------------------------------------------------- #

@dataclass
class Usage:
    path: str          # 仓库相对路径
    line: int          # 注解所在行号
    elements: list = field(default_factory=list)  # 表达式列表（value/permissions 与位置参数）


@dataclass
class Corpus:
    # path -> {常量名: 值}
    file_consts: dict = field(default_factory=dict)
    # path -> 该文件声明的类/接口简单名
    file_classes: dict = field(default_factory=dict)
    # path -> 静态导入列表：("const"|"wildcard", 类简单名, 常量名|None)
    file_static_imports: dict = field(default_factory=dict)
    # 类简单名 -> {常量名: [值]}
    class_index: dict = field(default_factory=lambda: defaultdict(lambda: defaultdict(list)))
    # 常量名 -> 值集合（判断全局唯一）
    global_consts: dict = field(default_factory=lambda: defaultdict(set))


# --------------------------------------------------------------------------- #
# 扫描
# --------------------------------------------------------------------------- #

def walk_java_files(backend: str, include_tests: bool):
    for root, dirs, files in os.walk(backend):
        dirs[:] = [d for d in dirs if d not in SKIP_DIRS]
        for f in files:
            if not f.endswith(".java"):
                continue
            p = os.path.join(root, f)
            rel = os.path.relpath(p, backend).replace(os.sep, "/")
            in_main = "/src/main/java/" in f"/{rel}"
            in_test = "/src/test/java/" in f"/{rel}"
            if in_main:
                yield p, rel, "main"
            elif in_test and include_tests:
                yield p, rel, "test"


def scan_java(path: str, rel: str, corpus: Corpus, usages: list, scope: str) -> None:
    with open(path, encoding="utf-8", errors="replace") as fh:
        cleaned = strip_comments(fh.read())

    consts = {m.group(1): unescape(m.group(2)) for m in CONST_DECL_RE.finditer(cleaned)}
    corpus.file_consts[rel] = consts
    corpus.file_classes[rel] = CLASS_DECL_RE.findall(cleaned)
    corpus.global_consts  # touch
    imports = []
    for m in STATIC_IMPORT_RE.finditer(cleaned):
        target = m.group(1)
        const, _, cls = target.rpartition(".")
        if const == "*":
            imports.append(("wildcard", cls.rpartition(".")[2], None))
        else:
            imports.append(("const", cls.rpartition(".")[2], const))
    corpus.file_static_imports[rel] = imports

    for name, value in consts.items():
        corpus.global_consts[name].add(value)
    for cls in corpus.file_classes[rel]:
        for name, value in consts.items():
            corpus.class_index[cls][name].append(value)

    idx = 0
    while True:
        pos = cleaned.find(ANNOTATION, idx)
        if pos < 0:
            break
        end = pos + len(ANNOTATION)
        # 避免匹配到更长名称的注解（如 @RequirePermissionXxx）
        after = cleaned[end:end + 1]
        if after.isalnum() or after in ("_",):
            idx = end
            continue
        j = end
        while j < len(cleaned) and cleaned[j].isspace():
            j += 1
        elements: list[str] = []
        if j < len(cleaned) and cleaned[j] == "(":
            got = extract_args(cleaned, j)
            if got is None:
                idx = end
                continue
            args_text, close = got
            elements = parse_annotation_args(args_text)
            idx = close + 1
        else:
            idx = end  # 裸注解（无括号），value 默认空，无资源码需要校验
        if elements:
            line = cleaned.count("\n", 0, pos) + 1
            usages.append((scope, Usage(path=rel, line=line, elements=elements)))


def parse_annotation_args(args_text: str) -> list[str]:
    """解析注解实参，收集 value / permissions 与位置参数里的全部表达式。"""
    elements: list[str] = []
    for part in split_top_level(args_text):
        name, expr = split_name_expr(part)
        if name is not None and name not in ("value", "permissions"):
            continue  # requireAll / message / subject 不承载资源码
        expr = expr.strip()
        if not expr:
            continue
        if expr.startswith("{") and expr.endswith("}"):
            elements.extend(e.strip() for e in split_top_level(expr[1:-1]) if e.strip())
        else:
            elements.append(expr)
    return elements


def resolve_element(expr: str, rel: str, corpus: Corpus):
    """把注解里的单个元素解析成资源码；返回 (code, 备注)。"""
    if expr.startswith('"'):
        if not expr.endswith('"') or len(expr) < 2:
            return None, f"无法解析的字符串字面量：{expr}"
        return unescape(expr[1:-1]), None
    if '"' in expr:
        return None, f"不支持的表达式：{expr}"
    if not IDENT_RE.match(expr):
        return None, f"不支持的表达式：{expr}"
    cls, _, const = expr.rpartition(".")
    if not cls:
        const = expr
        cls = None
    value = resolve_const(const, cls, rel, corpus)
    if value is AMBIGUOUS:
        return None, f"常量重名无法消歧：{expr}"
    if value is None:
        return None, f"找不到常量定义：{expr}"
    return value, None


def resolve_const(name: str, qualified_class: str | None, rel: str, corpus: Corpus):
    if qualified_class:
        values = corpus.class_index.get(qualified_class, {}).get(name)
        if not values:
            return None
        if len(set(values)) == 1:
            return values[0]
        return AMBIGUOUS
    if name in corpus.file_consts.get(rel, {}):
        return corpus.file_consts[rel][name]
    for kind, cls, const in corpus.file_static_imports.get(rel, []):
        if kind == "const" and const != name:
            continue
        values = corpus.class_index.get(cls, {}).get(name)
        if values:
            if len(set(values)) == 1:
                return values[0]
            return AMBIGUOUS
    values = corpus.global_consts.get(name)
    if values and len(values) == 1:
        return next(iter(values))
    if values:
        return AMBIGUOUS
    return None


# --------------------------------------------------------------------------- #
# seed 提取
# --------------------------------------------------------------------------- #

def parse_value_rows(rest: str) -> list[tuple[str, str]]:
    """解析 INSERT ... VALUES 后面的行元组列表，直到语句结尾的 ';'。

    支持单行（每条 INSERT 一行 + ON CONFLICT）与多行批量（VALUES (...), (...)）两种写法，
    每个顶层元组取前两个值：资源码与类型。
    """
    rows: list[tuple[str, str]] = []
    i = 0
    n = len(rest)
    while i < n:
        c = rest[i]
        if c == ";":
            break
        if c.isspace() or c == ",":
            i += 1
            continue
        if c != "(":
            i += 1  # ON CONFLICT / DO NOTHING 等尾缀，逐字符跳过
            continue
        # 元组开始：先定位与之配对的右括号（忽略字符串内的括号）
        depth = 1
        j = i + 1
        quote = None
        while j < n and depth > 0:
            ch = rest[j]
            if quote:
                if ch == "\\":
                    j += 2
                    continue
                if ch == quote:
                    quote = None
                j += 1
                continue
            if ch == "'":
                quote = ch
                j += 1
                continue
            if ch == "(":
                depth += 1
            elif ch == ")":
                depth -= 1
            j += 1
        inner = rest[i + 1:j - 1]
        i = j
        parts = split_top_level(inner)
        if len(parts) < 2:
            continue
        first = parts[0].strip()
        second = parts[1].strip()
        if first.startswith("'") and first.endswith("'") and len(first) >= 2:
            code = first[1:-1].replace("\\'", "'")
            typ = second[1:-1] if second.startswith("'") and second.endswith("'") else second
            rows.append((code, typ))
    return rows


def extract_seed_codes(backend: str) -> dict[str, tuple[str, str]]:
    """从 Liquibase XML 提取 auth.resources 的 (id, type)；返回 {资源码: (type, 来源文件)}。"""
    seeds: dict[str, tuple[str, str]] = {}
    for root, dirs, files in os.walk(backend):
        dirs[:] = [d for d in dirs if d not in SKIP_DIRS]
        if os.path.relpath(root, backend).replace(os.sep, "/") != ".":
            rel_root = os.path.relpath(root, backend).replace(os.sep, "/")
            if not rel_root.startswith("domains") and not rel_root.startswith("commons"):
                continue
        for f in files:
            if not f.endswith(".xml"):
                continue
            p = os.path.join(root, f)
            rel = os.path.relpath(p, backend).replace(os.sep, "/")
            if "/src/main/resources/db/changelog/" not in f"/{rel}":
                continue
            with open(p, encoding="utf-8", errors="replace") as fh:
                text = fh.read()
            for m in SEED_INSERT_RE.finditer(text):
                rest = text[m.end():]
                vm = SEED_VALUES_RE.search(rest)
                if vm is None:
                    continue
                for code, typ in parse_value_rows(rest[vm.end():]):
                    seeds.setdefault(code, (typ, rel))
    return seeds


# --------------------------------------------------------------------------- #
# 主流程
# --------------------------------------------------------------------------- #

def main() -> int:
    parser = argparse.ArgumentParser(
        description="校验 @RequirePermission 引用的资源码是否都有 auth.resources seed")
    parser.add_argument("--include-tests", action="store_true",
                        help="附带扫描 src/test/java 中的注解引用（仅展示，不计入退出码）")
    parser.add_argument("--verbose", action="store_true",
                        help="列出 seed 中未被注解引用的资源明细")
    parser.add_argument("--backend", default=None,
                        help="backend 目录，默认取脚本所在目录的上一级")
    args = parser.parse_args()

    backend = os.path.abspath(
        args.backend or os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))
    backend = os.path.normpath(backend)

    corpus = Corpus()
    usages: list[tuple[str, Usage]] = []
    scanned = 0
    for path, rel, scope in walk_java_files(backend, args.include_tests):
        scanned += 1
        scan_java(path, rel, corpus, usages, scope)

    seeds = extract_seed_codes(backend)

    # 解析全部引用
    missing: dict[str, list[tuple[str, int]]] = defaultdict(list)   # 主代码缺失：code -> [(file, line)]
    unresolved: list[tuple[str, str, int]] = []                    # (表达式, file, line)
    test_findings: list[str] = []
    referenced: set[str] = set()
    main_usage_count = 0

    for scope, usage in usages:
        if scope == "main":
            main_usage_count += 1
        for expr in usage.elements:
            code, note = resolve_element(expr, usage.path, corpus)
            if code is None:
                line = (f"{usage.path}:{usage.line}  {expr}"
                        if note is None else f"{usage.path}:{usage.line}  {note}")
                if scope == "main":
                    unresolved.append((expr, usage.path, usage.line))
                else:
                    test_findings.append(line)
                continue
            if scope == "main":
                referenced.add(code)
                if code not in seeds:
                    missing[code].append((usage.path, usage.line))
            else:
                test_findings.append(f"{usage.path}:{usage.line}  {expr} -> {code}")

    # 汇总输出
    print("@RequirePermission 资源码 seed 校验")
    print(f"  扫描 Java 文件：{scanned} 个（src/main/java"
          + ("，含 src/test/java" if args.include_tests else "") + "）")
    by_source: dict[str, int] = defaultdict(int)
    for _, (_, rel) in seeds.items():
        by_source[rel] += 1
    seed_desc = "、".join(f"{rel}（{cnt} 条）" for rel, cnt in sorted(by_source.items()))
    print(f"  seed 资源总数：{len(seeds)} 条  {seed_desc}")
    print(f"  注解使用：{main_usage_count} 处（生产代码），资源码去重 {len(referenced)} 个")
    print()

    ok = True
    if missing:
        ok = False
        total_loc = sum(len(v) for v in missing.values())
        print(f"✗ 注解引用了，但 seed 中没有的资源码（{len(missing)} 个 / {total_loc} 处）：")
        for code in sorted(missing):
            print(f"  - {code}")
            for path, line in sorted(missing[code]):
                print(f"      {path}:{line}")
        print()
    else:
        print("✓ 生产代码引用的所有资源码在 seed 中均存在")
        print()

    if unresolved:
        ok = False
        print(f"✗ 无法解析的常量引用（{len(unresolved)} 处）：")
        for expr, path, line in unresolved:
            print(f"  - {expr}  ← {path}:{line}")
        print()
    else:
        print("✓ 注解中的常量引用全部解析成功")
        print()

    unreferenced = {code: meta for code, meta in seeds.items() if code not in referenced}
    by_type: dict[str, int] = defaultdict(int)
    for typ, _ in unreferenced.values():
        by_type[typ] += 1
    type_desc = "、".join(f"{t} {c} 条" for t, c in sorted(by_type.items())) or "无"
    print(f"ℹ seed 中未被注解引用的资源：{len(unreferenced)} 条（{type_desc}；"
          "菜单/前端按钮类不挂注解，仅供参考）")
    if args.verbose and unreferenced:
        for code in sorted(unreferenced):
            typ, rel = unreferenced[code]
            print(f"    - {code}（{typ}，{rel}）")
    print()

    if args.include_tests and test_findings:
        print(f"ℹ 测试代码中的注解引用（{len(test_findings)} 处，不计入结果）：")
        for line in test_findings:
            print(f"    - {line}")
        print()

    if ok:
        print("结果：通过")
        return 0
    print("结果：发现问题（见上方 ✗ 清单）")
    return 1


if __name__ == "__main__":
    sys.exit(main())
