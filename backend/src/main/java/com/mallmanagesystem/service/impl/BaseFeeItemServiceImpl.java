package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.BaseFeeItem;
import com.mallmanagesystem.mapper.BaseFeeItemMapper;
import com.mallmanagesystem.service.IBaseFeeItemService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 费用项目Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BaseFeeItemServiceImpl extends ServiceImpl<BaseFeeItemMapper, BaseFeeItem> implements IBaseFeeItemService {

    @Override
    public Page<BaseFeeItem> getFeeItemPage(Page<BaseFeeItem> page, String itemCategory, String calcType, Integer status, String keyword) {
        try {
            LambdaQueryWrapper<BaseFeeItem> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(BaseFeeItem::getDeleted, 0);

            if (StringUtils.hasText(itemCategory)) {
                queryWrapper.eq(BaseFeeItem::getItemCategory, itemCategory);
            }
            if (StringUtils.hasText(calcType)) {
                queryWrapper.eq(BaseFeeItem::getCalcType, calcType);
            }
            if (status != null) {
                queryWrapper.eq(BaseFeeItem::getStatus, status);
            }
            if (StringUtils.hasText(keyword)) {
                queryWrapper.and(w -> w
                        .like(BaseFeeItem::getItemName, keyword)
                        .or()
                        .like(BaseFeeItem::getItemCode, keyword));
            }

            queryWrapper.orderByAsc(BaseFeeItem::getSortOrder)
                    .orderByDesc(BaseFeeItem::getId);

            return this.page(page, queryWrapper);
        } catch (Exception e) {
            log.error("分页查询费用项目失败", e);
            throw BusinessException.systemError("查询费用项目失败");
        }
    }

    @Override
    public List<BaseFeeItem> getActiveFeeItems() {
        try {
            LambdaQueryWrapper<BaseFeeItem> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(BaseFeeItem::getStatus, 1)
                    .eq(BaseFeeItem::getDeleted, 0)
                    .orderByAsc(BaseFeeItem::getSortOrder);
            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("获取启用的费用项目列表失败", e);
            throw BusinessException.systemError("获取费用项目列表失败");
        }
    }

    @Override
    public List<BaseFeeItem> getAutoCreateFeeItems() {
        try {
            LambdaQueryWrapper<BaseFeeItem> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(BaseFeeItem::getStatus, 1)
                    .eq(BaseFeeItem::getDeleted, 0)
                    .eq(BaseFeeItem::getAutoCreate, 1)
                    .orderByAsc(BaseFeeItem::getSortOrder);
            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("获取自动创建的费用项目列表失败", e);
            throw BusinessException.systemError("获取费用项目列表失败");
        }
    }

    @Override
    public List<BaseFeeItem> getFeeItemsByCategory(String itemCategory) {
        try {
            LambdaQueryWrapper<BaseFeeItem> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(BaseFeeItem::getItemCategory, itemCategory)
                    .eq(BaseFeeItem::getStatus, 1)
                    .eq(BaseFeeItem::getDeleted, 0)
                    .orderByAsc(BaseFeeItem::getSortOrder);
            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("根据类别获取费用项目列表失败, itemCategory: {}", itemCategory, e);
            throw BusinessException.systemError("获取费用项目列表失败");
        }
    }

    @Override
    public BaseFeeItem getFeeItemById(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("费用项目ID不能为空");
            }
            BaseFeeItem feeItem = this.getById(id);
            if (feeItem == null || feeItem.getDeleted() == 1) {
                throw BusinessException.notFound("费用项目不存在");
            }
            return feeItem;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据ID获取费用项目失败, id: {}", id, e);
            throw BusinessException.systemError("获取费用项目失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createFeeItem(BaseFeeItem feeItem) {
        try {
            // 校验编码唯一性
            if (StringUtils.hasText(feeItem.getItemCode()) && checkItemCodeExists(feeItem.getItemCode(), null)) {
                throw BusinessException.badRequest("费用编码已存在");
            }

            // 校验费用名称
            if (!StringUtils.hasText(feeItem.getItemName())) {
                throw BusinessException.badRequest("费用名称不能为空");
            }

            // 校验计费方式
            if (!StringUtils.hasText(feeItem.getCalcType())) {
                throw BusinessException.badRequest("计费方式不能为空");
            }

            // 设置默认值
            if (feeItem.getSortOrder() == null) {
                feeItem.setSortOrder(0);
            }
            if (feeItem.getStatus() == null) {
                feeItem.setStatus(1);
            }
            if (feeItem.getIsSystem() == null) {
                feeItem.setIsSystem(0);
            }
            if (feeItem.getAutoCreate() == null) {
                feeItem.setAutoCreate(0);
            }
            feeItem.setDeleted(0);

            return this.save(feeItem);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("创建费用项目失败", e);
            throw BusinessException.systemError("创建费用项目失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateFeeItem(BaseFeeItem feeItem) {
        try {
            if (feeItem.getId() == null) {
                throw BusinessException.badRequest("费用项目ID不能为空");
            }

            // 检查是否存在
            BaseFeeItem existing = this.getById(feeItem.getId());
            if (existing == null || existing.getDeleted() == 1) {
                throw BusinessException.notFound("费用项目不存在");
            }

            // 系统内置的费用项目不允许修改编码
            if (existing.getIsSystem() == 1 && StringUtils.hasText(feeItem.getItemCode())
                    && !feeItem.getItemCode().equals(existing.getItemCode())) {
                throw BusinessException.badRequest("系统内置费用项目不允许修改编码");
            }

            // 校验编码唯一性
            if (StringUtils.hasText(feeItem.getItemCode()) && checkItemCodeExists(feeItem.getItemCode(), feeItem.getId())) {
                throw BusinessException.badRequest("费用编码已存在");
            }

            return this.updateById(feeItem);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新费用项目失败", e);
            throw BusinessException.systemError("更新费用项目失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteFeeItem(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("费用项目ID不能为空");
            }

            // 检查是否为系统内置
            BaseFeeItem feeItem = this.getById(id);
            if (feeItem != null && feeItem.getIsSystem() == 1) {
                throw BusinessException.badRequest("系统内置费用项目不允许删除");
            }

            // 逻辑删除
            LambdaUpdateWrapper<BaseFeeItem> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(BaseFeeItem::getId, id)
                    .set(BaseFeeItem::getDeleted, 1);
            return this.update(updateWrapper);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("删除费用项目失败, id: {}", id, e);
            throw BusinessException.systemError("删除费用项目失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteFeeItems(List<Long> ids) {
        try {
            if (ids == null || ids.isEmpty()) {
                throw BusinessException.badRequest("费用项目ID列表不能为空");
            }

            // 检查是否有系统内置项目
            LambdaQueryWrapper<BaseFeeItem> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.in(BaseFeeItem::getId, ids)
                    .eq(BaseFeeItem::getIsSystem, 1);
            long systemCount = this.count(queryWrapper);
            if (systemCount > 0) {
                throw BusinessException.badRequest("选中的费用项目中包含系统内置项目，不允许删除");
            }

            // 批量逻辑删除
            LambdaUpdateWrapper<BaseFeeItem> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.in(BaseFeeItem::getId, ids)
                    .set(BaseFeeItem::getDeleted, 1);
            return this.update(updateWrapper);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("批量删除费用项目失败", e);
            throw BusinessException.systemError("批量删除费用项目失败");
        }
    }

    @Override
    public boolean updateFeeItemStatus(Long id, Integer status) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("费用项目ID不能为空");
            }
            if (status == null || (status != 0 && status != 1)) {
                throw BusinessException.badRequest("状态值无效");
            }

            LambdaUpdateWrapper<BaseFeeItem> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(BaseFeeItem::getId, id)
                    .set(BaseFeeItem::getStatus, status);
            return this.update(updateWrapper);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新费用项目状态失败, id: {}, status: {}", id, status, e);
            throw BusinessException.systemError("更新费用项目状态失败");
        }
    }

    @Override
    public boolean checkItemCodeExists(String itemCode, Long excludeId) {
        try {
            if (!StringUtils.hasText(itemCode)) {
                return false;
            }
            LambdaQueryWrapper<BaseFeeItem> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(BaseFeeItem::getItemCode, itemCode)
                    .eq(BaseFeeItem::getDeleted, 0);
            if (excludeId != null) {
                queryWrapper.ne(BaseFeeItem::getId, excludeId);
            }
            return this.count(queryWrapper) > 0;
        } catch (Exception e) {
            log.error("检查费用编码是否存在失败, itemCode: {}", itemCode, e);
            return false;
        }
    }

    @Override
    public BaseFeeItem getByItemCode(String itemCode) {
        if (!StringUtils.hasText(itemCode)) {
            return null;
        }
        LambdaQueryWrapper<BaseFeeItem> w = new LambdaQueryWrapper<>();
        w.eq(BaseFeeItem::getItemCode, itemCode).eq(BaseFeeItem::getDeleted, 0).last("LIMIT 1");
        return this.getOne(w);
    }
}
