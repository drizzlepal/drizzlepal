package com.drizzlepal.domains.agentic.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

import com.drizzlepal.domains.agentic.domain.model.aggregate.SessionDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.aggregate.SessionStatusDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.agentic.domain.repository.SessionRepositoryDomainRepository;
import com.drizzlepal.domains.agentic.infrastructure.assembler.SessionInfraAssembler;
import com.drizzlepal.domains.agentic.infrastructure.persistence.dataobject.SessionInfraDataObj;
import com.drizzlepal.domains.agentic.infrastructure.persistence.mapper.AgenticSessionInfraMapper;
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
public class AgenticSessionInfraRepository
        extends
            BaseMybatisPlusRepository<AgenticSessionInfraMapper, SessionInfraDataObj>
        implements
            SessionRepositoryDomainRepository,
            InfrastructureRepository {

    /** 构造会话仓储实现。 */
    public AgenticSessionInfraRepository(AgenticSessionInfraMapper mapper) {
        super(mapper);
    }

    @Override
    public SessionDomainAggregate save(SessionDomainAggregate session) {
        SessionInfraDataObj sessionDO = SessionInfraAssembler.toDO(session);
        if (sessionDO.getId() == null || sessionDO.getId().isEmpty()) {
            // 新建：生成 UUID
            sessionDO.setId(java.util.UUID.randomUUID().toString());
        }
        saveOrUpdate(sessionDO);
        return SessionInfraAssembler.toDomain(sessionDO);
    }

    @Override
    public Optional<SessionDomainAggregate> findById(SessionIdDomainValueObj sessionId) {
        return Optional.ofNullable(mapper.selectById(sessionId.getValue().toString()))
                .map(SessionInfraAssembler::toDomain);
    }

    @Override
    public List<SessionDomainAggregate> findByUserId(String userId) {
        LambdaQueryWrapper<SessionInfraDataObj> wrapper = new LambdaQueryWrapper<SessionInfraDataObj>()
                .eq(SessionInfraDataObj::getUserId, userId).eq(SessionInfraDataObj::getDeleted, false)
                .orderByDesc(SessionInfraDataObj::getCreatedAt);
        return mapper.selectList(wrapper).stream().map(SessionInfraAssembler::toDomain).collect(Collectors.toList());
    }

    @Override
    public List<SessionDomainAggregate> findActiveByUserId(String userId, int limit) {
        LambdaQueryWrapper<SessionInfraDataObj> wrapper = new LambdaQueryWrapper<SessionInfraDataObj>()
                .eq(SessionInfraDataObj::getUserId, userId).eq(SessionInfraDataObj::getDeleted, false)
                .eq(SessionInfraDataObj::getStatus, "ACTIVE").orderByDesc(SessionInfraDataObj::getCreatedAt)
                .last("LIMIT " + limit);
        return mapper.selectList(wrapper).stream().map(SessionInfraAssembler::toDomain).collect(Collectors.toList());
    }

    @Override
    public PageResult<SessionDomainAggregate> findPageByUserId(String userId, int page, int size,
            SessionStatusDomainAggregate status) {
        LambdaQueryWrapper<SessionInfraDataObj> wrapper = new LambdaQueryWrapper<SessionInfraDataObj>()
                .eq(SessionInfraDataObj::getUserId, userId).eq(SessionInfraDataObj::getDeleted, false)
                .orderByDesc(SessionInfraDataObj::getCreatedAt);

        if (status != null) {
            wrapper.eq(SessionInfraDataObj::getStatus, status.name());
        }

        IPage<SessionInfraDataObj> pageResult = mapper.selectPage(new Page<>(1, 1000), // 先查足够多再内存分页，实际项目可优化
                wrapper);

        List<SessionDomainAggregate> records = pageResult.getRecords().stream().map(SessionInfraAssembler::toDomain)
                .collect(Collectors.toList());

        return new com.drizzlepal.domains.common.domain.repository.PageResult<>(records, pageResult.getTotal(), 1,
                (int) pageResult.getSize());
    }

    @Override
    public List<SessionDomainAggregate> findByProviderId(String providerId) {
        LambdaQueryWrapper<SessionInfraDataObj> wrapper = new LambdaQueryWrapper<SessionInfraDataObj>()
                .eq(SessionInfraDataObj::getProviderId, providerId).eq(SessionInfraDataObj::getDeleted, false)
                .orderByDesc(SessionInfraDataObj::getCreatedAt);
        return mapper.selectList(wrapper).stream().map(SessionInfraAssembler::toDomain).collect(Collectors.toList());
    }

    @Override
    public long countActiveByUserId(String userId) {
        LambdaQueryWrapper<SessionInfraDataObj> wrapper = new LambdaQueryWrapper<SessionInfraDataObj>()
                .eq(SessionInfraDataObj::getUserId, userId).eq(SessionInfraDataObj::getDeleted, false)
                .eq(SessionInfraDataObj::getStatus, "ACTIVE");
        return mapper.selectCount(wrapper);
    }

    @Override
    public void deleteById(SessionIdDomainValueObj sessionId) {
        SessionInfraDataObj sessionDO = mapper.selectById(sessionId.getValue().toString());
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

    protected LambdaQueryWrapper<SessionInfraDataObj> buildIdWrapper(String id) {
        return new LambdaQueryWrapper<SessionInfraDataObj>().eq(SessionInfraDataObj::getId, id);
    }

    @Override
    protected void beforeCreate(SessionInfraDataObj sessionDO, java.time.LocalDateTime now) {
        if (sessionDO.getStatus() == null) {
            sessionDO.setStatus("ACTIVE");
        }
        if (sessionDO.getMessageCount() == null) {
            sessionDO.setMessageCount(0);
        }
    }

    @Override
    protected void beforeUpdate(SessionInfraDataObj existed, SessionInfraDataObj current, java.time.LocalDateTime now) {
        // 消息计数以当前聚合状态为准，其余审计字段由基类钩子处理
    }
}