package com.drizzlepal.domains.content.infrastructure.port;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.GetObjectResponse;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;

/**
 * {@link ObjectStorageInfraPort} 单元测试：Mockito 替换 MinioClient，覆盖上传/删除/预签名/读取与异常包装。
 */
class ObjectStorageInfraPortTest {

    private static final String ENDPOINT = "http://minio:19000";
    private static final String PUBLIC_ENDPOINT = "http://127.0.0.1:19000";
    private static final String BUCKET = "bucket";

    @Test
    void putObject_bucketExists_shouldPutWithoutCreatingBucket() throws Exception {
        MinioClient client = mock(MinioClient.class);
        when(client.bucketExists(any(BucketExistsArgs.class))).thenReturn(true);
        ObjectStorageInfraPort port = newPort(client, PUBLIC_ENDPOINT, "/api/contents");

        TestIo.input("objectKey", "k");
        port.putObject("k", stream("hello"), 5L, "text/plain");

        TestIo.output("putCalled", true);
        verify(client).putObject(any(PutObjectArgs.class));
        verify(client, never()).makeBucket(any(MakeBucketArgs.class));
    }

    @Test
    void putObject_bucketMissing_shouldCreateBucketThenPut() throws Exception {
        MinioClient client = mock(MinioClient.class);
        when(client.bucketExists(any(BucketExistsArgs.class))).thenReturn(false);
        ObjectStorageInfraPort port = newPort(client, PUBLIC_ENDPOINT, "/api/contents");

        TestIo.input("objectKey", "k");
        port.putObject("k", stream("hello"), 5L, "text/plain");

        TestIo.output("makeBucketCalled", true);
        verify(client).makeBucket(any(MakeBucketArgs.class));
        verify(client).putObject(any(PutObjectArgs.class));
    }

    @Test
    void putObject_whenClientThrows_shouldWrapException() throws Exception {
        MinioClient client = mock(MinioClient.class);
        when(client.bucketExists(any(BucketExistsArgs.class))).thenReturn(true);
        doThrow(new RuntimeException("minio down")).when(client).putObject(any(PutObjectArgs.class));
        ObjectStorageInfraPort port = newPort(client, PUBLIC_ENDPOINT, "/api/contents");

        TestIo.input("objectKey", "k");
        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> port.putObject("k", stream("hello"), 5L, "text/plain"));

        TestIo.output("message", ex.getMessage());
        assertTrue(ex.getMessage().contains("上传对象存储失败"));
    }

    @Test
    void deleteObject_shouldRemove() throws Exception {
        MinioClient client = mock(MinioClient.class);
        ObjectStorageInfraPort port = newPort(client, PUBLIC_ENDPOINT, "/api/contents");

        TestIo.input("objectKey", "k");
        port.deleteObject("k");

        TestIo.output("removed", true);
        verify(client).removeObject(any(RemoveObjectArgs.class));
    }

    @Test
    void deleteObject_whenClientThrows_shouldWrapException() throws Exception {
        MinioClient client = mock(MinioClient.class);
        doThrow(new RuntimeException("minio down")).when(client).removeObject(any(RemoveObjectArgs.class));
        ObjectStorageInfraPort port = newPort(client, PUBLIC_ENDPOINT, "/api/contents");

        TestIo.input("objectKey", "k");
        RuntimeException ex = assertThrows(RuntimeException.class, () -> port.deleteObject("k"));

        TestIo.output("message", ex.getMessage());
        assertTrue(ex.getMessage().contains("删除对象存储失败"));
    }

    @Test
    void presignedGetUrl_withPublicEndpoint_shouldReplaceHost() throws Exception {
        MinioClient client = mock(MinioClient.class);
        when(client.bucketExists(any(BucketExistsArgs.class))).thenReturn(true);
        when(client.getPresignedObjectUrl(any(GetPresignedObjectUrlArgs.class)))
                .thenReturn("http://localhost:19000/bucket/key?X-Amz-Signature=abc");
        ObjectStorageInfraPort port = newPort(client, PUBLIC_ENDPOINT, "/api/contents");

        TestIo.input("objectKey", "key");
        String url = port.presignedGetUrl("key");

        TestIo.output("url", url);
        assertEquals("http://127.0.0.1:19000/bucket/key?X-Amz-Signature=abc", url);
    }

    @Test
    void presignedGetUrl_urlWithoutPath_shouldKeepUrl() throws Exception {
        MinioClient client = mock(MinioClient.class);
        when(client.bucketExists(any(BucketExistsArgs.class))).thenReturn(true);
        when(client.getPresignedObjectUrl(any(GetPresignedObjectUrlArgs.class)))
                .thenReturn("http://localhost:19000");
        ObjectStorageInfraPort port = newPort(client, PUBLIC_ENDPOINT, "/api/contents");

        TestIo.input("objectKey", "key");
        String url = port.presignedGetUrl("key");

        TestIo.output("url", url);
        assertEquals("http://localhost:19000", url);
    }

    @Test
    void presignedGetUrl_urlWithoutScheme_shouldKeepUrl() throws Exception {
        MinioClient client = mock(MinioClient.class);
        when(client.bucketExists(any(BucketExistsArgs.class))).thenReturn(true);
        when(client.getPresignedObjectUrl(any(GetPresignedObjectUrlArgs.class)))
                .thenReturn("localhost:19000/bucket/key");
        ObjectStorageInfraPort port = newPort(client, PUBLIC_ENDPOINT, "/api/contents");

        TestIo.input("objectKey", "key");
        String url = port.presignedGetUrl("key");

        TestIo.output("url", url);
        assertEquals("localhost:19000/bucket/key", url);
    }

    @Test
    void presignedGetUrl_withoutPublicEndpoint_shouldKeepUrl() throws Exception {
        MinioClient client = mock(MinioClient.class);
        when(client.bucketExists(any(BucketExistsArgs.class))).thenReturn(true);
        when(client.getPresignedObjectUrl(any(GetPresignedObjectUrlArgs.class)))
                .thenReturn("http://localhost:19000/bucket/key");
        ObjectStorageInfraPort port = newPort(client, null, "/api/contents");

        TestIo.input("objectKey", "key");
        String url = port.presignedGetUrl("key");

        TestIo.output("url", url);
        assertEquals("http://localhost:19000/bucket/key", url);
    }

    @Test
    void presignedGetUrl_whenClientThrows_shouldWrapException() throws Exception {
        MinioClient client = mock(MinioClient.class);
        when(client.bucketExists(any(BucketExistsArgs.class))).thenReturn(true);
        doThrow(new RuntimeException("minio down")).when(client)
                .getPresignedObjectUrl(any(GetPresignedObjectUrlArgs.class));
        ObjectStorageInfraPort port = newPort(client, PUBLIC_ENDPOINT, "/api/contents");

        TestIo.input("objectKey", "key");
        RuntimeException ex = assertThrows(RuntimeException.class, () -> port.presignedGetUrl("key"));

        TestIo.output("message", ex.getMessage());
        assertTrue(ex.getMessage().contains("生成对象存储预签名链接失败"));
    }

    @Test
    void getObject_shouldReturnStream() throws Exception {
        MinioClient client = mock(MinioClient.class);
        when(client.bucketExists(any(BucketExistsArgs.class))).thenReturn(true);
        when(client.getObject(any(GetObjectArgs.class))).thenReturn(mock(GetObjectResponse.class));
        ObjectStorageInfraPort port = newPort(client, PUBLIC_ENDPOINT, "/api/contents");

        TestIo.input("objectKey", "key");
        InputStream result = port.getObject("key");

        TestIo.output("streamPresent", result != null);
        assertNotNull(result);
    }

    @Test
    void getObject_whenClientThrows_shouldWrapException() throws Exception {
        MinioClient client = mock(MinioClient.class);
        when(client.bucketExists(any(BucketExistsArgs.class))).thenReturn(true);
        doThrow(new RuntimeException("minio down")).when(client).getObject(any(GetObjectArgs.class));
        ObjectStorageInfraPort port = newPort(client, PUBLIC_ENDPOINT, "/api/contents");

        TestIo.input("objectKey", "key");
        RuntimeException ex = assertThrows(RuntimeException.class, () -> port.getObject("key"));

        TestIo.output("message", ex.getMessage());
        assertTrue(ex.getMessage().contains("读取对象存储对象失败"));
    }

    @Test
    void constructor_publicEndpointVariants_shouldBuildPort() {
        TestIo.input("variants", 6);
        String[] variants = { null, "", "http://127.0.0.1:19000", "http://127.0.0.1:19000/base",
                "127.0.0.1:19000", "http:///base" };
        for (String variant : variants) {
            ObjectStorageInfraPort port = new ObjectStorageInfraPort(ENDPOINT, variant, "/api/contents", "ak", "sk",
                    BUCKET, 3600);
            assertNotNull(port.buildAttachmentProxyUrl("c-1", "a-1"));
        }
        TestIo.output("constructed", variants.length);
    }

    @Test
    void constructor_attachmentProxyBaseUrlVariants_shouldNormalize() {
        ObjectStorageInfraPort defaultPort = new ObjectStorageInfraPort(ENDPOINT, PUBLIC_ENDPOINT, null, "ak", "sk",
                BUCKET, 3600);
        TestIo.input("baseUrl", "null");
        TestIo.output("defaultUrl", defaultPort.buildAttachmentProxyUrl("c-1", "a-1"));
        assertEquals("/api/contents/c-1/attachments/a-1/raw", defaultPort.buildAttachmentProxyUrl("c-1", "a-1"));

        ObjectStorageInfraPort slashPort = new ObjectStorageInfraPort(ENDPOINT, PUBLIC_ENDPOINT, "/api/contents/",
                "ak", "sk", BUCKET, 3600);
        TestIo.input("baseUrl", "/api/contents/");
        TestIo.output("slashUrl", slashPort.buildAttachmentProxyUrl("c-2", "a-2"));
        assertEquals("/api/contents/c-2/attachments/a-2/raw", slashPort.buildAttachmentProxyUrl("c-2", "a-2"));
    }

    private static ObjectStorageInfraPort newPort(MinioClient client, String publicEndpoint, String proxyBaseUrl)
            throws Exception {
        ObjectStorageInfraPort port = new ObjectStorageInfraPort(ENDPOINT, publicEndpoint, proxyBaseUrl, "ak", "sk",
                BUCKET, 3600);
        Field field = ObjectStorageInfraPort.class.getDeclaredField("minioClient");
        field.setAccessible(true);
        field.set(port, client);
        return port;
    }

    private static InputStream stream(String content) {
        return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
    }
}
