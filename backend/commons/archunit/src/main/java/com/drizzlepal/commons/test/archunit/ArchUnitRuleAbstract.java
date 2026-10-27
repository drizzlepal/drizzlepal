package com.drizzlepal.commons.test.archunit;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;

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

    static boolean isArchClass(JavaClass clazz) {
        return false;
    }

}
