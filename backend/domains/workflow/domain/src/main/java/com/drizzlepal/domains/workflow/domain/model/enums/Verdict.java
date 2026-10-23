package com.drizzlepal.domains.workflow.domain.model.enums;

/**
 * 终止性判定结果。
 */
public enum Verdict {
    /** 静态可证明终止。 */
    PROVABLY_TERMINATING,
    /** 上界由配置确定性保证。 */
    ENGINEERING_BOUNDED_DETERMINISTIC,
    /** 上界依赖外部行为，非确定性。 */
    ENGINEERING_BOUNDED_NONDETERMINISTIC
}
