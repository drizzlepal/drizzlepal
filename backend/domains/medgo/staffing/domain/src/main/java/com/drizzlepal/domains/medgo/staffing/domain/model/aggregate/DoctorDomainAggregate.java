package com.drizzlepal.domains.medgo.staffing.domain.model.aggregate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;
import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitleDomainEnum;
import com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DoctorIdDomainValueObj;

/** 医生聚合。 */
public class DoctorDomainAggregate extends AbstractAuditableAggregate {

    /** 医生标识。 */
    private final DoctorIdDomainValueObj id;

    /** 科室标识。 */
    private final String deptId;

    /** 医生姓名。 */
    private String name;

    /** 医生职称。 */
    private DoctorTitleDomainEnum title;

    /** 擅长技能。 */
    private List<String> skills;

    /** 医生简介。 */
    private String intro;

    /** 头像地址。 */
    private String avatar;

    /** 医生评分。 */
    private BigDecimal rating;

    /** 浏览次数。 */
    private int browseCount;

    /** 是否接诊。 */
    private boolean accepting;

    /** 名医工作室标识。 */
    private String studioId;

    /**
     * 构造医生聚合。
     *
     * @param id
     *        医生标识
     * @param deptId
     *        科室标识
     * @param name
     *        医生姓名
     * @param title
     *        医生职称
     * @param skills
     *        擅长技能
     * @param intro
     *        医生简介
     * @param avatar
     *        头像地址
     * @param accepting
     *        是否接诊
     * @param studioId
     *        名医工作室标识
     */
    public DoctorDomainAggregate(DoctorIdDomainValueObj id, String deptId, String name, DoctorTitleDomainEnum title,
            List<String> skills, String intro, String avatar, boolean accepting, String studioId) {
        this.id = id;
        this.deptId = requireText(deptId, "所属科室不能为空");
        this.name = requireText(name, "医生姓名不能为空");
        this.title = title == null ? DoctorTitleDomainEnum.ATTENDING : title;
        this.skills = normalize(skills);
        this.intro = intro;
        this.avatar = avatar;
        this.rating = BigDecimal.ZERO;
        this.browseCount = 0;
        this.accepting = accepting;
        this.studioId = studioId;
    }

    public DoctorIdDomainValueObj getId() {
        return id;
    }

    public String getDeptId() {
        return deptId;
    }

    public String getName() {
        return name;
    }

    public DoctorTitleDomainEnum getTitle() {
        return title;
    }

    public List<String> getSkills() {
        return skills;
    }

    public String getIntro() {
        return intro;
    }

    public String getAvatar() {
        return avatar;
    }

    public BigDecimal getRating() {
        return rating;
    }

    public int getBrowseCount() {
        return browseCount;
    }

    public boolean isAccepting() {
        return accepting;
    }

    public String getStudioId() {
        return studioId;
    }

    /**
     * 更新医生资料。
     *
     * @param name
     *        医生姓名
     * @param title
     *        医生职称
     * @param skills
     *        擅长技能
     * @param intro
     *        医生简介
     * @param avatar
     *        头像地址
     * @param studioId
     *        名医工作室标识
     */
    public void updateProfile(String name, DoctorTitleDomainEnum title, List<String> skills, String intro,
            String avatar, String studioId) {
        this.name = requireText(name, "医生姓名不能为空");
        this.title = title == null ? DoctorTitleDomainEnum.ATTENDING : title;
        this.skills = normalize(skills);
        this.intro = intro;
        this.avatar = avatar;
        this.studioId = studioId;
    }

    /** 标记是否接诊。 */
    public void setAccepting(boolean accepting) {
        this.accepting = accepting;
    }

    /** 增加一次浏览计数。 */
    public void incBrowseCount() {
        this.browseCount = this.browseCount + 1;
    }

    /** 恢复浏览计数（持久化回读时使用）。 */
    public void restoreBrowseCount(int browseCount) {
        this.browseCount = Math.max(browseCount, 0);
    }

    /**
     * 更新评分（0 到 5 分）。
     *
     * @param rating
     *        评分
     */
    public void updateRating(BigDecimal rating) {
        if (rating == null || rating.compareTo(BigDecimal.ZERO) < 0 || rating.compareTo(new BigDecimal("5")) > 0) {
            throw new IllegalArgumentException("医生评分须在 0 到 5 之间");
        }
        this.rating = rating;
    }

    private List<String> normalize(List<String> skills) {
        if (skills == null) {
            return List.of();
        }
        return skills.stream().filter(Objects::nonNull).map(String::trim).filter(s -> !s.isBlank()).distinct().toList();
    }

    private String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }

}