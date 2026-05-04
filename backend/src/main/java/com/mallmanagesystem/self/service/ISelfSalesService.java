package com.mallmanagesystem.self.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.SalesRecord;
import com.mallmanagesystem.self.dto.SelfSalesOrderDTO;
import com.mallmanagesystem.self.dto.SelfSalesOrderQueryDTO;
import com.mallmanagesystem.self.dto.SelfSalesReturnDTO;
import com.mallmanagesystem.self.vo.SelfSalesOrderVO;

/**
 * 自营销售服务接口
 */
public interface ISelfSalesService extends IService<SalesRecord> {

    /**
     * 创建自营销售单
     */
    Result<Long> create(SelfSalesOrderDTO dto);

    /**
     * 修改自营销售单
     */
    Result<Void> update(SelfSalesOrderDTO dto);

    /**
     * 删除自营销售单
     */
    Result<Void> delete(Long id);

    /**
     * 查询自营销售单详情
     */
    Result<SelfSalesOrderVO> detail(Long id);

    /**
     * 分页查询自营销售单
     */
    Result<PageResult<SelfSalesOrderVO>> page(SelfSalesOrderQueryDTO dto);

    /**
     * 确认销售单（出库）
     */
    Result<Void> confirm(Long id);

    /**
     * 取消销售单
     */
    Result<Void> cancel(Long id);

    /**
     * 创建销售退货单
     */
    Result<Long> createReturn(SelfSalesReturnDTO dto);
}
