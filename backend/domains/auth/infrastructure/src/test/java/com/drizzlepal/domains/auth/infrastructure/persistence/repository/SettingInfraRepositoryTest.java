package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.domain.model.aggregate.SettingDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.SettingTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.SettingCodeDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SettingIdDomainValueObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.SettingInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.SettingInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.SettingTagInfraMapper;

/**
 * {@link SettingInfraRepository} 单元测试（Mockito，不依赖数据库）。
 */
class SettingInfraRepositoryTest {

    private static final String ID = "setting-1";
    private static final String CODE = "code-1";
    private static final String NAME = "设置";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 8, 12, 10, 0, 0);

    private SettingInfraMapper mapper;
    private SettingTagInfraMapper tagMapper;
    private SettingInfraRepository repository;

    @BeforeEach
    void setUp() {
        mapper = mock(SettingInfraMapper.class);
        tagMapper = mock(SettingTagInfraMapper.class);
        repository = new SettingInfraRepository(mapper, tagMapper);
    }

    @Test
    void save_new_insertsAndTags() {
        SettingDomainAggregate setting = new SettingDomainAggregate(
                new SettingIdDomainValueObj(ID), new SettingCodeDomainValueObj(CODE), NAME, "desc",
                SettingTypeDomainEnum.JSON, "{}", null, false, 1);
        setting.setTagIds(List.of("tag-1"));
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("settingId", ID);
        repository.save(setting);

        TestIo.output("inserted", true);
        verify(mapper).insert(any(SettingInfraDataObj.class));
        verify(tagMapper).deleteBySettingId(ID);
        verify(tagMapper).insert(eq(ID), eq("tag-1"), any(LocalDateTime.class));
    }

    @Test
    void save_existing_updatesAndTags() {
        SettingDomainAggregate setting = new SettingDomainAggregate(
                new SettingIdDomainValueObj(ID), new SettingCodeDomainValueObj(CODE), NAME, "desc",
                SettingTypeDomainEnum.JSON, "{}", null, false, 1);
        setting.setTagIds(List.of("tag-1"));
        SettingInfraDataObj existed = new SettingInfraDataObj();
        existed.setId(ID);
        when(mapper.selectById(ID)).thenReturn(existed);

        TestIo.input("settingId", ID);
        repository.save(setting);

        TestIo.output("updated", true);
        verify(mapper).updateById(any(SettingInfraDataObj.class));
        verify(tagMapper).deleteBySettingId(ID);
        verify(tagMapper).insert(eq(ID), eq("tag-1"), any(LocalDateTime.class));
    }

    @Test
    void findById_found() {
        SettingInfraDataObj doObj = new SettingInfraDataObj();
        doObj.setId(ID);
        doObj.setCode(CODE);
        doObj.setName(NAME);
        doObj.setSettingType(SettingTypeDomainEnum.JSON.name());
        when(mapper.selectById(ID)).thenReturn(doObj);
        when(tagMapper.selectTagIdsBySettingId(ID)).thenReturn(List.of());

        TestIo.input("id", ID);
        Optional<SettingDomainAggregate> result = repository.findById(new SettingIdDomainValueObj(ID));

        TestIo.output("present", result.isPresent());
        assertTrue(result.isPresent());
        assertEquals(ID, result.get().getId().getValue());
        assertEquals(CODE, result.get().getCode().getValue());
    }

    @Test
    void findById_notFound() {
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", "missing");
        assertFalse(repository.findById(new SettingIdDomainValueObj("missing")).isPresent());

        TestIo.output("present", false);
    }

    @Test
    void findByCode_found() {
        SettingInfraDataObj doObj = new SettingInfraDataObj();
        doObj.setId(ID);
        doObj.setCode(CODE);
        doObj.setName(NAME);
        doObj.setSettingType(SettingTypeDomainEnum.JSON.name());
        when(mapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(doObj);
        when(tagMapper.selectTagIdsBySettingId(ID)).thenReturn(List.of());

        TestIo.input("code", CODE);
        Optional<SettingDomainAggregate> result = repository.findByCode(CODE);

        TestIo.output("present", result.isPresent());
        assertTrue(result.isPresent());
    }

    @Test
    void findByCode_notFound() {
        when(mapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

        TestIo.input("code", "missing");
        assertFalse(repository.findByCode("missing").isPresent());

        TestIo.output("present", false);
    }

    @Test
    void existsByCodeExcludeId_withExclude() {
        when(mapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        TestIo.input("code", CODE);
        TestIo.input("excludeId", ID);
        assertTrue(repository.existsByCodeExcludeId(CODE, ID));

        TestIo.output("exists", true);
    }

    @Test
    void existsByCodeExcludeId_withoutExclude() {
        when(mapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);

        TestIo.input("code", CODE);
        TestIo.input("excludeId", "null");
        assertFalse(repository.existsByCodeExcludeId(CODE, null));

        TestIo.output("exists", false);
    }

    @Test
    void findAll_returnsMappedList() {
        SettingInfraDataObj doObj = new SettingInfraDataObj();
        doObj.setId(ID);
        doObj.setCode(CODE);
        doObj.setName(NAME);
        doObj.setSettingType(SettingTypeDomainEnum.JSON.name());
        when(mapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(doObj));
        when(tagMapper.selectTagIdsBySettingId(ID)).thenReturn(List.of());

        TestIo.input("invoked", true);
        List<SettingDomainAggregate> result = repository.findAll();

        TestIo.output("size", result.size());
        assertEquals(1, result.size());
    }

    @Test
    void findByTagId_emptyTagIds_returnsEmpty() {
        when(tagMapper.selectSettingIdsByTagId("tag-1")).thenReturn(List.of());

        TestIo.input("tagId", "tag-1");
        assertTrue(repository.findByTagId("tag-1").isEmpty());

        TestIo.output("size", 0);
    }

    @Test
    void findByTagId_nonEmpty_returnsMapped() {
        when(tagMapper.selectSettingIdsByTagId("tag-1")).thenReturn(List.of(ID));
        SettingInfraDataObj doObj = new SettingInfraDataObj();
        doObj.setId(ID);
        doObj.setCode(CODE);
        doObj.setName(NAME);
        doObj.setSettingType(SettingTypeDomainEnum.JSON.name());
        when(mapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(doObj));
        when(tagMapper.selectTagIdsBySettingId(ID)).thenReturn(List.of("tag-1"));

        TestIo.input("tagId", "tag-1");
        List<SettingDomainAggregate> result = repository.findByTagId("tag-1");

        TestIo.output("size", result.size());
        assertEquals(1, result.size());
    }

    @Test
    void deleteById_nullDo_noOp() {
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", ID);
        repository.deleteById(new SettingIdDomainValueObj(ID), "admin");

        TestIo.output("updated", false);
        verify(mapper, never()).updateById(any(SettingInfraDataObj.class));
    }

    @Test
    void deleteById_found_updates() {
        SettingInfraDataObj doObj = new SettingInfraDataObj();
        doObj.setId(ID);
        when(mapper.selectById(ID)).thenReturn(doObj);

        TestIo.input("id", ID);
        repository.deleteById(new SettingIdDomainValueObj(ID), "admin");

        TestIo.output("updated", true);
        verify(mapper).updateById(doObj);
    }
}
