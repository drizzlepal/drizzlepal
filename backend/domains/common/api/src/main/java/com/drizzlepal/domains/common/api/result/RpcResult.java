package com.drizzlepal.domains.common.api.result;

/**
 * 跨服务/接口层统一响应协议：领域异常或技术异常在接口层被转换为该协议后对外返回， 不直接把内部异常类型抛给调用方。
 *
 * <p>
 * 成功时 {@code success=true} 且 {@code data} 承载业务数据；失败时 {@code success=false}，由
 * {@code errorCode}/{@code errorMessage} 表达标准化错误码，不暴露内部堆栈与技术细节。
 * </p>
 *
 * @param <T>
 *        业务数据类型
 * @param success
 *        是否成功
 * @param errorCode
 *        错误码
 * @param errorMessage
 *        错误描述
 * @param data
 *        业务数据
 */
public record RpcResult<T>(boolean success, String errorCode, String errorMessage, T data) {

    /**
     * 构造成功响应。
     *
     * @param data
     *        业务数据
     * @return 成功的 RpcResult
     */
    public static <T> RpcResult<T> success(T data) {
        return new RpcResult<>(true, null, null, data);
    }

    /**
     * 构造失败响应（无业务数据）。
     *
     * @param errorCode
     *        错误码
     * @param errorMessage
     *        错误描述
     * @return 失败的 RpcResult
     */
    public static <T> RpcResult<T> failure(String errorCode, String errorMessage) {
        return new RpcResult<>(false, errorCode, errorMessage, null);
    }

    /**
     * 构造失败响应（含业务数据）。
     *
     * @param errorCode
     *        错误码
     * @param errorMessage
     *        错误描述
     * @param data
     *        业务数据
     * @return 失败的 RpcResult
     */
    public static <T> RpcResult<T> failure(String errorCode, String errorMessage, T data) {
        return new RpcResult<>(false, errorCode, errorMessage, data);
    }
}
