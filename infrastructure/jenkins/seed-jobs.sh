#!/bin/bash
# 一次性/幂等生成「服务×阶段」Jenkins 流水线 Job 配置（flow-definition）
# 输出到 data/jenkins/jobs/，重启 Jenkins 后生效。
# 用法: bash infrastructure/jenkins/seed-jobs.sh
set -e

REPO_ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
JOBS_DIR="$REPO_ROOT/infrastructure/docker/developments/data/jenkins/jobs"
mkdir -p "$JOBS_DIR"

BACKEND_URL="http://127.0.0.1:13080/drizzlepal/backend.git"
FRONTEND_URL="http://127.0.0.1:13080/drizzlepal/frontend.git"
BRANCH="*/main"

BACKEND_SERVICES="bootstrap auth tag schedule content workflow gateway"
FRONTEND_APPS="web ui-docs"

write_job() {
  local name="$1" url="$2" script_path="$3" desc="$4" param_name="$5" param_desc="$6" param_choices="$7"
  local dir="$JOBS_DIR/$name"
  mkdir -p "$dir"
  local params_xml=""
  if [ -n "$param_name" ]; then
    local choices_xml=""
    for c in $param_choices; do choices_xml="$choices_xml<hudson.model.ChoiceParameterDefinition\$ChoiceParameterEntry><name>$c</name><value>$c</value></hudson.model.ChoiceParameterDefinition\$ChoiceParameterEntry>"; done
    params_xml="
    <hudson.model.ParametersDefinitionProperty>
      <parameterDefinitions>
        <hudson.model.ChoiceParameterDefinition>
          <name>$param_name</name>
          <description>$param_desc</description>
          <choices class=\"java.util.Arrays\$ArrayList\">
            <a class=\"string-array\">$choices_xml</a>
          </choices>
          <defaultValue>$param_choices
          </defaultValue>
        </hudson.model.ChoiceParameterDefinition>
      </parameterDefinitions>
    </hudson.model.ParametersDefinitionProperty>"
  fi
  cat > "$dir/config.xml" <<EOF
<?xml version='1.1' encoding='UTF-8'?>
<flow-definition plugin="workflow-job">
  <actions/>
  <description>$desc</description>
  <keepDependencies>false</keepDependencies>
  <properties>
    <org.jenkinsci.plugins.workflow.job.properties.DisableConcurrentBuildsJobProperty>
      <abortPrevious>false</abortPrevious>
    </org.jenkinsci.plugins.workflow.job.properties.DisableConcurrentBuildsJobProperty>$params_xml
  </properties>
  <definition class="org.jenkinsci.plugins.workflow.cps.CpsScmFlowDefinition" plugin="workflow-cps">
    <scm class="hudson.plugins.git.GitSCM" plugin="git">
      <configVersion>2</configVersion>
      <userRemoteConfigs>
        <hudson.plugins.git.UserRemoteConfig>
          <url>$url</url>
        </hudson.plugins.git.UserRemoteConfig>
      </userRemoteConfigs>
      <branches>
        <hudson.plugins.git.BranchSpec>
          <name>$BRANCH</name>
        </hudson.plugins.git.BranchSpec>
      </branches>
      <doGenerateSubmoduleConfigurations>false</doGenerateSubmoduleConfigurations>
      <submoduleCfg class="empty-list"/>
      <extensions/>
    </scm>
    <scriptPath>$script_path</scriptPath>
    <lightweight>true</lightweight>
  </definition>
  <triggers/>
  <disabled>false</disabled>
</flow-definition>
EOF
  echo "  ✓ $name"
}

echo "==> backend CI"
for s in $BACKEND_SERVICES; do
  write_job "backend-ci-$s" "$BACKEND_URL" "Jenkinsfile.ci" "backend CI: <$s> 编译/单测/集成/静态分析" "SERVICE" "后端服务" "$BACKEND_SERVICES"
done
echo "==> backend 发版"
for s in $BACKEND_SERVICES; do
  write_job "backend-release-$s" "$BACKEND_URL" "Jenkinsfile.release" "backend 发版: <$s> 打包/镜像/Trivy/推送/打tag" "SERVICE" "后端服务" "$BACKEND_SERVICES"
done
echo "==> backend 部署"
for s in $BACKEND_SERVICES; do
  write_job "deploy-backend-$s" "$BACKEND_URL" "Jenkinsfile.deploy" "backend 部署: <$s> 按 IMAGE_TAG 滚动重建" "SERVICE" "后端服务" "$BACKEND_SERVICES"
done
echo "==> backend 质量门禁"
write_job "backend-sonar" "$BACKEND_URL" "Jenkinsfile.sonar" "backend SonarQube 全仓质量门禁" "" "" ""

echo "==> frontend CI"
for a in $FRONTEND_APPS; do
  write_job "frontend-ci-$a" "$FRONTEND_URL" "Jenkinsfile.ci" "frontend CI: <$a> lint/typecheck/test/build" "APP" "前端应用" "$FRONTEND_APPS"
done
echo "==> frontend 发版"
for a in $FRONTEND_APPS; do
  write_job "frontend-release-$a" "$FRONTEND_URL" "Jenkinsfile.release" "frontend 发版: <$a> 镜像/Trivy/推送/打tag" "APP" "前端应用" "$FRONTEND_APPS"
done
echo "==> frontend 部署"
for a in $FRONTEND_APPS; do
  write_job "deploy-frontend-$a" "$FRONTEND_URL" "Jenkinsfile.deploy" "frontend 部署: <$a> 按 IMAGE_TAG 滚动重建" "APP" "前端应用" "$FRONTEND_APPS"
done

echo
echo "生成完成: $(ls "$JOBS_DIR" | wc -l) 个 Job, 重启 Jenkins 生效: docker restart dev-jenkins"