package com.drizzlepal.domains.tag.infrastructure.controller.response;

/**
 * 标签使用次数重算结果：返回本次被修正的标签数量（计数本就正确的标签不计入）。
 */
public class TagUsageRecalcInfraResult {

    /**
     * 被修正的标签数量。
     */
    private int corrected;

    /**
     * 默认构造。
     */
    public TagUsageRecalcInfraResult() {
    }

    /**
     * 构造重算结果。
     *
     * @param corrected
     *        被修正的标签数量
     */
    public TagUsageRecalcInfraResult(int corrected) {
        this.corrected = corrected;
    }

    /**
     * 获取被修正的标签数量。
     *
     * @return 被修正的标签数量
     */
    public int getCorrected() {
        return corrected;
    }

    /**
     * 设置被修正的标签数量。
     *
     * @param corrected
     *        被修正的标签数量
     */
    public void setCorrected(int corrected) {
        this.corrected = corrected;
    }

}
