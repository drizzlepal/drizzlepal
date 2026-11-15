package com.drizzlepal.domains.message.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;
import com.drizzlepal.domains.message.domain.model.valueobject.NotificationPrefDomainValueObj;
import com.drizzlepal.domains.message.domain.repository.NotificationPrefDomainRepository;
import com.drizzlepal.domains.message.infrastructure.persistence.dataobject.NotificationPrefInfraDataObj;
import com.drizzlepal.domains.message.infrastructure.persistence.mapper.NotificationPrefInfraMapper;

/** 用户通知偏好仓储实现。 */
@Repository
@Transactional
public class NotificationPrefInfraRepository implements NotificationPrefDomainRepository, InfrastructureRepository {

    /** 通知偏好 Mapper。 */
    private final NotificationPrefInfraMapper mapper;

    /**
     * 构造用户通知偏好仓储实现。
     *
     * @param mapper 通知偏好 Mapper
     */
    public NotificationPrefInfraRepository(NotificationPrefInfraMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public List<NotificationPrefDomainValueObj> findByUserId(String userId) {
        LambdaQueryWrapper<NotificationPrefInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(NotificationPrefInfraDataObj::getUserId, userId);
        wrapper.eq(NotificationPrefInfraDataObj::getDeleted, Boolean.FALSE);
        List<NotificationPrefInfraDataObj> list = mapper.selectList(wrapper);
        return list.stream()
                .map(obj -> new NotificationPrefDomainValueObj(
                        obj.getId(), obj.getUserId(), obj.getPrefType(), obj.getEnabled()))
                .collect(Collectors.toList());
    }

    @Override
    public Optional<NotificationPrefDomainValueObj> findByUserIdAndType(String userId, String prefType) {
        LambdaQueryWrapper<NotificationPrefInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(NotificationPrefInfraDataObj::getUserId, userId);
        wrapper.eq(NotificationPrefInfraDataObj::getPrefType, prefType);
        wrapper.eq(NotificationPrefInfraDataObj::getDeleted, Boolean.FALSE);
        NotificationPrefInfraDataObj obj = mapper.selectOne(wrapper);
        if (obj == null) {
            return Optional.empty();
        }
        return Optional.of(new NotificationPrefDomainValueObj(
                obj.getId(), obj.getUserId(), obj.getPrefType(), obj.getEnabled()));
    }

    @Override
    public void saveOrUpdate(NotificationPrefDomainValueObj domainObj) {
        LocalDateTime now = LocalDateTime.now();
        NotificationPrefInfraDataObj dataObject = new NotificationPrefInfraDataObj();
        dataObject.setId(domainObj.getId() != null ? domainObj.getId() : UUID.randomUUID().toString());
        dataObject.setUserId(domainObj.getUserId());
        dataObject.setPrefType(domainObj.getPrefType());
        dataObject.setEnabled(domainObj.getEnabled());
        dataObject.setDeleted(Boolean.FALSE);
        dataObject.setCreatedAt(now);
        dataObject.setUpdatedAt(now);

        NotificationPrefInfraDataObj existed = mapper.selectById(dataObject.getId());
        if (existed == null || Boolean.TRUE.equals(existed.getDeleted())) {
            mapper.insert(dataObject);
        } else {
            dataObject.setCreatedAt(existed.getCreatedAt());
            dataObject.setUpdatedAt(now);
            dataObject.setDeleted(existed.getDeleted());
            mapper.updateById(dataObject);
        }
    }

}
