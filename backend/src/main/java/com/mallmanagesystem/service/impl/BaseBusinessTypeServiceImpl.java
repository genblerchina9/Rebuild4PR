package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.BaseBusinessType;
import com.mallmanagesystem.mapper.BaseBusinessTypeMapper;
import com.mallmanagesystem.service.IBaseBusinessTypeService;
import com.mallmanagesystem.service.ICodeRuleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 业态类型Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-14
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BaseBusinessTypeServiceImpl extends ServiceImpl<BaseBusinessTypeMapper, BaseBusinessType> implements IBaseBusinessTypeService {

    private final ICodeRuleService codeRuleService;

    @Override
    public List<BaseBusinessType> getBusinessTypeTree() {
        try {
            // 查询所有未删除的业态类型
            LambdaQueryWrapper<BaseBusinessType> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(BaseBusinessType::getDeleted, 0)
                    .orderByAsc(BaseBusinessType::getSortOrder)
                    .orderByAsc(BaseBusinessType::getId);
            List<BaseBusinessType> allTypes = this.list(queryWrapper);

            // 构建树形结构
            return buildTree(allTypes, 0L);
        } catch (Exception e) {
            log.error("获取业态类型树形结构失败", e);
            throw BusinessException.systemError("获取业态类型树形结构失败");
        }
    }

    @Override
    public List<BaseBusinessType> getActiveBusinessTypes() {
        try {
            LambdaQueryWrapper<BaseBusinessType> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(BaseBusinessType::getStatus, 1)
                    .eq(BaseBusinessType::getDeleted, 0)
                    .orderByAsc(BaseBusinessType::getSortOrder);
            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("获取启用的业态类型列表失败", e);
            throw BusinessException.systemError("获取业态类型列表失败");
        }
    }

    @Override
    public List<BaseBusinessType> getBusinessTypesByLevel(Integer level) {
        try {
            LambdaQueryWrapper<BaseBusinessType> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(BaseBusinessType::getLevel, level)
                    .eq(BaseBusinessType::getStatus, 1)
                    .eq(BaseBusinessType::getDeleted, 0)
                    .orderByAsc(BaseBusinessType::getSortOrder);
            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("根据层级获取业态类型列表失败, level: {}", level, e);
            throw BusinessException.systemError("获取业态类型列表失败");
        }
    }

    @Override
    public List<BaseBusinessType> getChildrenByParentId(Long parentId) {
        try {
            LambdaQueryWrapper<BaseBusinessType> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(BaseBusinessType::getParentId, parentId)
                    .eq(BaseBusinessType::getDeleted, 0)
                    .orderByAsc(BaseBusinessType::getSortOrder);
            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("获取子业态类型列表失败, parentId: {}", parentId, e);
            throw BusinessException.systemError("获取子业态类型列表失败");
        }
    }

    @Override
    public BaseBusinessType getBusinessTypeById(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("业态类型ID不能为空");
            }
            BaseBusinessType businessType = this.getById(id);
            if (businessType == null || businessType.getDeleted() == 1) {
                throw BusinessException.notFound("业态类型不存在");
            }
            // 填充父分类名称
            if (businessType.getParentId() != null && businessType.getParentId() > 0) {
                BaseBusinessType parent = this.getById(businessType.getParentId());
                if (parent != null) {
                    businessType.setParentName(parent.getTypeName());
                }
            }
            return businessType;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据ID获取业态类型失败, id: {}", id, e);
            throw BusinessException.systemError("获取业态类型失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createBusinessType(BaseBusinessType businessType) {
        try {
            // 校验编码唯一性
            if (checkTypeCodeExists(businessType.getTypeCode(), null)) {
                throw BusinessException.badRequest("业态类型编码已存在");
            }

            // 校验层级编码格式
            String parentCode = "";
            if (businessType.getParentId() != null && businessType.getParentId() > 0) {
                BaseBusinessType parent = this.getById(businessType.getParentId());
                if (parent != null && StringUtils.hasText(parent.getTypeCode())) {
                    parentCode = parent.getTypeCode();
                }
            }
            if (StringUtils.hasText(businessType.getTypeCode())) {
                codeRuleService.validateCode("CATEGORY", businessType.getTypeCode(), parentCode);
            }

            // 设置层级
            if (businessType.getParentId() == null || businessType.getParentId() <= 0) {
                businessType.setParentId(0L);
                businessType.setLevel(1);
            } else {
                BaseBusinessType parent = this.getById(businessType.getParentId());
                if (parent == null || parent.getDeleted() == 1) {
                    throw BusinessException.badRequest("父业态类型不存在");
                }
                businessType.setLevel(parent.getLevel() + 1);
            }

            // 设置默认值
            if (businessType.getSortOrder() == null) {
                businessType.setSortOrder(0);
            }
            if (businessType.getStatus() == null) {
                businessType.setStatus(1);
            }
            businessType.setDeleted(0);

            return this.save(businessType);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("创建业态类型失败", e);
            throw BusinessException.systemError("创建业态类型失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateBusinessType(BaseBusinessType businessType) {
        try {
            if (businessType.getId() == null) {
                throw BusinessException.badRequest("业态类型ID不能为空");
            }

            // 检查是否存在
            BaseBusinessType existing = this.getById(businessType.getId());
            if (existing == null || existing.getDeleted() == 1) {
                throw BusinessException.notFound("业态类型不存在");
            }

            // 校验编码唯一性
            if (checkTypeCodeExists(businessType.getTypeCode(), businessType.getId())) {
                throw BusinessException.badRequest("业态类型编码已存在");
            }

            // 如果修改了父节点，需要更新层级
            if (businessType.getParentId() != null && !businessType.getParentId().equals(existing.getParentId())) {
                if (businessType.getParentId() <= 0) {
                    businessType.setParentId(0L);
                    businessType.setLevel(1);
                } else {
                    // 不能将自己设为子节点
                    if (businessType.getParentId().equals(businessType.getId())) {
                        throw BusinessException.badRequest("不能将自己设为父节点");
                    }
                    BaseBusinessType parent = this.getById(businessType.getParentId());
                    if (parent == null || parent.getDeleted() == 1) {
                        throw BusinessException.badRequest("父业态类型不存在");
                    }
                    businessType.setLevel(parent.getLevel() + 1);
                }
            }

            return this.updateById(businessType);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新业态类型失败", e);
            throw BusinessException.systemError("更新业态类型失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteBusinessType(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("业态类型ID不能为空");
            }

            // 检查是否有子节点
            if (hasChildren(id)) {
                throw BusinessException.badRequest("该业态类型下存在子分类，不能删除");
            }

            // 逻辑删除
            LambdaUpdateWrapper<BaseBusinessType> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(BaseBusinessType::getId, id)
                    .set(BaseBusinessType::getDeleted, 1);
            return this.update(updateWrapper);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("删除业态类型失败, id: {}", id, e);
            throw BusinessException.systemError("删除业态类型失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteBusinessTypes(List<Long> ids) {
        try {
            if (ids == null || ids.isEmpty()) {
                throw BusinessException.badRequest("业态类型ID列表不能为空");
            }

            // 检查每个节点是否有子节点
            for (Long id : ids) {
                if (hasChildren(id)) {
                    BaseBusinessType type = this.getById(id);
                    throw BusinessException.badRequest("业态类型【" + (type != null ? type.getTypeName() : id) + "】下存在子分类，不能删除");
                }
            }

            // 批量逻辑删除
            LambdaUpdateWrapper<BaseBusinessType> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.in(BaseBusinessType::getId, ids)
                    .set(BaseBusinessType::getDeleted, 1);
            return this.update(updateWrapper);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("批量删除业态类型失败", e);
            throw BusinessException.systemError("批量删除业态类型失败");
        }
    }

    @Override
    public boolean updateBusinessTypeStatus(Long id, Integer status) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("业态类型ID不能为空");
            }
            if (status == null || (status != 0 && status != 1)) {
                throw BusinessException.badRequest("状态值无效");
            }

            LambdaUpdateWrapper<BaseBusinessType> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(BaseBusinessType::getId, id)
                    .set(BaseBusinessType::getStatus, status);
            return this.update(updateWrapper);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新业态类型状态失败, id: {}, status: {}", id, status, e);
            throw BusinessException.systemError("更新业态类型状态失败");
        }
    }

    @Override
    public boolean checkTypeCodeExists(String typeCode, Long excludeId) {
        try {
            LambdaQueryWrapper<BaseBusinessType> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(BaseBusinessType::getTypeCode, typeCode)
                    .eq(BaseBusinessType::getDeleted, 0);
            if (excludeId != null) {
                queryWrapper.ne(BaseBusinessType::getId, excludeId);
            }
            return this.count(queryWrapper) > 0;
        } catch (Exception e) {
            log.error("检查业态类型编码是否存在失败, typeCode: {}", typeCode, e);
            return false;
        }
    }

    @Override
    public boolean hasChildren(Long id) {
        try {
            LambdaQueryWrapper<BaseBusinessType> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(BaseBusinessType::getParentId, id)
                    .eq(BaseBusinessType::getDeleted, 0);
            return this.count(queryWrapper) > 0;
        } catch (Exception e) {
            log.error("检查业态类型是否有子节点失败, id: {}", id, e);
            return false;
        }
    }

    /**
     * 构建树形结构
     *
     * @param allTypes 所有业态类型
     * @param parentId 父节点ID
     * @return 树形结构列表
     */
    private List<BaseBusinessType> buildTree(List<BaseBusinessType> allTypes, Long parentId) {
        List<BaseBusinessType> result = new ArrayList<>();

        // 按父节点ID分组
        Map<Long, List<BaseBusinessType>> groupByParent = allTypes.stream()
                .collect(Collectors.groupingBy(type -> type.getParentId() == null ? 0L : type.getParentId()));

        // 获取指定父节点的子节点
        List<BaseBusinessType> children = groupByParent.get(parentId);
        if (children != null) {
            for (BaseBusinessType child : children) {
                // 递归构建子树
                child.setChildren(buildTree(allTypes, child.getId()));
                result.add(child);
            }
        }

        return result;
    }
}
