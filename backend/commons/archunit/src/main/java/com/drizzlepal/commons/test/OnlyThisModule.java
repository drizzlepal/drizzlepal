package com.drizzlepal.commons.test;

import java.nio.file.Path;
import java.nio.file.Paths;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.core.importer.Location;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class OnlyThisModule implements ImportOption {

    /**
     * ArchUnit 导入范围限定的模块基目录绝对路径（基于 surefire basedir），用于只扫描当前模块的 class
     */
    // surefire 的工作目录默认是被测模块自己的 basedir
    private final Path moduleDir = Paths.get(System.getProperty("basedir", "")).toAbsolutePath().normalize();

    /**
     * 构造只扫描当前模块的导入范围限定器。
     */
    public OnlyThisModule() {
        log.info("\n===============OnlyThisModule===============\nmoduleDir={}", moduleDir);
    }

    @Override
    public boolean includes(Location location) {
        if (location.isJar() || !"file".equals(location.asURI().getScheme())) {
            return false; // 依赖 jar、JDK 类都不要
        }
        return Paths.get(location.asURI()).startsWith(moduleDir); // 兄弟模块的 target/classes 也排除
    }
}