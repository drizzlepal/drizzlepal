#!/usr/bin/env python3
"""把 doc/content/items 下的重写稿导入内容管理系统。

工作方式：
  1. 交互式输入用户名 / 密码，走 /api/auth/login 拿访问令牌（用登录人的身份做后续所有调用）；
  2. 遍历目录里的 *.md（README.md 除外），每篇按「标题 / 标签 / 正文」拆开；
  3. 正文里引用的本地图片（assets/*.svg 等）逐张上传成该内容的附件，
     再把 Markdown 里的相对路径改写成后端代理地址 /api/contents/<id>/attachments/<aid>/raw；
  4. 创建内容 -> 上传附件 -> 用改写后的正文更新 -> 发布。

用法：
  python3 scripts/import-content-items.py                 # 逐个确认后导入
  python3 scripts/import-content-items.py --yes           # 不再逐个确认
  python3 scripts/import-content-items.py --update --yes  # 已存在的就地更新（正文/摘要/标签/缺图）
  python3 scripts/import-content-items.py --dry-run       # 只解析和打印，不发请求
  python3 scripts/import-content-items.py --only 05       # 只导 slug 含 "05" 的
  python3 scripts/import-content-items.py --no-publish    # 只建草稿不发布
  python3 scripts/import-content-items.py --force         # 同名内容已存在时仍然再建一份
  python3 scripts/import-content-items.py --tags-only     # 只处理标签：创建缺失 + 补颜色/描述
  python3 scripts/import-content-items.py --recalc-usage  # 导入后让后端重算标签使用次数

标签默认行为：库里没有的标签自动创建（带颜色与描述），已有标签缺颜色/描述时补齐；
颜色会自动避开库里已占用的值（后端要求标签颜色唯一）；
`--no-create-tags` / `--no-fix-tag-meta` 可分别关掉。

环境变量：
  GATEWAY_BASE_URL  网关地址，默认 http://127.0.0.1:9005
  IMPORT_USERNAME   预设用户名（不设则交互输入）
  IMPORT_PASSWORD   预设密码（仅供无人值守场景，缺省交互输入且不回显）
"""

from __future__ import annotations

import argparse
import colorsys
import getpass
import json
import mimetypes
import os
import re
import sys
import uuid
from pathlib import Path
from typing import Any
from urllib import error as urlerror
from urllib import request as urlrequest

DEFAULT_BASE_URL = os.environ.get("GATEWAY_BASE_URL", "http://127.0.0.1:9005")
DEFAULT_DIR = "doc/content/items"
SKIP_FILES = {"README.md"}

IMAGE_RE = re.compile(r"!\[([^\]]*)\]\(([^)\s]+)(\s+\"[^\"]*\")?\)")
META_RE = re.compile(r"^>\s*(?:归档自\s*`([^`]+)`\s*[｜|]\s*)?标签[:：](.+)$")


class HttpError(RuntimeError):
    """带状态码和响应体的 HTTP 错误，方便定位 400/403。"""

    def __init__(self, status: int, url: str, body: str):
        super().__init__(f"HTTP {status} {url}: {body[:400]}")
        self.status = status
        self.url = url
        self.body = body


class Client:
    """极简 HTTP 客户端：JSON + multipart，统一带 Bearer 头。"""

    def __init__(self, base_url: str, timeout: int = 60):
        self.base_url = base_url.rstrip("/")
        self.timeout = timeout
        self.token: str | None = None

    def _headers(self, extra: dict[str, str] | None = None) -> dict[str, str]:
        headers = {"Accept": "application/json"}
        if self.token:
            headers["Authorization"] = f"Bearer {self.token}"
        if extra:
            headers.update(extra)
        return headers

    def request(
        self,
        method: str,
        path: str,
        payload: dict[str, Any] | None = None,
        raw_body: bytes | None = None,
        content_type: str | None = None,
    ) -> Any:
        url = f"{self.base_url}{path}"
        data: bytes | None = None
        headers = self._headers()
        if payload is not None:
            data = json.dumps(payload, ensure_ascii=False).encode("utf-8")
            headers["Content-Type"] = "application/json; charset=utf-8"
        elif raw_body is not None:
            data = raw_body
            if content_type:
                headers["Content-Type"] = content_type
        req = urlrequest.Request(url, data=data, headers=headers, method=method)
        try:
            with urlrequest.urlopen(req, timeout=self.timeout) as resp:
                body = resp.read()
                if not body:
                    return None
                text = body.decode("utf-8", errors="replace")
                try:
                    return json.loads(text)
                except json.JSONDecodeError:
                    return text
        except urlerror.HTTPError as exc:
            detail = exc.read().decode("utf-8", errors="replace")
            raise HttpError(exc.code, url, detail) from exc
        except urlerror.URLError as exc:
            raise RuntimeError(f"连不上 {url}：{exc.reason}") from exc

    def upload(self, path: str, file_path: Path, field: str = "file") -> Any:
        boundary = f"----drizzlepal{uuid.uuid4().hex}"
        mime = mimetypes.guess_type(file_path.name)[0] or "application/octet-stream"
        head = (
            f"--{boundary}\r\n"
            f'Content-Disposition: form-data; name="{field}"; filename="{file_path.name}"\r\n'
            f"Content-Type: {mime}\r\n\r\n"
        ).encode("utf-8")
        body = head + file_path.read_bytes() + f"\r\n--{boundary}--\r\n".encode("utf-8")
        return self.request(
            "POST", path, raw_body=body, content_type=f"multipart/form-data; boundary={boundary}"
        )


def unwrap(response: Any) -> Any:
    """兼容裸 DTO 与 {success,data} / {data} 两种返回形态。"""
    if isinstance(response, dict):
        if "data" in response and ("success" in response or "code" in response):
            return response["data"]
        return response
    return response


def login(client: Client) -> dict[str, Any]:
    username = os.environ.get("IMPORT_USERNAME") or input("用户名: ").strip()
    if not username:
        raise SystemExit("用户名不能为空")
    password = os.environ.get("IMPORT_PASSWORD")
    if password is None:
        password = getpass.getpass("密码: ")
    if not password:
        raise SystemExit("密码不能为空")
    try:
        result = unwrap(
            client.request(
                "POST",
                "/api/auth/login",
                {
                    "identifier": username,
                    "password": password,
                    "deviceType": "WEB",
                    "deviceId": "content-import-script",
                },
            )
        )
    except HttpError as exc:
        raise SystemExit(f"登录失败（HTTP {exc.status}）：{exc.body}") from exc
    except RuntimeError as exc:
        raise SystemExit(str(exc)) from exc
    if not isinstance(result, dict) or not result.get("accessToken"):
        raise SystemExit(f"登录失败，返回：{result}")
    client.token = result["accessToken"]
    print(f"已登录：{username}（userId={result.get('userId')}）")
    return result


TAG_PALETTE = [
    "#0ea5e9",
    "#8b5cf6",
    "#f97316",
    "#22c55e",
    "#ec4899",
    "#eab308",
    "#06b6d4",
    "#ef4444",
    "#3b82f6",
    "#a855f7",
]


def tag_color(name: str) -> str:
    """按名称稳定取一个调色板颜色，保证同一标签每次跑都是同一个色。"""
    return TAG_PALETTE[sum(ord(ch) for ch in name) % len(TAG_PALETTE)]


def unused_color(preferred: str, used: set[str]) -> str:
    """挑一个未被占用的颜色：先 preferred，再扫调色板，最后沿色轮生成。

    后端要求标签颜色唯一；标签库变大后固定调色板必然撞色（HTTP 400 TagColorDuplicate），
    所以新建与补色都要避开在用颜色。
    """
    for color in (preferred, *TAG_PALETTE):
        if color.lower() not in used:
            return color
    for i in range(360):
        hue = (i * 17) % 360 / 360
        red, green, blue = colorsys.hls_to_rgb(hue, 0.42, 0.62)
        color = "#%02x%02x%02x" % (round(red * 255), round(green * 255), round(blue * 255))
        if color not in used:
            return color
    raise RuntimeError("找不到未被占用的标签颜色，请人工指定后再导入")


def tag_slug(name: str) -> str:
    slug = "".join(ch if ch.isalnum() else "-" for ch in name.lower()).strip("-")
    return slug or "tag"


def default_tag_description(name: str) -> str:
    return f"用于归档与筛选「{name}」相关内容"


def pick_content_category(client: Client) -> str | None:
    """取一个「内容相关」的标签类别，找不到就退到第一个类别。"""
    try:
        data = unwrap(client.request("GET", "/api/admin/tag-categories?page=1&size=100"))
    except HttpError:
        return None
    records = (data or {}).get("records") or []
    for item in records:
        if "内容" in (item.get("name") or ""):
            return item.get("id")
    return records[0].get("id") if records else None


def list_tags(client: Client) -> dict[str, dict[str, Any]]:
    """拉全量标签：名称 -> {id, color, description}。"""
    tags: dict[str, dict[str, Any]] = {}
    page = 1
    while True:
        data = unwrap(client.request("GET", f"/api/admin/tags?page={page}&size=200"))
        records = (data or {}).get("records") or []
        for item in records:
            name = (item.get("name") or "").strip()
            if name and item.get("id"):
                tags.setdefault(
                    name,
                    {
                        "id": item["id"],
                        "slug": item.get("slug") or "",
                        "color": item.get("color") or "",
                        "description": item.get("description") or "",
                        "categoryIds": item.get("categoryIds") or [],
                    },
                )
        total = int((data or {}).get("total") or 0)
        if not records or len(tags) >= total or page >= 50:
            break
        page += 1
    return tags


def ensure_tags(
    client: Client,
    wanted: list[str],
    create_missing: bool,
    backfill_meta: bool,
) -> dict[str, str]:
    """解析/创建标签，返回 名称 -> id。

    - create_missing：库里有没的标签就建，带颜色与描述（否则前端只剩文字，没有色点）
    - backfill_meta：已有标签缺颜色/描述时补齐（PUT 只改元信息，不动关联）
    """
    tags = list_tags(client)
    print(f"标签库：{len(tags)} 个")
    used_colors = {meta["color"].lower() for meta in tags.values() if meta["color"]}

    category_id = None
    if create_missing or backfill_meta:
        category_id = pick_content_category(client)

    created = 0
    filled = 0
    for name in wanted:
        meta = tags.get(name)
        if meta is None:
            if not create_missing:
                continue
            payload: dict[str, Any] = {
                "name": name,
                "slug": tag_slug(name),
                "color": unused_color(tag_color(name), used_colors),
                "description": default_tag_description(name),
            }
            if category_id:
                payload["categoryIds"] = [category_id]
            created_tag = unwrap(client.request("POST", "/api/admin/tags", payload))
            tag_id = (created_tag or {}).get("id")
            if tag_id:
                used_colors.add(payload["color"].lower())
                tags[name] = {"id": tag_id, "color": payload["color"], "description": payload["description"]}
                created += 1
            continue

        if backfill_meta and (not meta["color"] or not meta["description"]):
            # 更新接口对 slug / categoryIds 是必填的（缺了会 500/400），
            # 这里按「保留原值，缺失才补」处理，避免把已有 slug 冲掉。
            payload: dict[str, Any] = {
                "name": name,
                "slug": meta["slug"] or tag_slug(name),
                "color": meta["color"] or unused_color(tag_color(name), used_colors),
                "description": meta["description"] or default_tag_description(name),
            }
            if meta["categoryIds"]:
                payload["categoryIds"] = meta["categoryIds"]
            elif category_id:
                payload["categoryIds"] = [category_id]
            unwrap(client.request("PUT", f"/api/admin/tags/{meta['id']}", payload))
            meta["color"] = payload["color"]
            meta["description"] = payload["description"]
            used_colors.add(payload["color"].lower())
            filled += 1

    if created:
        print(f"新建标签：{created} 个（已带颜色与描述）")
    if filled:
        print(f"补齐标签元信息：{filled} 个")

    return {name: meta["id"] for name, meta in tags.items()}


def parse_item(path: Path) -> dict[str, Any]:
    text = path.read_text(encoding="utf-8")
    lines = text.splitlines()
    title = ""
    meta_source = None
    body_start = 0
    for idx, line in enumerate(lines):
        if line.startswith("# ") and not title:
            title = line[2:].strip()
            continue
        if line.startswith(">"):
            meta_source = META_RE.match(line.strip())
            body_start = idx + 1
            break
        if line.strip() and not line.startswith("#"):
            body_start = idx
            break
    if not title:
        raise ValueError(f"{path.name}: 找不到一级标题")
    body = "\n".join(lines[body_start:]).lstrip("\n").rstrip() + "\n"
    tags: list[str] = []
    origin = ""
    if meta_source:
        origin = meta_source.group(1)
        tags = [t.strip() for t in re.split(r"[、,，]", meta_source.group(2)) if t.strip()]
    summary = build_summary(body)
    return {
        "slug": path.stem,
        "file": path,
        "title": title,
        "origin": origin,
        "tags": tags,
        "summary": summary,
        "body": body,
    }


def build_summary(body: str, limit: int = 160) -> str:
    """摘要取正文第一段非标题、非图片、非引用的文字。"""
    for block in body.split("\n\n"):
        text = block.strip()
        if not text or text.startswith(("#", ">", "!", "|", "```", "-", "*", "1.")):
            continue
        text = re.sub(r"\[([^\]]+)\]\([^)]*\)", r"\1", text)
        text = re.sub(r"[`*_]", "", text).replace("\n", " ")
        return text[:limit]
    return ""


def local_images(item: dict[str, Any]) -> list[tuple[str, Path]]:
    found: list[tuple[str, Path]] = []
    for match in IMAGE_RE.finditer(item["body"]):
        ref = match.group(2)
        if ref.startswith(("http://", "https://", "data:")):
            continue
        target = (item["file"].parent / ref).resolve()
        found.append((ref, target))
    return found


def find_content_id(client: Client, title: str) -> str | None:
    """按标题精确匹配查已存在的内容 ID。"""
    data = unwrap(client.request("GET", f"/api/contents?page=1&size=50&keyword={urlquote(title)}"))
    for record in (data or {}).get("records") or []:
        if (record.get("title") or "").strip() == title:
            return record.get("id")
    return None


def content_exists(client: Client, title: str) -> bool:
    return find_content_id(client, title) is not None


def urlquote(value: str) -> str:
    from urllib.parse import quote

    return quote(value, safe="")


def existing_detail(client: Client, content_id: str) -> dict[str, Any]:
    """取内容详情：已发布状态与「文件名 -> 附件 ID」映射，更新时复用。"""
    detail = unwrap(client.request("GET", f"/api/contents/{content_id}")) or {}
    attachments: dict[str, str] = {}
    for attachment in detail.get("attachments") or []:
        name = attachment.get("fileName")
        aid = attachment.get("id")
        if name and aid and not attachment.get("archived"):
            attachments[name] = aid
    return {"status": (detail.get("status") or "").upper(), "attachments": attachments}


def sync_attachments(
    client: Client,
    content_id: str,
    images: list[tuple[str, Path]],
    reuse: dict[str, str],
    slug: str,
) -> dict[str, str]:
    """上传缺失的图片并返回 文件名 -> 附件 ID 的完整映射。"""
    resolved = dict(reuse)
    for _ref, target in images:
        if target.name in resolved:
            continue
        attachment = unwrap(client.upload(f"/api/contents/{content_id}/attachments", target))
        attachment_id = (attachment or {}).get("id")
        if not attachment_id:
            raise RuntimeError(f"{slug}: 上传 {target.name} 失败，返回 {attachment}")
        resolved[target.name] = attachment_id
        print(f"  附件 {target.name} -> {attachment_id}（新增）")
    return resolved


def rewrite_body(body: str, images: list[tuple[str, Path]], content_id: str, attachments: dict[str, str]) -> str:
    """把 Markdown 里的本地图片路径改写为后端附件代理地址。"""
    for ref, target in images:
        attachment_id = attachments.get(target.name)
        if not attachment_id:
            continue
        new_url = f"/api/contents/{content_id}/attachments/{attachment_id}/raw"
        body = body.replace(f"]({ref})", f"]({new_url})")
    return body


def import_item(
    client: Client,
    item: dict[str, Any],
    tag_map: dict[str, str],
    visibility: str,
    publish: bool,
    force: bool,
    dry_run: bool,
    update: bool = False,
) -> dict[str, Any]:
    slug = item["slug"]
    tag_ids = [tag_map[name] for name in item["tags"] if name in tag_map]
    missing_tags = [name for name in item["tags"] if name not in tag_map]
    images = local_images(item)

    print(f"\n▶ {slug}")
    print(f"  标题：{item['title']}")
    print(f"  正文：{len(item['body'])} 字符｜标签：{item['tags'] or '无'}｜图片：{len(images)}")
    if missing_tags:
        print(f"  ⚠ 标签库里没有：{'、'.join(missing_tags)}（跳过这些标签）")
    for ref, target in images:
        if not target.exists():
            raise FileNotFoundError(f"{slug}: 图片不存在 {ref}")

    if dry_run:
        return {"slug": slug, "status": "dry-run"}

    existing_id = find_content_id(client, item["title"])

    if existing_id and update:
        print(f"  更新已存在内容 contentId={existing_id}")
        detail = existing_detail(client, existing_id)
        reuse = detail["attachments"]
        attachments = sync_attachments(client, existing_id, images, reuse, slug)
        rewritten = rewrite_body(item["body"], images, existing_id, attachments)
        unwrap(
            client.request(
                "PUT",
                f"/api/contents/{existing_id}",
                {
                    "type": "ARTICLE",
                    "title": item["title"],
                    "summary": item["summary"],
                    "bodyFormat": "MARKDOWN",
                    "body": rewritten,
                    "visibility": visibility,
                    "tagIds": tag_ids,
                    "changeNote": "导入脚本同步：正文与附件按源文件更新",
                },
            )
        )
        print(f"  已更新正文（复用附件 {len(reuse)} 个，本次新增 {len(attachments) - len(reuse)} 个）")
        if publish:
            if detail["status"] == "PUBLISHED":
                print("  已是发布态，跳过 publish（状态机不允许重复发布）")
            else:
                unwrap(client.request("POST", f"/api/contents/{existing_id}/publish"))
                print("  已发布")
        return {
            "slug": slug,
            "status": "updated",
            "contentId": existing_id,
            "attachments": len(attachments),
        }

    if existing_id and not force:
        print("  已存在同名内容，跳过（--update 可更新，--force 可强制再建一份）")
        return {"slug": slug, "status": "skipped"}

    created = unwrap(
        client.request(
            "POST",
            "/api/contents",
            {
                "type": "ARTICLE",
                "title": item["title"],
                "summary": item["summary"],
                "bodyFormat": "MARKDOWN",
                "body": item["body"],
                "visibility": visibility,
                "tagIds": tag_ids,
            },
        )
    )
    content_id = (created or {}).get("id")
    if not content_id:
        raise RuntimeError(f"{slug}: 创建失败，返回 {created}")
    print(f"  已创建 contentId={content_id}")

    attachments = sync_attachments(client, content_id, images, {}, slug)
    rewritten = rewrite_body(item["body"], images, content_id, attachments)

    if rewritten != item["body"]:
        unwrap(
            client.request(
                "PUT",
                f"/api/contents/{content_id}",
                {
                    "type": "ARTICLE",
                    "title": item["title"],
                    "summary": item["summary"],
                    "bodyFormat": "MARKDOWN",
                    "body": rewritten,
                    "visibility": visibility,
                    "tagIds": tag_ids,
                    "changeNote": "导入：改写图片为附件代理地址",
                },
            )
        )
        print("  正文已更新为附件代理地址")

    if publish:
        unwrap(client.request("POST", f"/api/contents/{content_id}/publish"))
        print("  已发布")

    return {
        "slug": slug,
        "status": "ok",
        "contentId": content_id,
        "attachments": len(images),
    }


def main() -> int:
    parser = argparse.ArgumentParser(description="导入 doc/content/items 下的内容到内容管理系统")
    parser.add_argument("--base-url", default=DEFAULT_BASE_URL, help=f"网关地址（默认 {DEFAULT_BASE_URL}）")
    parser.add_argument("--dir", default=DEFAULT_DIR, help=f"内容目录（默认 {DEFAULT_DIR}）")
    parser.add_argument("--only", default=None, help="只处理 slug 含该子串的条目")
    parser.add_argument(
        "--visibility", default="PUBLIC", choices=["PUBLIC", "PRIVATE", "UNLISTED"], help="可见性（默认 PUBLIC）"
    )
    parser.add_argument("--no-publish", action="store_true", help="只创建不发布")
    parser.add_argument("--force", action="store_true", help="同名内容已存在时仍然再建一份")
    parser.add_argument(
        "--update",
        action="store_true",
        help="同名内容已存在时就地更新（正文/摘要/标签/缺失图片），不存在则新建；与 --force 互斥",
    )
    parser.add_argument(
        "--no-create-tags",
        action="store_true",
        help="标签库里没有的标签不自动创建（默认会创建，并带上颜色与描述）",
    )
    parser.add_argument(
        "--no-fix-tag-meta",
        action="store_true",
        help="不给已有标签补颜色/描述（默认会补齐缺失项）",
    )
    parser.add_argument(
        "--recalc-usage",
        action="store_true",
        help="导入完成后调用 POST /api/admin/tags/recalc-usage 重算标签使用次数"
        "（后端未升级时该接口 404，会提示改用 scripts/recalc-tag-usage.sh）",
    )
    parser.add_argument(
        "--tags-only",
        action="store_true",
        help="只处理标签（创建缺失 + 补颜色/描述），不导入内容",
    )
    parser.add_argument("--yes", action="store_true", help="不再逐条确认")
    parser.add_argument("--dry-run", action="store_true", help="只解析文件并打印计划，不发任何请求")
    args = parser.parse_args()
    if args.update and args.force:
        parser.error("--update 与 --force 互斥：--update 就地更新，--force 再建一份")

    root = Path(args.dir)
    if not root.is_dir():
        print(f"✗ 目录不存在：{root}", file=sys.stderr)
        return 2

    files = sorted(p for p in root.glob("*.md") if p.name not in SKIP_FILES)
    if args.only:
        files = [p for p in files if args.only in p.stem]
    if not files:
        print(f"✗ {root} 下没有可导入的 md", file=sys.stderr)
        return 2

    items = []
    for path in files:
        try:
            items.append(parse_item(path))
        except Exception as exc:  # noqa: BLE001
            print(f"✗ 解析失败 {path.name}: {exc}", file=sys.stderr)
            return 2

    print(f"准备导入 {len(items)} 篇，目标 {args.base_url}")
    if args.dry_run:
        for item in items:
            print(
                f"  - {item['slug']}: {item['title']}｜标签 {item['tags'] or '无'}"
                f"｜图片 {len(local_images(item))}｜摘要 {item['summary'][:40]}"
            )
        return 0

    client = Client(args.base_url)
    login(client)

    wanted_tags = sorted({name for item in items for name in item["tags"]})
    tag_map = ensure_tags(
        client,
        wanted_tags,
        create_missing=not args.no_create_tags,
        backfill_meta=not args.no_fix_tag_meta,
    )
    if args.tags_only:
        missing = [name for name in wanted_tags if name not in tag_map]
        tail = f"，仍缺 {'、'.join(missing)}" if missing else "，无缺失"
        print(f"\n标签处理完成：共需 {len(wanted_tags)} 个{tail}")
        return 0

    results = []
    failures = []
    for item in items:
        if not args.yes:
            answer = input(f"\n导入「{item['title']}」？[Y/n/q] ").strip().lower()
            if answer == "q":
                print("已中止")
                break
            if answer == "n":
                results.append({"slug": item["slug"], "status": "cancelled"})
                continue
        try:
            results.append(
                import_item(
                    client,
                    item,
                    tag_map,
                    args.visibility,
                    not args.no_publish,
                    args.force,
                    False,
                    args.update,
                )
            )
        except Exception as exc:  # noqa: BLE001
            failures.append((item["slug"], str(exc)))
            print(f"  ✗ 失败：{exc}")

    print("\n===== 汇总 =====")
    for row in results:
        detail = row.get("contentId") or ""
        print(f"  {row['status']:9} {row['slug']:32} {detail}")
    if failures:
        print(f"\n失败 {len(failures)} 篇：")
        for slug, message in failures:
            print(f"  ✗ {slug}: {message}")
        return 1
    ok = sum(1 for r in results if r["status"] in ("ok", "updated"))
    skipped = sum(1 for r in results if r["status"] == "skipped")
    cancelled = sum(1 for r in results if r["status"] == "cancelled")
    created = sum(1 for r in results if r["status"] == "ok")
    updated = sum(1 for r in results if r["status"] == "updated")
    print(
        f"\n完成：成功 {ok} 篇（新建 {created}，更新 {updated}），跳过 {skipped} 篇，取消 {cancelled} 篇"
    )
    if args.recalc_usage:
        try:
            result = unwrap(client.request("POST", "/api/admin/tags/recalc-usage"))
            print(f"标签使用次数重算：修正 {int((result or {}).get('corrected') or 0)} 个")
        except HttpError as exc:
            if exc.status in (404, 405):
                print(
                    "⚠ 后端还没有 /api/admin/tags/recalc-usage（未升级），"
                    "改用 `bash scripts/recalc-tag-usage.sh` 校正"
                )
            else:
                print(f"⚠ 标签使用次数重算失败：HTTP {exc.status} {exc.detail}")
    else:
        print(
            "提示：tag.usage_count 是冗余列，运行期接口不维护它；"
            "加 --recalc-usage 让后端重算，或执行 `bash scripts/recalc-tag-usage.sh`。"
        )
    return 0


if __name__ == "__main__":
    sys.exit(main())
