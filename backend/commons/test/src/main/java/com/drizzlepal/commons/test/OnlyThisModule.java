package com.drizzlepal.commons.test;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.core.importer.Location;

import java.nio.file.Path;
import java.nio.file.Paths;

public class OnlyThisModule implements ImportOption {

    // surefire 的工作目录默认是被测模块自己的 basedir
    private final Path moduleDir = Paths.get(System.getProperty("basedir", "")).toAbsolutePath().normalize();

    @Override
    public boolean includes(Location location) {
        if (location.isJar() || !"file".equals(location.asURI().getScheme())) {
            return false; // 依赖 jar、JDK 类都不要
        }
        return Paths.get(location.asURI()).startsWith(moduleDir); // 兄弟模块的 target/classes 也排除
    }
}