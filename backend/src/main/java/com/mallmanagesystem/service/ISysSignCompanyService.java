package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.SysSignCompany;

import java.util.List;

/**
 * 收费主体Service接口
 */
public interface ISysSignCompanyService extends IService<SysSignCompany> {

    /**
     * 按组织ID查询收费主体
     */
    List<SysSignCompany> getByOrgId(Long orgId);

    /**
     * 按多个组织ID查询收费主体
     */
    List<SysSignCompany> getByOrgIds(List<Long> orgIds);

    /**
     * 获取当前用户可用的收费主体（组织链上的所有收费主体）
     */
    List<SysSignCompany> getAvailableForCurrentUser();

    /**
     * 创建收费主体
     */
    boolean createSignCompany(SysSignCompany signCompany);

    /**
     * 更新收费主体
     */
    boolean updateSignCompany(SysSignCompany signCompany);

    /**
     * 逻辑删除收费主体
     */
    boolean deleteSignCompany(Long id);
}
