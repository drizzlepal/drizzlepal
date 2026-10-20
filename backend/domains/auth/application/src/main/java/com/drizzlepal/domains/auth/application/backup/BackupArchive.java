package com.drizzlepal.domains.auth.application.backup;

import java.util.List;

import com.drizzlepal.domains.auth.domain.port.ScriptFile;

/**
 * 备份归档（清单 + 按条目顺序的脚本列表 + 对象文件列表，均从 zip 内解析）。
 *
 * @param manifest
 *        备份清单
 * @param scripts
 *        脚本文件（按 zip 条目顺序）
 * @param objects
 *        对象存储文件（按 zip 条目顺序；旧格式清单无对象区段时为空列表）
 */
public record BackupArchive(BackupManifest manifest, List<ScriptFile> scripts, List<BackupObjectFile> objects) {

    /**
     * 构造备份归档并归一化列表。
     *
     * @param manifest
     *        备份清单
     * @param scripts
     *        脚本文件
     * @param objects
     *        对象存储文件
     */
    public BackupArchive {
        scripts = scripts == null ? List.of() : List.copyOf(scripts);
        objects = objects == null ? List.of() : List.copyOf(objects);
    }

}
