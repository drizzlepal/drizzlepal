#!/usr/bin/env python3
"""Build per-OS standalone release bundles with an embedded Node runtime."""
import os
import pathlib
import shutil
import sys
import tarfile
import urllib.request
import zipfile

ROOT = pathlib.Path(__file__).resolve().parents[1]
OUTPUT_DIR = ROOT / "binaries"
CACHE_DIR = ROOT / ".node-cache"
NODE_VERSION = "22.21.1"
BASE_URL = os.environ.get(
    "PI_NODE_MIRROR", "https://npmmirror.com/mirrors/node"
).rstrip("/") + f"/v{NODE_VERSION}"

TARGETS = {
    "linux-x64": (f"node-v{NODE_VERSION}-linux-x64.tar.xz", f"node-v{NODE_VERSION}-linux-x64/bin/node", False),
    "darwin-x64": (f"node-v{NODE_VERSION}-darwin-x64.tar.xz", f"node-v{NODE_VERSION}-darwin-x64/bin/node", False),
    "darwin-arm64": (f"node-v{NODE_VERSION}-darwin-arm64.tar.xz", f"node-v{NODE_VERSION}-darwin-arm64/bin/node", False),
    "win-x64": (f"node-v{NODE_VERSION}-win-x64.zip", f"node-v{NODE_VERSION}-win-x64/node.exe", True),
}


def download(name: str) -> pathlib.Path:
    CACHE_DIR.mkdir(parents=True, exist_ok=True)
    target = CACHE_DIR / name
    if target.exists() and target.stat().st_size > 1024 * 1024:
        try:
            if name.endswith(".zip"):
                with zipfile.ZipFile(target) as zf:
                    zf.namelist()
            else:
                with tarfile.open(target, "r:xz") as tf:
                    tf.getnames()
            return target
        except Exception:
            # 上次超时留下的半截文件，重新下载。
            target.unlink()
    print(f"downloading {name} ...", flush=True)
    urllib.request.urlretrieve(f"{BASE_URL}/{name}", target)
    return target


def extract_node(target: str, archive: pathlib.Path, member: str, is_zip: bool) -> pathlib.Path:
    dest = CACHE_DIR / target
    node_path = dest / ("node.exe" if is_zip else "node")
    if node_path.exists() and node_path.stat().st_size > 1024 * 1024:
        return node_path
    dest.mkdir(parents=True, exist_ok=True)
    if is_zip:
        with zipfile.ZipFile(archive) as zf:
            data = zf.read(member)
    else:
        with tarfile.open(archive, "r:xz") as tf:
            handle = tf.extractfile(member)
            if handle is None:
                raise RuntimeError(f"node binary not found in {archive}: {member}")
            data = handle.read()
    node_path.write_bytes(data)
    node_path.chmod(0o755)
    return node_path


def write_launcher(bundle: pathlib.Path, is_windows: bool) -> None:
    if is_windows:
        launcher = bundle / "start.bat"
        launcher.write_text(
            "@echo off\r\n"
            'if "%PORT%"=="" set PORT=9300\r\n'
            'if "%NITRO_HOST%"=="" set NITRO_HOST=0.0.0.0\r\n'
            '"%~dp0node.exe" "%~dp0app\\server\\index.mjs"\r\n',
            encoding="utf-8",
        )
    else:
        launcher = bundle / "start.sh"
        launcher.write_text(
            "#!/bin/sh\n"
            'DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)\n'
            "export PORT=${PORT:-9300}\n"
            "export NITRO_HOST=${NITRO_HOST:-0.0.0.0}\n"
            'exec "$DIR/node" "$DIR/app/server/index.mjs" "$@"\n',
            encoding="utf-8",
        )
        launcher.chmod(0o755)


def build_target(target: str) -> pathlib.Path:
    archive_name, member, is_windows = TARGETS[target]
    node_bin = extract_node(target, download(archive_name), member, is_windows)

    OUTPUT_DIR.mkdir(parents=True, exist_ok=True)
    bundle = OUTPUT_DIR / f"pi-agent-{target}"
    shutil.rmtree(bundle, ignore_errors=True)
    (bundle / "app").mkdir(parents=True)
    shutil.copytree(ROOT / ".output" / "public", bundle / "app" / "public")
    shutil.copytree(ROOT / ".output" / "server", bundle / "app" / "server")
    shutil.copy2(node_bin, bundle / ("node.exe" if is_windows else "node"))
    write_launcher(bundle, is_windows)

    archive_path = OUTPUT_DIR / f"pi-agent-{target}.{'zip' if is_windows else 'tar.gz'}"
    if archive_path.exists():
        archive_path.unlink()
    if is_windows:
        with zipfile.ZipFile(archive_path, "w", zipfile.ZIP_DEFLATED) as zf:
            for file in bundle.rglob("*"):
                if file.is_file():
                    zf.write(file, file.relative_to(bundle))
    else:
        with tarfile.open(archive_path, "w:gz") as tf:
            tf.add(bundle, arcname=bundle.name)
    print(f"ready: {archive_path} ({archive_path.stat().st_size // 1024 // 1024} MB)", flush=True)
    return bundle


def main() -> None:
    selected = sys.argv[1:] or list(TARGETS)
    for target in selected:
        if target not in TARGETS:
            raise SystemExit(f"unknown target: {target}")
        build_target(target)


if __name__ == "__main__":
    main()
