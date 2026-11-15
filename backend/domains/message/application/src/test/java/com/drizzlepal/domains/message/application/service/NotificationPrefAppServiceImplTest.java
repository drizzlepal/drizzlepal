package com.drizzlepal.domains.message.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.drizzlepal.domains.message.application.dto.NotificationPrefAppDto;
import com.drizzlepal.domains.message.domain.model.valueobject.NotificationPrefDomainValueObj;
import com.drizzlepal.domains.message.domain.repository.NotificationPrefDomainRepository;

/** NotificationPrefAppServiceImpl 测试。 */
class NotificationPrefAppServiceImplTest {

    private static class FakeNotificationPrefRepository implements NotificationPrefDomainRepository {

        private final Map<String, NotificationPrefDomainValueObj> store = new LinkedHashMap<>();

        @Override
        public List<NotificationPrefDomainValueObj> findByUserId(String userId) {
            return store.values().stream()
                    .filter(obj -> userId.equals(obj.getUserId()))
                    .toList();
        }

        @Override
        public Optional<NotificationPrefDomainValueObj> findByUserIdAndType(String userId, String prefType) {
            return store.values().stream()
                    .filter(obj -> userId.equals(obj.getUserId()) && prefType.equals(obj.getPrefType()))
                    .findFirst();
        }

        @Override
        public void saveOrUpdate(NotificationPrefDomainValueObj dataObject) {
            store.put(dataObject.getPrefType(), dataObject);
        }

        void clear() {
            store.clear();
        }
    }

    @Test
    void shouldGetPrefsWithDefaultsWhenNoStored() {
        FakeNotificationPrefRepository repo = new FakeNotificationPrefRepository();
        NotificationPrefAppService service = new NotificationPrefAppServiceImpl(repo);

        Map<String, Boolean> prefs = service.getPrefs("user-1");

        assertEquals(5, prefs.size());
        assertEquals(true, prefs.get("system"));
        assertEquals(true, prefs.get("notice"));
        assertEquals(true, prefs.get("mention"));
        assertEquals(true, prefs.get("like"));
        assertEquals(true, prefs.get("comment_reply"));
    }

    @Test
    void shouldGetPrefsWithStoredOverride() {
        FakeNotificationPrefRepository repo = new FakeNotificationPrefRepository();
        repo.saveOrUpdate(new NotificationPrefDomainValueObj("id-1", "user-1", "like", false));
        NotificationPrefAppService service = new NotificationPrefAppServiceImpl(repo);

        Map<String, Boolean> prefs = service.getPrefs("user-1");

        assertEquals(5, prefs.size());
        assertEquals(true, prefs.get("system"));
        assertEquals(false, prefs.get("like"));
        assertEquals(true, prefs.get("comment_reply"));
    }

    @Test
    void shouldSetPrefsNew() {
        FakeNotificationPrefRepository repo = new FakeNotificationPrefRepository();
        NotificationPrefAppService service = new NotificationPrefAppServiceImpl(repo);

        Map<String, Boolean> prefs = new LinkedHashMap<>();
        prefs.put("system", false);
        prefs.put("notice", false);
        service.setPrefs("user-1", prefs);

        assertEquals(false, repo.findByUserIdAndType("user-1", "system").orElse(null).getEnabled());
        assertEquals(false, repo.findByUserIdAndType("user-1", "notice").orElse(null).getEnabled());
    }

    @Test
    void shouldSetPrefsUpdateExisting() {
        FakeNotificationPrefRepository repo = new FakeNotificationPrefRepository();
        repo.saveOrUpdate(new NotificationPrefDomainValueObj("id-1", "user-1", "like", true));
        NotificationPrefAppService service = new NotificationPrefAppServiceImpl(repo);

        Map<String, Boolean> prefs = new LinkedHashMap<>();
        prefs.put("like", false);
        service.setPrefs("user-1", prefs);

        assertEquals(false, repo.findByUserIdAndType("user-1", "like").orElseThrow().getEnabled());
    }

    @Test
    void shouldSetPrefsNullDoesNothing() {
        FakeNotificationPrefRepository repo = new FakeNotificationPrefRepository();
        NotificationPrefAppService service = new NotificationPrefAppServiceImpl(repo);

        service.setPrefs("user-1", null);

        assertEquals(0, repo.findByUserId("user-1").size());
    }

    @Test
    void shouldSetPrefsEmptyDoesNothing() {
        FakeNotificationPrefRepository repo = new FakeNotificationPrefRepository();
        NotificationPrefAppService service = new NotificationPrefAppServiceImpl(repo);

        service.setPrefs("user-1", new LinkedHashMap<>());

        assertEquals(0, repo.findByUserId("user-1").size());
    }

    @Test
    void shouldToDtoList() {
        NotificationPrefAppService service = new NotificationPrefAppServiceImpl(null);

        Map<String, Boolean> prefs = new LinkedHashMap<>();
        prefs.put("system", true);
        prefs.put("like", false);

        List<NotificationPrefAppDto> dtos = service.toDtoList("user-1", prefs);

        assertEquals(2, dtos.size());
        assertEquals("user-1", dtos.get(0).getUserId());
        assertEquals("system", dtos.get(0).getPrefType());
        assertEquals(true, dtos.get(0).getEnabled());
        assertEquals("like", dtos.get(1).getPrefType());
        assertEquals(false, dtos.get(1).getEnabled());
    }

    @Test
    void shouldNotNullService() {
        FakeNotificationPrefRepository repo = new FakeNotificationPrefRepository();
        NotificationPrefAppService service = new NotificationPrefAppServiceImpl(repo);
        assertNotNull(service);
    }

}
