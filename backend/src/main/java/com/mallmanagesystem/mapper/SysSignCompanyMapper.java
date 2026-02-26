package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.SysSignCompany;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 签约公司Mapper接口
 */
@Mapper
public interface SysSignCompanyMapper extends BaseMapper<SysSignCompany> {

    /**
     * 按组织ID查询签约公司（关联组织名称）
     */
    List<SysSignCompany> selectByOrgId(@Param("orgId") Long orgId);

    /**
     * 按多个组织ID查询签约公司
     */
    List<SysSignCompany> selectByOrgIds(@Param("orgIds") List<Long> orgIds);
}
