package com.drizzlepal.domains.workflow.domain.model.valueobject;

import java.util.List;

import com.drizzlepal.domains.workflow.domain.model.enums.Verdict;

/**
 * 工作流图校验结果。
 */
public record ValidationResult(boolean valid, List<String> errors, List<DetectedLoop> detectedLoops,
        List<String> standaloneIslands, Verdict verdict, long worstCaseWallClockSeconds) {

    public static ValidationResult invalid(List<String> errors) {
        return new ValidationResult(false, errors, List.of(), List.of(), Verdict.ENGINEERING_BOUNDED_NONDETERMINISTIC,
                0);
    }

    public static ValidationResult valid(List<DetectedLoop> loops, List<String> standaloneIslands, Verdict verdict,
            long worstCaseWallClock) {
        return new ValidationResult(true, List.of(), loops, standaloneIslands, verdict, worstCaseWallClock);
    }
}
