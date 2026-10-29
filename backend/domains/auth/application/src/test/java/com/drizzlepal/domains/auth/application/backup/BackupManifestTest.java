package com.drizzlepal.domains.auth.application.backup;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.exception.BackupArchiveInvalidException;
import com.drizzlepal.domains.auth.application.model.BackupManifest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * {@link BackupManifest} 序列化/反序列化单元测试（版本 2 含对象区段，版本 1 旧格式兼容）。
 */
class BackupManifestTest {

    private static BackupManifest manifest() {
        return new BackupManifest(BackupManifest.CURRENT_VERSION, "2026-01-02T03:04:05",
                List.of(new BackupManifest.TableEntry("auth", "users", 2L),
                        new BackupManifest.TableEntry("auth", "roles", 1L)),
                2, 3L,
                List.of(new BackupManifest.ObjectEntry("drizzlepal-content", "content/c1/a.png", "image/png", 5L)), 1,
                5L);
    }

    @Test
    void shouldSerializeToJson() {
        BackupManifest manifest = manifest();
        String json = manifest.toJson();
        TestIo.input("manifest", manifest.totalRows());
        TestIo.output("json", json);
        assertEquals("{\"version\":2,\"createdAt\":\"2026-01-02T03:04:05\",\"tables\":"
                + "[{\"schema\":\"auth\",\"table\":\"users\",\"rows\":2},"
                + "{\"schema\":\"auth\",\"table\":\"roles\",\"rows\":1}]," + "\"totalTables\":2,\"totalRows\":3,"
                + "\"objects\":[{\"bucket\":\"drizzlepal-content\",\"objectKey\":\"content/c1/a.png\","
                + "\"contentType\":\"image/png\",\"size\":5}]," + "\"totalObjects\":1,\"objectBytes\":5}", json);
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
    void shouldParseLegacyVersionWithoutObjects() {
        String json = "{\"version\":1,\"createdAt\":\"2026-01-02T03:04:05\","
                + "\"tables\":[{\"schema\":\"auth\",\"table\":\"users\",\"rows\":1}],"
                + "\"totalTables\":1,\"totalRows\":1}";
        BackupManifest restored = BackupManifest.fromJson(json);
        TestIo.input("json", json);
        TestIo.output("objects", restored.objects().size());
        assertEquals(BackupManifest.LEGACY_VERSION, restored.version());
        assertEquals(0, restored.objects().size());
        assertEquals(0, restored.totalObjects());
        assertEquals(0L, restored.objectBytes());
    }

    @Test
    void shouldThrowWhenLegacyManifestCarriesObjects() {
        String json = "{\"version\":1,\"createdAt\":\"x\",\"tables\":[],\"totalTables\":0,\"totalRows\":0,"
                + "\"objects\":[{\"bucket\":\"b\",\"objectKey\":\"k\",\"size\":1}],\"totalObjects\":1,\"objectBytes\":1}";
        TestIo.input("json", json);
        TestIo.output("exception", BackupArchiveInvalidException.class.getSimpleName());
        assertThrows(BackupArchiveInvalidException.class, () -> BackupManifest.fromJson(json));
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

    @Test
    void shouldThrowWhenObjectEntryIsBlank() {
        TestIo.input("objectKey", " ");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new BackupManifest.ObjectEntry("bucket", " ", null, 1L));
    }

}
