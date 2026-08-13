package com.drizzlepal.domains.tag.infrastructure.api;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tag.api.command.ApiGetTagByIdCommand;
import com.drizzlepal.domains.tag.api.result.ApiTagResult;
import com.drizzlepal.domains.tag.application.admin.TagAdminService;
import com.drizzlepal.domains.tag.application.admin.TagCategoryAdminService;
import com.drizzlepal.domains.tag.application.admin.result.TagCategoryTagTreeNode;
import com.drizzlepal.domains.tag.application.admin.result.TagCategoryTreeNode;
import com.drizzlepal.domains.tag.application.admin.result.TagResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TagApiServiceFacadeTest {

    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 8, 12, 10, 0);

    private static final LocalDateTime UPDATED_AT = LocalDateTime.of(2026, 8, 12, 11, 0);

    private static final TagResult TAG_RESULT = new TagResult("t1", "Java", "c1", "#fff000", "desc", "admin", "admin",
            CREATED_AT, UPDATED_AT);

    @Test
    void getTagById_shouldDelegateAndMapResult() {
        TagAdminService tagAdminService = mock(TagAdminService.class);
        TagCategoryAdminService tagCategoryAdminService = mock(TagCategoryAdminService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(tagAdminService.findById(any(), any())).thenReturn(TAG_RESULT);
        TagApiServiceFacade facade = new TagApiServiceFacade(tagAdminService, tagCategoryAdminService,
                tokenContextProvider);

        ApiTagResult result = facade.getTagById(new ApiGetTagByIdCommand("t1"));

        TestIo.input("tagId", "t1");
        TestIo.output("name", result.getName());
        assertEquals("t1", result.getId());
        assertEquals("Java", result.getName());
    }

    @Test
    void getTagsByIds_shouldDelegateAndMapResults() {
        TagAdminService tagAdminService = mock(TagAdminService.class);
        TagCategoryAdminService tagCategoryAdminService = mock(TagCategoryAdminService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(tagAdminService.findByIds(any(), any())).thenReturn(List.of(TAG_RESULT));
        TagApiServiceFacade facade = new TagApiServiceFacade(tagAdminService, tagCategoryAdminService,
                tokenContextProvider);

        var result = facade.getTagsByIds(List.of("t1"));

        TestIo.input("tagIds", "t1");
        TestIo.output("count", result.size());
        assertEquals(1, result.size());
        assertEquals("Java", result.get(0).getName());
    }

    @Test
    void getTagCategoryTree_shouldDelegateAndMapTree() {
        TagAdminService tagAdminService = mock(TagAdminService.class);
        TagCategoryAdminService tagCategoryAdminService = mock(TagCategoryAdminService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(tagCategoryAdminService.findTree(any())).thenReturn(List.of(new TagCategoryTreeNode("c1", "Backend", null,
                1, "desc", "admin", "admin", CREATED_AT, UPDATED_AT, List.of(new TagCategoryTreeNode("c2", "Java", "c1",
                        2, "child", "admin", "admin", CREATED_AT, UPDATED_AT, List.of())))));
        TagApiServiceFacade facade = new TagApiServiceFacade(tagAdminService, tagCategoryAdminService,
                tokenContextProvider);

        var result = facade.getTagCategoryTree();

        TestIo.output("rootCount", result.size());
        TestIo.output("childCount", result.get(0).getChildren().size());
        assertEquals(1, result.size());
        assertEquals("c2", result.get(0).getChildren().get(0).getId());
    }

    @Test
    void getTagCategoryTagTree_shouldMapTreeWithTags() {
        TagAdminService tagAdminService = mock(TagAdminService.class);
        TagCategoryAdminService tagCategoryAdminService = mock(TagCategoryAdminService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(tagCategoryAdminService.findTagTree(any())).thenReturn(List.of(new TagCategoryTagTreeNode("c1", "Backend",
                null, 1, "desc", "admin", "admin", CREATED_AT, UPDATED_AT, List.of(), List.of(TAG_RESULT))));
        TagApiServiceFacade facade = new TagApiServiceFacade(tagAdminService, tagCategoryAdminService,
                tokenContextProvider);

        var result = facade.getTagCategoryTagTree();

        TestIo.output("rootCount", result.size());
        TestIo.output("tagName", result.get(0).getTags().get(0).getName());
        assertEquals(1, result.size());
        assertEquals("Backend", result.get(0).getName());
        assertEquals("Java", result.get(0).getTags().get(0).getName());
        assertEquals("desc", result.get(0).getTags().get(0).getDescription());
    }

}
