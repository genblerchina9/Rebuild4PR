package com.mallmanagesystem.self.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.self.entity.SelfStockBatch;
import com.mallmanagesystem.self.vo.ReturnBatchVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SelfStockBatchMapper extends BaseMapper<SelfStockBatch> {

    /**
     * 根据合同+SKU查询可用于退货的批次列表
     *
     * @param contractId 合同ID
     * @param skuIds     SKU ID列表（可选，为空时查询该合同下所有SKU的可用批次）
     * @return 可用批次列表
     */
    List<ReturnBatchVO> selectAvailableBatchesForReturn(@Param("contractId") Long contractId,
                                                        @Param("skuIds") List<Long> skuIds);
}
