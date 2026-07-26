#!/bin/sh

# 无需手动加sudo运行,脚本内部会自动用sudo执行需要权限的命令

_setup_static_ip_sourced=0
(return 0 2>/dev/null) && _setup_static_ip_sourced=1

if [ "$_setup_static_ip_sourced" -eq 1 ]; then
	return 0
fi

DUMMY_IFACE="dummy0"
DUMMY_IP="10.10.10.1/24"

# 检查接口是否已经存在
if sudo ip link show "$DUMMY_IFACE" >/dev/null 2>&1; then
	# 接口存在,再检查IP是否已经配置正确
	if sudo ip addr show "$DUMMY_IFACE" | grep -q "$(echo "$DUMMY_IP" | cut -d'/' -f1)"; then
		echo "check pass: 接口 $DUMMY_IFACE 已存在,IP $DUMMY_IP 已配置"
	else
		echo "接口 $DUMMY_IFACE 已存在,但IP未配置或不一致,正在补充配置..."
		sudo ip addr add "$DUMMY_IP" dev "$DUMMY_IFACE" 2>/dev/null
		sudo ip link set "$DUMMY_IFACE" up
		echo "check pass: 接口 $DUMMY_IFACE 已补充配置 $DUMMY_IP"
	fi
else
	# 接口不存在,创建
	echo "接口 $DUMMY_IFACE 不存在,正在创建..."
	sudo ip link add "$DUMMY_IFACE" type dummy
	sudo ip addr add "$DUMMY_IP" dev "$DUMMY_IFACE"
	sudo ip link set "$DUMMY_IFACE" up

	# 验证创建结果
	if sudo ip link show "$DUMMY_IFACE" >/dev/null 2>&1; then
		echo "check pass: 接口 $DUMMY_IFACE 创建成功,IP: $DUMMY_IP"
	else
		echo "错误: 接口 $DUMMY_IFACE 创建失败" >&2
		exit 1
	fi
fi
