package com.mallmanagesystem.self.service;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfWarehouseDTO;
import com.mallmanagesystem.self.dto.SelfWarehouseQueryDTO;
import com.mallmanagesystem.self.vo.SelfWarehouseVO;

import java.util.List;

/**
 * 自营仓库管理 Service 接口
 *
 * @author system
 * @since 2026-05-04
 */
public interface ISelfWarehouseService {

    /**
     * 创建仓库
     */
    Result<Long> create(SelfWarehouseDTO dto);

    /**
     * 更新仓库
     */
    Result<Void> update(SelfWarehouseDTO dto);

    /**
     * 删除仓库
     */
    Result<Void> delete(Long id);

    /**
     * 查询仓库详情（含库位列表）
     */
    Result<SelfWarehouseVO> detail(Long id);

    /**
     * 分页查询仓库
     */
    Result<PageResult<SelfWarehouseVO>> page(SelfWarehouseQueryDTO dto);

    /**
     * 查询所有启用的仓库（下拉选择用）
     */
    Result<List<SelfWarehouseVO>> listAll();

    /**
     * 更新仓库状态
     */
    Result<Void> updateStatus(Long id, Integer status);

    /**
     * 根据部门ID查询库存地点列表
     */
    Result<List<SelfWarehouseVO>> listByDept(Long deptId);
}
