package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.dto.ProductSaveDTO;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.entity.MerchantProduct;
import com.mallmanagesystem.entity.MerchantProductSku;
import com.mallmanagesystem.joint.entity.JointContract;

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
                                          Long categoryId, String productType, Integer status,
                                          String businessMode);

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

    /**
     * 联营合同审批通过时，自动按扣率设置批量建档商品
     *
     * 规则：
     * 1. 默认商品：按合同 defaultCommissionRate 创建
     * 2. 扣率商品：按 JointCommissionRate 的 rateGroup 去重，每组创建一个商品
     * 3. 所有商品 productType = "JOINT"
     */
    List<MerchantProduct> generateProductsForJoint(JointContract contract);

    // ========== SKU管理 ==========

    /**
     * 查询商品的SKU列表
     */
    List<MerchantProductSku> getSkuList(Long productId);

    /**
     * 保存SKU列表（全量覆盖）
     */
    void saveSkuList(Long productId, List<ProductSaveDTO.SkuItem> skuItems);

    /**
     * 根据维度配置自动生成SKU
     */
    List<MerchantProductSku> generateSkus(Long productId, String dim1Name, List<String> dim1Values,
                                                  String dim2Name, List<String> dim2Values);

    /**
     * 审核商品
     */
    void approveProduct(Long id);
}
