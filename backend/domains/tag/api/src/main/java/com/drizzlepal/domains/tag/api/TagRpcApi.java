package com.drizzlepal.domains.tag.api;

import java.util.List;

import com.drizzlepal.domains.common.api.RpcApi;
import com.drizzlepal.domains.tag.api.command.GetTagByIdRpcApiCommand;
import com.drizzlepal.domains.tag.api.command.GetTagCategoryTagTreeRpcApiCommand;
import com.drizzlepal.domains.tag.api.result.TagCategoryTagTreeNodeRpcApiResult;
import com.drizzlepal.domains.tag.api.result.TagCategoryTreeNodeRpcApiResult;
import com.drizzlepal.domains.tag.api.result.TagDetailRpcApiResult;

public interface TagRpcApi extends RpcApi {

    /** 按 ID 查找标签详情。 */
    TagDetailRpcApiResult getTagById(GetTagByIdRpcApiCommand command);

    /** 按 ID 批量查找标签详情。 */
    List<TagDetailRpcApiResult> getTagsByIds(List<String> ids);

    /** 跨域标签元数据读取：按 id 批量返回标签展示信息。 与 {@link #getTagsByIds(List)}
     * 不同，本方法不做操作者提取与授权检查， 供调用方在自己的聚合层授权后使用（示例：内容域匿名公开列表）。
     */
    List<TagDetailRpcApiResult> getTagMetadataByIds(List<String> ids);

    /** 查找标签类别树。 */
    List<TagCategoryTreeNodeRpcApiResult> getTagCategoryTree();

    /** 查找标签类别标签树。 */
    List<TagCategoryTagTreeNodeRpcApiResult> getTagCategoryTagTree();

    /** 按命令查找标签类别标签树。 */
    List<TagCategoryTagTreeNodeRpcApiResult> getTagCategoryTagTree(GetTagCategoryTagTreeRpcApiCommand command);

}
