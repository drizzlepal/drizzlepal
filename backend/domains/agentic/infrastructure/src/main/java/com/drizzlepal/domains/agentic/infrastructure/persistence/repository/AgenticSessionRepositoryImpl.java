package com.drizzlepal.domains.agentic.infrastructure.persistence.repository;

import com.drizzlepal.domains.agentic.domain.model.aggregate.SessionDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.aggregate.SessionStatusDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.agentic.domain.repository.SessionRepositoryDomainRepository;
import com.drizzlepal.domains.agentic.infrastructure.assembler.SessionAssembler;
import com.drizzlepal.domains.agentic.infrastructure.persistence.dataobject.SessionDO;
import com.drizzlepal.domains.agentic.infrastructure.persistence.mapper.AgenticSessionMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/** 会话仓储实现。 */
@Repository
public class AgenticSessionRepositoryImpl extends BaseMybatisPlusRepository<AgenticSessionMapper, SessionDO>
        implements SessionRepositoryDomainRepository {

    public AgenticSessionRepositoryImpl(AgenticSessionMapper mapper) {
        super(mapper);
    }

    @Override
    public SessionDomainAggregate save(SessionDomainAggregate session) {
        SessionDO sessionDO = SessionAssembler.toDO(session);
        if (sessionDO.getId() == null || sessionDO.getId().isEmpty()) {
            // 新建：生成 UUID
            sessionDO.setId(java.util.UUID.randomUUID().toString());
        }
        saveOrUpdate(sessionDO);
        return SessionAssembler.toDomain(sessionDO);
    }

    @Override
    public Optional<SessionDomainAggregate> findById(SessionIdDomainValueObj sessionId) {
        return Optional.ofNullable(mapper.selectById(sessionId.getValue().toString())).map(SessionAssembler::toDomain);
    }

    @Override
    public List<SessionDomainAggregate> findByUserId(String userId) {
        LambdaQueryWrapper<SessionDO> wrapper = new LambdaQueryWrapper<SessionDO>().eq(SessionDO::getUserId, userId)
                .eq(SessionDO::getDeleted, false).orderByDesc(SessionDO::getCreatedAt);
        return mapper.selectList(wrapper).stream().map(SessionAssembler::toDomain).collect(Collectors.toList());
    }

    @Override
    public List<SessionDomainAggregate> findActiveByUserId(String userId, int limit) {
        LambdaQueryWrapper<SessionDO> wrapper = new LambdaQueryWrapper<SessionDO>().eq(SessionDO::getUserId, userId)
                .eq(SessionDO::getDeleted, false).eq(SessionDO::getStatus, "ACTIVE")
                .orderByDesc(SessionDO::getCreatedAt).last("LIMIT " + limit);
        return mapper.selectList(wrapper).stream().map(SessionAssembler::toDomain).collect(Collectors.toList());
    }

    @Override
    public PageResult<SessionDomainAggregate> findPageByUserId(String userId, int page, int size, SessionStatusDomainAggregate status) {
        LambdaQueryWrapper<SessionDO> wrapper = new LambdaQueryWrapper<SessionDO>().eq(SessionDO::getUserId, userId)
                .eq(SessionDO::getDeleted, false).orderByDesc(SessionDO::getCreatedAt);

        if (status != null) {
            wrapper.eq(SessionDO::getStatus, status.name());
        }

        IPage<SessionDO> pageResult = mapper.selectPage(new Page<>(1, 1000), // 先查足够多再内存分页，实际项目可优化
                wrapper);

        List<SessionDomainAggregate> records = pageResult.getRecords().stream().map(SessionAssembler::toDomain)
                .collect(Collectors.toList());

        return new com.drizzlepal.domains.common.domain.repository.PageResult<>(records, pageResult.getTotal(), 1,
                (int) pageResult.getSize());
    }

    @Override
    public List<SessionDomainAggregate> findByProviderId(String providerId) {
        LambdaQueryWrapper<SessionDO> wrapper = new LambdaQueryWrapper<SessionDO>()
                .eq(SessionDO::getProviderId, providerId).eq(SessionDO::getDeleted, false)
                .orderByDesc(SessionDO::getCreatedAt);
        return mapper.selectList(wrapper).stream().map(SessionAssembler::toDomain).collect(Collectors.toList());
    }

    @Override
    public long countActiveByUserId(String userId) {
        LambdaQueryWrapper<SessionDO> wrapper = new LambdaQueryWrapper<SessionDO>().eq(SessionDO::getUserId, userId)
                .eq(SessionDO::getDeleted, false).eq(SessionDO::getStatus, "ACTIVE");
        return mapper.selectCount(wrapper);
    }

    @Override
    public void deleteById(SessionIdDomainValueObj sessionId) {
        SessionDO sessionDO = mapper.selectById(sessionId.getValue().toString());
        if (sessionDO != null) {
            sessionDO.setDeleted(true);
            sessionDO.setDeletedAt(java.time.LocalDateTime.now());
            mapper.updateById(sessionDO);
        }
    }

    @Override
    public void hardDeleteById(SessionIdDomainValueObj sessionId) {
        mapper.deleteById(sessionId.getValue().toString());
    }

    protected LambdaQueryWrapper<SessionDO> buildIdWrapper(String id) {
        return new LambdaQueryWrapper<SessionDO>().eq(SessionDO::getId, id);
    }

    @Override
    protected void beforeCreate(SessionDO sessionDO, java.time.LocalDateTime now) {
        if (sessionDO.getStatus() == null) {
            sessionDO.setStatus("ACTIVE");
        }
        if (sessionDO.getMessageCount() == null) {
            sessionDO.setMessageCount(0);
        }
    }

    @Override
    protected void beforeUpdate(SessionDO existed, SessionDO current, java.time.LocalDateTime now) {
        // 消息计数以当前聚合状态为准，其余审计字段由基类钩子处理
    }
}