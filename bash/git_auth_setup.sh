#!/usr/bin/env bash
set -euo pipefail

# 用法: ./git_auth_setup.sh
# 一键配置 git 凭据持久化存储

echo "=== Git 凭据持久化配置 ==="

# 检测是否已配置 credential.helper
CURRENT_HELPER=$(git config --global credential.helper || echo "")
if [[ -n "$CURRENT_HELPER" ]]; then
    echo "检测到已有配置: credential.helper = ${CURRENT_HELPER}"
    read -p "是否覆盖？(y/N): " OVERWRITE
    if [[ "$OVERWRITE" != "y" && "$OVERWRITE" != "Y" ]]; then
        echo "已取消"
        exit 0
    fi
fi

# 检测运行环境
IS_WSL=false
if grep -qi microsoft /proc/version 2>/dev/null; then
    IS_WSL=true
fi

echo ""
echo "请选择凭据存储方式："
echo "  1) store   - 明文存储在 ~/.git-credentials（简单，但密码/token 明文可见）"
echo "  2) cache   - 内存缓存（默认15分钟，重启终端后失效，最安全但不持久）"
echo "  3) libsecret - 使用系统密钥环（Linux 桌面环境，需要 libsecret，最推荐）"
if $IS_WSL; then
    echo "  4) manager - 使用 Windows 凭据管理器（WSL2 专用，推荐！与 Windows Git 共享凭据）"
fi
read -p "输入选项数字: " CHOICE

case "$CHOICE" in
    1)
        git config --global credential.helper store
        echo "✅ 已设置为 store 方式"
        echo "⚠️  注意：凭据将以明文形式保存在 ~/.git-credentials，请确保该文件权限为 600"
        touch ~/.git-credentials
        chmod 600 ~/.git-credentials
        ;;
    2)
        read -p "缓存时长（秒，默认 3600）: " TIMEOUT
        TIMEOUT="${TIMEOUT:-3600}"
        git config --global credential.helper "cache --timeout=${TIMEOUT}"
        echo "✅ 已设置为 cache 方式，超时时间 ${TIMEOUT} 秒"
        ;;
    3)
        # 检查 libsecret helper 是否存在
        LIBSECRET_PATH=""
        for path in /usr/share/doc/git/contrib/credential/libsecret /usr/lib/git-core/git-credential-libsecret; do
            if [[ -e "$path" ]]; then
                LIBSECRET_PATH="$path"
                break
            fi
        done

        if [[ -z "$LIBSECRET_PATH" ]]; then
            echo "未检测到 libsecret helper，尝试编译安装..."
            sudo apt-get update -qq
            sudo apt-get install -y libsecret-1-0 libsecret-1-dev libglib2.0-dev build-essential
            cd /usr/share/doc/git/contrib/credential/libsecret
            sudo make
            LIBSECRET_PATH="/usr/share/doc/git/contrib/credential/libsecret/git-credential-libsecret"
        fi

        git config --global credential.helper "${LIBSECRET_PATH}"
        echo "✅ 已设置为 libsecret 方式，凭据存储在系统密钥环中"
        ;;
    4)
        if ! $IS_WSL; then
            echo "该选项仅适用于 WSL2 环境"
            exit 1
        fi
        # 检查 Windows 端是否安装了 Git（提供 git-credential-manager）
        GCM_PATH="/mnt/c/Program Files/Git/mingw64/bin/git-credential-manager.exe"
        if [[ ! -f "$GCM_PATH" ]]; then
            echo "❌ 未在 Windows 端找到 Git Credential Manager"
            echo "请先在 Windows 上安装 Git for Windows（自带 GCM）: https://git-scm.com/download/win"
            exit 1
        fi
        git config --global credential.helper "/mnt/c/Program\ Files/Git/mingw64/bin/git-credential-manager.exe"
        echo "✅ 已设置为使用 Windows Credential Manager，与 Windows 端 Git 共享凭据"
        ;;
    *)
        echo "无效选项"
        exit 1
        ;;
esac

echo ""
echo "=== 当前配置 ==="
git config --global --get credential.helper
echo ""
echo "提示：下次 git pull/push 时输入一次用户名密码（或 Personal Access Token），"
echo "之后就会按上面选择的方式自动保存，无需重复输入。"