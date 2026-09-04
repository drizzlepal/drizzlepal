pipeline {
    agent any
    options {
        timestamps()
        disableConcurrentBuilds()
        timeout(time: 20, unit: 'MINUTES')
    }
    environment {
        NEXUS_DOCKER           = 'localhost:18082'
        TRIVY_DB_IMAGE         = 'ghcr.io/aquasecurity/trivy-db'
        TRIVY_JAVA_DB_IMAGE    = 'ghcr.io/aquasecurity/trivy-java-db'
    }
    stages {
        stage('Sync trivy-db') {
            steps {
                withCredentials([usernamePassword(
                    credentialsId: 'nexus-docker',
                    usernameVariable: 'NEXUS_USER',
                    passwordVariable: 'NEXUS_PASS')]) {
                    sh '''#!/bin/bash
                        set -e
                        echo "${NEXUS_PASS}" | docker login ${NEXUS_DOCKER} -u "${NEXUS_USER}" --password-stdin
                    '''
                    script {
                        // 拉取失败自动重试（最多 5 次，每次 3 分钟），避免 ghcr.io 网络偶发卡住；
                        // 即使全部重试失败也不中断，继续执行下面的强制推送
                        try {
                            retry(5) {
                                timeout(time: 3, unit: 'MINUTES') {
                                    sh 'timeout 170 docker pull ${TRIVY_DB_IMAGE}:2 || (echo "pull failed; retrying..."; exit 1)'
                                }
                            }
                        } catch (e) {
                            echo "All trivy-db pull attempts failed: ${e}"
                        }
                    }
                    // 无论拉取成败都推送一次，把已缓存的最近镜像同步到 Nexus，确保漏洞库可用
                    sh 'docker tag ${TRIVY_DB_IMAGE}:2 ${NEXUS_DOCKER}/security/trivy-db:2'
                    sh 'docker push ${NEXUS_DOCKER}/security/trivy-db:2'
                }
            }
        }
        stage('Sync trivy-java-db') {
            steps {
                withCredentials([usernamePassword(
                    credentialsId: 'nexus-docker',
                    usernameVariable: 'NEXUS_USER',
                    passwordVariable: 'NEXUS_PASS')]) {
                    sh '''#!/bin/bash
                        set -e
                        echo "${NEXUS_PASS}" | docker login ${NEXUS_DOCKER} -u "${NEXUS_USER}" --password-stdin
                    '''
                    script {
                        try {
                            retry(5) {
                                timeout(time: 3, unit: 'MINUTES') {
                                    sh 'timeout 170 docker pull ${TRIVY_JAVA_DB_IMAGE}:1 || (echo "pull failed; retrying..."; exit 1)'
                                }
                            }
                        } catch (e) {
                            echo "All trivy-java-db pull attempts failed: ${e}"
                        }
                    }
                    sh 'docker tag ${TRIVY_JAVA_DB_IMAGE}:1 ${NEXUS_DOCKER}/security/trivy-java-db:1'
                    sh 'docker push ${NEXUS_DOCKER}/security/trivy-java-db:1'
                }
            }
        }
        stage('Verify') {
            steps {
                withCredentials([usernamePassword(
                    credentialsId: 'nexus-docker',
                    usernameVariable: 'NEXUS_USER',
                    passwordVariable: 'NEXUS_PASS')]) {
                    sh '''#!/bin/bash
                        set -e
                        echo "trivy-db tags:"
                        curl -s -u "${NEXUS_USER}:${NEXUS_PASS}" "http://localhost:18082/v2/security/trivy-db/tags/list"
                        echo
                        echo "trivy-java-db tags:"
                        curl -s -u "${NEXUS_USER}:${NEXUS_PASS}" "http://localhost:18082/v2/security/trivy-java-db/tags/list"
                        echo
                    '''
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