package com.drizzlepal.commons.test.archunit;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaType;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class ArchUnitRuleAbstract {

    static final Set<String> LAYERS = new LinkedHashSet<>(
            List.of("domain", "application", "infrastructure", "api", "bootstrap"));

    static final String DOMAINS_PREFIX = "com.drizzlepal.domains.";

    /**
     * 包所在的位置。
     *
     * @param domain 领域路径，如 content 或 workflow.engine
     * @param layer  所属层
     * @param path   从层名开始的相对路径，如 domain.model.aggregate
     */
    record Location(String domain, String layer, String path) {}

    /**
     * 解析包所在的领域、层和相对路径。domains 之后、第一个层名之前是领域路径（至少一段）。 不在 domains 下或无法解析时返回 null。
     */
    static Location locate(String pkg) {
        if (!pkg.startsWith(DOMAINS_PREFIX)) {
            return null;
        }
        String[] seg = pkg.substring(DOMAINS_PREFIX.length()).split("\\.");
        for (int i = 0; i < seg.length; i++) {
            if (LAYERS.contains(seg[i])) {
                if (i == 0) {
                    return null;
                }
                return new Location(String.join(".", Arrays.copyOfRange(seg, 0, i)), seg[i],
                        String.join(".", Arrays.copyOfRange(seg, i, seg.length)));
            }
        }
        return null;
    }

    static DescribedPredicate<JavaClass> inLayer(String... layers) {
        Set<String> set = Set.of(layers);
        return DescribedPredicate.describe("位于 " + set + " 层", c -> {
            Location loc = locate(c.getPackageName());
            return loc != null && set.contains(loc.layer());
        });
    }

    static String API_INTERFACR = "com.drizzlepal.domains.common.api.RpcApi";

    static Set<String> archInterfaces() {
        return Set.of(API_INTERFACR, "com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig",
                "com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController");
    }

    static boolean isArchClass(JavaClass clazz) {
        if (clazz.isInterface() && archInterfaces().contains(clazz.getFullName())) {
            return true;
        }
        if (clazz.getPackageName().endsWith(".api")
                && clazz.getInterfaces().stream().anyMatch(i -> API_INTERFACR.equals(i.getName()))) {
            return true;
        }
        log.error("0====================================================:" + clazz.getFullName());
        clazz.getSuperclass().ifPresent(i -> {
            log.error("1====================================================:" + i.getName());
        });
        clazz.getInterfaces().stream().map(JavaType::getName).forEach(i -> {
            log.error("2====================================================:" + i);
        });
        clazz.getAllRawSuperclasses().stream().map(JavaClass::getFullName).forEach(i -> {
            log.error("3====================================================:" + i);
        });
        clazz.getAllRawInterfaces().stream().map(JavaType::getName).forEach(i -> {
            log.error("4====================================================:" + i);
        });
        return false;
    }

}
