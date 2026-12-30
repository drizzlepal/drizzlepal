package com.drizzlepal.domains.canvas.application.support;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import com.drizzlepal.domains.canvas.domain.model.aggregate.CanvasDomainAggregate;
import com.drizzlepal.domains.canvas.domain.model.valueobject.CanvasAssetDomainValueObj;
import com.drizzlepal.domains.canvas.domain.model.valueobject.CanvasIdDomainValueObj;
import com.drizzlepal.domains.canvas.domain.repository.CanvasAssetRepositoryDomainRepository;
import com.drizzlepal.domains.canvas.domain.repository.CanvasRepositoryDomainRepository;

/** 画布应用服务单测用内存仓储。 */
public final class InMemoryCanvasRepositories {

    private InMemoryCanvasRepositories() {}

    public static class InMemoryCanvasRepository implements CanvasRepositoryDomainRepository {

        private final Map<String, CanvasDomainAggregate> store = new LinkedHashMap<>();

        /** 预置共享画布。 */
        public void putShared(CanvasDomainAggregate canvas) {
            LocalDateTime now = LocalDateTime.now();
            if (canvas.getCreatedAt() == null) {
                canvas.setCreatedAt(now);
            }
            canvas.setUpdatedAt(now);
            store.put(canvas.getId().getValue(), canvas);
        }

        @Override
        public Optional<CanvasDomainAggregate> findById(CanvasIdDomainValueObj id) {
            return Optional.ofNullable(store.get(id.getValue()));
        }

        @Override
        public CanvasDomainAggregate update(CanvasDomainAggregate canvas, long expectedVersion) {
            canvas.setUpdatedAt(LocalDateTime.now());
            store.put(canvas.getId().getValue(), canvas);
            return canvas;
        }

        /** 当前存储的画布数量。 */
        public int size() {
            return store.size();
        }

    }

    public static class InMemoryCanvasAssetRepository implements CanvasAssetRepositoryDomainRepository {

        private final Map<String, CanvasAssetDomainValueObj> store = new LinkedHashMap<>();

        @Override
        public CanvasAssetDomainValueObj save(CanvasAssetDomainValueObj asset) {
            store.put(asset.getId(), asset);
            return asset;
        }

        @Override
        public Optional<CanvasAssetDomainValueObj> findById(String id) {
            return Optional.ofNullable(store.get(id));
        }

    }

}
