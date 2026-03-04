package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.entity.UtilityMeter;
import com.mallmanagesystem.entity.UtilityMeterReading;
import com.mallmanagesystem.mapper.UtilityMeterMapper;
import com.mallmanagesystem.mapper.UtilityMeterReadingMapper;
import com.mallmanagesystem.service.IMerchantContractService;
import com.mallmanagesystem.service.IUtilityMeterService;
import com.mallmanagesystem.vo.UtilityMeterVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UtilityMeterServiceImpl extends ServiceImpl<UtilityMeterMapper, UtilityMeter> implements IUtilityMeterService {

    private final UtilityMeterReadingMapper readingMapper;
    private final IMerchantContractService contractService;

    @Override
    public Page<UtilityMeterVO> selectPage(Page<UtilityMeterVO> page, String meterType, String meterUsage,
                                            Long buildingId, Long floorId, String status, String keyword) {
        return baseMapper.selectMeterPage(page, meterType, meterUsage, buildingId, floorId, status, keyword);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UtilityMeter createMeter(UtilityMeter meter) {
        // 校验表号唯一
        LambdaQueryWrapper<UtilityMeter> w = new LambdaQueryWrapper<>();
        w.eq(UtilityMeter::getMeterCode, meter.getMeterCode()).eq(UtilityMeter::getDeleted, 0);
        if (this.count(w) > 0) {
            throw BusinessException.badRequest("表号已存在: " + meter.getMeterCode());
        }
        // 自用表必须关联铺位
        if ("PRIVATE".equals(meter.getMeterUsage()) && meter.getShopId() == null) {
            throw BusinessException.badRequest("商户自用表必须关联铺位");
        }
        if (meter.getMultiplier() == null) {
            meter.setMultiplier(BigDecimal.ONE);
        }
        if (meter.getInitialReading() == null) {
            meter.setInitialReading(BigDecimal.ZERO);
        }
        if (meter.getStatus() == null) {
            meter.setStatus("ACTIVE");
        }
        // 自动填充商户信息
        fillContractInfo(meter);
        this.save(meter);
        return meter;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UtilityMeter updateMeter(UtilityMeter meter) {
        UtilityMeter existing = this.getById(meter.getId());
        if (existing == null || existing.getDeleted() == 1) {
            throw BusinessException.notFound("仪表不存在");
        }
        // 表号唯一性校验（排除自身）
        if (meter.getMeterCode() != null && !meter.getMeterCode().equals(existing.getMeterCode())) {
            LambdaQueryWrapper<UtilityMeter> w = new LambdaQueryWrapper<>();
            w.eq(UtilityMeter::getMeterCode, meter.getMeterCode())
             .eq(UtilityMeter::getDeleted, 0)
             .ne(UtilityMeter::getId, meter.getId());
            if (this.count(w) > 0) {
                throw BusinessException.badRequest("表号已存在: " + meter.getMeterCode());
            }
        }
        this.updateById(meter);
        return this.getById(meter.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteMeter(Long id) {
        UtilityMeter meter = this.getById(id);
        if (meter == null) {
            throw BusinessException.notFound("仪表不存在");
        }
        // 检查是否有抄表记录
        LambdaQueryWrapper<UtilityMeterReading> rw = new LambdaQueryWrapper<>();
        rw.eq(UtilityMeterReading::getMeterId, id).eq(UtilityMeterReading::getDeleted, 0);
        long count = readingMapper.selectCount(rw);
        if (count > 0) {
            throw BusinessException.badRequest("该仪表已有抄表记录，无法删除，请停用");
        }
        meter.setDeleted(1);
        this.updateById(meter);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindContract(Long meterId, Long contractId) {
        UtilityMeter meter = this.getById(meterId);
        if (meter == null) {
            throw BusinessException.notFound("仪表不存在");
        }
        meter.setContractId(contractId);
        if (contractId != null) {
            MerchantContract contract = contractService.getById(contractId);
            if (contract != null) {
                meter.setMerchantId(contract.getMerchantId());
            }
        }
        this.updateById(meter);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UtilityMeter replaceMeter(Long oldMeterId, UtilityMeter newMeter, BigDecimal finalReading) {
        UtilityMeter oldMeter = this.getById(oldMeterId);
        if (oldMeter == null || oldMeter.getDeleted() == 1) {
            throw BusinessException.notFound("旧仪表不存在");
        }
        if ("SCRAPPED".equals(oldMeter.getStatus())) {
            throw BusinessException.badRequest("该仪表已报废");
        }

        // 1. 停用旧表
        oldMeter.setStatus("SCRAPPED");
        oldMeter.setRemark((oldMeter.getRemark() != null ? oldMeter.getRemark() + "; " : "")
                + "换表，最终读数: " + finalReading + "，新表号: " + newMeter.getMeterCode());
        this.updateById(oldMeter);

        // 2. 新表继承旧表的关联信息
        if (newMeter.getShopId() == null) newMeter.setShopId(oldMeter.getShopId());
        if (newMeter.getContractId() == null) newMeter.setContractId(oldMeter.getContractId());
        if (newMeter.getMerchantId() == null) newMeter.setMerchantId(oldMeter.getMerchantId());
        if (newMeter.getBuildingId() == null) newMeter.setBuildingId(oldMeter.getBuildingId());
        if (newMeter.getFloorId() == null) newMeter.setFloorId(oldMeter.getFloorId());
        if (newMeter.getMeterType() == null) newMeter.setMeterType(oldMeter.getMeterType());
        if (newMeter.getMeterUsage() == null) newMeter.setMeterUsage(oldMeter.getMeterUsage());
        if (newMeter.getShareMethod() == null) newMeter.setShareMethod(oldMeter.getShareMethod());
        if (newMeter.getShareScope() == null) newMeter.setShareScope(oldMeter.getShareScope());

        // 3. 创建新表
        return this.createMeter(newMeter);
    }

    @Override
    public List<UtilityMeter> getByShopId(Long shopId) {
        if (shopId == null) return Collections.emptyList();
        LambdaQueryWrapper<UtilityMeter> w = new LambdaQueryWrapper<>();
        w.eq(UtilityMeter::getShopId, shopId).eq(UtilityMeter::getDeleted, 0).eq(UtilityMeter::getStatus, "ACTIVE");
        return this.list(w);
    }

    @Override
    public List<UtilityMeter> getPrivateMetersInScope(UtilityMeter publicMeter) {
        if (publicMeter == null || !"PUBLIC".equals(publicMeter.getMeterUsage())) {
            return Collections.emptyList();
        }
        LambdaQueryWrapper<UtilityMeter> w = new LambdaQueryWrapper<>();
        w.eq(UtilityMeter::getMeterType, publicMeter.getMeterType())
         .eq(UtilityMeter::getMeterUsage, "PRIVATE")
         .eq(UtilityMeter::getStatus, "ACTIVE")
         .eq(UtilityMeter::getDeleted, 0)
         .isNotNull(UtilityMeter::getContractId);

        String scope = publicMeter.getShareScope();
        if ("FLOOR".equals(scope) && publicMeter.getFloorId() != null) {
            w.eq(UtilityMeter::getFloorId, publicMeter.getFloorId());
        } else if (publicMeter.getBuildingId() != null) {
            w.eq(UtilityMeter::getBuildingId, publicMeter.getBuildingId());
        }
        return this.list(w);
    }

    private void fillContractInfo(UtilityMeter meter) {
        if (meter.getContractId() != null && meter.getMerchantId() == null) {
            MerchantContract contract = contractService.getById(meter.getContractId());
            if (contract != null) {
                meter.setMerchantId(contract.getMerchantId());
            }
        }
    }
}
