package com.drizzlepal.domains.auth.application.port;

import java.util.List;

import com.drizzlepal.domains.auth.application.model.BackupManifest;
import com.drizzlepal.domains.auth.application.model.BackupObjectFile;
import com.drizzlepal.domains.auth.application.model.TableSqlFile;

public interface BackupArchiveWriter {

    byte[] write(BackupManifest manifest, List<TableSqlFile> sqlFiles, List<BackupObjectFile> objectFiles);

}
