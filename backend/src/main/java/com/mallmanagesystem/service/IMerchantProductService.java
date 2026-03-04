package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.dto.ProductSaveDTO;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.entity.MerchantProduct;

import java.util.List;

/**
 * 商品主数据服务接口
 */
public interface IMerchantProductService extends IService<MerchantProduct> {

    /**
     * 合同生效时自动建档默认商品（幂等）
     * 同时创建商品主数据 + 合同绑定记录
     */
    MerchantProduct generateDefaultProduct(MerchantContract contract);

    /**
     * 获取合同下的默认商品（兼容旧接口，内部查绑定表）
     */
    MerchantProduct getDefaultByContractId(Long contractId);

    /**
     * 分页查询商品主数据列表
     */
    PageResult<MerchantProduct> pageList(Integer page, Integer size, String keyword,
                                          Long categoryId, String productType, Integer status);

    /**
     * 手动新增商品（仅自然属性）
     */
    boolean addProduct(MerchantProduct product);

    /**
     * 批量新增商品（表格行内录入）
     */
    int batchAddProducts(List<MerchantProduct> products);

    /**
     * 编辑商品
     */
    boolean updateProduct(MerchantProduct product);

    /**
     * 删除商品（校验绑定关系+销售关联）
     */
    boolean removeProducts(List<Long> ids);

    /**
     * 生成商品编码（全局自增 PRD-XXXXXX）
     */
    String generateProductCode();

    /**
     * 统一保存（自然属性 + 可选绑定），一个事务
     * 新增时创建商品 + 绑定；编辑时更新商品 + 更新/创建绑定
     */
    MerchantProduct saveWithBinding(ProductSaveDTO dto);

    /**
     * 批量统一保存
     */
    int batchSaveWithBinding(List<ProductSaveDTO> dtoList);
}
