package com.mallmanagesystem.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.entity.MerchantInvoiceInfo;
import com.mallmanagesystem.mapper.MerchantContractMapper;
import com.mallmanagesystem.mapper.MerchantInvoiceInfoMapper;
import com.mallmanagesystem.service.IMerchantInvoiceInfoService;
import com.mallmanagesystem.util.DataScopeHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;

/**
 * 商户开票信息服务实现
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-16
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantInvoiceInfoServiceImpl extends ServiceImpl<MerchantInvoiceInfoMapper, MerchantInvoiceInfo>
        implements IMerchantInvoiceInfoService {

    private final DataScopeHelper dataScopeHelper;

    @Override
    public Result<List<MerchantInvoiceInfo>> getListByMerchantId(Long merchantId) {
        try {
            if (merchantId == null) {
                return Result.error("商户ID不能为空");
            }
            LambdaQueryWrapper<MerchantInvoiceInfo> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(MerchantInvoiceInfo::getMerchantId, merchantId)
                    .eq(MerchantInvoiceInfo::getDeleted, 0)
                    .eq(MerchantInvoiceInfo::getStatus, 1)
                    .orderByDesc(MerchantInvoiceInfo::getIsDefault)
                    .orderByDesc(MerchantInvoiceInfo::getCreateTime);
            List<MerchantInvoiceInfo> list = baseMapper.selectList(wrapper);
            return Result.success(list);
        } catch (Exception e) {
            log.error("获取商户开票信息失败: merchantId={}", merchantId, e);
            return Result.error("获取失败: " + e.getMessage());
        }
    }

    @Override
    public Result<MerchantInvoiceInfo> getDefaultByMerchantId(Long merchantId) {
        try {
            if (merchantId == null) {
                return Result.error("商户ID不能为空");
            }
            // 优先查询默认的开票信息
            LambdaQueryWrapper<MerchantInvoiceInfo> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(MerchantInvoiceInfo::getMerchantId, merchantId)
                    .eq(MerchantInvoiceInfo::getDeleted, 0)
                    .eq(MerchantInvoiceInfo::getStatus, 1)
                    .eq(MerchantInvoiceInfo::getIsDefault, 1)
                    .last("LIMIT 1");
            MerchantInvoiceInfo info = baseMapper.selectOne(wrapper);

            // 如果没有默认的，取第一条
            if (info == null) {
                wrapper = new LambdaQueryWrapper<>();
                wrapper.eq(MerchantInvoiceInfo::getMerchantId, merchantId)
                        .eq(MerchantInvoiceInfo::getDeleted, 0)
                        .eq(MerchantInvoiceInfo::getStatus, 1)
                        .last("LIMIT 1");
                info = baseMapper.selectOne(wrapper);
            }
            return Result.success(info);
        } catch (Exception e) {
            log.error("获取默认开票信息失败: merchantId={}", merchantId, e);
            return Result.error("获取失败: " + e.getMessage());
        }
    }

    @Resource
    private MerchantContractMapper contractMapper;

    @Override
    public Result<List<MerchantInvoiceInfo>> getListByContractId(Long contractId) {
        try {
            if (contractId == null) {
                return Result.error("合同ID不能为空");
            }
            // 通过合同ID获取商户ID
            MerchantContract contract = contractMapper.selectById(contractId);
            if (contract == null || contract.getMerchantId() == null) {
                return Result.error("合同不存在或未关联商户");
            }
            return getListByMerchantId(contract.getMerchantId());
        } catch (Exception e) {
            log.error("根据合同获取开票信息失败: contractId={}", contractId, e);
            return Result.error("获取失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<MerchantInvoiceInfo> add(MerchantInvoiceInfo info) {
        try {
            if (info.getMerchantId() == null) {
                return Result.error("商户ID不能为空");
            }
            if (StrUtil.isBlank(info.getTitleName())) {
                return Result.error("开票抬头不能为空");
            }
            // 企业类型必须填税号
            if (info.getTitleType() != null && info.getTitleType() == 1 && StrUtil.isBlank(info.getTaxNo())) {
                return Result.error("企业开票必须填写税号");
            }

            // 检查是否是第一条记录，自动设为默认
            Long count = baseMapper.selectCount(
                    new LambdaQueryWrapper<MerchantInvoiceInfo>()
                            .eq(MerchantInvoiceInfo::getMerchantId, info.getMerchantId())
                            .eq(MerchantInvoiceInfo::getDeleted, 0)
            );
            if (count == 0) {
                info.setIsDefault(1);
            } else {
                info.setIsDefault(0);
            }

            info.setStatus(1);
            info.setDeleted(0);
            baseMapper.insert(info);

            log.info("新增开票信息成功: id={}, merchantId={}", info.getId(), info.getMerchantId());
            return Result.success(info);
        } catch (Exception e) {
            log.error("新增开票信息失败", e);
            return Result.error("新增失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> update(MerchantInvoiceInfo info) {
        try {
            if (info.getId() == null) {
                return Result.error("ID不能为空");
            }
            MerchantInvoiceInfo existing = baseMapper.selectById(info.getId());
            if (existing == null || existing.getDeleted() == 1) {
                return Result.error("开票信息不存在");
            }

            // 企业类型必须填税号
            if (info.getTitleType() != null && info.getTitleType() == 1 && StrUtil.isBlank(info.getTaxNo())) {
                return Result.error("企业开票必须填写税号");
            }

            // 不允许修改商户ID
            info.setMerchantId(null);
            info.setIsDefault(null); // 不允许直接修改默认状态
            baseMapper.updateById(info);

            log.info("更新开票信息成功: id={}", info.getId());
            return Result.success();
        } catch (Exception e) {
            log.error("更新开票信息失败", e);
            return Result.error("更新失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> delete(Long id) {
        try {
            if (id == null) {
                return Result.error("ID不能为空");
            }
            MerchantInvoiceInfo existing = baseMapper.selectById(id);
            if (existing == null || existing.getDeleted() == 1) {
                return Result.error("开票信息不存在");
            }

            // 软删除
            LambdaUpdateWrapper<MerchantInvoiceInfo> wrapper = new LambdaUpdateWrapper<>();
            wrapper.eq(MerchantInvoiceInfo::getId, id)
                    .set(MerchantInvoiceInfo::getDeleted, 1);
            baseMapper.update(null, wrapper);

            // 如果删除的是默认的，将第一条设为默认
            if (existing.getIsDefault() == 1) {
                LambdaQueryWrapper<MerchantInvoiceInfo> queryWrapper = new LambdaQueryWrapper<>();
                queryWrapper.eq(MerchantInvoiceInfo::getMerchantId, existing.getMerchantId())
                        .eq(MerchantInvoiceInfo::getDeleted, 0)
                        .eq(MerchantInvoiceInfo::getStatus, 1)
                        .last("LIMIT 1");
                MerchantInvoiceInfo next = baseMapper.selectOne(queryWrapper);
                if (next != null) {
                    LambdaUpdateWrapper<MerchantInvoiceInfo> updateWrapper = new LambdaUpdateWrapper<>();
                    updateWrapper.eq(MerchantInvoiceInfo::getId, next.getId())
                            .set(MerchantInvoiceInfo::getIsDefault, 1);
                    baseMapper.update(null, updateWrapper);
                }
            }

            log.info("删除开票信息成功: id={}", id);
            return Result.success();
        } catch (Exception e) {
            log.error("删除开票信息失败", e);
            return Result.error("删除失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> setDefault(Long merchantId, Long infoId) {
        try {
            if (merchantId == null || infoId == null) {
                return Result.error("参数不能为空");
            }
            // 验证开票信息存在且属于该商户
            MerchantInvoiceInfo info = baseMapper.selectById(infoId);
            if (info == null || info.getDeleted() == 1) {
                return Result.error("开票信息不存在");
            }
            if (!merchantId.equals(info.getMerchantId())) {
                return Result.error("无权操作");
            }

            // 清除原默认
            LambdaUpdateWrapper<MerchantInvoiceInfo> clearWrapper = new LambdaUpdateWrapper<>();
            clearWrapper.eq(MerchantInvoiceInfo::getMerchantId, merchantId)
                    .set(MerchantInvoiceInfo::getIsDefault, 0);
            baseMapper.update(null, clearWrapper);

            // 设置新默认
            LambdaUpdateWrapper<MerchantInvoiceInfo> setWrapper = new LambdaUpdateWrapper<>();
            setWrapper.eq(MerchantInvoiceInfo::getId, infoId)
                    .set(MerchantInvoiceInfo::getIsDefault, 1);
            baseMapper.update(null, setWrapper);

            log.info("设置默认开票信息成功: merchantId={}, infoId={}", merchantId, infoId);
            return Result.success();
        } catch (Exception e) {
            log.error("设置默认开票信息失败", e);
            return Result.error("设置失败: " + e.getMessage());
        }
    }

    @Override
    public Result<Page<MerchantInvoiceInfo>> getPage(Long merchantId, Integer page, Integer size) {
        try {
            Page<MerchantInvoiceInfo> pageInfo = new Page<>(page, size);
            LambdaQueryWrapper<MerchantInvoiceInfo> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(MerchantInvoiceInfo::getDeleted, 0);
            if (merchantId != null) {
                wrapper.eq(MerchantInvoiceInfo::getMerchantId, merchantId);
            }
            wrapper.orderByDesc(MerchantInvoiceInfo::getIsDefault)
                    .orderByDesc(MerchantInvoiceInfo::getCreateTime);
            dataScopeHelper.applyTo(wrapper);
            Page<MerchantInvoiceInfo> result = baseMapper.selectPage(pageInfo, wrapper);
            return Result.success(result);
        } catch (Exception e) {
            log.error("分页查询开票信息失败", e);
            return Result.error("查询失败: " + e.getMessage());
        }
    }
}
