package com.drizzlepal.domains.auth.application.model;

import java.util.List;

import com.drizzlepal.domains.auth.domain.model.valueobject.ScriptFileDomainValueObj;
import com.drizzlepal.domains.common.application.model.ApplicationModel;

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
public record BackupArchiveAppModel(BackupManifestAppModel manifest, List<ScriptFileDomainValueObj> scripts,
        List<BackupObjectFileAppModel> objects) implements ApplicationModel {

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
    public BackupArchiveAppModel {
        scripts = scripts == null ? List.of() : List.copyOf(scripts);
        objects = objects == null ? List.of() : List.copyOf(objects);
    }

}
