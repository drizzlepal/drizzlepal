package com.drizzlepal.domains.auth.domain.model.aggregate;

import java.util.List;

import com.drizzlepal.domains.auth.domain.exception.InvalidDataScopeExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.enums.DataScopeTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.DataPermissionPolicyIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DataPermissionPolicyTestDomainAggregate implements DomainAggregate {

    @Test
    void shouldConstructWithoutScopeValues() {
        DataPermissionPolicyDomainAggregate policy = new DataPermissionPolicyDomainAggregate(
                new DataPermissionPolicyIdDomainValueObj("policy-1"), new RoleIdDomainValueObj("role-1"),
                new ResourceIdDomainValueObj("api.admin.users.page"), DataScopeTypeDomainEnum.ALL);
        TestIo.input("scopeType", "ALL");
        TestIo.output("scopeValues", policy.getScopeValues());
        assertEquals("policy-1", policy.getId().getValue());
        assertEquals("role-1", policy.getRoleId().getValue());
        assertEquals("api.admin.users.page", policy.getResourceId().getValue());
        assertEquals(DataScopeTypeDomainEnum.ALL, policy.getScopeType());
        assertEquals(List.of(), policy.getScopeValues());
    }

    @Test
    void shouldConstructWithScopeValues() {
        DataPermissionPolicyDomainAggregate policy = new DataPermissionPolicyDomainAggregate(
                new DataPermissionPolicyIdDomainValueObj("policy-2"), new RoleIdDomainValueObj("role-1"),
                new ResourceIdDomainValueObj("r1"), DataScopeTypeDomainEnum.TAG_ID_WHITELIST, List.of("t1", "t2"));
        TestIo.input("scopeType", "TAG_ID_WHITELIST");
        TestIo.output("scopeValues", policy.getScopeValues());
        assertEquals(List.of("t1", "t2"), policy.getScopeValues());
    }

    @Test
    void shouldThrowWhenConstructorArgsAreNull() {
        TestIo.input("arg", "id");
        TestIo.output("exceptionId", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new DataPermissionPolicyDomainAggregate(null,
                new RoleIdDomainValueObj("r"), new ResourceIdDomainValueObj("res"), DataScopeTypeDomainEnum.ALL));
        TestIo.input("arg", "roleId");
        TestIo.output("exceptionRoleId", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new DataPermissionPolicyDomainAggregate(
                new DataPermissionPolicyIdDomainValueObj("p"), null, new ResourceIdDomainValueObj("res"),
                DataScopeTypeDomainEnum.ALL));
        TestIo.input("arg", "resourceId");
        TestIo.output("exceptionResourceId", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new DataPermissionPolicyDomainAggregate(
                new DataPermissionPolicyIdDomainValueObj("p"), new RoleIdDomainValueObj("r"), null,
                DataScopeTypeDomainEnum.ALL));
        TestIo.input("arg", "scopeType");
        TestIo.output("exceptionScopeType", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new DataPermissionPolicyDomainAggregate(
                new DataPermissionPolicyIdDomainValueObj("p"), new RoleIdDomainValueObj("r"),
                new ResourceIdDomainValueObj("res"), null));
    }

    @Test
    void shouldThrowWhenWhitelistWithoutScopeValues() {
        InvalidDataScopeExceptionDomainException ex = assertThrows(InvalidDataScopeExceptionDomainException.class,
                () -> new DataPermissionPolicyDomainAggregate(new DataPermissionPolicyIdDomainValueObj("p"),
                        new RoleIdDomainValueObj("r"), new ResourceIdDomainValueObj("res"),
                        DataScopeTypeDomainEnum.TAG_ID_WHITELIST, List.of()));
        TestIo.input("scopeType", "TAG_ID_WHITELIST");
        TestIo.input("scopeValues", "empty");
        TestIo.output("message", ex.getMessage());
        assertTrue(ex.getMessage().contains("必须配置非空的 scopeValues"));
    }

    @Test
    void shouldThrowWhenAllTypeWithScopeValues() {
        InvalidDataScopeExceptionDomainException ex = assertThrows(InvalidDataScopeExceptionDomainException.class,
                () -> new DataPermissionPolicyDomainAggregate(new DataPermissionPolicyIdDomainValueObj("p"),
                        new RoleIdDomainValueObj("r"), new ResourceIdDomainValueObj("res"),
                        DataScopeTypeDomainEnum.SELF, List.of("x")));
        TestIo.input("scopeType", "SELF");
        TestIo.input("scopeValues", List.of("x"));
        TestIo.output("message", ex.getMessage());
        assertTrue(ex.getMessage().contains("不允许配置 scopeValues"));
    }

    @Test
    void shouldFilterNullAndBlankScopeValues() {
        List<String> rawValues = new java.util.ArrayList<>();
        rawValues.add("o1");
        rawValues.add(null);
        rawValues.add(" ");
        rawValues.add("o2");
        DataPermissionPolicyDomainAggregate policy = new DataPermissionPolicyDomainAggregate(
                new DataPermissionPolicyIdDomainValueObj("p"), new RoleIdDomainValueObj("r"),
                new ResourceIdDomainValueObj("res"), DataScopeTypeDomainEnum.ORGANIZATION_ID_WHITELIST, rawValues);
        TestIo.input("scopeValues", rawValues.size());
        TestIo.output("normalized", policy.getScopeValues());
        assertEquals(List.of("o1", "o2"), policy.getScopeValues());
    }

    @Test
    void shouldUpdateScope() {
        DataPermissionPolicyDomainAggregate policy = new DataPermissionPolicyDomainAggregate(
                new DataPermissionPolicyIdDomainValueObj("p"), new RoleIdDomainValueObj("r"),
                new ResourceIdDomainValueObj("res"), DataScopeTypeDomainEnum.ALL);
        policy.updateScope(DataScopeTypeDomainEnum.RESOURCE_TYPE_WHITELIST, List.of("MENU"));
        TestIo.input("newScopeType", "RESOURCE_TYPE_WHITELIST");
        TestIo.output("scopeType", policy.getScopeType().name());
        TestIo.output("scopeValues", policy.getScopeValues());
        assertEquals(DataScopeTypeDomainEnum.RESOURCE_TYPE_WHITELIST, policy.getScopeType());
        assertEquals(List.of("MENU"), policy.getScopeValues());
    }

    @Test
    void shouldThrowWhenUpdateScopeInvalid() {
        DataPermissionPolicyDomainAggregate policy = new DataPermissionPolicyDomainAggregate(
                new DataPermissionPolicyIdDomainValueObj("p"), new RoleIdDomainValueObj("r"),
                new ResourceIdDomainValueObj("res"), DataScopeTypeDomainEnum.ALL);
        TestIo.input("newScopeType", "null");
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> policy.updateScope(null, List.of()));
        TestIo.input("newScopeType", "TAG_ID_BLACKLIST");
        TestIo.output("exceptionEmptyValues", InvalidDataScopeExceptionDomainException.class.getSimpleName());
        assertThrows(InvalidDataScopeExceptionDomainException.class,
                () -> policy.updateScope(DataScopeTypeDomainEnum.TAG_ID_BLACKLIST, List.of()));
    }

}
