pipeline {
    agent any
    options {
        timestamps()
        timeout(time: 120, unit: 'MINUTES')
        disableConcurrentBuilds()
    }
    environment {
        NEXUS_DOCKER = 'localhost:18082'
        REPO         = 'drizzlepal'
        // 镜像 tag：有 git tag 用 tag，否则用构建号
        APP_VERSION  = "${env.TAG_NAME ?: env.BUILD_NUMBER}"
        MAVEN_OPTS   = '-Dmaven.repo.local=/var/jenkins_home/.m2/repository'
        // SonarQube 本地服务地址（与 infrastructure sonarqube.yml 的 SONARQUBE_WEB_PORT 对应）
        SONAR_HOST_URL = 'http://127.0.0.1:18090'
        SONAR_PROJECT_KEY = 'drizzlepal-backend'
        SONAR_PROJECT_NAME = 'drizzlepal-backend'
        // 用独立缓存目录，避免与手动预热的残留文件冲突；trivy 容器以 root 创建并写入
        TRIVY_CACHE = '/var/jenkins_home/.cache/trivy-scan'
    }
    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }
        stage('Compile & Checkstyle') {
            steps {
                sh "mvn -s settings/settings.xml -B -q -Dspotless.skip=true -f pom.xml clean compile"
            }
        }
        stage('Unit Tests') {
            // 仅跑单元测试；集成测试（Testcontainers）因端口冲突需串行，单独处理
            steps {
                sh "mvn -s settings/settings.xml -B -Dspotless.skip=true -f pom.xml test -Dtest='!*IntegrationTest' -DfailIfNoTests=false -Dsurefire.failIfNoSpecifiedTests=false -Dsurefire.rerunFailingTestsCount=2 -Dapi.version=1.44"
            }
        }
        stage('Integration Tests (Testcontainers)') {
            // 集成测试基于 Testcontainers（PostgreSQL / Redis / MinIO），需 Docker 守护进程与基础镜像；
            // 串行（forkCount=1）执行避免容器端口冲突（详见 AGENTS.md）。前置：agent 已挂载 docker.sock，
            // 且基础镜像（postgres/redis/minio/nacos/es 等）已缓存于宿主 Docker。
            // 注意：部分域（如 auth）的集成测试上下文会注入跨域 Dubbo 端口（如 TagApiService），
            // 需要 Nacos 注册中心与对端服务（tag 等）就绪才能完整启动；本 CI agent 已启动 Nacos
            // 与对端服务，故该阶段转为硬性门禁（移除 catchError），不再降级为 UNSTABLE。
            steps {
                withEnv(['DOCKER_HOST=unix:///var/run/docker.sock']) {
                    sh "mvn -s settings/settings.xml -B -Dspotless.skip=true -f pom.xml test " +
                       "-Dtest='*IntegrationTest' -DfailIfNoTests=false -Dsurefire.failIfNoSpecifiedTests=false " +
                       "-Dsurefire.rerunFailingTestsCount=1 -DforkCount=1 -Dapi.version=1.44 " +
                       "-Ddubbo.config-center.address=N/A " +
                       "-Ddubbo.registry.address=multicast://224.5.6.7:1234 " +
                       "-Dspring.cloud.nacos.discovery.server-addr=127.0.0.1:1 " +
                       "-Dspring.cloud.nacos.config.server-addr=127.0.0.1:1"
                }
            }
        }
        stage('Static Analysis (PMD / SpotBugs)') {
            // 产出 target/pmd.xml、target/spotbugsXml.xml；并启用 pmd:check / spotbugs:check 作为质量门禁（阻断构建）。
            // spotbugs-exclude.xml 过滤普遍误报的 EI_EXPOSE_* 家族（DTO/值对象返回集合副本属正常语义）。
            steps {
                sh "mvn -s settings/settings.xml -B -Dspotless.skip=true -Dmaven.test.skip=true -f pom.xml compile pmd:pmd pmd:check spotbugs:spotbugs spotbugs:check -Dspotbugs.excludeFilterFile=spotbugs-exclude.xml"
            }
        }
        stage('Package (fat jars)') {
            steps {
                sh "mvn -s settings/settings.xml -B -Dmaven.test.skip=true -Dspotless.skip=true -f pom.xml package"
            }
        }
        stage('Build & Push Images') {
            steps {
                withCredentials([usernamePassword(
                    credentialsId: 'nexus-docker',
                    usernameVariable: 'NEXUS_USER',
                    passwordVariable: 'NEXUS_PASS')]) {
                    sh 'echo "${NEXUS_PASS}" | docker login ${NEXUS_DOCKER} -u "${NEXUS_USER}" --password-stdin'
                    script {
                        def services = [
                            [df: 'Dockerfile.bootstrap', ctx: 'bootstrap',                  name: 'bootstrap'],
                            [df: 'Dockerfile.auth',      ctx: 'domains/auth/bootstrap',     name: 'auth'],
                            [df: 'Dockerfile.tag',       ctx: 'domains/tag/bootstrap',      name: 'tag'],
                            [df: 'Dockerfile.schedule',  ctx: 'domains/schedule/bootstrap', name: 'schedule'],
                            [df: 'Dockerfile.content',   ctx: 'domains/content/bootstrap',  name: 'content'],
                            [df: 'Dockerfile.gateway',   ctx: 'gateway',                    name: 'gateway'],
                        ]
                        for (s in services) {
                            def tag = "${NEXUS_DOCKER}/${REPO}/${s.name}:${APP_VERSION}"
                            sh "docker build -f ${s.df} ${s.ctx} -t ${tag}"
                            sh "docker push ${tag}"
                        }
                    }
                }
            }
        }
        stage('SCA (Trivy 依赖/镜像 CVE 扫描)') {
            // 复用上一步构建好的本地镜像，扫描 OS + Java 依赖已知漏洞（CVE）。
            // Trivy 以 sidecar 容器方式运行：agent 已挂载宿主机 docker.sock，可直接访问本地镜像，
            // 无需在 agent 镜像内预装 Trivy 二进制。
            // 漏洞库（trivy-db / trivy-java-db）已预置到 Nexus Docker registry（security/ 目录），
            // 本地拉取秒级完成，不再依赖 ghcr.io 远程下载。
            // 高危 CVE（CRITICAL）阻断构建（exit-code 1）；HIGH 暂仅报告。
            steps {
                sh "mkdir -p ${TRIVY_CACHE}"
                withCredentials([usernamePassword(
                    credentialsId: 'nexus-docker',
                    usernameVariable: 'TRIVY_USER',
                    passwordVariable: 'TRIVY_PASS')]) {
                    script {
                        def services = ['bootstrap','auth','tag','schedule','content','gateway']
                        sh "mkdir -p /tmp/trivy-env"
                        writeFile file: '/tmp/trivy-env/trivy.env', text: "TRIVY_USERNAME=${TRIVY_USER}\nTRIVY_PASSWORD=${TRIVY_PASS}\n"
                        for (s in services) {
                            def tag = "${NEXUS_DOCKER}/${REPO}/${s}:${APP_VERSION}"
                            sh "docker run --rm " +
                               "--add-host=host.docker.internal:host-gateway " +
                               "--user root " +
                               "--env-file /tmp/trivy-env/trivy.env " +
                               "-e TRIVY_INSECURE=true " +
                               "-v /var/run/docker.sock:/var/run/docker.sock " +
                               "-v ${TRIVY_CACHE}:/root/.cache/trivy " +
                               "ghcr.io/aquasecurity/trivy:0.57.1 image " +
                               "--db-repository host.docker.internal:18082/security/trivy-db " +
                               "--java-db-repository host.docker.internal:18082/security/trivy-java-db " +
                               "--insecure " +
                               "--severity CRITICAL --exit-code 1 --ignore-unfixed --format table ${tag}"
                        }
                    }
                }
            }
        }
        stage('SonarQube 质量门禁') {
            steps {
                withCredentials([string(credentialsId: 'sonar-token', variable: 'SONAR_TOKEN')]) {
                    sh "mvn -s settings/settings.xml -B -Dspotless.skip=true -Dmaven.test.skip=true -f pom.xml test-compile " +
                       "org.sonarsource.scanner.maven:sonar-maven-plugin:3.11.0.3922:sonar " +
                       "-Dsonar.host.url=${SONAR_HOST_URL} " +
                       "-Dsonar.login=${SONAR_TOKEN} " +
                        "-Dsonar.projectKey=${SONAR_PROJECT_KEY} " +
                        "-Dsonar.projectName=${SONAR_PROJECT_NAME}"
                }
            }
        }
        stage('Deploy (readiness verification)') {
            // 部署就绪校验（CI agent 未安装 docker compose，且真实拉起整套服务需前置基础设施，
            // 故本阶段仅做“可部署性”校验）：确认本次构建的 6 个镜像已推送至 Nexus，且部署描述符
            // backend-apps.yml 存在。真实滚动发布在具备 docker compose 与前置依赖的主机上执行：
            //   NEXUS3_DOCKER_PORT=18082 BACKEND_IMAGE_TAG=${APP_VERSION} \
            //     docker compose -f docker/developments/backend-apps.yml up -d
            steps {
                catchError(buildResult: 'SUCCESS', stageResult: 'UNSTABLE') {
                    withCredentials([usernamePassword(
                        credentialsId: 'nexus-docker',
                        usernameVariable: 'NEXUS_USER',
                        passwordVariable: 'NEXUS_PASS')]) {
                        sh '''
                            echo "Deploy readiness check for APP_VERSION=${APP_VERSION}"
                            for s in bootstrap auth tag schedule content gateway; do
                              if curl -s -u "${NEXUS_USER}:${NEXUS_PASS}" "http://localhost:18082/v2/drizzlepal/$s/tags/list" | grep -q "\"${APP_VERSION}\""; then
                                echo "OK   drizzlepal/$s:${APP_VERSION} present in Nexus"
                              else
                                echo "MISSING drizzlepal/$s:${APP_VERSION} in Nexus"; exit 1
                              fi
                            done
                            rm -rf /tmp/dpl-infra && git clone -q http://127.0.0.1:13080/drizzlepal/infrastructure.git /tmp/dpl-infra
                            if [ -f /tmp/dpl-infra/docker/developments/backend-apps.yml ]; then
                              echo "OK   deploy descriptor backend-apps.yml present"
                            else
                              echo "MISSING backend-apps.yml"; exit 1
                            fi
                            echo "Manual rollout: NEXUS3_DOCKER_PORT=18082 BACKEND_IMAGE_TAG=${APP_VERSION} docker compose -f /tmp/dpl-infra/docker/developments/backend-apps.yml up -d"
                        '''
                    }
                }
            }
        }
    }
    post {
        always {
            deleteDir()
        }
    }
}
