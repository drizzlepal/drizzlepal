#!/bin/bash
# =============================================================================
# 本机直接部署 Jenkins（宿主机，不再容器化）
#   - Jenkins 本体:  官方 Debian 包 (pkg.jenkins.io, jenkins.io-2026.key) + systemd
#   - 工具链:        mise 管理 — 控制器 JDK21 (temurin-21) /
#                    Maven 构建 JDK17 (temurin-17, pipeline 用 /var/lib/jenkins/.mise-java) /
#                    maven / node / pnpm
#   - 数据目录:      JENKINS_HOME = developments/data/jenkins（复用已有 jobs/凭据/init.groovy）
#   - 端口:          $JENKINS_PORT (默认 18880)
# 用法: sudo bash infrastructure/jenkins/setup-host-jenkins.sh
# 幂等: 重复执行只会补齐缺失部分。
# =============================================================================
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
JENKINS_HOME="$REPO_ROOT/infrastructure/docker/developments/data/jenkins"
JENKINS_PORT=18880
JENKINS_USER=jenkins
JENKINS_HOME_DIR="/var/lib/$JENKINS_USER"          # 系统账号 home（deb 默认）
ADMIN_ID=admin
ADMIN_PASSWORD=Dev@123456

MISE_BIN=/usr/local/bin/mise
# mise 工具链版本（均为本机已验证可达的发行）
MISE_JAVA21=zulu-21.44.17.0                          # 控制器 JDK (Azul CDN, 免代理)
MISE_JAVA17=zulu-17.68.203.0                         # Maven 构建 JDK (pipeline .mise-java)
MISE_MAVEN=3.9.16
MISE_NODE=22.23.2
MISE_PNPM=10.4.1
# 外网代理（github/部分 CDN 需走它；本地服务用 NO_PROXY 排除）
OUT_HTTP_PROXY=${OUT_HTTP_PROXY:-http://127.0.0.1:7897}
OUT_NO_PROXY=${OUT_NO_PROXY:-127.0.0.1,localhost,10.0.0.0/8,192.168.0.0/16}

log()  { printf '\033[1;34m[setup-jenkins]\033[0m %s\n' "$*"; }
die()  { printf '\033[1;31m[setup-jenkins] FAIL:\033[0m %s\n' "$*" >&2; exit 1; }
have() { command -v "$1" >/dev/null 2>&1; }

[ "$(id -u)" -eq 0 ] || die "请用 root / sudo 运行"
export DEBIAN_FRONTEND=noninteractive

# ---------------------------------------------------------------- 1. 基础依赖 + mise 二进制
log "检查基础依赖 (git/curl/gnupg/fontconfig/apt)"
have git    || apt-get install -y -qq git >/dev/null
have curl   || apt-get install -y -qq curl ca-certificates >/dev/null
have gpg    || apt-get install -y -qq gnupg >/dev/null
have fc-list || apt-get install -y -qq fontconfig >/dev/null

if [ ! -x "$MISE_BIN" ]; then
  log "安装 mise -> $MISE_BIN"
  if have mise; then cp "$(command -v mise)" "$MISE_BIN"; else
    curl -fsSL https://mise.run | sh
    cp "$HOME/.local/share/mise/bin/mise" "$MISE_BIN"
  fi
else
  log "mise 已存在 ($($MISE_BIN -v))"
fi

# ---------------------------------------------------------------- 2. Jenkins 核心（apt 官方仓库 + systemd，创建 jenkins 用户）
if [ ! -x /etc/init.d/jenkins ]; then
  log "安装 Jenkins (pkg.jenkins.io stable, 2026 key)"
  install -m 0755 -d /etc/apt/keyrings
  curl -fsSL --retry 3 --max-time 60 https://pkg.jenkins.io/debian-stable/jenkins.io-2026.key -o /tmp/jenkins-key.key
  gpg --batch --yes --dearmor -o /etc/apt/keyrings/jenkins-keyring.gpg /tmp/jenkins-key.key
  gpg --batch --show-keys /etc/apt/keyrings/jenkins-keyring.gpg >/dev/null
  echo "deb [signed-by=/etc/apt/keyrings/jenkins-keyring.gpg] https://pkg.jenkins.io/debian-stable binary/" \
    > /etc/apt/sources.list.d/jenkins.list
  apt-get update -qq
  apt-get install -y -qq jenkins >/dev/null
else
  log "Jenkins 包已安装"
fi
service jenkins stop 2>/dev/null || true
id "$JENKINS_USER" >/dev/null 2>&1 || die "jenkins 用户不存在（Jenkins 包安装异常）"

log "jenkins 用户加入 docker 组（部署/Trivy 用 docker CLI）"
usermod -aG docker "$JENKINS_USER"
mkdir -p "$JENKINS_HOME_DIR"

# ---------------------------------------------------------------- 3. mise 工具链（jenkins 用户）
MISE_RUN() {
  su -s /bin/bash "$JENKINS_USER" -c "cd '$JENKINS_HOME_DIR' && export HTTP_PROXY='$OUT_HTTP_PROXY' HTTPS_PROXY='$OUT_HTTP_PROXY' NO_PROXY='$OUT_NO_PROXY' PATH='$MISE_BIN:/usr/local/bin:/usr/bin:/bin' && $MISE_BIN $*"
}
if ! MISE_RUN ls "$JENKINS_HOME_DIR/.local/share/mise/installs/java/$MISE_JAVA21" >/dev/null 2>&1; then
  log "配置 mise 工具链: 控制器 java=$MISE_JAVA21 / 构建 java=$MISE_JAVA17 / maven=$MISE_MAVEN / node=$MISE_NODE / pnpm=corepack($MISE_PNPM)"
  mkdir -p "$JENKINS_HOME_DIR/.config/mise"
  cat > "$JENKINS_HOME_DIR/.config/mise/config.toml" <<EOF
[tools]
node = "$MISE_NODE"
java = "$MISE_JAVA21"
maven = "$MISE_MAVEN"
EOF
  chown -R "$JENKINS_USER:$JENKINS_USER" "$JENKINS_HOME_DIR"
  log "mise install 控制器 JDK（首次下载，需几分钟）"
  MISE_RUN install || die "mise install 失败（检查网络/代理 $OUT_HTTP_PROXY）"
  log "安装构建 JDK17 ($MISE_JAVA17)"
  MISE_RUN install "java@$MISE_JAVA17" >/dev/null || die "安装 JDK17 失败"
fi
JAVA21_REAL="$JENKINS_HOME_DIR/.local/share/mise/installs/java/$MISE_JAVA21"
JAVA17_REAL="$JENKINS_HOME_DIR/.local/share/mise/installs/java/$MISE_JAVA17"
log "控制器 JDK21: $JAVA21_REAL"

ln -sfn "$JAVA17_REAL" "$JENKINS_HOME_DIR/.mise-java"
log "构建 JDK17: $JENKINS_HOME_DIR/.mise-java -> $JAVA17_REAL"

# pnpm 走 corepack（npm registry 直连可达，无需 github）
NODE_BIN="$JENKINS_HOME_DIR/.local/share/mise/installs/node/$MISE_NODE/bin"
log "corepack 启用 pnpm@$MISE_PNPM（写入 $NODE_BIN）"
su -s /bin/bash "$JENKINS_USER" -c "export PATH='$NODE_BIN:/usr/local/bin:/usr/bin:/bin' COREPACK_ENABLE_DOWNLOAD_PROMPT=0 && corepack enable && corepack prepare pnpm@$MISE_PNPM --activate" >/dev/null 2>&1 \
  || die "corepack 启用 pnpm 失败"
[ -x "$NODE_BIN/pnpm" ] || [ -x "$NODE_BIN/corepack" ] || die "pnpm 未就绪"

# ---------------------------------------------------------------- 4. 写入 Jenkins 运行配置
# 完整写一份 /etc/default/jenkins（含包必须的 JENKINS_WAR/PIDFILE/JENKINS_LOG 等 + 我们的覆盖）
log "写 /etc/default/jenkins 运行配置 (JENKINS_HOME=$JENKINS_HOME, HTTP_PORT=$JENKINS_PORT)"
cat > /etc/default/jenkins <<EOF
# managed by drizzlepal setup-host-jenkins.sh (base: jenkins deb default)
NAME=jenkins
JAVA_ARGS="-Djava.awt.headless=true"
PIDFILE=/var/run/jenkins/jenkins.pid
JENKINS_USER=$JENKINS_USER
JENKINS_GROUP=$JENKINS_USER
JENKINS_WAR=/usr/share/java/jenkins.war
JENKINS_HOME=$JENKINS_HOME
RUN_STANDALONE=true
JENKINS_LOG=/var/log/jenkins/jenkins.log
JENKINS_ENABLE_ACCESS_LOG="no"
MAXOPENFILES=8192
HTTP_PORT=$JENKINS_PORT
PREFIX=
JENKINS_ARGS="--webroot=/var/cache/jenkins/war --httpPort=\$HTTP_PORT"
JAVA=$JAVA21_REAL/bin/java
JAVA_HOME=$JAVA21_REAL
PATH='$JAVA21_REAL/bin:$JENKINS_HOME_DIR/.local/share/mise/shims:$NODE_BIN:/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin'
export COREPACK_ENABLE_DOWNLOAD_PROMPT=0
export HTTP_PROXY=$OUT_HTTP_PROXY HTTPS_PROXY=$OUT_HTTP_PROXY NO_PROXY=$OUT_NO_PROXY
EOF

# 确保运行时目录存在
log "确保运行/日志目录"
mkdir -p /var/run/jenkins /var/log/jenkins /var/cache/jenkins
chown -R jenkins:jenkins /var/run/jenkins /var/log/jenkins /var/cache/jenkins

# ---------------------------------------------------------------- 4.5 开机自启（WSL2 无 systemd）
BOOT_LINE='command = "service docker start; service jenkins start"'
if [ ! -f /etc/wsl.conf ]; then
  printf '[boot]\n  %s\n' "$BOOT_LINE" > /etc/wsl.conf
  log "写 /etc/wsl.conf 开机自启"
elif grep -qE '^\[boot\]' /etc/wsl.conf; then
  if grep -qE '^[[:space:]]*command[[:space:]]*=' /etc/wsl.conf; then
    # 已有 command：追加 jenkins（若尚未包含）
    if ! grep -q 'service jenkins' /etc/wsl.conf; then
      old_cmd="$(sed -n 's/^[[:space:]]*command[[:space:]]*=[[:space:]]*"\(.*\)".*/\1/p' /etc/wsl.conf | head -1)"
      sed -i "s|^[[:space:]]*command[[:space:]]*=.*|  command = \"${old_cmd}; service docker start; service jenkins start\"|" /etc/wsl.conf
      log "已追加 /etc/wsl.conf 开机自启"
    else
      log "开机自启已配置, 跳过"
    fi
  else
    sed -i "/^\[boot\]/a\\  $BOOT_LINE" /etc/wsl.conf
    log "已写入 /etc/wsl.conf [boot].command"
  fi
else
  printf '\n[boot]\n  %s\n' "$BOOT_LINE" >> /etc/wsl.conf
  log "已追加 /etc/wsl.conf [boot].command"
fi
chmod 600 /etc/wsl.conf 2>/dev/null || true

# ---------------------------------------------------------------- 5. 数据目录
log "准备数据目录 $JENKINS_HOME"
# jenkins 需要能穿越到 JENKINS_HOME：给沿途祖先目录补 o+x（幂等）
dir="$JENKINS_HOME"
while [ "$dir" != "/" ]; do
  perm="$(stat -c '%a' "$dir" 2>/dev/null)"
  case "$perm" in
    *1|*3|*5|*7) ;;  # 已有其他人执行位
    *) chmod o+x "$dir" ;;
  esac
  dir="$(dirname "$dir")"
done
mkdir -p "$JENKINS_HOME" "$JENKINS_HOME/init.groovy.d"
chown -R "$JENKINS_USER:$JENKINS_USER" "$JENKINS_HOME"

# ---------------------------------------------------------------- 6. 启动 + 就绪等待
log "启动 jenkins 服务（端口 $JENKINS_PORT）"
update-rc.d jenkins defaults >/dev/null 2>&1 || true
service jenkins restart
URL="http://127.0.0.1:$JENKINS_PORT"
ready=0
for i in $(seq 1 60); do
  sleep 5
  if curl -fsS "$URL/login" >/dev/null 2>&1; then ready=1; break; fi
done
[ "$ready" = 1 ] || { tail -60 /var/log/jenkins/jenkins.log 2>/dev/null; die "Jenkins 未就绪"; }
log "Jenkins 已就绪: $URL"

# ---------------------------------------------------------------- 7. 插件（幂等）
PL=(workflow-aggregator git credentials-binding timestamper)
if [ -s "$REPO_ROOT/infrastructure/jenkins/plugins.txt" ]; then
  mapfile -t PL < <(grep -vE '^\s*#|^\s*$' "$REPO_ROOT/infrastructure/jenkins/plugins.txt")
fi
log "安装插件: ${PL[*]}"
curl -fsS -u "$ADMIN_ID:$ADMIN_PASSWORD" "$URL/jnlpJars/jenkins-cli.jar" -o /tmp/jenkins-cli.jar
"$JAVA21_REAL/bin/java" -jar /tmp/jenkins-cli.jar -s "$URL" -auth "$ADMIN_ID:$ADMIN_PASSWORD" \
  install-plugin "${PL[@]}" >/dev/null 2>&1 || true

log "重启加载插件"
sleep 3
service jenkins restart
ready=0
for i in $(seq 1 60); do
  sleep 5
  curl -fsS -u "$ADMIN_ID:$ADMIN_PASSWORD" "$URL/api/json?tree=jobs%5Bname%5D" >/dev/null 2>&1 && { ready=1; break; }
done
[ "$ready" = 1 ] || die "插件后重启未就绪"

for p in "${PL[@]}"; do
  curl -fsS -u "$ADMIN_ID:$ADMIN_PASSWORD" "$URL/pluginManager/api/json?depth=1" | grep -q "\"shortName\":\"$p\"" \
    && log "  插件 ok: $p" || log "  插件(未在列表中加载, 可能已内置): $p"
done

# ---------------------------------------------------------------- 8. 校验
jobs=$(curl -fsS -u "$ADMIN_ID:$ADMIN_PASSWORD" "$URL/api/json?tree=jobs%5Bname%5D" | grep -o '"name"' | wc -l)
log "Job 总数: $jobs"
log "访问: http://127.0.0.1:$JENKINS_PORT  admin / $ADMIN_PASSWORD"
log "完成 ✔"

# ---------------------------------------------------------------- 备注
# 以后重建 Job 配置: bash infrastructure/jenkins/seed-jobs.sh && sudo service jenkins restart
# 工具链调整: su -s /bin/bash jenkins -c 'mise use -g java@temurin-21' 后重跑本脚本