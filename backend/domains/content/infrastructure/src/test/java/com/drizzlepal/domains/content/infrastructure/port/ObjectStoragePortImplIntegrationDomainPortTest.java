package com.drizzlepal.domains.content.infrastructure.port;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ObjectStoragePortImplIntegrationDomainPortTest {

    @Test
    void shouldUploadGenerateUrlAndDeleteObject() {
        String endpoint = requiredEnv("MINIO_ENDPOINT");
        String publicEndpoint = requiredEnv("MINIO_PUBLIC_ENDPOINT");
        String attachmentProxyBaseUrl = requiredEnv("MINIO_ATTACHMENT_PROXY_BASE_URL");
        String accessKey = requiredEnv("MINIO_ACCESS_KEY");
        String secretKey = requiredEnv("MINIO_SECRET_KEY");
        String bucket = requiredEnv("MINIO_BUCKET");
        ObjectStorageInfraPort port = new ObjectStorageInfraPort(endpoint, publicEndpoint, attachmentProxyBaseUrl,
                accessKey, secretKey, bucket, 3600);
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
        org.junit.jupiter.api.Assumptions.assumeTrue(value != null && !value.isBlank(), "Missing env: " + key);
        return value;
    }

}
