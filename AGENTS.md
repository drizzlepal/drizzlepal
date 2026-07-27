# AGENTS.md

## Build

Use `mvnd` (Maven Daemon), not `mvn`. Always pass `-s settings/settings.xml` and skip tests during compile:

```bash
JAVA_HOME=/home/songyu/data/mise/installs/java/liberica-17.0.16+12 \
/home/songyu/data/mise/installs/mvnd/1.0.6/maven-mvnd-1.0.6-linux-amd64/bin/mvnd \
  -e -s settings/settings.xml -f pom.xml \
  '-Dmaven.test.skip=true' clean compile
```

For faster iteration on a single module, use its own `pom.xml` path (e.g. `-f commons/utils/pom.xml`).

**Module dependency order**: `commons/utils` -> `commons/jdbc` -> `commons` -> root. Always build dependencies before dependents.

## Java version trap

The root and `commons/jdbc` target **Java 17**. The `commons/utils` module targets **Java 8** (`maven.compiler.source/target=8`). Do not use Java 11+ APIs in `commons/utils`.

## Versioning

Uses `${revision}` property with `flatten-maven-plugin` for CI-friendly versions. Do not hardcode versions in module POMs; always reference `${revision}`.

## Shading

`commons/utils` shades `cn.hutool:hutool-core` and relocates it to `com.drizzlepal.shaded.hutool`. Import `cn.hutool` only inside `com.drizzlepal.commons.utils`. All other packages must use the relocated path or avoid hutool entirely (enforced by `settings/import-control.xml`).

## Checkstyle (runs at compile phase, fails the build)

Config: `settings/checkstyle.xml`

- Max line length: 120 chars (imports, comments, package declarations ignored)
- 4-space indentation, no tabs
- Max method length: 80 lines
- Max file length: 2000 lines
- Braces required on all blocks (if/else/for/while/do)
- Left curly on same line; right curly on same line
- No unused imports or unused local variables

## Formatter

Eclipse formatter profile: `settings/java-formatter.xml`. Key points:
- Continuation indent: 2 units (8 spaces)
- `else` on same line as closing brace (no newline before `else`)
- `catch`/`finally` on same line as closing brace

## Repository

All artifacts resolve through a local Nexus mirror (`localhost:28081`). If dependency resolution fails, verify Nexus is running.

## Code style

- Javadoc in Chinese (this is the team convention)
- Utility classes use static methods only, no instantiation
- Class layout: constants first, then public methods, then private methods
