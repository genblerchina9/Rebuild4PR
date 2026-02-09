package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.entity.SysDept;
import com.mallmanagesystem.entity.SysUser;
import com.mallmanagesystem.exception.BusinessException;
import com.mallmanagesystem.mapper.SysDeptMapper;
import com.mallmanagesystem.mapper.SysUserMapper;
import com.mallmanagesystem.service.IDeptService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 部门管理服务实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-27
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DeptServiceImpl extends ServiceImpl<SysDeptMapper, SysDept> implements IDeptService {

    private final SysDeptMapper deptMapper;
    private final SysUserMapper userMapper;

    @Override
    public List<SysDept> listDepts() {
        LambdaQueryWrapper<SysDept> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysDept::getDeleted, 0)
                   .orderByAsc(SysDept::getSortOrder)
                   .orderByAsc(SysDept::getId);
        return this.list(queryWrapper);
    }

    @Override
    public List<SysDept> listDeptTree() {
        List<SysDept> depts = deptMapper.selectDeptTree();
        if (CollectionUtils.isEmpty(depts)) {
            return new ArrayList<>();
        }
        return buildDeptTree(depts);
    }

    @Override
    public SysDept getDeptById(Long deptId) {
        if (deptId == null) {
            return null;
        }
        return this.getById(deptId);
    }

    @Override
    public List<SysDept> listChildrenByParentId(Long parentId) {
        if (parentId == null) {
            parentId = 0L;
        }
        return deptMapper.selectChildrenByParentId(parentId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createDept(SysDept dept) {
        if (dept == null) {
            throw new BusinessException("部门信息不能为空");
        }

        // 检查部门名称唯一性
        if (!checkDeptNameUnique(dept.getDeptName(), dept.getParentId(), null)) {
            throw new BusinessException("部门名称已存在");
        }

        // 检查部门编码唯一性
        if (StringUtils.hasText(dept.getDeptCode()) &&
            !checkDeptCodeUnique(dept.getDeptCode(), null)) {
            throw new BusinessException("部门编码已存在");
        }

        // 设置默认父部门ID
        if (dept.getParentId() == null) {
            dept.setParentId(0L);
        }

        // 设置默认状态
        if (dept.getStatus() == null) {
            dept.setStatus(1);
        }

        return this.save(dept);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateDept(SysDept dept) {
        if (dept == null || dept.getId() == null) {
            throw new BusinessException("部门信息不能为空");
        }

        SysDept existingDept = this.getById(dept.getId());
        if (existingDept == null) {
            throw new BusinessException("部门不存在");
        }

        // 检查部门名称唯一性
        if (!checkDeptNameUnique(dept.getDeptName(), dept.getParentId(), dept.getId())) {
            throw new BusinessException("部门名称已存在");
        }

        // 检查部门编码唯一性
        if (StringUtils.hasText(dept.getDeptCode()) &&
            !checkDeptCodeUnique(dept.getDeptCode(), dept.getId())) {
            throw new BusinessException("部门编码已存在");
        }

        // 不能修改自己的父部门为子部门
        if (dept.getParentId() != null && dept.getParentId().equals(dept.getId())) {
            throw new BusinessException("上级部门不能是自己");
        }

        return this.updateById(dept);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteDeptById(Long deptId) {
        if (deptId == null) {
            throw new BusinessException("部门ID不能为空");
        }

        // 检查是否存在子部门
        if (hasChildren(deptId)) {
            throw new BusinessException("存在子部门，不允许删除");
        }

        // 检查部门下是否存在用户
        if (checkDeptExistUser(deptId)) {
            throw new BusinessException("部门下存在用户，不允许删除");
        }

        return this.removeById(deptId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteDeptsByIds(List<Long> deptIds) {
        if (CollectionUtils.isEmpty(deptIds)) {
            return 0;
        }

        int count = 0;
        for (Long deptId : deptIds) {
            if (deleteDeptById(deptId)) {
                count++;
            }
        }
        return count;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateDeptStatus(Long deptId, Integer status) {
        if (deptId == null || status == null) {
            throw new BusinessException("参数不能为空");
        }

        SysDept dept = new SysDept();
        dept.setId(deptId);
        dept.setStatus(status);
        return this.updateById(dept);
    }

    @Override
    public boolean checkDeptNameUnique(String deptName, Long parentId, Long deptId) {
        if (!StringUtils.hasText(deptName)) {
            return true;
        }

        if (parentId == null) {
            parentId = 0L;
        }

        int count = deptMapper.checkDeptNameUnique(deptName, parentId, deptId);
        return count == 0;
    }

    @Override
    public boolean checkDeptCodeUnique(String deptCode, Long deptId) {
        if (!StringUtils.hasText(deptCode)) {
            return true;
        }

        int count = deptMapper.checkDeptCodeUnique(deptCode, deptId);
        return count == 0;
    }

    @Override
    public boolean hasChildren(Long deptId) {
        if (deptId == null) {
            return false;
        }

        int count = deptMapper.selectChildrenCount(deptId);
        return count > 0;
    }

    @Override
    public boolean checkDeptExistUser(Long deptId) {
        if (deptId == null) {
            return false;
        }

        LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysUser::getDeptId, deptId)
                   .eq(SysUser::getDeleted, 0);
        long count = userMapper.selectCount(queryWrapper);
        return count > 0;
    }

    @Override
    public List<SysDept> listDeptsByRoleId(Long roleId) {
        if (roleId == null) {
            return new ArrayList<>();
        }
        return deptMapper.selectDeptsByRoleId(roleId);
    }

    @Override
    public SysDept getDeptByUserId(Long userId) {
        if (userId == null) {
            return null;
        }
        return deptMapper.selectDeptByUserId(userId);
    }

    @Override
    public List<SysDept> listDeptTreeByOrgId(Long orgId) {
        if (orgId == null) {
            return listDeptTree();
        }
        LambdaQueryWrapper<SysDept> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysDept::getDeleted, 0)
                   .eq(SysDept::getOrgId, orgId)
                   .orderByAsc(SysDept::getSortOrder)
                   .orderByAsc(SysDept::getId);
        List<SysDept> depts = this.list(queryWrapper);
        if (CollectionUtils.isEmpty(depts)) {
            return new ArrayList<>();
        }
        return buildDeptTree(depts);
    }

    @Override
    public List<SysDept> buildDeptTree(List<SysDept> depts) {
        if (CollectionUtils.isEmpty(depts)) {
            return new ArrayList<>();
        }

        List<SysDept> returnList = new ArrayList<>();
        Map<Long, SysDept> deptMap = depts.stream()
                .collect(Collectors.toMap(SysDept::getId, dept -> dept));

        for (SysDept dept : depts) {
            if (dept.getParentId() == null || dept.getParentId() == 0L) {
                returnList.add(dept);
            } else {
                SysDept parent = deptMap.get(dept.getParentId());
                if (parent != null) {
                    if (parent.getChildren() == null) {
                        parent.setChildren(new ArrayList<>());
                    }
                    parent.getChildren().add(dept);
                } else {
                    // 父部门不在结果集中，提升为根节点（用于按组织过滤等场景）
                    returnList.add(dept);
                }
            }
        }

        return returnList;
    }
}