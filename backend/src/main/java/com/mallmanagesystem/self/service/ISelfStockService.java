package com.mallmanagesystem.self.service;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfStockBatchQueryDTO;
import com.mallmanagesystem.self.dto.SelfStockRealtimeQueryDTO;
import com.mallmanagesystem.self.vo.SelfStockBatchVO;
import com.mallmanagesystem.self.vo.SelfStockNegativeVO;
import com.mallmanagesystem.self.vo.SelfStockRealtimeVO;
import com.mallmanagesystem.self.vo.SelfStockVO;
import com.mallmanagesystem.self.vo.ReturnBatchVO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 自营库存核心操作 Service 接口
 * <p>
 * 提供库存增减和批次管理，供 InboundService / ReturnService 调用。
 *
 * @author system
 * @since 2026-05-04
 */
public interface ISelfStockService {

    /**
     * 增加库存（入库时调用）
     *
     * @param orgId        组织ID
     * @param deptId       部门ID（可为null，null时从仓库自动获取）
     * @param warehouseId  仓库ID
     * @param skuId        SKU ID
     * @param qty          入库数量
     * @param unitCost     单位成本
     * @param batchNo      批次号
     * @param inboundId    入库单ID
     * @param inboundItemId 入库单明细ID
     * @param inboundDate  入库日期
     */
    void increaseStock(Long orgId, Long deptId, Long warehouseId, Long skuId,
                       int qty, BigDecimal unitCost, String batchNo,
                       Long inboundId, Long inboundItemId, LocalDate inboundDate);

    /**
     * 增加库存（含批次类型、保质期）
     */
    void increaseStock(Long orgId, Long deptId, Long warehouseId, Long skuId,
                       int qty, BigDecimal unitCost, String batchNo,
                       Long inboundId, Long inboundItemId, LocalDate inboundDate,
                       String batchType, LocalDate productionDate,
                       LocalDate expiryDate, Long supplierId);

    /**
     * 增加库存（含税率）
     */
    void increaseStock(Long orgId, Long deptId, Long warehouseId, Long skuId,
                       int qty, BigDecimal unitCost, String batchNo,
                       Long inboundId, Long inboundItemId, LocalDate inboundDate,
                       String batchType, LocalDate productionDate,
                       LocalDate expiryDate, Long supplierId, BigDecimal taxRate);

    /**
     * 减少库存（退货/出库时调用）
     *
     * @param orgId       组织ID
     * @param deptId      部门ID（可为null，null时从仓库自动获取）
     * @param warehouseId 仓库ID
     * @param skuId       SKU ID
     * @param qty         减少数量
     * @param unitCost    单位成本
     * @param batchNo     批次号（可为null，null时自动匹配最新活跃批次）
     */
    void decreaseStock(Long orgId, Long deptId, Long warehouseId, Long skuId,
                       int qty, BigDecimal unitCost, String batchNo);

    /**
     * 查询库存列表（可按仓库、SKU筛选）
     *
     * @param warehouseId 仓库ID（可选）
     * @param skuId       SKU ID（可选）
     * @return 库存VO列表
     */
    Result<List<SelfStockVO>> queryStock(Long warehouseId, Long skuId);

    /**
     * 查询批次列表（可按仓库、SKU筛选）
     *
     * @param warehouseId 仓库ID（可选）
     * @param skuId       SKU ID（可选）
     * @return 批次VO列表
     */
    Result<List<SelfStockBatchVO>> queryBatches(Long warehouseId, Long skuId);

    /**
     * 分页查询实时库存（支持仓库、SKU、状态等筛选）
     *
     * @param queryDTO 查询条件
     * @return 实时库存分页结果
     */
    Result<PageResult<SelfStockRealtimeVO>> queryStockPage(SelfStockRealtimeQueryDTO queryDTO);

    /**
     * 分页查询库存批次（支持仓库、SKU、批次号等筛选）
     *
     * @param queryDTO 查询条件
     * @return 批次分页结果
     */
    Result<PageResult<SelfStockBatchVO>> queryBatchPage(SelfStockBatchQueryDTO queryDTO);

    /**
     * 查询负库存列表（库存数量 < 0）
     *
     * @param orgId 组织ID（可选）
     * @return 负库存列表
     */
    Result<List<SelfStockNegativeVO>> queryNegativeStock(Long orgId);

    /**
     * 查询库存详情（指定仓库 + SKU）
     *
     * @param warehouseId 仓库ID
     * @param skuId       SKU ID
     * @return 实时库存详情
     */
    Result<SelfStockRealtimeVO> queryStockDetail(Long warehouseId, Long skuId);

    /**
     * 根据合同+SKU查询可用于退货的批次列表
     *
     * @param contractId 合同ID
     * @param skuIds     SKU ID列表（可选，为空时查询该合同下所有SKU的可用批次）
     * @return 可用批次列表
     */
    List<ReturnBatchVO> getAvailableBatchesForReturn(Long contractId, List<Long> skuIds);
}
