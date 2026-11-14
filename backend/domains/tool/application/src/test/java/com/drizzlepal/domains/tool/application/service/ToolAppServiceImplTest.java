package com.drizzlepal.domains.tool.application.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.tool.application.dto.ToolAppDto;
import com.drizzlepal.domains.tool.domain.port.TagQueryPortDomainPort;
import com.drizzlepal.domains.tool.application.port.ToolAuthorizationAppPort;
import com.drizzlepal.domains.tool.application.port.ToolExecutionAppPort;
import com.drizzlepal.domains.tool.domain.exception.ToolNotFoundExceptionDomainException;
import com.drizzlepal.domains.tool.domain.model.aggregate.ToolDomainAggregate;
import com.drizzlepal.domains.tool.domain.model.enums.ToolCategoryDomainEnum;
import com.drizzlepal.domains.tool.domain.model.valueobject.TagCategoryNodeDomainValueObj;
import com.drizzlepal.domains.tool.domain.model.valueobject.TagInfoDomainValueObj;
import com.drizzlepal.domains.tool.domain.model.valueobject.ToolIdDomainValueObj;
import com.drizzlepal.domains.tool.domain.repository.ToolRepositoryDomainRepository;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ToolAppServiceImplTest {

    private static class FakeToolRepository implements ToolRepositoryDomainRepository {
        private PageResult<ToolDomainAggregate> pageResult = new PageResult<>(List.of(), 0, 1, 10);

        @Override
        public ToolDomainAggregate save(ToolDomainAggregate tool) {
            return tool;
        }

        @Override
        public Optional<ToolDomainAggregate> findById(ToolIdDomainValueObj id) {
            return Optional.empty();
        }

        @Override
        public void deleteById(ToolIdDomainValueObj id) {
        }

        @Override
        public boolean existsByCode(String code, String excludeId) {
            return false;
        }

        @Override
        public Optional<ToolDomainAggregate> findByCode(String code) {
            return Optional.empty();
        }

        @Override
        public List<String> findToolIdsByTagIds(List<String> tagIds) {
            return List.of();
        }

        @Override
        public long countByTagId(String tagId) {
            return 0;
        }

        @Override
        public void remapTagId(String fromTagId, String toTagId) {
        }

        @Override
        public PageResult<ToolDomainAggregate> findPage(int page, int size, String keyword, String category,
                boolean enabledOnly, List<String> tagIds) {
            return pageResult;
        }

        void setPageResult(PageResult<ToolDomainAggregate> pageResult) {
            this.pageResult = pageResult;
        }
    }

    @Test
    void shouldPageAndFindByCodeAndExecuteAndTagTree() {
        FakeToolRepository repo = new FakeToolRepository();
        ToolExecutionAppPort exec = mock(ToolExecutionAppPort.class);
        TagQueryPortDomainPort tagQuery = mock(TagQueryPortDomainPort.class);
        ToolAuthorizationAppPort authz = mock(ToolAuthorizationAppPort.class);
        ToolAppServiceImpl service = new ToolAppServiceImpl(repo, exec, tagQuery, authz);
        ToolDomainAggregate tool = new ToolDomainAggregate(new ToolIdDomainValueObj("t-1"), "code", "名", null,
                ToolCategoryDomainEnum.NETWORK, null, true, 0, false, null);
        repo.setPageResult(new PageResult<>(List.of(tool), 1, 1, 10));
        when(tagQuery.findByIds(anyList())).thenReturn(List.of());
        when(tagQuery.findTagTree()).thenReturn(List.of());
        when(exec.execute(anyString(), anyMap())).thenReturn(Map.of("ok", true));
        TestIo.input("category", "network");
        TestIo.output("pageTotal", service.page(new Pageable(1, 10), "k", "network", null, "u1").getTotal());
        assertEquals(1, service.page(new Pageable(1, 10), "k", "network", null, "u1").getTotal());
        // category 为 null / 空白均归一化为 null，走同一条归一化分支
        assertEquals(1, service.page(new Pageable(1, 10), "k", null, null, "u1").getTotal());
        assertEquals(1, service.page(new Pageable(1, 10), "k", "   ", null, "u1").getTotal());
        ToolAppDto dto = service.findByCode("code", "u1");
        TestIo.output("dtoCode", dto.getCode());
        assertEquals("code", dto.getCode());
        assertEquals(Map.of("ok", true), service.execute("code", Map.of(), "u1"));
        assertEquals(0, service.getTagTree().size());
    }

    @Test
    void shouldThrowWhenCodeNotFound() {
        FakeToolRepository repo = new FakeToolRepository();
        ToolExecutionAppPort exec = mock(ToolExecutionAppPort.class);
        TagQueryPortDomainPort tagQuery = mock(TagQueryPortDomainPort.class);
        ToolAuthorizationAppPort authz = mock(ToolAuthorizationAppPort.class);
        ToolAppServiceImpl service = new ToolAppServiceImpl(repo, exec, tagQuery, authz);
        repo.setPageResult(new PageResult<>(List.of(), 0, 1, 10));
        TestIo.input("code", "nope");
        TestIo.output("exception", ToolNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(ToolNotFoundExceptionDomainException.class, () -> service.findByCode("nope", "u1"));
    }

    @Test
    void shouldPageWithNonEmptyTagIdsAndResolveTagIndex() {
        FakeToolRepository repo = new FakeToolRepository();
        ToolExecutionAppPort exec = mock(ToolExecutionAppPort.class);
        TagQueryPortDomainPort tagQuery = mock(TagQueryPortDomainPort.class);
        ToolAuthorizationAppPort authz = mock(ToolAuthorizationAppPort.class);
        ToolAppServiceImpl service = new ToolAppServiceImpl(repo, exec, tagQuery, authz);
        ToolDomainAggregate tool = new ToolDomainAggregate(new ToolIdDomainValueObj("t-1"), "code", "名", null,
                ToolCategoryDomainEnum.NETWORK, null, true, 0, false, List.of("tag-1"));
        repo.setPageResult(new PageResult<>(List.of(tool), 1, 1, 10));
        TagInfoDomainValueObj tag = new TagInfoDomainValueObj("tag-1", "标签一", List.of("cat-1"), "#FF0000", "描述");
        when(tagQuery.findByIds(List.of("tag-1"))).thenReturn(List.of(tag));
        when(tagQuery.findTagTree()).thenReturn(List.of());
        when(exec.execute(anyString(), anyMap())).thenReturn(Map.of("ok", true));
        TestIo.input("tagIds", "[tag-1]");
        TestIo.output("tagName", service.page(new Pageable(1, 10), "k", null, List.of("tag-1"), "u1")
                .getRecords().get(0).getTags().get(0).getName());
        assertEquals(1, service.page(new Pageable(1, 10), "k", null, List.of("tag-1"), "u1").getTotal());
        assertEquals("标签一",
                service.page(new Pageable(1, 10), "k", null, List.of("tag-1"), "u1").getRecords().get(0).getTags()
                        .get(0).getName());
    }

}
