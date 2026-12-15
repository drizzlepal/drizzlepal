package com.drizzlepal.commons.security.annotation;

import org.junit.jupiter.api.Test;

import java.lang.annotation.Annotation;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

class RequirePermissionTest {

    @Test
    void annotationShouldHaveCorrectMetaAnnotations() {
        Annotation annotation = RequirePermission.class.getAnnotation(Target.class);
        assertNotNull(annotation);
        Target target = (Target) annotation;
        assertTrue(contains(target.value(), ElementType.METHOD));
        assertTrue(contains(target.value(), ElementType.TYPE));

        annotation = RequirePermission.class.getAnnotation(Retention.class);
        assertNotNull(annotation);
        Retention retention = (Retention) annotation;
        assertEquals(RetentionPolicy.RUNTIME, retention.value());
    }

    @Test
    void defaultValuesShouldBeCorrect() throws NoSuchMethodException {
        Method valueMethod = RequirePermission.class.getMethod("value");
        Method permissionsMethod = RequirePermission.class.getMethod("permissions");
        Method requireAllMethod = RequirePermission.class.getMethod("requireAll");
        Method messageMethod = RequirePermission.class.getMethod("message");

        assertArrayEquals(new String[0], (String[]) valueMethod.getDefaultValue());
        assertArrayEquals(new String[0], (String[]) permissionsMethod.getDefaultValue());
        assertEquals(false, requireAllMethod.getDefaultValue());
        assertEquals("", messageMethod.getDefaultValue());
    }

    @Test
    void annotationCanBeAppliedToMethod() throws NoSuchMethodException {
        Method method = TestTarget.class.getMethod("methodWithAnnotation");
        RequirePermission annotation = method.getAnnotation(RequirePermission.class);
        assertNotNull(annotation);
        assertArrayEquals(new String[]{"user:create"}, annotation.value());
        assertEquals(false, annotation.requireAll());
        assertEquals("", annotation.message());
    }

    @Test
    void annotationCanBeAppliedToClass() {
        RequirePermission annotation = TestTarget.class.getAnnotation(RequirePermission.class);
        assertNotNull(annotation);
        assertArrayEquals(new String[]{"admin:access"}, annotation.value());
        assertEquals(false, annotation.requireAll());
    }

    @Test
    void permissionsAliasWorks() throws NoSuchMethodException {
        Method method = TestTarget.class.getMethod("methodWithPermissionsAlias");
        RequirePermission annotation = method.getAnnotation(RequirePermission.class);
        assertNotNull(annotation);
        assertArrayEquals(new String[]{"user:read", "user:write"}, annotation.permissions());
        assertArrayEquals(new String[0], annotation.value());
    }

    @Test
    void requireAllCanBeTrue() throws NoSuchMethodException {
        Method method = TestTarget.class.getMethod("methodWithRequireAll");
        RequirePermission annotation = method.getAnnotation(RequirePermission.class);
        assertNotNull(annotation);
        assertEquals(true, annotation.requireAll());
    }

    @Test
    void messageCanBeCustomized() throws NoSuchMethodException {
        Method method = TestTarget.class.getMethod("methodWithMessage");
        RequirePermission annotation = method.getAnnotation(RequirePermission.class);
        assertNotNull(annotation);
        assertEquals("自定义错误消息", annotation.message());
    }

    private boolean contains(ElementType[] array, ElementType target) {
        for (ElementType e : array) {
            if (e == target) {
                return true;
            }
        }
        return false;
    }

    @RequirePermission("admin:access")
    static class TestTarget {
        @RequirePermission("user:create")
        public void methodWithAnnotation() {}

        @RequirePermission(permissions = {"user:read", "user:write"})
        public void methodWithPermissionsAlias() {}

        @RequirePermission(value = "user:delete", requireAll = true)
        public void methodWithRequireAll() {}

        @RequirePermission(value = "user:update", message = "自定义错误消息")
        public void methodWithMessage() {}
    }

}
