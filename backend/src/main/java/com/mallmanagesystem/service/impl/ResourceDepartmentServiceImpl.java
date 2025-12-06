package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.entity.ResourceDepartmentManager;
import com.mallmanagesystem.entity.SysUser;
import com.mallmanagesystem.mapper.ResourceDepartmentManagerMapper;
import com.mallmanagesystem.service.IResourceDepartmentService;
import com.mallmanagesystem.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 资源管辖关系服务实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-29
 */
@Service
@RequiredArgsConstructor
public class ResourceDepartmentServiceImpl extends ServiceImpl<ResourceDepartmentManagerMapper, ResourceDepartmentManager>
        implements IResourceDepartmentService {

    private final ResourceDepartmentManagerMapper resourceDepartmentManagerMapper;

    @Override
    public com.mallmanagesystem.common.PageResult<ResourceDepartmentManager> getResourceDepartmentPage(
            String resourceType, Long resourceId, Long departmentId, Integer status, Integer page, Integer size) {

        Page<ResourceDepartmentManager> pageParam = new Page<>(page, size);
        IPage<ResourceDepartmentManager> result = resourceDepartmentManagerMapper.selectResourceDepartmentPage(
                pageParam, resourceType, resourceId, departmentId, status);

        return com.mallmanagesystem.common.PageResult.of(
                result.getRecords(),
                result.getTotal(),
                result.getSize(),
                result.getCurrent()
        );
    }

    @Override
    public List<ResourceDepartmentManager> getDepartmentsByResource(String resourceType, Long resourceId) {
        if (!StringUtils.hasText(resourceType) || resourceId == null) {
            throw BusinessException.badRequest("资源类型和资源ID不能为空");
        }

        List<ResourceDepartmentManager> managers = resourceDepartmentManagerMapper.selectDepartmentsByResource(resourceType, resourceId);
        return managers.stream()
                .filter(manager -> manager.getDepartment() != null)
                .collect(Collectors.toList());
    }

    @Override
    public List<ResourceDepartmentManager> getResourcesByDepartment(Long departmentId, String resourceType) {
        if (departmentId == null) {
            throw BusinessException.badRequest("部门ID不能为空");
        }

        return resourceDepartmentManagerMapper.selectResourcesByDepartment(departmentId, resourceType);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean assignResourceManager(ResourceDepartmentManager manager) {
        if (manager == null) {
            throw BusinessException.badRequest("管辖关系信息不能为空");
        }

        if (!StringUtils.hasText(manager.getResourceType()) || manager.getResourceId() == null || manager.getDepartmentId() == null) {
            throw BusinessException.badRequest("资源类型、资源ID和部门ID不能为空");
        }

        // 检查是否已存在相同的管辖关系
        int exists = resourceDepartmentManagerMapper.checkManagerExists(
                manager.getResourceType(), manager.getResourceId(), manager.getDepartmentId());
        if (exists > 0) {
            throw BusinessException.badRequest("该部门已对此资源拥有管辖权限");
        }

        // 设置默认值
        if (manager.getManageType() == null) {
            manager.setManageType("FULL");
        }
        if (manager.getStatus() == null) {
            manager.setStatus(1);
        }
        if (manager.getDeleted() == null) {
            manager.setDeleted(0);
        }

        return save(manager);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean assignResourceManagersBatch(List<ResourceDepartmentManager> managers) {
        if (managers == null || managers.isEmpty()) {
            throw BusinessException.badRequest("管辖关系列表不能为空");
        }

        // 批量验证
        for (ResourceDepartmentManager manager : managers) {
            if (!StringUtils.hasText(manager.getResourceType()) || manager.getResourceId() == null || manager.getDepartmentId() == null) {
                throw BusinessException.badRequest("资源类型、资源ID和部门ID不能为空");
            }

            int exists = resourceDepartmentManagerMapper.checkManagerExists(
                    manager.getResourceType(), manager.getResourceId(), manager.getDepartmentId());
            if (exists > 0) {
                throw BusinessException.badRequest("该部门已对此资源拥有管辖权限");
            }
        }

        return saveBatch(managers);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean cancelResourceManager(Long id) {
        if (id == null) {
            throw BusinessException.badRequest("管辖关系ID不能为空");
        }

        ResourceDepartmentManager manager = getById(id);
        if (manager == null) {
            throw BusinessException.notFound("管辖关系不存在");
        }

        return removeById(id);
    }

    @Override
    public boolean hasResourcePermission(Long userId, String resourceType, Long resourceId) {
        if (userId == null || !StringUtils.hasText(resourceType) || resourceId == null) {
            return false;
        }

        // 检查用户所在部门是否有管辖权限
        List<Long> accessibleResources = resourceDepartmentManagerMapper.selectUserAccessibleResources(
                userId, resourceType, "VIEW");
        return accessibleResources.contains(resourceId);
    }

    @Override
    public boolean hasResourcePermission(Long userId, String resourceType, Long resourceId, String permissionType) {
        if (userId == null || !StringUtils.hasText(resourceType) || resourceId == null || !StringUtils.hasText(permissionType)) {
            return false;
        }

        // 检查用户是否有指定操作权限
        List<Long> accessibleResources = resourceDepartmentManagerMapper.selectUserAccessibleResources(
                userId, resourceType, permissionType);
        return accessibleResources.contains(resourceId);
    }

    @Override
    public List<Long> getUserAccessibleResources(Long userId, String resourceType) {
        if (userId == null || !StringUtils.hasText(resourceType)) {
            return new java.util.ArrayList<>();
        }

        return resourceDepartmentManagerMapper.selectUserAccessibleResources(userId, resourceType, "VIEW");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateManagerStatus(Long id, Integer status) {
        if (id == null || status == null) {
            throw BusinessException.badRequest("管辖关系ID和状态不能为空");
        }

        ResourceDepartmentManager manager = getById(id);
        if (manager == null) {
            throw BusinessException.notFound("管辖关系不存在");
        }

        manager.setStatus(status);
        return updateById(manager);
    }

    @Override
    public Map<String, Object> getDepartmentManageStats(Long departmentId) {
        if (departmentId == null) {
            throw BusinessException.badRequest("部门ID不能为空");
        }

        Map<String, Object> stats = resourceDepartmentManagerMapper.selectDepartmentManageStats(departmentId);
        return stats;
    }

    /**
     * 资源类型枚举
     */
    public enum ResourceType {
        BUILDING("BUILDING", "建筑物"),
        FLOOR("FLOOR", "楼层"),
        SHOP("SHOP", "铺位"),
        ADVERTISING("ADVERTISING", "广告位"),
        SHARED_SPACE("SHARED_SPACE", "共享空间"),
        PARKING("PARKING", "车位"),
        WAREHOUSE("WAREHOUSE", "仓库");

        private final String code;
        private final String name;

        ResourceType(String code, String name) {
            this.code = code;
            this.name = name;
        }

        public String getCode() {
            return code;
        }

        public String getName() {
            return name;
        }
    }

    /**
     * 管理类型枚举
     */
    public enum ManageType {
        FULL("FULL", "全部管理"),
        PARTIAL("PARTIAL", "部分管理"),
        SUPERVISE("SUPERVISE", "监督");

        private final String code;
        private final String name;

        ManageType(String code, String name) {
            this.code = code;
            this.name = name;
        }

        public String getCode() {
            return code;
        }

        public String getName() {
            return name;
        }
    }
}