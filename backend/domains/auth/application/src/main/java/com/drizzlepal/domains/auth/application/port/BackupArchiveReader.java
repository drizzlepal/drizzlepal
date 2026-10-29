package com.drizzlepal.domains.auth.application.port;

import com.drizzlepal.domains.auth.application.model.BackupArchive;

public interface BackupArchiveReader {

    BackupArchive read(byte[] zipBytes);

}
