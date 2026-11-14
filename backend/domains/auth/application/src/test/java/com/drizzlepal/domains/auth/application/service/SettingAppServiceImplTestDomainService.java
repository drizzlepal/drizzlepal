package com.drizzlepal.domains.auth.application.service;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.application.dto.CreateSettingAppDto;
import com.drizzlepal.domains.auth.application.dto.SettingAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateSettingAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateSettingTagsAppDto;
import com.drizzlepal.domains.auth.domain.exception.SettingCodeDuplicateExceptionDomainException;
import com.drizzlepal.domains.auth.domain.exception.SettingNotFoundExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.aggregate.SettingDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.SettingTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.SettingCodeDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SettingIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.repository.SettingRepositoryDomainRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class SettingAppServiceImplTestDomainService {

    private SettingDomainAggregate setting() {
        SettingDomainAggregate setting = new SettingDomainAggregate(new SettingIdDomainValueObj("setting-1"),
                new SettingCodeDomainValueObj("site.title"), "站点标题", "描述", SettingTypeDomainEnum.STRING,
                "[]", "请输入", true, 1);
        setting.markCreated("admin");
        setting.markUpdated("admin");
        return setting;
    }

    @Test
    void shouldCreateAndRejectDuplicateCode() {
        SettingRepositoryDomainRepository repo = mock(SettingRepositoryDomainRepository.class);
        AuthorizationAppService authz = mock(AuthorizationAppService.class);
        DomainLogger logger = mock(DomainLogger.class);
        SettingAppServiceImpl service = new SettingAppServiceImpl(repo, authz, logger);
        when(repo.existsByCodeExcludeId("site.title", null)).thenReturn(false);
        when(repo.save(any())).thenReturn(setting());
        CreateSettingAppDto cmd = new CreateSettingAppDto("site.title", "站点标题", "描述",
                SettingTypeDomainEnum.STRING, "[]", "请输入", true, 1);
        TestIo.input("code", "site.title");
        TestIo.output("name", service.create(cmd, "admin").getName());
        assertEquals("站点标题", service.create(cmd, "admin").getName());
        when(repo.existsByCodeExcludeId("site.title", null)).thenReturn(true);
        TestIo.output("exception", SettingCodeDuplicateExceptionDomainException.class.getSimpleName());
        assertThrows(SettingCodeDuplicateExceptionDomainException.class, () -> service.create(cmd, "admin"));
    }

    @Test
    void shouldUpdateAndThrowWhenNotFound() {
        SettingRepositoryDomainRepository repo = mock(SettingRepositoryDomainRepository.class);
        AuthorizationAppService authz = mock(AuthorizationAppService.class);
        DomainLogger logger = mock(DomainLogger.class);
        SettingAppServiceImpl service = new SettingAppServiceImpl(repo, authz, logger);
        when(repo.findById(new SettingIdDomainValueObj("setting-1"))).thenReturn(Optional.of(setting()));
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        UpdateSettingAppDto cmd = new UpdateSettingAppDto("setting-1", "新标题", "新描述",
                SettingTypeDomainEnum.STRING, "[]", "提示", false, 2);
        TestIo.input("id", "setting-1");
        TestIo.output("name", service.update(cmd, "admin").getName());
        assertEquals("新标题", service.update(cmd, "admin").getName());
        when(repo.findById(new SettingIdDomainValueObj("setting-9"))).thenReturn(Optional.empty());
        UpdateSettingAppDto cmd9 = new UpdateSettingAppDto("setting-9", "x", null, SettingTypeDomainEnum.STRING,
                null, null, false, 0);
        TestIo.output("exception", SettingNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(SettingNotFoundExceptionDomainException.class, () -> service.update(cmd9, "admin"));
    }

    @Test
    void shouldDeleteAndQuery() {
        SettingRepositoryDomainRepository repo = mock(SettingRepositoryDomainRepository.class);
        AuthorizationAppService authz = mock(AuthorizationAppService.class);
        DomainLogger logger = mock(DomainLogger.class);
        SettingAppServiceImpl service = new SettingAppServiceImpl(repo, authz, logger);
        when(repo.findById(new SettingIdDomainValueObj("setting-1"))).thenReturn(Optional.of(setting()));
        when(repo.findByCode("site.title")).thenReturn(Optional.of(setting()));
        when(repo.findAll()).thenReturn(List.of(setting()));
        when(repo.findByTagId("tag-1")).thenReturn(List.of(setting()));
        TestIo.input("id", "setting-1");
        TestIo.output("findById", service.findById("setting-1", "admin").getId());
        assertEquals("setting-1", service.findById("setting-1", "admin").getId());
        assertEquals("site.title", service.findByCode("site.title", "admin").getCode());
        assertEquals(1, service.findAll("admin").size());
        assertEquals(1, service.findByTagId("tag-1", "admin").size());
        service.delete("setting-1", "admin");
        verify(repo).deleteById(new SettingIdDomainValueObj("setting-1"), "admin");
    }

    @Test
    void shouldThrowWhenFindByIdOrCodeMissing() {
        SettingRepositoryDomainRepository repo = mock(SettingRepositoryDomainRepository.class);
        AuthorizationAppService authz = mock(AuthorizationAppService.class);
        DomainLogger logger = mock(DomainLogger.class);
        SettingAppServiceImpl service = new SettingAppServiceImpl(repo, authz, logger);
        when(repo.findById(new SettingIdDomainValueObj("setting-9"))).thenReturn(Optional.empty());
        when(repo.findByCode("missing")).thenReturn(Optional.empty());
        TestIo.input("id", "setting-9");
        TestIo.output("exception", SettingNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(SettingNotFoundExceptionDomainException.class, () -> service.findById("setting-9", "admin"));
        assertThrows(SettingNotFoundExceptionDomainException.class, () -> service.findByCode("missing", "admin"));
    }

    @Test
    void shouldUpdateTagsAndReadTagIds() {
        SettingRepositoryDomainRepository repo = mock(SettingRepositoryDomainRepository.class);
        AuthorizationAppService authz = mock(AuthorizationAppService.class);
        DomainLogger logger = mock(DomainLogger.class);
        SettingAppServiceImpl service = new SettingAppServiceImpl(repo, authz, logger);
        SettingDomainAggregate setting = setting();
        when(repo.findById(new SettingIdDomainValueObj("setting-1"))).thenReturn(Optional.of(setting));
        when(repo.save(any())).thenReturn(setting);
        UpdateSettingTagsAppDto cmd = new UpdateSettingTagsAppDto("setting-1", List.of("tag-1"));
        TestIo.input("settingId", "setting-1");
        service.updateTags(cmd, "admin");
        TestIo.output("tagIds", service.getTagIds("setting-1", "admin"));
        assertEquals(List.of("tag-1"), service.getTagIds("setting-1", "admin"));
        when(repo.findById(new SettingIdDomainValueObj("setting-9"))).thenReturn(Optional.empty());
        UpdateSettingTagsAppDto cmd9 = new UpdateSettingTagsAppDto("setting-9", List.of());
        TestIo.output("exception", SettingNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(SettingNotFoundExceptionDomainException.class, () -> service.updateTags(cmd9, "admin"));
        assertThrows(SettingNotFoundExceptionDomainException.class, () -> service.getTagIds("setting-9", "admin"));
    }

}
