package com.drizzlepal.domains.auth.infrastructure.port;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.mockito.ArgumentCaptor;

import java.io.IOException;
import java.lang.reflect.Method;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.domain.model.valueobject.BackupObjectEntryDomainValueObj;
import com.drizzlepal.domains.auth.infrastructure.exception.BackupObjectStorageInfraException;

import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.GetObjectResponse;
import io.minio.ListObjectsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.Result;
import io.minio.messages.Bucket;
import io.minio.messages.Item;

/**
 * {@link BackupObjectStorageInfraPort} 单元测试（Mockito，不依赖 MinIO）：列举/读取/回放对象、
 * 备份桶禁止写入、contentType 空值回退、桶不存在自动创建。
 */
class BackupObjectStorageInfraPortTest {

    private static final String ENDPOINT = "http://127.0.0.1:19000";
    private static final String ACCESS_KEY = "minioadmin";
    private static final String SECRET_KEY = "minioadmin";
    private static final String BACKUP_BUCKET = "drizzlepal-backups";
    private static final String BUSINESS_BUCKET = "business-bucket";

    private MinioClient minioClient;
    private BackupObjectStorageInfraPort port;

    @BeforeEach
    void setUp() throws Exception {
        minioClient = mock(MinioClient.class);
        port = new BackupObjectStorageInfraPort(ENDPOINT, ACCESS_KEY, SECRET_KEY, BACKUP_BUCKET);
        injectMinioClient(port, minioClient);
    }

    @Test
    void listObjects_normal_excludesBackupBucket() throws Exception {
        Bucket backupBucket = mock(Bucket.class);
        Bucket businessBucket = mock(Bucket.class);
        when(backupBucket.name()).thenReturn(BACKUP_BUCKET);
        when(businessBucket.name()).thenReturn(BUSINESS_BUCKET);
        when(minioClient.listBuckets()).thenReturn(List.of(backupBucket, businessBucket));

        Result<Item> result = mock(Result.class);
        Item item = mock(Item.class);
        when(item.objectName()).thenReturn("obj1");
        when(item.size()).thenReturn(100L);
        when(result.get()).thenReturn(item);
        when(minioClient.listObjects(any(ListObjectsArgs.class))).thenReturn(List.of(result));

        TestIo.input("bucketCount", 2);
        List<BackupObjectEntryDomainValueObj> entries = port.listObjects();

        TestIo.output("entryCount", entries.size());
        assertEquals(1, entries.size());
        assertEquals(BUSINESS_BUCKET, entries.get(0).getBucket());
        assertEquals("obj1", entries.get(0).getObjectKey());
        assertEquals(100L, entries.get(0).getSize());
        verify(minioClient).listBuckets();
        verify(minioClient).listObjects(any(ListObjectsArgs.class));
    }

    @Test
    void listObjects_onlyBackupBucket_returnsEmpty() throws Exception {
        Bucket backupBucket = mock(Bucket.class);
        when(backupBucket.name()).thenReturn(BACKUP_BUCKET);
        when(minioClient.listBuckets()).thenReturn(List.of(backupBucket));

        TestIo.input("bucketCount", 1);
        List<BackupObjectEntryDomainValueObj> entries = port.listObjects();

        TestIo.output("entryCount", entries.size());
        assertTrue(entries.isEmpty());
    }

    @Test
    void listObjects_objectNameNull_skipped() throws Exception {
        Bucket businessBucket = mock(Bucket.class);
        when(businessBucket.name()).thenReturn(BUSINESS_BUCKET);
        when(minioClient.listBuckets()).thenReturn(List.of(businessBucket));

        Result<Item> result = mock(Result.class);
        Item item = mock(Item.class);
        when(item.objectName()).thenReturn(null);
        when(item.size()).thenReturn(100L);
        when(result.get()).thenReturn(item);
        when(minioClient.listObjects(any(ListObjectsArgs.class))).thenReturn(List.of(result));

        TestIo.input("objectName", "null");
        List<BackupObjectEntryDomainValueObj> entries = port.listObjects();

        TestIo.output("entryCount", entries.size());
        assertTrue(entries.isEmpty());
    }

    @Test
    void listObjects_objectNameBlank_skipped() throws Exception {
        Bucket businessBucket = mock(Bucket.class);
        when(businessBucket.name()).thenReturn(BUSINESS_BUCKET);
        when(minioClient.listBuckets()).thenReturn(List.of(businessBucket));

        Result<Item> result = mock(Result.class);
        Item item = mock(Item.class);
        when(item.objectName()).thenReturn("   ");
        when(item.size()).thenReturn(100L);
        when(result.get()).thenReturn(item);
        when(minioClient.listObjects(any(ListObjectsArgs.class))).thenReturn(List.of(result));

        TestIo.input("objectName", "blank");
        List<BackupObjectEntryDomainValueObj> entries = port.listObjects();

        TestIo.output("entryCount", entries.size());
        assertTrue(entries.isEmpty());
    }

    @Test
    void listObjects_objectSizeZero_skipped() throws Exception {
        Bucket businessBucket = mock(Bucket.class);
        when(businessBucket.name()).thenReturn(BUSINESS_BUCKET);
        when(minioClient.listBuckets()).thenReturn(List.of(businessBucket));

        Result<Item> result = mock(Result.class);
        Item item = mock(Item.class);
        when(item.objectName()).thenReturn("obj1");
        when(item.size()).thenReturn(0L);
        when(result.get()).thenReturn(item);
        when(minioClient.listObjects(any(ListObjectsArgs.class))).thenReturn(List.of(result));

        TestIo.input("objectSize", 0L);
        List<BackupObjectEntryDomainValueObj> entries = port.listObjects();

        TestIo.output("entryCount", entries.size());
        assertTrue(entries.isEmpty());
    }

    @Test
    void listObjects_exception_throwsInfraException() throws Exception {
        when(minioClient.listBuckets()).thenThrow(new IOException("minio down"));

        TestIo.input("failure", "listBuckets");
        assertThrows(BackupObjectStorageInfraException.class, () -> port.listObjects());

        TestIo.output("thrown", true);
    }

    @Test
    void getObject_normal_returnsBytes() throws Exception {
        GetObjectResponse response = mock(GetObjectResponse.class);
        when(response.readAllBytes()).thenReturn(new byte[] {1, 2, 3});
        when(minioClient.getObject(any(GetObjectArgs.class))).thenReturn(response);

        TestIo.input("bucket", BUSINESS_BUCKET);
        TestIo.input("objectKey", "obj1");
        byte[] content = port.getObject(BUSINESS_BUCKET, "obj1");

        TestIo.output("byteCount", content.length);
        assertNotNull(content);
        assertEquals(3, content.length);
    }

    @Test
    void getObject_exception_throwsInfraException() throws Exception {
        when(minioClient.getObject(any(GetObjectArgs.class))).thenThrow(new IOException("get down"));

        TestIo.input("failure", "getObject");
        assertThrows(BackupObjectStorageInfraException.class,
                () -> port.getObject(BUSINESS_BUCKET, "obj1"));

        TestIo.output("thrown", true);
    }

    @Test
    void putObject_backupBucket_rejected() throws Exception {
        TestIo.input("bucket", BACKUP_BUCKET);
        TestIo.input("objectKey", "obj1");

        assertThrows(BackupObjectStorageInfraException.class,
                () -> port.putObject(BACKUP_BUCKET, "obj1", new byte[0], "text/plain"));

        TestIo.output("rejected", true);
        verify(minioClient, never()).putObject(any(PutObjectArgs.class));
    }

    @Test
    void putObject_nullContentType_defaultsToOctetStream() throws Exception {
        when(minioClient.bucketExists(any(BucketExistsArgs.class))).thenReturn(true);

        TestIo.input("bucket", BUSINESS_BUCKET);
        TestIo.input("objectKey", "obj1");
        TestIo.input("contentType", "null");

        port.putObject(BUSINESS_BUCKET, "obj1", new byte[] {1, 2, 3}, null);

        TestIo.output("uploaded", true);
        verifyContentType(minioClient, "application/octet-stream");
    }

    @Test
    void putObject_blankContentType_defaultsToOctetStream() throws Exception {
        when(minioClient.bucketExists(any(BucketExistsArgs.class))).thenReturn(true);

        TestIo.input("bucket", BUSINESS_BUCKET);
        TestIo.input("objectKey", "obj1");
        TestIo.input("contentType", "blank");

        port.putObject(BUSINESS_BUCKET, "obj1", new byte[] {1, 2, 3}, "   ");

        TestIo.output("uploaded", true);
        verifyContentType(minioClient, "application/octet-stream");
    }

    @Test
    void putObject_normal_uploads() throws Exception {
        when(minioClient.bucketExists(any(BucketExistsArgs.class))).thenReturn(true);

        TestIo.input("bucket", BUSINESS_BUCKET);
        TestIo.input("objectKey", "obj1");
        TestIo.input("contentType", "text/plain");

        port.putObject(BUSINESS_BUCKET, "obj1", new byte[] {1, 2, 3}, "text/plain");

        TestIo.output("uploaded", true);
        verifyContentType(minioClient, "text/plain");
    }

    @Test
    void putObject_exception_throwsInfraException() throws Exception {
        when(minioClient.bucketExists(any(BucketExistsArgs.class))).thenThrow(new IOException("bucket check down"));

        TestIo.input("failure", "ensureBucketExists");
        assertThrows(BackupObjectStorageInfraException.class,
                () -> port.putObject(BUSINESS_BUCKET, "obj1", new byte[0], "text/plain"));

        TestIo.output("thrown", true);
    }

    @Test
    void ensureBucketExists_notExists_createsBucket() throws Exception {
        when(minioClient.bucketExists(any(BucketExistsArgs.class))).thenReturn(false);

        TestIo.input("bucket", BUSINESS_BUCKET);
        invokeEnsureBucketExists(port, BUSINESS_BUCKET);

        TestIo.output("created", true);
        verify(minioClient).makeBucket(any(MakeBucketArgs.class));
    }

    @Test
    void ensureBucketExists_exists_noCreate() throws Exception {
        when(minioClient.bucketExists(any(BucketExistsArgs.class))).thenReturn(true);

        TestIo.input("bucket", BUSINESS_BUCKET);
        invokeEnsureBucketExists(port, BUSINESS_BUCKET);

        TestIo.output("created", false);
        verify(minioClient, never()).makeBucket(any(MakeBucketArgs.class));
    }

    private static void verifyContentType(MinioClient client, String expectedContentType) throws Exception {
        ArgumentCaptor<PutObjectArgs> captor = ArgumentCaptor.forClass(PutObjectArgs.class);
        verify(client).putObject(captor.capture());
        assertEquals(expectedContentType, captor.getValue().contentType());
    }

    private static void invokeEnsureBucketExists(BackupObjectStorageInfraPort port, String bucket)
            throws Exception {
        Method method = BackupObjectStorageInfraPort.class.getDeclaredMethod("ensureBucketExists", String.class);
        method.setAccessible(true);
        method.invoke(port, bucket);
    }

    private static void injectMinioClient(BackupObjectStorageInfraPort port, MinioClient client) throws Exception {
        java.lang.reflect.Field field = BackupObjectStorageInfraPort.class.getDeclaredField("minioClient");
        field.setAccessible(true);
        field.set(port, client);
    }
}
