package com.drizzlepal.domains.auth.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.SettingDO;

import org.apache.ibatis.annotations.Mapper;

/** 设置项 Mapper。 */
@Mapper
public interface SettingMapper extends BaseMapper<SettingDO> {

}
