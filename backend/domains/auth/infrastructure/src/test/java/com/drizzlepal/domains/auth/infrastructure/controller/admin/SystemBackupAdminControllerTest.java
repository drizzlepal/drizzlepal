package com.drizzlepal.domains.auth.infrastructure.controller.admin;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.security.annotation.RequirePermission;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.dto.SystemBackupAppDto;
import com.drizzlepal.domains.auth.application.service.SystemBackupAppService;
import com.drizzlepal.domains.auth.infrastructure.controller.SystemBackupAdminInfraController;
import com.drizzlepal.domains.auth.infrastructure.controller.TestWebMvcApplication;

@WebMvcTest(controllers = SystemBackupAdminInfraController.class)
@ContextConfiguration(classes = TestWebMvcApplication.class)
class SystemBackupAdminControllerTest {

    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 8, 14, 10, 0, 0);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SystemBackupAppService systemBackupService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    private SystemBackupAppDto sampleBackup() {
        return new SystemBackupAppDto("backup-1", "backup-20260814.zip", 1024L, 5, 200L, 3, 2048L, CREATED_AT);
    }

    @Test
    void export_shouldReturn200() throws Exception {
        SystemBackupAppDto result = sampleBackup();
        when(systemBackupService.exportBackup("admin-1")).thenReturn(result);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("admin-1"));

        TestIo.input("operatorId", "admin-1");
        TestIo.output("id", result.getId());
        TestIo.output("fileName", result.getFileName());
        TestIo.output("tableCount", result.getTableCount());
        mockMvc.perform(post("/api/admin/system-backups")).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("backup-1"))
                .andExpect(jsonPath("$.fileName").value("backup-20260814.zip"))
                .andExpect(jsonPath("$.fileSize").value(1024)).andExpect(jsonPath("$.rowCount").value(200))
                .andExpect(jsonPath("$.createdAt").value("2026-08-14T10:00:00"));
    }

    @Test
    void listBackups_shouldReturn200() throws Exception {
        when(systemBackupService.listBackups("admin-1")).thenReturn(List.of(sampleBackup()));
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("admin-1"));

        TestIo.input("operatorId", "admin-1");
        TestIo.output("backupsSize", 1);
        TestIo.output("firstBackupId", "backup-1");
        mockMvc.perform(get("/api/admin/system-backups")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("backup-1")).andExpect(jsonPath("$[0].tableCount").value(5));
    }

    @Test
    void deleteBackup_shouldReturn204() throws Exception {
        doNothing().when(systemBackupService).deleteBackup("backup-1", "admin-1");
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("admin-1"));

        TestIo.input("backupId", "backup-1");
        TestIo.output("status", 204);
        mockMvc.perform(delete("/api/admin/system-backups/backup-1")).andExpect(status().isNoContent());

        verify(systemBackupService).deleteBackup("backup-1", "admin-1");
    }

    @Test
    void endpoints_shouldDeclareRequiredPermissions() {
        TestIo.input("annotations", "Controller 方法上的 @RequirePermission");

        assertPermissions("exportBackup", "api.admin.system-backups.export", "button.admin.system-backups.export");
        assertPermissions("listBackups", "api.admin.system-backups.list");
        assertPermissions("downloadBackup", "api.admin.system-backups.list");
        assertPermissions("importFromFile", "api.admin.system-backups.import", "button.admin.system-backups.import");
        assertPermissions("importFromStored", "api.admin.system-backups.import", "button.admin.system-backups.import");
        assertPermissions("deleteBackup", "api.admin.system-backups.delete", "button.admin.system-backups.delete");

        TestIo.output("annotations", "6 endpoints verified");
    }

    private static void assertPermissions(String methodName, String... expected) {
        Method method = Arrays.stream(SystemBackupAdminInfraController.class.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals(methodName)).findFirst()
                .orElseThrow(() -> new AssertionError("方法不存在: " + methodName));
        RequirePermission annotation = method.getAnnotation(RequirePermission.class);
        assertNotNull(annotation, methodName + " 缺少 @RequirePermission");
        assertArrayEquals(expected, annotation.value(), methodName + " 权限码不匹配");
    }

}
