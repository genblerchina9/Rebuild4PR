package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.annotation.DataPermission;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.SysOrganization;
import com.mallmanagesystem.entity.SysSignCompany;
import com.mallmanagesystem.mapper.SysSignCompanyMapper;
import com.mallmanagesystem.service.ISysSignCompanyService;
import com.mallmanagesystem.util.DataScopeHelper;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 收费主体Service实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysSignCompanyServiceImpl extends ServiceImpl<SysSignCompanyMapper, SysSignCompany> implements ISysSignCompanyService {

    private final SysSignCompanyMapper sysSignCompanyMapper;
    private final com.mallmanagesystem.mapper.SysOrganizationMapper sysOrganizationMapper;
    private final DataScopeHelper dataScopeHelper;

    @Override
    public List<SysSignCompany> getByOrgId(Long orgId) {
        try {
            if (orgId == null) {
                return Collections.emptyList();
            }
            return sysSignCompanyMapper.selectByOrgId(orgId);
        } catch (Exception e) {
            log.error("按组织ID查询收费主体失败, orgId: {}", orgId, e);
            throw BusinessException.systemError("查询收费主体失败");
        }
    }

    @Override
    public List<SysSignCompany> getByOrgIds(List<Long> orgIds) {
        try {
            if (orgIds == null || orgIds.isEmpty()) {
                return Collections.emptyList();
            }
            return sysSignCompanyMapper.selectByOrgIds(orgIds);
        } catch (Exception e) {
            log.error("按多个组织ID查询收费主体失败", e);
            throw BusinessException.systemError("查询收费主体失败");
        }
    }

    @Override
    @DataPermission(enableDeptFilter = false)
    public List<SysSignCompany> getAvailableForCurrentUser() {
        try {
            Long orgId = SecurityUtils.getCurrentOrgId();
            Integer orgLevel = SecurityUtils.getCurrentOrgLevel();

            // 总部用户或无组织信息 → 返回所有启用的收费主体
            if (orgId == null || (orgLevel != null && orgLevel == 1)) {
                LambdaQueryWrapper<SysSignCompany> wrapper = new LambdaQueryWrapper<>();
                wrapper.eq(SysSignCompany::getDeleted, 0)
                       .eq(SysSignCompany::getStatus, 1)
                       .orderByAsc(SysSignCompany::getSortOrder);
                List<SysSignCompany> all = this.list(wrapper);
                fillOrgNames(all);
                return all;
            }

            // 非总部用户：收集组织链上的所有ID（当前组织+上级组织）
            List<Long> orgChainIds = getOrgChainIds(orgId);
            if (orgChainIds.isEmpty()) {
                return Collections.emptyList();
            }
            return sysSignCompanyMapper.selectByOrgIds(orgChainIds);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取当前用户可用收费主体失败", e);
            throw BusinessException.systemError("获取可用收费主体失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createSignCompany(SysSignCompany signCompany) {
        try {
            if (signCompany == null) {
                throw BusinessException.badRequest("收费主体信息不能为空");
            }
            if (!StringUtils.hasText(signCompany.getCompanyName())) {
                throw BusinessException.badRequest("公司名称不能为空");
            }
            if (signCompany.getOrgId() == null) {
                throw BusinessException.badRequest("所属组织不能为空");
            }

            // 设置默认值
            if (signCompany.getStatus() == null) {
                signCompany.setStatus(1);
            }
            if (signCompany.getSortOrder() == null) {
                signCompany.setSortOrder(0);
            }

            return this.save(signCompany);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("创建收费主体失败", e);
            throw BusinessException.systemError("创建收费主体失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateSignCompany(SysSignCompany signCompany) {
        try {
            if (signCompany == null || signCompany.getId() == null) {
                throw BusinessException.badRequest("收费主体ID不能为空");
            }

            SysSignCompany existing = this.getById(signCompany.getId());
            if (existing == null || existing.getDeleted() == 1) {
                throw BusinessException.notFound("收费主体不存在");
            }

            // 保留审计字段
            signCompany.setCreateBy(existing.getCreateBy());
            signCompany.setCreateTime(existing.getCreateTime());

            return this.updateById(signCompany);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新收费主体失败", e);
            throw BusinessException.systemError("更新收费主体失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteSignCompany(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("收费主体ID不能为空");
            }

            SysSignCompany existing = this.getById(id);
            if (existing == null || existing.getDeleted() == 1) {
                throw BusinessException.notFound("收费主体不存在");
            }

            // 逻辑删除
            existing.setDeleted(1);
            return this.updateById(existing);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("删除收费主体失败, id: {}", id, e);
            throw BusinessException.systemError("删除收费主体失败");
        }
    }

    /**
     * 获取组织链上的所有组织ID（当前组织 + 所有上级组织）
     */
    private List<Long> getOrgChainIds(Long orgId) {
        List<Long> chainIds = new ArrayList<>();
        Long currentId = orgId;
        int maxDepth = 10; // 防止无限循环

        while (currentId != null && maxDepth-- > 0) {
            chainIds.add(currentId);
            SysOrganization org = sysOrganizationMapper.selectById(currentId);
            if (org == null || org.getParentId() == null || org.getParentId() == 0) {
                break;
            }
            currentId = org.getParentId();
        }

        return chainIds;
    }

    /**
     * 填充组织名称
     */
    private void fillOrgNames(List<SysSignCompany> companies) {
        if (companies == null || companies.isEmpty()) return;
        for (SysSignCompany company : companies) {
            if (company.getOrgId() != null && !StringUtils.hasText(company.getOrgName())) {
                try {
                    SysOrganization org = sysOrganizationMapper.selectById(company.getOrgId());
                    if (org != null) {
                        company.setOrgName(org.getOrgName());
                    }
                } catch (Exception e) {
                    log.warn("填充组织名称失败, orgId: {}", company.getOrgId());
                }
            }
        }
    }
}
