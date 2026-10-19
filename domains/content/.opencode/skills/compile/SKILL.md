---
name: compile
description: Use when the user wants to compile, build, or verify the project compiles successfully. Triggers on keywords like compile, build, check, verify, error, fix compilation. Covers the drizzlepal-backend Maven multi-module project.
---

# Compile Verification Skill

This project is a Maven multi-module Java 17 project. Use `mvnd` (Maven Daemon) for compilation.

## Environment Setup (mise)

Tools (`java`, `mvnd`) are managed by **mise**. Before running any build command, discover their paths dynamically:

```bash
# Find Java and mvnd paths via mise
mise where java
mise where mvnd
```

If paths are not found, install them first:

```bash
mise install java
mise install mvnd
```

The typical output looks like:
- `java`: `/home/songyu/data/mise/installs/java/liberica-17.0.16+12`
- `mvnd`: `/home/songyu/data/mise/installs/mvnd/1.0.6/maven-mvnd-1.0.6-linux-amd64`

Always use `mise where <tool>` to get the current active version path rather than hardcoding paths.

## Module Discovery

**Do not hardcode module paths.** Modules may be added or removed over time. Discover the actual modules dynamically by reading `pom.xml` files:

1. Read the root `pom.xml` — look for `<modules>` to find top-level modules.
2. For each module with `<packaging>pom</packaging>`, read its `pom.xml` to discover sub-modules.
3. Leaf modules (jar packaging) are the ones you compile individually.

## Compile Commands

### Full project compile (recommended)

```bash
JAVA_HOME=$(mise where java) \
$(mise where mvnd)/bin/mvnd \
  -e -s settings/settings.xml -f pom.xml \
  '-Dmaven.test.skip=true' clean compile
```

Workdir: `<仓库根>/backend`（即会话工作目录下的 `backend/`，用 `cd backend` 进入）

### Compile single module (for faster iteration)

Pass the module's `pom.xml` path via `-f`. First discover the module path by reading the parent POM's `<modules>` section.

```bash
JAVA_HOME=$(mise where java) \
$(mise where mvnd)/bin/mvnd \
  -e -s settings/settings.xml -f <module-path>/pom.xml \
  '-Dmaven.test.skip=true' clean compile
```

Workdir: `<仓库根>/backend`（即会话工作目录下的 `backend/`，用 `cd backend` 进入）

## Workflow

1. **Discover modules** by reading the POM hierarchy (root -> parent modules -> leaf modules).
2. **After code changes**: Run full project compile to verify no compilation errors.
3. **When diagnosing errors**: Compile the specific module that has the error first, then propagate upwards.
4. **Module dependency order**: Always compile dependencies before dependents (leaf modules depend on parent modules).
5. **If a module fails**: Fix the error, then re-run full compile to ensure nothing else broke.

## Error Handling

- If `mise where` returns nothing, run `mise install` for the missing tool.
- If Java version errors occur, verify `JAVA_HOME` points to Java 17 via `mise where java`.
- If dependency resolution fails, check `settings/settings.xml` and verify the local Nexus mirror (`localhost:18081`) is running.
- If a submodule fails, compile it individually to isolate the issue before re-running the full build.
