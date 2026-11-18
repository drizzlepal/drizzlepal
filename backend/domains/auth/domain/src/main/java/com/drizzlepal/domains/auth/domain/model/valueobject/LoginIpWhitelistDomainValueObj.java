package com.drizzlepal.domains.auth.domain.model.valueobject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

/**
 * 登录 IP 白名单值对象。
 *
 * <p>
 * 支持三种写法，用逗号（中英文均可）、分号或空白分隔：
 * </p>
 * <ul>
 * <li>精确 IP：{@code 192.168.1.10}、{@code 2001:db8::5}</li>
 * <li>CIDR 网段：{@code 10.0.0.0/8}、{@code 2001:db8::/32}</li>
 * <li>IPv4 区间：{@code 192.168.1.10-192.168.1.50}（闭区间，按数值比较）</li>
 * </ul>
 *
 * <p>
 * 空白名单表示「不限制」，与历史行为保持一致；一旦配置了任何合法条目，
 * 取不到或解析不出客户端 IP 的请求一律拒绝（fail-closed），
 * 避免「IP 头被摘掉就绕过限制」。
 * </p>
 */
public class LoginIpWhitelistDomainValueObj implements DomainValueObject {

    /** 分隔符：中英文逗号、分号、空白。 */
    private static final Pattern SEPARATOR_PATTERN = Pattern.compile("[,;，；\\s]+");

    /** 已解析的规则列表（不可变）。 */
    private final List<LoginIpRangeDomainValueObj> ranges;

    /** 配置文本是否非空白：用于区分「没配白名单」与「配了但一条都解析不出来」。 */
    private final boolean configured;

    private LoginIpWhitelistDomainValueObj(List<LoginIpRangeDomainValueObj> ranges, boolean configured) {
        this.ranges = Collections.unmodifiableList(ranges);
        this.configured = configured;
    }

    /**
     * 解析白名单配置。
     *
     * @param spec 分隔符隔开的 IP / CIDR / 区间列表，可为 null 或空串
     * @return 白名单值对象；无法识别的条目会被忽略（不影响其他条目生效）
     */
    public static LoginIpWhitelistDomainValueObj parse(String spec) {
        List<LoginIpRangeDomainValueObj> ranges = new ArrayList<>();
        if (spec != null && !spec.isBlank()) {
            for (String token : SEPARATOR_PATTERN.split(spec.trim())) {
                LoginIpRangeDomainValueObj range = LoginIpRangeDomainValueObj.parse(token);
                if (range != null) {
                    ranges.add(range);
                }
            }
        }
        return new LoginIpWhitelistDomainValueObj(ranges, spec != null && !spec.isBlank());
    }

    /**
     * 是否没有任何有效条目。
     *
     * <p>
     * 注意与 {@link #allows(String)} 的区别：空白配置时 isEmpty() 为 true 且放行；
     * 非空白但全部条目非法时 isEmpty() 同样为 true，但 {@code allows} 会拒绝所有 IP。
     * </p>
     *
     * @return 没有任何有效条目时为 true
     */
    public boolean isEmpty() {
        return ranges.isEmpty();
    }

    /**
     * 判断客户端 IP 是否在白名单内。
     *
     * @param clientIp 客户端 IP（IPv4/IPv6 字面量，允许 IPv4-mapped IPv6 与带端口写法）
     * @return 白名单为空时恒为 true；否则命中任一条目为 true
     */
    public boolean allows(String clientIp) {
        if (ranges.isEmpty()) {
            // 完全没配白名单 → 不限制；配了内容却一条规则都不认识 → 拒绝（避免配置写错就静默放开）
            return !configured;
        }
        byte[] address = LoginIpRangeDomainValueObj.parseAddress(clientIp);
        if (address == null) {
            // fail-closed：拿不到客户端 IP 时不放行
            return false;
        }
        for (LoginIpRangeDomainValueObj range : ranges) {
            if (range.matches(address)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 已生效的条目数量（用于启动日志与测试断言）。
     *
     * @return 条目数
     */
    public int size() {
        return ranges.size();
    }

}
