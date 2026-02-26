package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.SysSignCompany;

import java.util.List;

/**
 * 签约公司Service接口
 */
public interface ISysSignCompanyService extends IService<SysSignCompany> {

    /**
     * 按组织ID查询签约公司
     */
    List<SysSignCompany> getByOrgId(Long orgId);

    /**
     * 按多个组织ID查询签约公司
     */
    List<SysSignCompany> getByOrgIds(List<Long> orgIds);

    /**
     * 获取当前用户可用的签约公司（组织链上的所有签约公司）
     */
    List<SysSignCompany> getAvailableForCurrentUser();

    /**
     * 创建签约公司
     */
    boolean createSignCompany(SysSignCompany signCompany);

    /**
     * 更新签约公司
     */
    boolean updateSignCompany(SysSignCompany signCompany);

    /**
     * 逻辑删除签约公司
     */
    boolean deleteSignCompany(Long id);
}
