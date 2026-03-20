package com.mallmanagesystem.mapper;

import com.mallmanagesystem.vo.TodoItemVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * 工作台数据聚合Mapper
 */
@Mapper
public interface DashboardMapper {

    // ============ 待办聚合查询 ============

    /** 查询即将到期合同（30天内）*/
    List<TodoItemVO> selectExpiringContracts(@Param("days") int days, @Param("offset") long offset, @Param("size") long size);
    long countExpiringContracts(@Param("days") int days);

    /** 查询已逾期合同 */
    List<TodoItemVO> selectOverdueContracts(@Param("offset") long offset, @Param("size") long size);
    long countOverdueContracts();

    /** 查询待审批合同（仅返回当前用户被分配的审批任务） */
    List<TodoItemVO> selectPendingApprovalContracts(@Param("userId") Long userId, @Param("offset") long offset, @Param("size") long size);
    long countPendingApprovalContracts(@Param("userId") Long userId);

    /** 查询被驳回合同（仅返回当前用户提交的被驳回合同） */
    List<TodoItemVO> selectRejectedContracts(@Param("userId") Long userId, @Param("offset") long offset, @Param("size") long size);
    long countRejectedContracts(@Param("userId") Long userId);

    /** 查询逾期账单 */
    List<TodoItemVO> selectOverdueBills(@Param("offset") long offset, @Param("size") long size);
    long countOverdueBills();

    /** 查询被驳回账单（仅返回当前用户提交的被驳回账单） */
    List<TodoItemVO> selectRejectedBills(@Param("userId") Long userId, @Param("offset") long offset, @Param("size") long size);
    long countRejectedBills(@Param("userId") Long userId);

    /** 查询即将到期的意向 */
    List<TodoItemVO> selectExpiringIntentions(@Param("days") int days, @Param("offset") long offset, @Param("size") long size);
    long countExpiringIntentions(@Param("days") int days);

    /** 查询逾期未开业的装修 */
    List<TodoItemVO> selectOverdueRenovations(@Param("offset") long offset, @Param("size") long size);
    long countOverdueRenovations();

    /** 查询待完成任务（含逾期） */
    List<TodoItemVO> selectPendingTasks(@Param("assignedTo") String assignedTo, @Param("offset") long offset, @Param("size") long size);
    long countPendingTasks(@Param("assignedTo") String assignedTo);

    /** 物业待办：指派给当前用户的工单（ASSIGNED/PROCESSING） */
    List<TodoItemVO> selectAssignedWorkOrders(@Param("userId") Long userId, @Param("offset") long offset, @Param("size") long size);
    long countAssignedWorkOrders(@Param("userId") Long userId);

    /** 工作流待办：指派给当前用户的所有待处理审批任务 */
    List<TodoItemVO> selectWorkflowPendingTasks(@Param("userId") Long userId, @Param("offset") long offset, @Param("size") long size);
    long countWorkflowPendingTasks(@Param("userId") Long userId);

    // ============ KPI 统计 ============

    /** 招商KPI：签约率 = 已签合同数 / 总铺位数 */
    BigDecimal selectSigningRate();

    /** 招商KPI：活跃意向数 */
    int selectActiveIntentionCount();

    /** 招商KPI：本月新增合同数 */
    int selectNewContractsThisMonth();

    /** 招商KPI：空置铺位数 */
    int selectVacantShopCount();

    /** 招商KPI：总铺位数 */
    int selectTotalShopCount();

    /** 财务KPI：本月应收金额 */
    BigDecimal selectMonthlyReceivable();

    /** 财务KPI：本月已收金额 */
    BigDecimal selectMonthlyReceived();

    /** 财务KPI：逾期欠款总额 */
    BigDecimal selectOverdueAmount();

    /** 运营KPI：营业中商户数 */
    int selectOperatingMerchantCount();

    /** 运营KPI：装修中数量 */
    int selectRenovatingCount();

    /** 运营KPI：开业率 */
    BigDecimal selectOpeningRate();

    /** 物业KPI：待处理工单数（PENDING状态） */
    int selectPendingWorkOrderCount();

    /** 物业KPI：紧急工单数（未关闭） */
    int selectUrgentWorkOrderCount();

    /** 物业KPI：今日新建工单数 */
    int selectTodayWorkOrderCount();

    /** 物业KPI：超时工单数 */
    int selectOverdueWorkOrderCount();

    // ============ 商户KPI & 待办 ============

    /** 商户KPI：本月销售额（所有已审核+待审核的填报） */
    BigDecimal selectMerchantSalesMonth(@Param("merchantId") Long merchantId);

    /** 商户KPI：今日销售额 */
    BigDecimal selectMerchantSalesToday(@Param("merchantId") Long merchantId);

    /** 商户KPI：待缴/逾期账单数 */
    int selectMerchantPendingPaymentCount(@Param("merchantId") Long merchantId);

    /** 商户KPI：装修/开业状态（取最新一条装修记录） */
    String selectMerchantRenovationStatus(@Param("merchantId") Long merchantId);

    /** 商户待办：逾期&待缴账单 */
    List<TodoItemVO> selectMerchantOverdueBills(@Param("merchantId") Long merchantId, @Param("offset") long offset, @Param("size") long size);
    long countMerchantOverdueBills(@Param("merchantId") Long merchantId);

    /** 商户待办：即将到期账单（30天内） */
    List<TodoItemVO> selectMerchantUpcomingBills(@Param("merchantId") Long merchantId, @Param("offset") long offset, @Param("size") long size);
    long countMerchantUpcomingBills(@Param("merchantId") Long merchantId);
}
