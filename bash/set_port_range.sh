#!/usr/bin/env bash
set -euo pipefail

# 用法: sudo ./set_port_range.sh <起始端口> <结束端口>
# 示例: sudo ./set_port_range.sh 40000 65535

MIN_PORT="${1:-40000}"
MAX_PORT="${2:-65535}"

if [[ $EUID -ne 0 ]]; then
    echo "请使用 sudo 或以 root 身份运行此脚本"
    exit 1
fi

if [[ "$MIN_PORT" -ge "$MAX_PORT" ]]; then
    echo "起始端口必须小于结束端口"
    exit 1
fi

SYSCTL_CONF="/etc/sysctl.conf"
SYSCTL_D_FILE="/etc/sysctl.d/99-port-range.conf"
PARAM="net.ipv4.ip_local_port_range"

# 1. 立即生效
sysctl -w ${PARAM}="${MIN_PORT} ${MAX_PORT}"

# 2. 写入 /etc/sysctl.d/ 实现持久化（优先，避免污染主配置文件）
if [[ -f "$SYSCTL_D_FILE" ]]; then
    sed -i "/^${PARAM}/d" "$SYSCTL_D_FILE"
fi
echo "${PARAM} = ${MIN_PORT} ${MAX_PORT}" > "$SYSCTL_D_FILE"

# 3. 若主配置文件中也存在旧配置，一并清理，避免冲突覆盖
if grep -q "^${PARAM}" "$SYSCTL_CONF" 2>/dev/null; then
    sed -i "/^${PARAM}/d" "$SYSCTL_CONF"
fi

# 4. 重新加载所有 sysctl 配置确保一致性
sysctl --system > /dev/null

# 5. 校验结果
CURRENT=$(sysctl -n ${PARAM})
echo "当前端口范围: ${CURRENT}"

if [[ "$CURRENT" == "${MIN_PORT}	${MAX_PORT}" ]]; then
    echo "✅ 端口范围修改成功，并已持久化到 ${SYSCTL_D_FILE}"
else
    echo "⚠️ 修改可能未完全生效，请手动检查"
fi