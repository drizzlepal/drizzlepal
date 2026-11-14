package rpcextra;

/** 测试用非 drizzlepal 包异常，用于验证异常过滤器重写分支。 */
public class BoomException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public BoomException(String message) {
        super(message);
    }

}
