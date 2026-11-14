package com.drizzlepal.domains.auth.domain.model.aggregate;

import java.util.List;

import com.drizzlepal.domains.auth.domain.model.enums.SettingTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.SettingCodeDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SettingIdDomainValueObj;
import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class SettingTestDomainAggregate implements DomainAggregate {

    private SettingDomainAggregate newSetting() {
        return new SettingDomainAggregate(new SettingIdDomainValueObj("setting-1"),
                new SettingCodeDomainValueObj("theme.color"), "主题颜色", "界面主题颜色", SettingTypeDomainEnum.COLOR,
                "[\"#fff\",\"#000\"]", "选择颜色", true, 3);
    }

    @Test
    void shouldConstructAndReturnGetters() {
        SettingDomainAggregate setting = newSetting();
        TestIo.input("code", "theme.color");
        TestIo.output("name", setting.getName());
        assertEquals("setting-1", setting.getId().getValue());
        assertEquals("theme.color", setting.getCode().getValue());
        assertEquals("主题颜色", setting.getName());
        assertEquals("界面主题颜色", setting.getDescription());
        assertEquals(SettingTypeDomainEnum.COLOR, setting.getSettingType());
        assertEquals("[\"#fff\",\"#000\"]", setting.getOptions());
        assertEquals("选择颜色", setting.getPlaceholder());
        assertTrue(setting.isRequired());
        assertEquals(3, setting.getSort());
        assertEquals(List.of(), setting.getTagIds());
    }

    @Test
    void shouldThrowWhenNameIsNullOrBlank() {
        TestIo.input("name", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class,
                () -> new SettingDomainAggregate(new SettingIdDomainValueObj("s1"),
                        new SettingCodeDomainValueObj("c1"), null, null, SettingTypeDomainEnum.STRING, null, null,
                        false, 0));
        TestIo.input("name", "  ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class,
                () -> new SettingDomainAggregate(new SettingIdDomainValueObj("s1"),
                        new SettingCodeDomainValueObj("c1"), "  ", null, SettingTypeDomainEnum.STRING, null, null,
                        false, 0));
    }

    @Test
    void shouldThrowWhenSettingTypeIsNull() {
        TestIo.input("settingType", (Object) null);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class,
                () -> new SettingDomainAggregate(new SettingIdDomainValueObj("s1"),
                        new SettingCodeDomainValueObj("c1"), "名称", null, null, null, null, false, 0));
    }

    @Test
    void shouldUpdateMutableFieldsViaSetters() {
        SettingDomainAggregate setting = newSetting();
        setting.setName("新名称");
        setting.setDescription("新描述");
        setting.setOptions("[\"a\"]");
        setting.setPlaceholder("新占位");
        setting.setRequired(false);
        setting.setSort(9);
        setting.setTagIds(List.of("tag-1", "tag-2"));
        TestIo.input("name", "新名称");
        TestIo.output("name", setting.getName());
        assertEquals("新名称", setting.getName());
        assertEquals("新描述", setting.getDescription());
        assertEquals("[\"a\"]", setting.getOptions());
        assertEquals("新占位", setting.getPlaceholder());
        assertFalse(setting.isRequired());
        assertEquals(9, setting.getSort());
        assertEquals(List.of("tag-1", "tag-2"), setting.getTagIds());
    }

    @Test
    void shouldNormalizeTagIdsToImmutableList() {
        SettingDomainAggregate setting = newSetting();
        setting.setTagIds(null);
        TestIo.input("tagIds", "null");
        TestIo.output("tagIds", setting.getTagIds());
        assertEquals(List.of(), setting.getTagIds());
        List<String> mutable = new java.util.ArrayList<>(List.of("t1"));
        setting.setTagIds(mutable);
        mutable.add("t2");
        TestIo.output("tagIdsAfterMutation", setting.getTagIds());
        assertEquals(List.of("t1"), setting.getTagIds());
    }

    @Test
    void shouldUpdateInfoWithAllFields() {
        SettingDomainAggregate setting = newSetting();
        setting.updateInfo("更新名称", "更新描述", null, null, false, 10);
        TestIo.input("name", "更新名称");
        TestIo.output("name", setting.getName());
        assertEquals("更新名称", setting.getName());
        assertEquals("更新描述", setting.getDescription());
        assertNull(setting.getOptions());
        assertNull(setting.getPlaceholder());
        assertFalse(setting.isRequired());
        assertEquals(10, setting.getSort());
    }

    @Test
    void shouldThrowWhenUpdateInfoWithBlankName() {
        SettingDomainAggregate setting = newSetting();
        TestIo.input("name", " ");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> setting.updateInfo(" ", "d", null, null, false, 0));
    }

}
