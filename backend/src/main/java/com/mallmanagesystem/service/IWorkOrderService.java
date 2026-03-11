package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.dto.WorkOrderAssignDTO;
import com.mallmanagesystem.dto.WorkOrderCreateDTO;
import com.mallmanagesystem.dto.WorkOrderProcessDTO;
import com.mallmanagesystem.dto.WorkOrderVerifyDTO;
import com.mallmanagesystem.entity.WorkOrder;
import com.mallmanagesystem.vo.WorkOrderStatisticsVO;
import com.mallmanagesystem.vo.WorkOrderVO;

/**
 * 工单服务接口
 *
 * @author system
 * @since 2026-03-03
 */
public interface IWorkOrderService extends IService<WorkOrder> {

    /** 创建工单 */
    WorkOrder createOrder(WorkOrderCreateDTO dto);

    /** 创建匿名工单(顾客扫码) */
    WorkOrder createPublicOrder(WorkOrderCreateDTO dto);

    /** 编辑工单(仅PENDING) */
    void updateOrder(Long id, WorkOrderCreateDTO dto);

    /** 删除工单(仅PENDING) */
    void deleteOrder(Long id);

    /** 手动派单 */
    void assignOrder(Long id, WorkOrderAssignDTO dto);

    /** 自动派单 */
    void autoAssignOrder(Long id);

    /** 放入抢单池 */
    void putToPool(Long id);

    /** 接单 */
    void acceptOrder(Long id);

    /** 添加处理记录 */
    void addProcessLog(Long id, WorkOrderProcessDTO dto);

    /** 完成处理 */
    void completeOrder(Long id, WorkOrderProcessDTO dto);

    /** 验收 */
    void verifyOrder(Long id, WorkOrderVerifyDTO dto);

    /** 关闭归档 */
    void closeOrder(Long id);

    /** 转单 */
    void transferOrder(Long id, WorkOrderAssignDTO dto);

    /** 挂起 */
    void suspendOrder(Long id, String remark);

    /** 恢复 */
    void resumeOrder(Long id);

    /** 催办 */
    void urgeOrder(Long id);

    /** 认领(抢单) */
    void claimOrder(Long id);

    /** 提交审批 */
    void submitForApproval(Long id);

    /** 撤回工单(仅创建者可操作，状态须为PENDING) */
    void cancelOrder(Long id);

    /** 强制关闭工单(创建者/处理人/管理员可操作，任意状态) */
    void forceCloseOrder(Long id, String remark);

    /** 分页查询 */
    PageResult<WorkOrder> getPage(int page, int size, String orderType, String status,
                                  String priority, String keyword,
                                  String startTime, String endTime,
                                  Long assignedTo, Long creatorId);

    /** 按创建者和来源分页查询 */
    PageResult<WorkOrder> getPageByCreatorAndSource(int page, int size, Long creatorId, String sources);

    /** 工单详情 */
    WorkOrderVO getDetail(Long id);

    /** 统计数据 */
    WorkOrderStatisticsVO getStatistics();

    /** 匿名查询(通过查询码) */
    WorkOrderVO getByQueryCode(String queryCode);
}
