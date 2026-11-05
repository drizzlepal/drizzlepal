package com.drizzlepal.domains.schedule.infrastructure.dubbo.mock;

import java.util.Collections;
import java.util.List;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.common.infrastructure.dubbo.RpcApiMock;
import com.drizzlepal.domains.tag.api.TagRpcApi;
import com.drizzlepal.domains.tag.api.command.GetTagByIdRpcApiCommand;
import com.drizzlepal.domains.tag.api.command.GetTagCategoryTagTreeRpcApiCommand;
import com.drizzlepal.domains.tag.api.result.TagCategoryTagTreeNodeRpcApiResult;
import com.drizzlepal.domains.tag.api.result.TagCategoryTreeNodeRpcApiResult;
import com.drizzlepal.domains.tag.api.result.TagDetailRpcApiResult;

/**
 * schedule 域消费 tag 服务的降级 Mock：tag 域不可用时返回空数据（展示层无标签），不阻塞主流程。
 *
 * <p>
 * 由 Dubbo 反射创建（非 Spring Bean，不注入依赖），仅在 RPC 层失败（超时/无提供者）时被调用，
 * provider 抛出的业务异常不会走到这里；每个方法必须打 warn 日志以区分「正常空数据」与「降级空数据」。
 * </p>
 */
public class TagRpcApiMock implements TagRpcApi, RpcApiMock {

    @Override
    public TagDetailRpcApiResult getTagById(GetTagByIdRpcApiCommand command) {
        LogUtils.warn("tag 服务不可用,降级返回 null: getTagById({})", command);
        return null;
    }

    @Override
    public List<TagDetailRpcApiResult> getTagsByIds(List<String> ids) {
        LogUtils.warn("tag 服务不可用,降级返回空集合: getTagsByIds({})", ids);
        return Collections.emptyList();
    }

    @Override
    public List<TagDetailRpcApiResult> getTagMetadataByIds(List<String> ids) {
        LogUtils.warn("tag 服务不可用,降级返回空集合: getTagMetadataByIds({})", ids);
        return Collections.emptyList();
    }

    @Override
    public List<TagCategoryTreeNodeRpcApiResult> getTagCategoryTree() {
        LogUtils.warn("tag 服务不可用,降级返回空树: getTagCategoryTree()");
        return Collections.emptyList();
    }

    @Override
    public List<TagCategoryTagTreeNodeRpcApiResult> getTagCategoryTagTree() {
        LogUtils.warn("tag 服务不可用,降级返回空树: getTagCategoryTagTree()");
        return Collections.emptyList();
    }

    @Override
    public List<TagCategoryTagTreeNodeRpcApiResult> getTagCategoryTagTree(GetTagCategoryTagTreeRpcApiCommand command) {
        LogUtils.warn("tag 服务不可用,降级返回空树: getTagCategoryTagTree({})", command);
        return Collections.emptyList();
    }

}
