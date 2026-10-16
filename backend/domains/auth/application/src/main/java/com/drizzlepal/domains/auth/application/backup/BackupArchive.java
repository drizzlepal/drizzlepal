package com.drizzlepal.domains.auth.application.backup;

import java.util.List;

import com.drizzlepal.domains.auth.domain.port.ScriptFile;

/**
 * 备份归档（解析后的 zip）：清单 + 按 zip 条目顺序排列的 SQL 脚本文件。
 *
 * @param manifest
 *        备份清单
 * @param scripts
 *        SQL 脚本文件列表（父表在前的拓扑顺序）
 */
public record BackupArchive(BackupManifest manifest, List<ScriptFile> scripts) {

    /**
     * 构造备份归档并复制脚本列表。
     *
     * @param manifest
     *        备份清单
     * @param scripts
     *        SQL 脚本文件列表
     */
    public BackupArchive {
        if (manifest == null) {
            throw new IllegalArgumentException("备份清单不能为空");
        }
        scripts = scripts == null ? List.of() : List.copyOf(scripts);
    }

}
