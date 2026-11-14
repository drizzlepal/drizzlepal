package com.drizzlepal.domains.auth.infrastructure.port;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.infrastructure.exception.BackupStorageInfraException;

import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.GetObjectResponse;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.http.Method;

/**
 * {@link BackupStorageInfraPort} 单元测试（Mockito，不依赖 MinIO）：上传/下载/预签名/删除对象、
 * 桶不存在自动创建。
 */
class BackupStorageInfraPortTest {

    private static final String ENDPOINT = "http://127.0.0.1:19000";
    private static final String ACCESS_KEY = "minioadmin";
    private static final String SECRET_KEY = "minioadmin";
    private static final String BUCKET = "backup-bucket";
    private static final String OBJECT_KEY = "backup.zip";

    private MinioClient minioClient;
    private BackupStorageInfraPort port;

    @BeforeEach
    void setUp() throws Exception {
        minioClient = mock(MinioClient.class);
        port = new BackupStorageInfraPort(ENDPOINT, ACCESS_KEY, SECRET_KEY, BUCKET, 3600);
        injectMinioClient(port, minioClient);
    }

    @Test
    void putObject_normal_uploads() throws Exception {
        when(minioClient.bucketExists(any(BucketExistsArgs.class))).thenReturn(true);

        TestIo.input("objectKey", OBJECT_KEY);
        TestIo.input("size", 100L);
        TestIo.input("contentType", "application/zip");

        port.putObject(OBJECT_KEY, new ByteArrayInputStream(new byte[100]), 100L, "application/zip");

        TestIo.output("uploaded", true);
        verify(minioClient).putObject(any(PutObjectArgs.class));
    }

    @Test
    void putObject_bucketNotExists_createsBucket() throws Exception {
        when(minioClient.bucketExists(any(BucketExistsArgs.class))).thenReturn(false);

        TestIo.input("objectKey", OBJECT_KEY);
        port.putObject(OBJECT_KEY, new ByteArrayInputStream(new byte[10]), 10L, "application/zip");

        TestIo.output("created", true);
        verify(minioClient).makeBucket(any(MakeBucketArgs.class));
        verify(minioClient).putObject(any(PutObjectArgs.class));
    }

    @Test
    void putObject_exception_throwsInfraException() throws Exception {
        when(minioClient.bucketExists(any(BucketExistsArgs.class))).thenThrow(new IOException("bucket check down"));

        TestIo.input("failure", "ensureBucketExists");
        assertThrows(BackupStorageInfraException.class,
                () -> port.putObject(OBJECT_KEY, new ByteArrayInputStream(new byte[10]), 10L, "application/zip"));

        TestIo.output("thrown", true);
    }

    @Test
    void getObject_normal_returnsBytes() throws Exception {
        GetObjectResponse response = mock(GetObjectResponse.class);
        doAnswer(invocation -> {
            OutputStream out = invocation.getArgument(0);
            out.write(new byte[] {1, 2, 3});
            return null;
        }).when(response).transferTo(any(OutputStream.class));
        when(minioClient.getObject(any(GetObjectArgs.class))).thenReturn(response);

        TestIo.input("objectKey", OBJECT_KEY);
        byte[] content = port.getObject(OBJECT_KEY);

        TestIo.output("byteCount", content.length);
        assertNotNull(content);
        assertEquals(3, content.length);
    }

    @Test
    void getObject_exception_throwsInfraException() throws Exception {
        when(minioClient.getObject(any(GetObjectArgs.class))).thenThrow(new IOException("get down"));

        TestIo.input("failure", "getObject");
        assertThrows(BackupStorageInfraException.class, () -> port.getObject(OBJECT_KEY));

        TestIo.output("thrown", true);
    }

    @Test
    void presignedGetUrl_normal_returnsUrl() throws Exception {
        when(minioClient.bucketExists(any(BucketExistsArgs.class))).thenReturn(true);
        when(minioClient.getPresignedObjectUrl(any(GetPresignedObjectUrlArgs.class)))
                .thenReturn("http://127.0.0.1:19000/" + BUCKET + "/" + OBJECT_KEY);

        TestIo.input("objectKey", OBJECT_KEY);
        String url = port.presignedGetUrl(OBJECT_KEY);

        TestIo.output("url", url);
        assertNotNull(url);
        assertTrue(url.contains(OBJECT_KEY));
    }

    @Test
    void presignedGetUrl_bucketNotExists_createsBucket() throws Exception {
        when(minioClient.bucketExists(any(BucketExistsArgs.class))).thenReturn(false);
        when(minioClient.getPresignedObjectUrl(any(GetPresignedObjectUrlArgs.class)))
                .thenReturn("http://127.0.0.1:19000/" + BUCKET + "/" + OBJECT_KEY);

        TestIo.input("objectKey", OBJECT_KEY);
        port.presignedGetUrl(OBJECT_KEY);

        TestIo.output("created", true);
        verify(minioClient).makeBucket(any(MakeBucketArgs.class));
    }

    @Test
    void presignedGetUrl_exception_throwsInfraException() throws Exception {
        when(minioClient.bucketExists(any(BucketExistsArgs.class))).thenThrow(new IOException("bucket check down"));

        TestIo.input("failure", "ensureBucketExists");
        assertThrows(BackupStorageInfraException.class, () -> port.presignedGetUrl(OBJECT_KEY));

        TestIo.output("thrown", true);
    }

    @Test
    void deleteObject_normal_removes() throws Exception {
        TestIo.input("objectKey", OBJECT_KEY);
        port.deleteObject(OBJECT_KEY);

        TestIo.output("deleted", true);
        verify(minioClient).removeObject(any(RemoveObjectArgs.class));
    }

    @Test
    void deleteObject_exception_throwsInfraException() throws Exception {
        doThrow(new IOException("delete down")).when(minioClient).removeObject(any(RemoveObjectArgs.class));

        TestIo.input("failure", "deleteObject");
        assertThrows(BackupStorageInfraException.class, () -> port.deleteObject(OBJECT_KEY));

        TestIo.output("thrown", true);
    }

    private static void injectMinioClient(BackupStorageInfraPort port, MinioClient client) throws Exception {
        Field field = BackupStorageInfraPort.class.getDeclaredField("minioClient");
        field.setAccessible(true);
        field.set(port, client);
    }
}
