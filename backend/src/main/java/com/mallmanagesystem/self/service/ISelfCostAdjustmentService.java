package com.mallmanagesystem.self.service;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfCostAdjustmentDTO;
import com.mallmanagesystem.self.dto.SelfCostAdjustmentQueryDTO;
import com.mallmanagesystem.self.entity.SelfCostAdjustment;
import com.mallmanagesystem.self.vo.SelfCostAdjustmentVO;
import com.baomidou.mybatisplus.extension.service.IService;

public interface ISelfCostAdjustmentService extends IService<SelfCostAdjustment> {
    Result<Long> create(SelfCostAdjustmentDTO dto);
    Result<Long> createInternal(SelfCostAdjustment entity);
    Result<SelfCostAdjustmentVO> detail(Long id);
    Result<PageResult<SelfCostAdjustmentVO>> page(SelfCostAdjustmentQueryDTO dto);
    Result<Void> confirm(Long id);
    Result<Void> delete(Long id);
}
