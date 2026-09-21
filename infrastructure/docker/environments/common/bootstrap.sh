#!/usr/bin/env bash
# 单节点开发环境预置脚本：安装 Docker，并配置 SSH 免密登录。
# 不安装/配置任何业务服务。
set -euo pipefail

export DEBIAN_FRONTEND=noninteractive

# ----- 安装 Docker -----
if ! command -v docker >/dev/null 2>&1; then
  apt-get update
  apt-get install -y ca-certificates curl gnupg lsb-release
  install -m 0755 -d /etc/apt/keyrings
  curl -fsSL https://download.docker.com/linux/ubuntu/gpg | gpg --dearmor -o /etc/apt/keyrings/docker.gpg
  chmod a+r /etc/apt/keyrings/docker.gpg
  echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.gpg] https://download.docker.com/linux/ubuntu $(lsb_release -cs) stable" > /etc/apt/sources.list.d/docker.list
  apt-get update
  apt-get install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
  systemctl enable --now docker
fi

usermod -aG docker vagrant || true

# ----- 配置 SSH 免密登录 -----
# 启用公钥登录，禁用密码登录
sed -i 's/^#*PubkeyAuthentication .*/PubkeyAuthentication yes/' /etc/ssh/sshd_config
sed -i 's/^#*PasswordAuthentication .*/PasswordAuthentication no/' /etc/ssh/sshd_config

# 保证 vagrant 用户的 authorized_keys 存在（Vagrant 会注入其公钥）
if [ ! -s /home/vagrant/.ssh/authorized_keys ]; then
  mkdir -p /home/vagrant/.ssh
  touch /home/vagrant/.ssh/authorized_keys
fi
chmod 700 /home/vagrant/.ssh
chmod 600 /home/vagrant/.ssh/authorized_keys
chown -R vagrant:vagrant /home/vagrant/.ssh

systemctl restart ssh >/dev/null 2>&1 || systemctl restart sshd >/dev/null 2>&1 || true
