# drizzlepal 后端开发 — commons/agent 检查要点（已验证事实）

## Checkstyle JavadocVariable
- `settings/checkstyle.xml` 中 `JavadocVariable` 为 severity=error、无 scope 限制，检查**所有可见度字段**，包括 `private static final` 字段。
- 常见需补 Javadoc 的字段：`private static final Logger log`、`private static final TypeReference<...> MAP_TYPE` 等常量/工具类字段，以及普通实例字段。
- 补注释格式：字段声明前插入 `/** 中文说明 */`，不改字段名、类型与逻辑。

## Checkstyle 执行口径（已验证）
- 在仓库根 `/home/songyu/data/organization/drizzlepal` 执行：
  `mise exec -- mvn -s backend/settings/settings.xml -f backend/pom.xml -pl commons/agent checkstyle:check`
- `import-control.xml` 的 `file` 属性相对执行目录（仓库根）解析；在 `backend/` 目录下直接执行会因找不到 `backend/settings/import-control.xml` 而失败。
- `mvn deploy` 严禁本地执行，发布走 Jenkins。
