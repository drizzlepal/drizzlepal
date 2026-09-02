FROM jenkins/jenkins:lts
USER root
RUN apt-get update \
  && apt-get install -y --no-install-recommends docker-cli maven curl ca-certificates \
  && rm -rf /var/lib/apt/lists/*
# SCA（依赖/镜像 CVE 扫描）改用 Trivy 容器在流水线内以 sidecar 方式运行：
# agent 已挂载宿主机 docker.sock，可直接访问本地镜像，无需在 agent 镜像内安装二进制，
# 因此避免对 GitHub 下载的强依赖（见 backend/Jenkinsfile 的 SCA 阶段）。
# 让 jenkins 用户能访问宿主机 docker.sock（宿主机 docker 组 GID=989）
RUN groupadd -g 989 hostdocker && usermod -aG hostdocker jenkins
USER jenkins
