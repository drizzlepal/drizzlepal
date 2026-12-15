package com.drizzlepal.flink.risk.support;

import com.drizzlepal.flink.risk.config.RiskEngineConfig;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 测试配置工具：把 YAML 文本写入临时文件后交给 {@link RiskEngineConfig#load(String)} 解析。
 *
 * <p>生产配置类只提供 getter（避免运行期被随意修改），因此测试构造非默认配置时统一走 YAML，
 * 既覆盖了真实的配置装载路径，又不需要为测试增加 setter。
 */
public final class TestConfigs {

    /** 测试临时文件后缀。 */
    private static final String SUFFIX = ".yml";

    private TestConfigs() {
    }

    /**
     * 以 YAML 文本装载配置。
     *
     * @param yaml YAML 内容
     * @return 配置对象
     */
    public static RiskEngineConfig load(String yaml) {
        try {
            Path file = Files.createTempFile("flink-risk-config-", SUFFIX);
            Files.writeString(file, yaml, StandardCharsets.UTF_8);
            file.toFile().deleteOnExit();
            return RiskEngineConfig.load(file.toAbsolutePath().toString());
        } catch (IOException e) {
            throw new IllegalStateException("写入测试配置失败", e);
        }
    }

    /**
     * 装载模块自带的 {@code application.yml}（测试工作目录为模块根目录）。
     *
     * @return 配置对象
     */
    public static RiskEngineConfig loadDefault() {
        return RiskEngineConfig.load("application.yml");
    }
}
