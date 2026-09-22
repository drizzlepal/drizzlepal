FROM jenkins/jenkins:lts
USER root
RUN apt-get update \
  && apt-get install -y --no-install-recommends curl ca-certificates gnupg \
  && install -m 0755 -d /etc/apt/keyrings \
  && curl -fsSL https://download.docker.com/linux/debian/gpg | gpg --dearmor -o /etc/apt/keyrings/docker.gpg \
  && echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.gpg] https://download.docker.com/linux/debian $(. /etc/os-release && echo "$VERSION_CODENAME") stable" > /etc/apt/sources.list.d/docker.list \
  && apt-get update \
  && apt-get install -y --no-install-recommends docker-cli docker-compose-plugin maven curl ca-certificates \
  && rm -rf /var/lib/apt/lists/*
# SCA（依赖/镜像 CVE 扫描）改用 Trivy 容器在流水线内以 sidecar 方式运行：
# agent 已挂载宿主机 docker.sock，可直接访问本地镜像，无需在 agent 镜像内安装二进制，
# 因此避免对 GitHub 下载的强依赖（见 backend/Jenkinsfile 的 SCA 阶段）。
# 让 jenkins 用户能访问宿主机 docker.sock（宿主机 docker 组 GID=989）
RUN groupadd -g 989 hostdocker && usermod -aG hostdocker jenkins
# 预装流水线所需插件(随镜像固定, 数据目录清空后重建依然可用)
COPY plugins.txt /usr/share/jenkins/ref/plugins.txt
RUN jenkins-plugin-cli -f /usr/share/jenkins/ref/plugins.txt
USER jenkins
