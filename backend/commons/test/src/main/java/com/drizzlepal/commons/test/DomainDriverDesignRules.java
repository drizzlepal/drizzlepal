package com.drizzlepal.commons.test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.platform.commons.util.StringUtils;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaPackage;
import com.tngtech.archunit.core.domain.JavaType;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

import lombok.extern.slf4j.Slf4j;

/**
 * 领域驱动设计（DDD）架构规则：包结构 + 依赖方向 + 跨领域边界，集中在这一个类里。
 *
 * <p>
 * 包路径形如 {@code com.drizzlepal.domains.<领域>[.<子领域>...].<层>[.<子包>...]}，
 * 从第一个层名开始的部分称为“相对路径”，如 domain.model.aggregate。
 *
 * <pre>
 * 依赖方向（只允许向内依赖）：
 * bootstrap ──► infrastructure ──► application ──► domain
 *                                       │
 *                             api ◄─────┘
 * </pre>
 *
 * <h2>一、包结构规则（代码放在哪里）</h2>
 * <p>
 * 匹配规则（满足任一即合法）：
 * <ol>
 * <li>相对路径等于某个登记的包</li>
 * <li>相对路径位于某个登记的包之下：更深的子包不再限制</li>
 * <li>相对路径是某个登记的包的上级包：允许类直接放在中间包或层根包</li>
 * </ol>
 * 设计取舍（有意为之）：白名单只控制到<b>登记的深度</b>，想把某一级管到底，就把它登记到那一级。 层与领域的解析：domains
 * 之后、<b>第一个</b>层名之前是领域路径（至少一段），该层名即所属层， 所以 infrastructure.api 属于 infrastructure
 * 层而不是 api 层；领域名不得与层名相同， 否则判为违规（失败关闭，不会静默放行）。
 *
 * <h2>二、依赖方向规则（代码如何依赖）</h2>
 * <ul>
 * <li>domain 不依赖 api / application / infrastructure / bootstrap，也不依赖
 * {@link #FORBIDDEN_DOMAIN_PACKAGES}
 * 中的技术包（Spring、MyBatis、Hibernate、JPA、Jackson）</li>
 * <li>api 不依赖 domain / application / infrastructure / bootstrap（不暴露领域对象）</li>
 * <li>application 不依赖 infrastructure / bootstrap</li>
 * <li>infrastructure 不依赖 bootstrap；没有任何层依赖 bootstrap</li>
 * <li>领域之间只能通过对方的 api 依赖（共享内核 {@link #SHARED_KERNEL} 的 domain 层除外）</li>
 * <li>共享内核不能依赖任何业务领域</li>
 * <li>domains 之外的代码（网关、入口模块等）只能依赖领域的 api，装配模块见
 * {@link #ASSEMBLY_PACKAGE_PREFIXES}</li>
 * <li>domain.repository / domain.port / application.port 的实现类必须在
 * infrastructure</li>
 * </ul>
 *
 * <h2>三、不由程序强制的内容（人工评审）</h2>
 * <p>
 * 类命名、聚合根的公开 setter、聚合不变量、Repository 与 Port 的语义归属、PO 是否外泄。 各包规范里的 contains /
 * forbidden / naming 是说明文字，不会逐项校验。
 *
 * <p>
 * 注意：层判断必须用 {@link #locate}，不能用 {@code ..api..} 这类包通配， 否则 infrastructure.api
 * 会被误当成 api 层。
 *
 * <p>
 * 失败关闭由整套规则共同保证，而不是靠解析器单独保证：依赖规则遇到 {@link #locate} 返回 null 的类会跳过， 但 domains
 * 下所有无法解析的类都会被 {@code domain_package_structure} 报为违规。 因此这两类规则必须一起运行，不能只挑其中一部分。
 *
 * <p>
 * 规则只检查当前模块导入的类。要覆盖网关、入口模块等 domains 之外的代码， 这些模块也要运行这套架构测试。
 */
@Slf4j
public class DomainDriverDesignRules {

    // ==================== 一、包结构规则 ====================

    @ArchTest
    static final ArchRule domain_package_structure = classes().that().resideInAPackage("com.drizzlepal.domains..")
            .should(packageStructure()).allowEmptyShould(true);

    /** 包结构条件：类所在的包必须符合分层包约定；同一个包只报一次。 */
    static ArchCondition<JavaClass> packageStructure() {
        return new ArchCondition<>("领域模块的包结构符合分层规范") {

            private final Set<String> reported = new HashSet<>();

            @Override
            public void check(JavaClass clazz, ConditionEvents events) {
                String pkg = clazz.getPackageName();
                PackageCheck result = checkPackage(pkg);
                if (result.passed()) {
                    log.debug("包结构通过 >> {} ({})", pkg, result.message());
                } else if (reported.add(pkg)) {
                    events.add(
                            SimpleConditionEvent.violated(clazz, "包结构不通过：" + result.message() + "\n    包名 >> " + pkg));
                }
            }
        };
    }

    static final String DOMAINS_PREFIX = "com.drizzlepal.domains.";

    static final Set<String> LAYERS = new LinkedHashSet<>(
            List.of("domain", "application", "infrastructure", "api", "bootstrap"));

    /** 校验结果：通过时 message 为命中的规则，未通过时为违反的规范原因。 */
    record PackageCheck(boolean passed, String message) {
        static PackageCheck pass(String message) {
            return new PackageCheck(true, message);
        }

        static PackageCheck fail(String message) {
            return new PackageCheck(false, message);
        }
    }

    /**
     * 单个包的规范。
     *
     * @param path      相对路径，如 domain.service
     * @param purpose   这个包的作用
     * @param contains  应该放什么
     * @param forbidden 禁止出现什么（依赖、写法、内容）
     * @param naming    类命名约定
     *
     *                  注意：contains / forbidden / naming 是给开发者看的规范说明，本类不会逐项校验。
     *                  其中依赖方向类的禁止项由 本类的依赖方向规则自动检查，类命名、公开 setter、 PO
     *                  外泄等其余条目目前属于人工评审项。
     */
    record PackageRule(String path, String purpose, String contains, String forbidden, String naming) {}

    // ==================== 层规范：职责与依赖方向 ====================

    static final Map<String, String> LAYER_RULES = Map.of("domain",
            "领域内核，业务规则的唯一归属。不依赖 api/application/infrastructure/bootstrap 和其他领域的内部实现，"
                    + "不依赖 FORBIDDEN_DOMAIN_PACKAGES 中的技术包（Spring、MyBatis、JPA、Jackson 等）；需要外部能力时只定义接口（port/repository），由外层实现；其余第三方库暂不做自动限制，由评审把关",
            "application",
            "用例编排，不写业务规则。依赖 domain 和 api，不依赖 infrastructure；" + "实现 api.service，对外入参出参使用 api.command / api.result",
            "infrastructure", "技术实现层。依赖 application、domain、api；实现各类接口；" + "调用其他领域时只能依赖对方的 api（防腐层）", "api",
            "对外契约，其他领域和外部系统唯一可依赖的包。不依赖 domain/application/infrastructure/bootstrap，不暴露领域对象", "bootstrap",
            "启动与装配。可依赖全部层，但不承载业务逻辑，也不被任何层依赖");

    // ==================== 各包规范 ====================

    static final Map<String, PackageRule> RULES = buildRules();

    private static Map<String, PackageRule> buildRules() {
        Map<String, PackageRule> m = new LinkedHashMap<>();

        // ---------- domain ----------
        add(m, "domain.model.aggregate", "聚合根及聚合内部实体，维护聚合的不变式和状态迁移",
                "继承 AbstractAggregate 的聚合根；只能通过聚合根访问的内部实体；业务行为方法（publish、disable 等）",
                "依赖 Spring/MyBatis/Jackson 注解；依赖 api/application/infrastructure；"
                        + "公开 setStatus 之类绕过业务规则的 setter；持久化注解",
                "名词，不带 Entity/DO/PO/Aggregate 后缀，如 WorkflowDefinition");
        // add(m, "domain.model.entity", "有唯一标识、不属于任何聚合内部的独立实体", "有 id、有生命周期、状态可变的领域对象",
        //         "把聚合内部实体放这里（应放 model.aggregate）；依赖外层；持久化注解", "名词，如 WorkflowNode");
        add(m, "domain.model.valueobject", "值对象：不可变、无标识、按值相等；也包括只读的计算结果快照",
                "XxxId、Money 这类标识和度量；XxxSpec、ValidationResult、DetectedLoop 这类结果快照；优先用 record",
                "可变字段和 setter；带唯一标识；依赖外层；业务流程逻辑", "XxxId、XxxSpec、XxxResult 等名词");
        add(m, "domain.model.enums", "领域枚举：状态、类型、判定结论", "XxxStatus、XxxType、Verdict 这类取值有限的概念", "放入依赖外层的逻辑；用枚举承载大段业务流程",
                "XxxStatus、XxxType、XxxKind");
        // add(m, "domain.model.event", "领域事件定义：聚合内部发生的、已成事实的事情", "不可变事件对象，只含事实数据和发生时间",
        //         "持有聚合根引用；包含行为方法；使用现在时命名；直接给其他领域依赖（对外请用 api.event）", "过去式，如 WorkflowPublishedEvent");
        add(m, "domain.exception", "领域异常：表达业务规则被违反", "继承 DomainException 的业务异常，如 WorkflowGraphException",
                "携带 HTTP 状态码或框架异常；依赖外层", "XxxException");
        add(m, "domain.port", "领域端口：领域逻辑需要的外部能力的抽象", "接口，参数和返回值使用领域对象，由 infrastructure.port 实现",
                "放实现类；使用 PO/DTO/框架类型作为参数返回值；Spring 注解", "XxxPort，实现 DomainPort 标记接口");
        add(m, "domain.repository", "仓储接口：聚合根的存取抽象，一个聚合根对应一个仓储", "按聚合语言定义的接口方法，如 findById、save、nextId",
                "放实现类；返回 PO；暴露 SQL、分页框架类型；为非聚合根建仓储", "XxxRepository");
        // add(m, "domain.service", "领域服务：跨聚合或不属于单个聚合的无状态业务规则", "图静态分析、跨聚合的校验与计算，继承 AbstractDomainService 的无状态类",
        //         "持有可变状态；管理事务；直接访问数据库（应通过 repository 接口）；" + "写成 XxxUtils 静态工具类；能放进聚合根的逻辑",
        //         "XxxDomainService，或业务名词+Validator/Calculator");

        // ---------- application ----------
        add(m, "application.service", "应用服务：用例入口，实现 api.service", "一个用例一个方法：取聚合 → 调领域方法 → 保存 → 发事件，并管理事务",
                "写业务规则和状态判断（应下沉到聚合根或领域服务）；依赖 infrastructure；" + "把领域对象直接返回给调用方",
                "XxxApplicationService 或 XxxApiServiceImpl");
        add(m, "application.assembler", "转换器：api 对象与领域对象互转", "api.command → 领域对象、领域对象 → api.result 的转换；MapStruct 接口",
                "业务逻辑；访问仓储；依赖 infrastructure", "XxxAssembler");
        // add(m, "application.query", "查询侧：只读查询处理器和读模型", "查询处理器、查询用的内部读模型，不经过聚合",
        //         "修改状态；调用聚合根的行为方法；依赖 infrastructure 的实现类", "XxxQueryHandler、XxxQueryService");
        // add(m, "application.event", "事件处理器：监听领域事件，触发后续用例或转换为集成事件", "@EventListener 之类的监听器；领域事件 → api.event 的转换与发布",
        //         "定义事件本身（领域事件放 domain.model.event，集成事件放 api.event）；承载大段业务逻辑", "XxxEventHandler、XxxEventListener");
        add(m, "application.command", "仅应用层内部使用的命令", "不对外暴露的内部命令（通常用不到）", "被 api 或其他领域引用；对外命令请放 api.command",
                "XxxCommand");
        // add(m, "application.dto", "应用层内部流转的数据对象", "应用服务之间传递的中间数据", "被 api 或其他领域引用；返回给外部调用方（应使用 api.result）", "XxxDto");
        add(m, "application.port", "应用端口：用例流程需要的外部能力的抽象", "当前用户/租户上下文、通知、分布式锁等接口，由 infrastructure.port 实现",
                "放实现类；放领域逻辑需要的能力（应放 domain.port）", "XxxPort，实现 ApplicationPort 标记接口");
        // add(m, "application.scheduler", "定时任务入口", "只负责触发用例的调度类", "写业务逻辑；直接操作仓储", "XxxScheduler、XxxJob");
        add(m, "application.exception", "应用层异常：表示用例执行过程中的应用级异常", "用例执行失败、应用流程校验失败、应用层参数或状态不满足要求等异常",
                "领域业务规则异常（应放 domain.exception）；基础设施技术异常（应放 infrastructure.exception）",
                "XxxApplicationException、XxxUseCaseException");

        // ---------- infrastructure ----------
        // add(m, "infrastructure.exception", "基础设施层异常：表示技术实现或外部交互过程中的异常", "数据库访问、远程调用、消息收发、外部系统适配等技术异常及其封装",
        //         "领域业务规则异常；应用用例异常", "XxxInfrastructureException、XxxPersistenceException");
        // add(m, "infrastructure.api", "入口适配：对外暴露 api.service 的协议实现",
        //         "Dubbo Provider、Controller、Facade，只做协议适配并委托 application", "业务规则；直接访问 Mapper 或仓储",
        //         "XxxApiServiceFacade、XxxController");
        // add(m, "infrastructure.persistence", "持久化：仓储实现与数据访问", "XxxRepositoryImpl、Mapper、持久化对象（PO）及其与聚合的转换",
        //         "把 PO 暴露给上层；业务规则", "XxxRepositoryImpl、XxxMapper、XxxPO");
        // add(m, "infrastructure.port", "端口实现：实现 domain.port 与 application.port", "各端口接口的具体实现",
        //         "放新的接口定义（接口属于 domain 或 application）；业务规则", "XxxPortImpl、XxxAdapter");
        // add(m, "infrastructure.acl", "防腐层：调用其他领域或外部系统，并把外部模型转换成本领域模型", "对其他领域 api 的调用、外部系统客户端、模型转换",
        //         "依赖其他领域的 domain/application/infrastructure（只能依赖对方 api）；" + "把外部模型泄露到本领域 domain",
        //         "XxxClient、XxxGateway");
        // add(m, "infrastructure.messaging", "消息收发", "事件发布器、MQ 生产者与消费者", "业务规则；消费后直接改数据（应委托 application）",
        //         "XxxPublisher、XxxConsumer");
        // add(m, "infrastructure.config", "技术配置", "Bean 装配、序列化、缓存、数据源等配置", "业务逻辑", "XxxConfig、XxxProperties");

        // ---------- api ----------
        add(m, "api.command", "对外请求：调用方传入的命令和查询参数，与 result 成对出现", "不可变请求对象（优先 record），可带校验注解", "引用领域对象；业务逻辑；依赖 domain",
                "XxxCommand、XxxQuery");
        add(m, "api.result", "对外响应：返回给调用方的结果", "不可变结果对象，只含调用方需要的字段", "暴露领域对象（聚合根、值对象）；依赖 domain", "XxxResult");
        // add(m, "api.event", "集成事件：跨领域或对外发布的稳定事件契约", "只含订阅方需要的字段，保持向后兼容", "引用领域事件或领域对象；随领域内部结构频繁变动",
        //         "XxxIntegrationEvent");

        // ---------- bootstrap ----------
        // add(m, "bootstrap.config", "装配配置：组件扫描、Bean 组装、环境配置", "Spring Boot 配置类；启动类直接放 bootstrap 根包", "业务逻辑；被其他层依赖",
        //         "XxxConfig");

        return m;
    }

    private static void add(Map<String, PackageRule> m, String path, String purpose, String contains, String forbidden,
            String naming) {
        m.put(path, new PackageRule(path, purpose, contains, forbidden, naming));
    }

    /** 常见放错位置的包的整改建议，key 为 “层.违规的包段”，仅在对应层给出，建议仅供参考。 */
    private static final Map<String, String> HINTS = Map.ofEntries(
            Map.entry("domain.query", "读侧查询处理器放 application.query；领域内用到的查询条件值对象放 domain.model.valueobject"),
            Map.entry("domain.validator", "领域不变量校验放聚合根或 domain.service；校验结果对象放 domain.model.valueobject"),
            Map.entry("domain.structure", "先确认它是不是领域模型：聚合/实体/值对象/枚举分别放 domain.model 的对应子包"),
            Map.entry("domain.dto", "DTO 不属于领域；对外用 api.command / api.result，应用内部流转用 application.dto"),
            Map.entry("domain.vo", "值对象放 domain.model.valueobject；对外视图对象用 api.result"),
            Map.entry("domain.entity", "聚合内部实体放 domain.model.aggregate，独立实体放 domain.model.entity"),
            Map.entry("application.validator", "用例前置校验可放在 application.service 内；协议参数校验放 infrastructure.api"),
            Map.entry("application.result", "对外返回值用 api.result；应用内部流转用 application.dto"),
            Map.entry("api.dto", "对外请求用 api.command，响应用 api.result"),
            Map.entry("infrastructure.repository", "仓储接口在 domain.repository，实现放 infrastructure.persistence"),
            Map.entry("infrastructure.mapper", "Mapper 放 infrastructure.persistence"));

    /** 与层无关的通用建议，key 为违规的包段。 */
    private static final Map<String, String> GENERIC_HINTS = Map.of("util",
            "避免职责不清的包名：纯技术工具放 commons/utils，业务逻辑放聚合根或 domain.service", "utils",
            "避免职责不清的包名：纯技术工具放 commons/utils，业务逻辑放聚合根或 domain.service", "helper", "避免职责不清的包名：业务逻辑放聚合根或 domain.service",
            "manager", "避免职责不清的包名：用例编排放 application.service，业务逻辑放 domain.service", "common",
            "避免职责不清的包名：需要跨领域共享时建独立的共享领域，经 api 暴露");

    // ==================== 校验 ====================

    /**
     * 校验包名。
     *
     * @return 通过时 message 为命中的规则；未通过时 message 为违反的规范原因（含该级支持的包及其详细规范）
     */
    static PackageCheck checkPackage(String pkg) {
        if (!pkg.startsWith(DOMAINS_PREFIX)) {
            return PackageCheck.fail("不在 " + DOMAINS_PREFIX + " 下");
        }
        String[] seg = pkg.substring(DOMAINS_PREFIX.length()).split("\\.");

        // 跳过“领域名[.子领域名...]”，找到第一个层包
        int i = 0;
        while (i < seg.length && !LAYERS.contains(seg[i])) {
            i++;
        }
        if (i == 0) {
            return PackageCheck.fail("缺少领域名，层包前必须至少有一段领域名；层包只能是 " + LAYERS);
        }
        if (i == seg.length) {
            return PackageCheck.fail("包路径中没有层包，必须包含 " + LAYERS + " 之一");
        }

        String domainPath = String.join(".", Arrays.copyOfRange(seg, 0, i));
        String path = String.join(".", Arrays.copyOfRange(seg, i, seg.length));

        for (String allowed : RULES.keySet()) {
            if (path.equals(allowed)) {
                return PackageCheck.pass("领域 " + domainPath + "，精确命中 " + allowed);
            }
            if (path.startsWith(allowed + ".")) {
                return PackageCheck.pass("领域 " + domainPath + "，位于 " + allowed + " 之下");
            }
            if (allowed.startsWith(path + ".")) {
                return PackageCheck.pass("领域 " + domainPath + "，" + path + " 是 " + allowed + " 的上级包");
            }
        }
        return PackageCheck.fail(explain(domainPath, seg[i], path));
    }

    /** 生成违规说明：违反在哪一级、该层规范、该级下每个支持的包的详细规范。 */
    private static String explain(String domainPath, String layer, String path) {
        String[] p = path.split("\\.");

        // 逐级向下走，找到第一个白名单容纳不了的那一段
        String parent = p[0];
        String bad = null;
        for (int j = 1; j < p.length; j++) {
            String candidate = parent + "." + p[j];
            if (existsInWhitelist(candidate)) {
                parent = candidate;
            } else {
                bad = p[j];
                break;
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append("领域 ").append(domainPath).append(" 的包 ").append(path).append(" 不符合规范");
        if (bad != null) {
            sb.append("：[").append(parent).append("] 下不允许出现子包 [").append(bad).append("]");
        }
        if (bad != null) {
            String hint = HINTS.getOrDefault(layer + "." + bad, GENERIC_HINTS.get(bad));
            if (hint != null) {
                sb.append("\n【整改建议（仅供参考）】").append(hint);
            }
        }
        sb.append("\n【").append(layer).append(" 层规范】").append(LAYER_RULES.get(layer));
        sb.append("\n【").append(parent).append(" 下支持的包及规范】");
        for (PackageRule r : RULES.values()) {
            if (r.path().startsWith(parent + ".")) {
                sb.append("\n  ▸ ").append(r.path());
                sb.append("\n      作用：").append(r.purpose());
                sb.append("\n      放什么：").append(r.contains());
                sb.append("\n      禁止：").append(r.forbidden());
                sb.append("\n      命名：").append(r.naming());
            }
        }
        sb.append("\n【说明】上面“禁止”中的依赖方向类条目由 本类的依赖方向规则自动检查；" + "类命名、公开 setter、PO 外泄等其余条目为人工评审项，不由程序强制。");
        return sb.toString();
    }

    private static boolean existsInWhitelist(String candidate) {
        return RULES.keySet().stream().anyMatch(k -> k.equals(candidate) || k.startsWith(candidate + "."));
    }

    /**
     * 包所在的位置。
     *
     * @param domain 领域路径，如 content 或 workflow.engine
     * @param layer  所属层
     * @param path   从层名开始的相对路径，如 domain.model.aggregate
     */
    record Location(String domain, String layer, String path) {}

    /**
     * 解析包所在的领域、层和相对路径。domains 之后、第一个层名之前是领域路径（至少一段）。 不在 domains 下或无法解析时返回 null。
     */
    static Location locate(String pkg) {
        if (!pkg.startsWith(DOMAINS_PREFIX)) {
            return null;
        }
        String[] seg = pkg.substring(DOMAINS_PREFIX.length()).split("\\.");
        for (int i = 0; i < seg.length; i++) {
            if (LAYERS.contains(seg[i])) {
                if (i == 0) {
                    return null;
                }
                return new Location(String.join(".", Arrays.copyOfRange(seg, 0, i)), seg[i],
                        String.join(".", Arrays.copyOfRange(seg, i, seg.length)));
            }
        }
        return null;
    }

    // ==================== 二、依赖方向规则 ====================

    /** 共享内核领域：其他领域允许依赖它的 domain 层（基类、通用异常等）和 api 层。按项目实际调整。 */
    static final Set<String> SHARED_KERNEL = Set.of("common", "medgo.shared");

    /**
     * 判断目标领域是否为来源领域可用的共享内核。<code>common</code>
     * 是全局共享内核；<code>medgo.shared</code> 这类 组内共享内核只允许同一顶级领域组（如
     * <code>medgo.*</code>）使用，避免 medgo 被其他业务域依赖。
     */
    static boolean isSharedKernel(String fromDomain, String toDomain) {
        if (!SHARED_KERNEL.contains(toDomain)) {
            return false;
        }
        if (toDomain.indexOf('.') < 0) {
            return true;
        }
        String toGroup = toDomain.substring(0, toDomain.indexOf('.'));
        String fromGroup = fromDomain.indexOf('.') < 0 ? fromDomain : fromDomain.substring(0, fromDomain.indexOf('.'));
        return fromGroup.equals(toGroup);
    }

    // ==================== 谓词 ====================

    static DescribedPredicate<JavaClass> inLayer(String... layers) {
        Set<String> set = Set.of(layers);
        return DescribedPredicate.describe("位于 " + set + " 层", c -> {
            Location loc = locate(c.getPackageName());
            return loc != null && set.contains(loc.layer());
        });
    }

    static DescribedPredicate<JavaClass> inRelativePath(String... paths) {
        return DescribedPredicate.describe("位于包 " + Set.of(paths), c -> {
            Location loc = locate(c.getPackageName());
            if (loc == null) {
                return false;
            }
            for (String p : paths) {
                if (loc.path().equals(p) || loc.path().startsWith(p + ".")) {
                    return true;
                }
            }
            return false;
        });
    }

    // ==================== 层间依赖 ====================

    @ArchTest
    static final ArchRule domain_must_not_depend_on_outer_layers = noClasses().that(inLayer("domain")).should()
            .dependOnClassesThat(inLayer("api", "application", "infrastructure", "bootstrap"))
            .because("domain 是最内层，只能依赖 commons 与本层").allowEmptyShould(true);

    /**
     * 领域层禁止依赖的技术包。与各包规范“禁止”里的描述保持一致，改动时两处同步。 若项目确实允许领域对象带 Jackson 注解，把
     * com.fasterxml.jackson.. 从这里移除，并改掉对应的规范文字。
     */
    static final List<String> FORBIDDEN_DOMAIN_PACKAGES = List.of("org.apache.ibatis..", "com.baomidou..",
            "org.hibernate..", "jakarta.persistence..", "javax.persistence..");

    @ArchTest
    static final ArchRule domain_must_not_use_forbidden_technology = noClasses().that(inLayer("domain")).should()
            .dependOnClassesThat().resideInAnyPackage(FORBIDDEN_DOMAIN_PACKAGES.toArray(String[]::new))
            .because("领域模型不依赖技术框架，需要外部能力时定义 port/repository 接口").allowEmptyShould(true);

    @ArchTest
    static final ArchRule api_must_not_depend_on_inner_layers = noClasses().that(inLayer("api")).should()
            .dependOnClassesThat(inLayer("domain", "application", "infrastructure", "bootstrap"))
            .because("api 是对外契约，不能暴露领域对象或实现细节").allowEmptyShould(true);

    @ArchTest
    static final ArchRule application_must_not_depend_on_infrastructure = noClasses().that(inLayer("application"))
            .should().dependOnClassesThat(inLayer("infrastructure", "bootstrap"))
            .because("application 只依赖接口，实现由 infrastructure 提供").allowEmptyShould(true);

    @ArchTest
    static final ArchRule infrastructure_must_not_depend_on_bootstrap = noClasses().that(inLayer("infrastructure"))
            .should().dependOnClassesThat(inLayer("bootstrap")).because("bootstrap 只负责装配，不被任何层依赖")
            .allowEmptyShould(true);

    // ==================== 跨领域边界 ====================

    @ArchTest
    static final ArchRule cross_domain_only_through_api = classes().should(onlyDependOnOtherDomainsThroughApi())
            .because("领域之间以公开契约为边界").allowEmptyShould(true);

    static ArchCondition<JavaClass> onlyDependOnOtherDomainsThroughApi() {
        return new ArchCondition<>("只通过其他领域的 api 依赖它们（全局共享内核 " + SHARED_KERNEL + " 除外，组内共享内核仅限同组使用）") {
            @Override
            public void check(JavaClass origin, ConditionEvents events) {
                Location from = locate(origin.getPackageName());
                if (from == null) {
                    return;
                }
                for (Dependency dep : origin.getDirectDependenciesFromSelf()) {
                    Location to = locate(dep.getTargetClass().getPackageName());
                    if (to == null || to.domain().equals(from.domain())) {
                        continue;
                    }
                    boolean viaApi = to.layer().equals("api");
                    boolean sharedKernel = isSharedKernel(from.domain(), to.domain());
                    if (!viaApi && !sharedKernel) {
                        events.add(SimpleConditionEvent.violated(origin, "领域 " + from.domain() + " 依赖了领域 " + to.domain()
                                + " 的 " + to.layer() + " 层，只能依赖对方的 api >> " + dep.getDescription()));
                    }
                }
            }
        };
    }

    /**
     * 装配/入口模块的包前缀（如入口应用、网关）：这些包允许依赖领域的内部层做装配。 默认为空，表示 domains 之外的所有代码都只能依赖领域的
     * api。按项目实际填写。 注意：命中的包会<b>完全跳过</b>这条规则（包括它们对其他领域的依赖），所以只填真正负责装配的包，
     * 前缀要写精确，不要填整个入口模块的根包。
     */
    static final Set<String> ASSEMBLY_PACKAGE_PREFIXES = Set.of();

    /**
     * 按包边界匹配：包名等于前缀，或以“前缀.”开头。com.drizzlepal.app 不会匹配
     * com.drizzlepal.application。
     */
    static boolean matchesPackagePrefix(String pkg, String prefix) {
        return pkg.equals(prefix) || pkg.startsWith(prefix + ".");
    }

    static boolean isAssemblyPackage(String pkg) {
        return ASSEMBLY_PACKAGE_PREFIXES.stream().anyMatch(prefix -> matchesPackagePrefix(pkg, prefix));
    }

    @ArchTest
    static final ArchRule external_code_only_depends_on_domain_api = classes().should(externalCodeOnlyUsesDomainApi())
            .because("domains 之外的代码只能通过领域的 api 使用领域").allowEmptyShould(true);

    static ArchCondition<JavaClass> externalCodeOnlyUsesDomainApi() {
        return new ArchCondition<>("domains 之外的代码只依赖领域的 api") {
            @Override
            public void check(JavaClass origin, ConditionEvents events) {
                String pkg = origin.getPackageName();
                if (locate(pkg) != null || isAssemblyPackage(pkg)) {
                    return; // domains 内的类由其他规则负责；装配模块按配置放行
                }
                for (Dependency dep : origin.getDirectDependenciesFromSelf()) {
                    Location to = locate(dep.getTargetClass().getPackageName());
                    if (to != null && !to.layer().equals("api")) {
                        events.add(SimpleConditionEvent.violated(origin, "domains 之外的代码依赖了领域 " + to.domain() + " 的 "
                                + to.layer() + " 层，只能依赖 api >> " + dep.getDescription()));
                    }
                }
            }
        };
    }

    @ArchTest
    static final ArchRule shared_kernel_must_not_depend_on_business_domains = classes()
            .should(sharedKernelStaysIndependent()).because("共享内核只放稳定的通用抽象，不能反向依赖业务领域").allowEmptyShould(true);

    static ArchCondition<JavaClass> sharedKernelStaysIndependent() {
        return new ArchCondition<>("共享内核 " + SHARED_KERNEL + " 不依赖其他领域") {
            @Override
            public void check(JavaClass origin, ConditionEvents events) {
                Location from = locate(origin.getPackageName());
                if (from == null || !SHARED_KERNEL.contains(from.domain())) {
                    return;
                }
                for (Dependency dep : origin.getDirectDependenciesFromSelf()) {
                    Location to = locate(dep.getTargetClass().getPackageName());
                    if (to != null && !SHARED_KERNEL.contains(to.domain())) {
                        events.add(SimpleConditionEvent.violated(origin,
                                "共享内核 " + from.domain() + " 依赖了业务领域 " + to.domain() + " >> " + dep.getDescription()));
                    }
                }
            }
        };
    }

    // ==================== 接口与实现的归属 ====================

    @ArchTest
    static final ArchRule ports_and_repositories_implemented_in_infrastructure = classes().that().areNotInterfaces()
            .and().implement(inRelativePath("domain.repository", "domain.port", "application.port"))
            .should(ArchCondition.from(inLayer("infrastructure"))).because("接口在内层，实现在 infrastructure（依赖反转）")
            .allowEmptyShould(true);

    // ==================== 叶子包规则 ====================

    /** 允许直接放类的非叶子包（相对路径，对所有领域生效）。bootstrap 根包放启动类。 */
    static final Set<String> NON_LEAF_PATHS_ALLOWING_CLASSES = Set.of("bootstrap");

    @ArchTest
    static final ArchRule only_leaf_packages_may_contain_classes = classes().that()
            .resideInAPackage("com.drizzlepal.domains..").should(beInLeafPackage()).because("有子包的包只用来组织目录，类只能放在叶子包里")
            .allowEmptyShould(true);

    private static boolean isBaseAbstract(JavaClass clazz) {
        String packageName = clazz.getPackageName();
        if (StringUtils.isNotBlank(packageName)) {
            if (packageName.endsWith(".api")) {
                if ("com.drizzlepal.domains.common.api.Api".equals(clazz.getFullName())) {
                    return true;
                }
            }
            if (packageName.endsWith(".controller")) {
                if ("com.drizzlepal.domains.common.infrastructure.controller.AbstractInfrastructureController"
                        .equals(clazz.getFullName())) {
                    return true;
                }
                if ("com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController"
                        .equals(clazz.getFullName())) {
                    return true;
                }
                if (clazz.getAllRawInterfaces().stream().map(JavaType::getName).anyMatch(name -> {
                    return "com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController"
                            .equals(name)
                            || "com.drizzlepal.domains.common.infrastructure.controller.AbstractInfrastructureController"
                                    .equals(name);
                })) {
                    return true;
                }
                if (clazz.getAllRawSuperclasses().stream().map(JavaType::getName).anyMatch(name -> {
                    return "com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController"
                            .equals(name)
                            || "com.drizzlepal.domains.common.infrastructure.controller.AbstractInfrastructureController"
                                    .equals(name);
                })) {
                    return true;
                }
            }
        }
        return false;
    }

    static ArchCondition<JavaClass> beInLeafPackage() {
        return new ArchCondition<>("位于叶子包（没有子包的包）") {
            @Override
            public void check(JavaClass clazz, ConditionEvents events) {
                if ("package-info".equals(clazz.getSimpleName())) {
                    return;
                }
                Location loc = locate(clazz.getPackageName());
                if (loc == null || NON_LEAF_PATHS_ALLOWING_CLASSES.contains(loc.path())) {
                    return; // 无法解析的包由 domain_package_structure 报告
                }
                JavaPackage pkg = clazz.getPackage();
                if (!pkg.getSubpackages().isEmpty()) {
                    if (isBaseAbstract(clazz)) {
                        return;
                    }
                    log.error("0====================================================:" + clazz.getFullName());
                    clazz.getSuperclass().ifPresent(i -> {
                        log.error("1====================================================:" + i.getName());
                    });
                    clazz.getInterfaces().stream().map(JavaType::getName).forEach(i -> {
                        log.error("2====================================================:" + i);
                    });
                    clazz.getAllRawSuperclasses().stream().map(JavaClass::getFullName).forEach(i -> {
                        log.error("3====================================================:" + i);
                    });
                    clazz.getAllRawInterfaces().stream().map(JavaType::getName).forEach(i -> {
                        log.error("4====================================================:" + i);
                    });
                    List<String> subs = pkg.getSubpackages().stream().map(JavaPackage::getRelativeName).sorted()
                            .toList();
                    events.add(SimpleConditionEvent.violated(clazz, "类 " + clazz.getSimpleName() + " 放在了非叶子包 "
                            + clazz.getPackageName() + " 里（它还有子包 " + subs + "），请把类移到合适的叶子包"));
                }
            }
        };
    }
}