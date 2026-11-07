package com.drizzlepal.domains.auth.application.backup;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.exception.BackupArchiveInvalidAppException;
import com.drizzlepal.domains.auth.application.model.BackupManifestAppModel;
import com.drizzlepal.domains.auth.application.model.ObjectEntryAppModel;
import com.drizzlepal.domains.auth.application.model.TableEntryAppModel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * {@link BackupManifestAppModel} 序列化/反序列化单元测试（版本 2 含对象区段，版本 1 旧格式兼容）。
 */
class BackupManifestTest {

    private static BackupManifestAppModel manifest() {
        return new BackupManifestAppModel(BackupManifestAppModel.CURRENT_VERSION, "2026-01-02T03:04:05",
                List.of(new TableEntryAppModel("auth", "users", 2L), new TableEntryAppModel("auth", "roles", 1L)), 2,
                3L, List.of(new ObjectEntryAppModel("drizzlepal-content", "content/c1/a.png", "image/png", 5L)), 1, 5L);
    }

    @Test
    void shouldSerializeToJson() {
        BackupManifestAppModel manifest = manifest();
        String json = manifest.toJson();
        TestIo.input("manifest", manifest.getTotalRows());
        TestIo.output("json", json);
        assertEquals("{\"version\":2,\"createdAt\":\"2026-01-02T03:04:05\",\"tables\":"
                + "[{\"schema\":\"auth\",\"table\":\"users\",\"rows\":2},"
                + "{\"schema\":\"auth\",\"table\":\"roles\",\"rows\":1}]," + "\"totalTables\":2,\"totalRows\":3,"
                + "\"objects\":[{\"bucket\":\"drizzlepal-content\",\"objectKey\":\"content/c1/a.png\","
                + "\"contentType\":\"image/png\",\"size\":5}]," + "\"totalObjects\":1,\"objectBytes\":5}", json);
    }

    @Test
    void shouldRoundTripThroughJson() {
        BackupManifestAppModel manifest = manifest();
        BackupManifestAppModel restored = BackupManifestAppModel.fromJson(manifest.toJson());
        TestIo.input("json", manifest.toJson());
        TestIo.output("restored", restored);
        assertEquals(manifest, restored);
    }

    @Test
    void shouldParseLegacyVersionWithoutObjects() {
        String json = "{\"version\":1,\"createdAt\":\"2026-01-02T03:04:05\","
                + "\"tables\":[{\"schema\":\"auth\",\"table\":\"users\",\"rows\":1}],"
                + "\"totalTables\":1,\"totalRows\":1}";
        BackupManifestAppModel restored = BackupManifestAppModel.fromJson(json);
        TestIo.input("json", json);
        // 旧版本 JSON 无 objects 字段，@NoArgsConstructor 反序列化后保持 null，语义上等同空对象区段
        int objectsCount = restored.getObjects() == null ? 0 : restored.getObjects().size();
        TestIo.output("objects", objectsCount);
        assertEquals(BackupManifestAppModel.LEGACY_VERSION, restored.getVersion());
        assertEquals(0, objectsCount);
        assertEquals(0, restored.getTotalObjects());
        assertEquals(0L, restored.getObjectBytes());
    }

    @Test
    void shouldThrowWhenLegacyManifestCarriesObjects() {
        String json = "{\"version\":1,\"createdAt\":\"x\",\"tables\":[],\"totalTables\":0,\"totalRows\":0,"
                + "\"objects\":[{\"bucket\":\"b\",\"objectKey\":\"k\",\"size\":1}],\"totalObjects\":1,\"objectBytes\":1}";
        TestIo.input("json", json);
        TestIo.output("exception", BackupArchiveInvalidAppException.class.getSimpleName());
        assertThrows(BackupArchiveInvalidAppException.class, () -> BackupManifestAppModel.fromJson(json));
    }

    @Test
    void shouldThrowWhenJsonIsInvalid() {
        TestIo.input("json", "{not-json}");
        TestIo.output("exception", BackupArchiveInvalidAppException.class.getSimpleName());
        assertThrows(BackupArchiveInvalidAppException.class, () -> BackupManifestAppModel.fromJson("{not-json}"));
    }

    @Test
    void shouldThrowWhenVersionIsUnsupported() {
        String json = "{\"version\":99,\"createdAt\":\"2026-01-02T03:04:05\",\"tables\":[],"
                + "\"totalTables\":0,\"totalRows\":0}";
        TestIo.input("json", json);
        TestIo.output("exception", BackupArchiveInvalidAppException.class.getSimpleName());
        assertThrows(BackupArchiveInvalidAppException.class, () -> BackupManifestAppModel.fromJson(json));
    }

    @Test
    void shouldThrowWhenObjectEntryIsBlank() {
        TestIo.input("objectKey", " ");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new ObjectEntryAppModel("bucket", " ", null, 1L));
    }

}
