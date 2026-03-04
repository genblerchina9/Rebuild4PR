package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.MerchantProductContract;

import java.util.List;

/**
 * 商品-合同绑定服务接口
 */
public interface IMerchantProductContractService extends IService<MerchantProductContract> {

    /**
     * 绑定商品到合同
     */
    boolean bindProduct(MerchantProductContract binding);

    /**
     * 解绑（校验是否有销售记录）
     */
    boolean unbindProduct(Long id);

    /**
     * 合同商品绑定列表
     */
    List<MerchantProductContract> listByContractId(Long contractId);

    /**
     * 合同默认商品绑定（兼容现有调用）
     */
    MerchantProductContract getDefaultByContractId(Long contractId);

    /**
     * 更新绑定业务属性
     */
    boolean updateBinding(MerchantProductContract binding);

    /**
     * 商品的所有合同绑定列表
     */
    List<MerchantProductContract> listByProductId(Long productId);
}
