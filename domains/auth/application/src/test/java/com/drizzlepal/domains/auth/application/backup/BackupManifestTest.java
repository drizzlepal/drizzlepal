package com.drizzlepal.domains.auth.application.backup;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.exception.BackupArchiveInvalidException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * {@link BackupManifest} 序列化/反序列化单元测试。
 */
class BackupManifestTest {

    private static BackupManifest manifest() {
        return new BackupManifest(BackupManifest.CURRENT_VERSION, "2026-01-02T03:04:05",
            List.of(new BackupManifest.TableEntry("auth", "users", 2L),
                new BackupManifest.TableEntry("auth", "roles", 1L)),
            2, 3L);
    }

    @Test
    void shouldSerializeToJson() {
        BackupManifest manifest = manifest();
        String json = manifest.toJson();
        TestIo.input("manifest", manifest.totalRows());
        TestIo.output("json", json);
        assertEquals(
            "{\"version\":1,\"createdAt\":\"2026-01-02T03:04:05\",\"tables\":"
                + "[{\"schema\":\"auth\",\"table\":\"users\",\"rows\":2},"
                + "{\"schema\":\"auth\",\"table\":\"roles\",\"rows\":1}],"
                + "\"totalTables\":2,\"totalRows\":3}",
            json);
    }

    @Test
    void shouldRoundTripThroughJson() {
        BackupManifest manifest = manifest();
        BackupManifest restored = BackupManifest.fromJson(manifest.toJson());
        TestIo.input("json", manifest.toJson());
        TestIo.output("restored", restored);
        assertEquals(manifest, restored);
    }

    @Test
    void shouldThrowWhenJsonIsInvalid() {
        TestIo.input("json", "{not-json}");
        TestIo.output("exception", BackupArchiveInvalidException.class.getSimpleName());
        assertThrows(BackupArchiveInvalidException.class, () -> BackupManifest.fromJson("{not-json}"));
    }

    @Test
    void shouldThrowWhenVersionIsUnsupported() {
        String json = "{\"version\":99,\"createdAt\":\"2026-01-02T03:04:05\",\"tables\":[],"
            + "\"totalTables\":0,\"totalRows\":0}";
        TestIo.input("json", json);
        TestIo.output("exception", BackupArchiveInvalidException.class.getSimpleName());
        assertThrows(BackupArchiveInvalidException.class, () -> BackupManifest.fromJson(json));
    }

}
