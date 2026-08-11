package com.drizzlepal.domains.content.infrastructure.port;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ObjectStoragePortImplIntegrationTest {

    @Test
    void shouldUploadGenerateUrlAndDeleteObject() {
        String endpoint = requiredEnv("MINIO_ENDPOINT");
        String accessKey = requiredEnv("MINIO_ACCESS_KEY");
        String secretKey = requiredEnv("MINIO_SECRET_KEY");
        String bucket = requiredEnv("MINIO_BUCKET");
        ObjectStoragePortImpl port = new ObjectStoragePortImpl(endpoint, accessKey, secretKey, bucket, 3600);
        String objectKey = "integration/" + UUID.randomUUID() + ".txt";
        byte[] body = "content-object-storage".getBytes(StandardCharsets.UTF_8);

        port.putObject(objectKey, new ByteArrayInputStream(body), body.length, "text/plain");
        String url = port.presignedGetUrl(objectKey);
        port.deleteObject(objectKey);

        TestIo.input("endpoint", endpoint);
        TestIo.output("bucket", bucket);
        TestIo.output("url", url);
        assertTrue(url.contains(bucket));
        assertTrue(url.contains(objectKey));
    }

    private String requiredEnv(String key) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing env: " + key);
        }
        return value;
    }

}
