package com.drizzlepal.domains.canvas.application.support;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import com.drizzlepal.domains.canvas.domain.port.CanvasStoragePortDomainPort;

/** 画布对象存储内存桩。 */
public class FakeCanvasStorage implements CanvasStoragePortDomainPort {

    private final Map<String, byte[]> objects = new LinkedHashMap<>();

    @Override
    public void putObject(String objectKey, InputStream inputStream, long size, String contentType) {
        try {
            objects.put(objectKey, inputStream.readAllBytes());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public InputStream getObject(String objectKey) {
        byte[] data = objects.get(objectKey);
        if (data == null) {
            throw new IllegalStateException("missing " + objectKey);
        }
        return new ByteArrayInputStream(data);
    }

    @Override
    public String buildAssetProxyUrl(String assetId) {
        return "/api/canvases/assets/" + assetId + "/raw";
    }

    /** 当前对象键集合。 */
    public Set<String> keys() {
        return objects.keySet();
    }

}
