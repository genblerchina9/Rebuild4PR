package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.MerchantInvoiceInfo;

import java.util.List;

/**
 * 商户开票信息服务接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-16
 */
public interface IMerchantInvoiceInfoService extends IService<MerchantInvoiceInfo> {

    /**
     * 获取商户的开票信息列表
     *
     * @param merchantId 商户ID
     * @return 开票信息列表
     */
    Result<List<MerchantInvoiceInfo>> getListByMerchantId(Long merchantId);

    /**
     * 根据合同ID获取商户开票信息列表
     *
     * @param contractId 合同ID
     * @return 开票信息列表
     */
    Result<List<MerchantInvoiceInfo>> getListByContractId(Long contractId);

    /**
     * 获取商户的默认开票信息
     *
     * @param merchantId 商户ID
     * @return 默认开票信息
     */
    Result<MerchantInvoiceInfo> getDefaultByMerchantId(Long merchantId);

    /**
     * 新增开票信息
     *
     * @param info 开票信息
     * @return 操作结果
     */
    Result<MerchantInvoiceInfo> add(MerchantInvoiceInfo info);

    /**
     * 更新开票信息
     *
     * @param info 开票信息
     * @return 操作结果
     */
    Result<Void> update(MerchantInvoiceInfo info);

    /**
     * 删除开票信息
     *
     * @param id 开票信息ID
     * @return 操作结果
     */
    Result<Void> delete(Long id);

    /**
     * 设置默认开票信息
     *
     * @param merchantId 商户ID
     * @param infoId     开票信息ID
     * @return 操作结果
     */
    Result<Void> setDefault(Long merchantId, Long infoId);

    /**
     * 分页查询（后台管理用）
     *
     * @param merchantId 商户ID（可选）
     * @param page       页码
     * @param size       每页大小
     * @return 分页结果
     */
    Result<Page<MerchantInvoiceInfo>> getPage(Long merchantId, Integer page, Integer size);
}
