# 安全策略

## 支持的版本

| 版本 | 支持状态 |
|------|----------|
| 1.5.x | ✅ 安全更新 |
| < 1.5 | ❌ 不再支持 |

请及时升级到最新的 1.5.x 版本以获得安全补丁。

---

## 报告漏洞

**请勿在公开 Issue 中披露安全漏洞。**

请通过以下私密渠道报告：

- **邮件**: security@drizzlepal.com
- **GPG 公钥**: [security@drizzlepal.com.pub](https://drizzlepal.com/security.asc) (可选加密)

### 报告模板

请在邮件中包含以下信息：

```
标题: [SECURITY] 简要描述

1. 受影响组件/模块:
   (例: backend/domains/auth, frontend/apps/web, infrastructure/docker)

2. 漏洞类型:
   (例: SQL 注入、XSS、认证绕过、敏感信息泄露、RCE、依赖库漏洞)

3. 复现步骤:
   (详细步骤、环境、配置)

4. 影响范围:
   (数据泄露、权限提升、服务拒绝、数据篡改等)

5. 严重程度自评:
   (Critical / High / Medium / Low)

6. 暂时缓解方案 (如有):
   (配置变更、WAF 规则、禁用功能等)

7. 发现者信息:
   (姓名/ID、联系方式、是否希望公开致谢)
```

---

## 响应流程

| 阶段 | 时限 | 说明 |
|------|------|------|
| **确认收到** | ≤ 24 小时 | 回复确认，分配跟踪编号 (SEC-YYYY-NNN) |
| **初步评估** | ≤ 72 小时 | 确认有效性、严重度、影响范围 |
| **修复开发** | 视严重度而定 | Critical: ≤ 7 天 / High: ≤ 14 天 / Medium: ≤ 30 天 / Low: ≤ 90 天 |
| **测试验证** | 发布前 | 回归测试 + 安全测试 |
| **协调披露** | 修复发布后 | 发布安全公告 (GitHub Security Advisory)、致谢发现者 |

---

## 安全更新发布

- 安全补丁将作为**补丁版本**发布 (如 `1.5.52` → `1.5.53`)
- 发布说明中会标注 `Security Fix` 并链接 CVE (如有)
- 建议所有用户在 72 小时内应用安全更新

---

## 范围内组件

| 组件 | 仓库路径 | 维护状态 |
|------|----------|----------|
| 后端核心 | `backend/` | ✅ |
| 前端应用 | `frontend/` | ✅ |
| 基础设施 | `infrastructure/` | ✅ |
| 智能体工具 | `agentic/` | ✅ |
| 依赖库 | 所有 `pom.xml` / `package.json` / `pyproject.toml` | ✅ (依赖更新随版本发布) |

---

## 依赖漏洞处理

- CI 集成 **Dependabot / Snyk / OWASP Dependency-Check** 自动扫描
- 发现高危依赖漏洞 (CVSS ≥ 7.0) 时：
  1. 自动创建 PR 升级依赖
  2. 触发安全评估
  3. 若无破坏性变更 → 自动合入并发布补丁版本
  4. 若有破坏性变更 → 评估兼容性后人工决策

---

## 安全最佳实践 (开发者)

### 后端
- 使用 `PreparedStatement` / MyBatis `#{}` 防 SQL 注入
- 敏感配置 (密码、密钥) 仅存 Nacos/环境变量，**禁止**硬编码
- 启用 HTTPS、HSTS、CSP、X-Frame-Options 等安全头
- 定期执行 `mvnd -Pchecks` 触发 SpotBugs/PMD/Checkstyle 安全扫描

### 前端
- 使用 `dangerouslySetInnerHTML` 时务必 DOMPurify 清洗
- API 请求统一走 `fetch.ts` 统一拦截器，携带 httpOnly Token
- CSP 策略限制脚本来源
- 依赖 `pnpm audit` 定期检查

### 基础设施
- 生产环境端口最小化暴露 (仅必要端口)
- 数据库/缓存/消息队列 强制认证 + TLS
- 定期轮换密钥、证书、数据库密码
- 启用审计日志 (Nacos/Dubbo/Spring Security)

---

## 致谢

感谢以下安全研究员负责任地披露漏洞：

<!-- 
格式示例：
- [研究员姓名/ID](链接) - CVE-YYYY-NNNN (严重度) - 组件
-->

---

## 联系方式

- **安全团队邮箱**: security@drizzlepal.com
- **GPG 公钥**: [security@drizzlepal.com.pub](https://drizzlepal.com/security.asc)
- **响应时间**: 工作日 24 小时内

---

**我们高度重视安全，感谢你帮助保护 DrizzlePal 及其用户！**