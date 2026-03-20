package com.mallmanagesystem.notification;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.*;

/**
 * 通知模板注册中心
 * <p>
 * 集中管理所有通知模板定义。新业务模块只需在 {@link #init()} 中添加模板条目即可接入通知系统。
 * </p>
 */
@Slf4j
@Component
public class NotificationTemplateRegistry {

    private final Map<String, NotificationTemplate> templates = new HashMap<String, NotificationTemplate>();

    @PostConstruct
    public void init() {
        // ===== 合同相关 =====
        register(NotificationTemplate.builder()
                .key("CONTRACT_SUBMITTED").type("APPROVAL")
                .titlePattern("合同待审批 - {bizNo}")
                .contentPattern("合同 {bizNo} 已提交审批，请及时处理")
                .linkPattern("/contract/rent?id={bizId}")
                .recipientRoles(Arrays.asList("admin"))
                .notifyCreator(false).priority("NORMAL").bizType("CONTRACT")
                .build());

        register(NotificationTemplate.builder()
                .key("CONTRACT_APPROVED").type("BUSINESS")
                .titlePattern("合同审批通过 - {bizNo}")
                .contentPattern("合同 {bizNo} 已通过审批")
                .linkPattern("/contract/rent?id={bizId}")
                .recipientRoles(Arrays.asList("finance_manager"))
                .notifyCreator(true).priority("NORMAL").bizType("CONTRACT")
                .build());

        register(NotificationTemplate.builder()
                .key("CONTRACT_REJECTED").type("APPROVAL")
                .titlePattern("合同审批驳回 - {bizNo}")
                .contentPattern("合同 {bizNo} 审批被驳回，原因：{comment}")
                .linkPattern("/contract/rent?id={bizId}")
                .recipientRoles(Collections.<String>emptyList())
                .notifyCreator(true).priority("NORMAL").bizType("CONTRACT")
                .build());

        // ===== 账单相关 =====
        register(NotificationTemplate.builder()
                .key("BILL_OVERDUE_BATCH").type("SYSTEM")
                .titlePattern("逾期账单更新")
                .contentPattern("系统检测到新增逾期账单，请及时催收处理")
                .linkPattern("/payment/billing?status=OVERDUE")
                .recipientRoles(Arrays.asList("finance_manager"))
                .notifyCreator(false).priority("HIGH").bizType("BILLING")
                .build());

        register(NotificationTemplate.builder()
                .key("BILL_CONFIRMED").type("BUSINESS")
                .titlePattern("账单已确认 - {bizNo}")
                .contentPattern("账单 {bizNo} 已确认，请及时安排收款")
                .linkPattern("/payment/billing?id={bizId}")
                .recipientRoles(Arrays.asList("finance_manager"))
                .notifyCreator(false).priority("NORMAL").bizType("BILLING")
                .build());

        register(NotificationTemplate.builder()
                .key("BILL_READY_FOR_CONFIRM").type("BUSINESS")
                .titlePattern("账单待确认 - {bizNo}")
                .contentPattern("您有新的账单需要确认，请及时查看")
                .linkPattern("/payment/bill?id={bizId}")
                .recipientRoles(Collections.<String>emptyList())
                .notifyCreator(true).priority("NORMAL").bizType("BILLING")
                .build());

        register(NotificationTemplate.builder()
                .key("BILL_REJECTED").type("APPROVAL")
                .titlePattern("账单审批驳回 - {bizNo}")
                .contentPattern("账单 {bizNo} 审批被驳回，请修改后重新提交")
                .linkPattern("/bill/detail/{bizId}")
                .recipientRoles(Collections.<String>emptyList())
                .notifyCreator(true).priority("NORMAL").bizType("BILLING")
                .build());

        register(NotificationTemplate.builder()
                .key("BILL_MERCHANT_CONFIRMED").type("BUSINESS")
                .titlePattern("商户已确认账单 - {bizNo}")
                .contentPattern("账单 {bizNo} 商户已确认，请及时安排收款")
                .linkPattern("/payment/billing?id={bizId}")
                .recipientRoles(Arrays.asList("finance_manager"))
                .notifyCreator(false).priority("NORMAL").bizType("BILLING")
                .build());

        register(NotificationTemplate.builder()
                .key("BILL_OPERATION_APPROVED").type("APPROVAL")
                .titlePattern("账单待财务审批 - {bizNo}")
                .contentPattern("账单 {bizNo} 营运审批已通过，请财务经理审核")
                .linkPattern("/bill/detail/{bizId}")
                .recipientRoles(Arrays.asList("finance_manager"))
                .notifyCreator(false).priority("NORMAL").bizType("BILLING")
                .build());

        register(NotificationTemplate.builder()
                .key("BILL_APPROVED").type("BUSINESS")
                .titlePattern("账单审批通过 - {bizNo}")
                .contentPattern("账单 {bizNo} 已通过审批")
                .linkPattern("/payment/billing?id={bizId}")
                .recipientRoles(Collections.<String>emptyList())
                .notifyCreator(true).priority("NORMAL").bizType("BILLING")
                .build());

        register(NotificationTemplate.builder()
                .key("INVOICE_REQUEST_SUBMITTED").type("APPROVAL")
                .titlePattern("开票申请待审批 - {bizNo}")
                .contentPattern("开票申请 {bizNo} 已提交，请及时处理")
                .linkPattern("/payment/invoice/request?id={bizId}")
                .recipientRoles(Arrays.asList("finance_manager"))
                .notifyCreator(false).priority("NORMAL").bizType("BILLING")
                .build());

        register(NotificationTemplate.builder()
                .key("INVOICE_ISSUED").type("BUSINESS")
                .titlePattern("发票已开具 - {bizNo}")
                .contentPattern("发票 {bizNo} 已开具，请注意查收")
                .linkPattern("/payment/invoice/record?id={bizId}")
                .recipientRoles(Collections.<String>emptyList())
                .notifyCreator(true).priority("HIGH").bizType("BILLING")
                .build());

        // ===== 装修/开业筹备相关 =====
        register(NotificationTemplate.builder()
                .key("RENOVATION_BLUEPRINT_SUBMITTED").type("APPROVAL")
                .titlePattern("装修图纸待审核 - {bizNo}")
                .contentPattern("{bizNo} 已提交装修图纸，请及时审核")
                .linkPattern("/operation/renovation?id={bizId}")
                .recipientRoles(Arrays.asList("operation_manager"))
                .notifyCreator(false).priority("NORMAL").bizType("RENOVATION")
                .build());

        register(NotificationTemplate.builder()
                .key("RENOVATION_BLUEPRINT_APPROVED").type("BUSINESS")
                .titlePattern("装修图纸审核通过 - {bizNo}")
                .contentPattern("{bizNo} 装修图纸审核通过，可申请核准进场")
                .linkPattern("/operation/renovation?id={bizId}")
                .recipientRoles(Collections.<String>emptyList())
                .notifyCreator(true).priority("NORMAL").bizType("RENOVATION")
                .build());

        register(NotificationTemplate.builder()
                .key("RENOVATION_BLUEPRINT_REJECTED").type("BUSINESS")
                .titlePattern("装修图纸审核驳回 - {bizNo}")
                .contentPattern("{bizNo} 装修图纸审核未通过，请修改后重新提交")
                .linkPattern("/operation/renovation?id={bizId}")
                .recipientRoles(Collections.<String>emptyList())
                .notifyCreator(true).priority("NORMAL").bizType("RENOVATION")
                .build());

        register(NotificationTemplate.builder()
                .key("RENOVATION_ENTRY_APPROVED").type("BUSINESS")
                .titlePattern("进场核准通过 - {bizNo}")
                .contentPattern("{bizNo} 已核准进场，装修工程正式启动")
                .linkPattern("/operation/renovation?id={bizId}")
                .recipientRoles(Arrays.asList("operation_manager"))
                .notifyCreator(false).priority("NORMAL").bizType("RENOVATION")
                .build());

        register(NotificationTemplate.builder()
                .key("RENOVATION_INSPECTION_PASSED").type("BUSINESS")
                .titlePattern("装修验收通过 - {bizNo}")
                .contentPattern("{bizNo} 装修验收通过，进入待开业状态")
                .linkPattern("/operation/renovation?id={bizId}")
                .recipientRoles(Arrays.asList("operation_manager"))
                .notifyCreator(false).priority("NORMAL").bizType("RENOVATION")
                .build());

        register(NotificationTemplate.builder()
                .key("RENOVATION_INSPECTION_FAILED").type("BUSINESS")
                .titlePattern("装修验收驳回 - {bizNo}")
                .contentPattern("{bizNo} 装修验收未通过，请整改后重新提交验收")
                .linkPattern("/operation/renovation?id={bizId}")
                .recipientRoles(Arrays.asList("operation_manager"))
                .notifyCreator(false).priority("NORMAL").bizType("RENOVATION")
                .build());

        register(NotificationTemplate.builder()
                .key("RENOVATION_OPENED").type("BUSINESS")
                .titlePattern("确认开业 - {bizNo}")
                .contentPattern("{bizNo} 已确认开业")
                .linkPattern("/operation/renovation?id={bizId}")
                .recipientRoles(Arrays.asList("operation_manager", "recruitment_manager"))
                .notifyCreator(false).priority("NORMAL").bizType("RENOVATION")
                .build());

        // ===== 意向确认相关 =====
        register(NotificationTemplate.builder()
                .key("INTENTION_SUBMITTED").type("APPROVAL")
                .titlePattern("意向确认待审核 - {bizNo}")
                .contentPattern("意向 {bizNo} 已提交审核，请及时处理")
                .linkPattern("/merchant/intention?id={bizId}")
                .recipientRoles(Arrays.asList("admin", "recruitment_manager"))
                .notifyCreator(false).priority("NORMAL").bizType("INTENTION")
                .build());

        register(NotificationTemplate.builder()
                .key("INTENTION_CONFIRMED").type("APPROVAL")
                .titlePattern("意向确认通过 - {bizNo}")
                .contentPattern("意向 {bizNo} 已通过审核确认")
                .linkPattern("/merchant/intention?id={bizId}")
                .recipientRoles(Collections.<String>emptyList())
                .notifyCreator(true).priority("NORMAL").bizType("INTENTION")
                .build());

        register(NotificationTemplate.builder()
                .key("INTENTION_REJECTED").type("APPROVAL")
                .titlePattern("意向确认驳回 - {bizNo}")
                .contentPattern("意向 {bizNo} 审核被驳回")
                .linkPattern("/merchant/intention?id={bizId}")
                .recipientRoles(Collections.<String>emptyList())
                .notifyCreator(true).priority("NORMAL").bizType("INTENTION")
                .build());

        // ===== 定时任务通知 =====
        register(NotificationTemplate.builder()
                .key("OVERDUE_CONTRACT").type("SYSTEM")
                .titlePattern("合同已逾期 - {bizNo}")
                .contentPattern("合同 {bizNo} 已过期，请及时处理续约或清退事宜")
                .linkPattern("/contract/rent?id={bizId}")
                .recipientRoles(Arrays.asList("recruitment_manager"))
                .notifyCreator(false).priority("HIGH").bizType("CONTRACT")
                .build());

        register(NotificationTemplate.builder()
                .key("OVERDUE_BILL").type("SYSTEM")
                .titlePattern("账单已逾期 - {bizNo}")
                .contentPattern("账单 {bizNo} 已逾期，请及时催收")
                .linkPattern("/payment/billing?id={bizId}")
                .recipientRoles(Arrays.asList("finance_manager"))
                .notifyCreator(false).priority("HIGH").bizType("BILLING")
                .build());

        register(NotificationTemplate.builder()
                .key("EXPIRING_CONTRACT").type("SYSTEM")
                .titlePattern("合同即将到期 - {bizNo}")
                .contentPattern("合同 {bizNo} 即将到期，请提前安排续约事宜")
                .linkPattern("/contract/rent?id={bizId}")
                .recipientRoles(Arrays.asList("recruitment_manager"))
                .notifyCreator(false).priority("NORMAL").bizType("CONTRACT")
                .build());

        register(NotificationTemplate.builder()
                .key("EXPIRING_INTENTION").type("SYSTEM")
                .titlePattern("意向即将到期 - {bizNo}")
                .contentPattern("意向 {bizNo} 即将到期，请及时跟进")
                .linkPattern("/merchant/intention?id={bizId}")
                .recipientRoles(Arrays.asList("recruitment_manager"))
                .notifyCreator(false).priority("NORMAL").bizType("INTENTION")
                .build());

        register(NotificationTemplate.builder()
                .key("OVERDUE_RENOVATION").type("SYSTEM")
                .titlePattern("装修逾期 - {bizNo}")
                .contentPattern("{bizNo} 装修已逾期，请督促施工方加快进度")
                .linkPattern("/operation/renovation?id={bizId}")
                .recipientRoles(Arrays.asList("operation_manager"))
                .notifyCreator(false).priority("HIGH").bizType("RENOVATION")
                .build());

        // ===== 工作流任务通知 =====
        register(NotificationTemplate.builder()
                .key("WORKFLOW_TASK_ASSIGNED").type("APPROVAL")
                .titlePattern("新待办任务 - {bizNo}")
                .contentPattern("您有一个新的审批任务：{bizNo}，请及时处理")
                .linkPattern("/workflow/todo")
                .recipientRoles(Collections.<String>emptyList())
                .notifyCreator(false).priority("NORMAL").bizType("TASK")
                .build());

        // ===== 工单管理 =====
        register(NotificationTemplate.builder()
                .key("WORK_ORDER_CREATED").type("BUSINESS")
                .titlePattern("新工单 - {bizNo}")
                .contentPattern("工单 {bizNo} 已创建，请及时安排处理")
                .linkPattern("/tenant/workorder?id={bizId}")
                .recipientRoles(Arrays.asList("property_supervisor"))
                .notifyCreator(false).priority("NORMAL").bizType("WORK_ORDER")
                .build());

        register(NotificationTemplate.builder()
                .key("WORK_ORDER_ASSIGNED").type("BUSINESS")
                .titlePattern("工单已派单 - {bizNo}")
                .contentPattern("工单 {bizNo} 已指派给您，请及时处理")
                .linkPattern("/tenant/workorder?id={bizId}")
                .recipientRoles(Collections.<String>emptyList())
                .notifyCreator(false).priority("NORMAL").bizType("WORK_ORDER")
                .build());

        register(NotificationTemplate.builder()
                .key("WORK_ORDER_ACCEPTED").type("BUSINESS")
                .titlePattern("工单已接单 - {bizNo}")
                .contentPattern("工单 {bizNo} 已被处理人接单")
                .linkPattern("/tenant/workorder?id={bizId}")
                .recipientRoles(Collections.<String>emptyList())
                .notifyCreator(true).priority("NORMAL").bizType("WORK_ORDER")
                .build());

        register(NotificationTemplate.builder()
                .key("WORK_ORDER_COMPLETED").type("BUSINESS")
                .titlePattern("工单处理完成 - {bizNo}")
                .contentPattern("工单 {bizNo} 已处理完成，等待验收")
                .linkPattern("/tenant/workorder?id={bizId}")
                .recipientRoles(Arrays.asList("property_supervisor"))
                .notifyCreator(true).priority("NORMAL").bizType("WORK_ORDER")
                .build());

        register(NotificationTemplate.builder()
                .key("WORK_ORDER_VERIFIED").type("BUSINESS")
                .titlePattern("工单验收通过 - {bizNo}")
                .contentPattern("工单 {bizNo} 已验收通过")
                .linkPattern("/tenant/workorder?id={bizId}")
                .recipientRoles(Collections.<String>emptyList())
                .notifyCreator(true).priority("NORMAL").bizType("WORK_ORDER")
                .build());

        register(NotificationTemplate.builder()
                .key("WORK_ORDER_URGED").type("SYSTEM")
                .titlePattern("工单催办 - {bizNo}")
                .contentPattern("工单 {bizNo} 收到催办，请尽快处理")
                .linkPattern("/tenant/workorder?id={bizId}")
                .recipientRoles(Collections.<String>emptyList())
                .notifyCreator(false).priority("HIGH").bizType("WORK_ORDER")
                .build());

        register(NotificationTemplate.builder()
                .key("WORK_ORDER_OVERDUE").type("SYSTEM")
                .titlePattern("工单超时 - {bizNo}")
                .contentPattern("工单 {bizNo} 已超过截止时间，请尽快处理")
                .linkPattern("/tenant/workorder?id={bizId}")
                .recipientRoles(Arrays.asList("property_supervisor"))
                .notifyCreator(false).priority("HIGH").bizType("WORK_ORDER")
                .build());

        register(NotificationTemplate.builder()
                .key("WORK_ORDER_CLOSED").type("SYSTEM")
                .titlePattern("工单已关闭 - {bizNo}")
                .contentPattern("工单 {bizNo} 已被关闭")
                .linkPattern("/tenant/workorder?id={bizId}")
                .recipientRoles(Collections.<String>emptyList())
                .notifyCreator(false).priority("NORMAL").bizType("WORK_ORDER")
                .build());

        register(NotificationTemplate.builder()
                .key("WORK_ORDER_APPROVED").type("APPROVAL")
                .titlePattern("工单审批通过 - {bizNo}")
                .contentPattern("工单 {bizNo} 已通过审批，即将自动派单")
                .linkPattern("/tenant/workorder?id={bizId}")
                .recipientRoles(Collections.<String>emptyList())
                .notifyCreator(true).priority("NORMAL").bizType("WORK_ORDER")
                .build());

        register(NotificationTemplate.builder()
                .key("WORK_ORDER_REJECTED").type("APPROVAL")
                .titlePattern("工单审批驳回 - {bizNo}")
                .contentPattern("工单 {bizNo} 审批被驳回")
                .linkPattern("/tenant/workorder?id={bizId}")
                .recipientRoles(Collections.<String>emptyList())
                .notifyCreator(true).priority("NORMAL").bizType("WORK_ORDER")
                .build());

        // === 水电煤抄表 ===
        register(NotificationTemplate.builder()
                .key("METER_READING_ABNORMAL").type("SYSTEM")
                .titlePattern("抄表异常 - {bizNo}")
                .contentPattern("仪表 {bizNo} 抄表数据异常，请及时核查")
                .linkPattern("/operation/utility/reading")
                .recipientRoles(Arrays.asList("operation_manager"))
                .notifyCreator(false).priority("HIGH").bizType("BILLING")
                .build());

        // ===== 合同退场 =====
        register(NotificationTemplate.builder()
                .key("EXIT_SUBMITTED").type("APPROVAL")
                .titlePattern("退场申请待审批 - {bizNo}")
                .contentPattern("退场申请 {bizNo} 已提交审批，请及时处理")
                .linkPattern("/contract/rent?tab=termination")
                .recipientRoles(Arrays.asList("admin", "recruitment_manager"))
                .notifyCreator(false).priority("NORMAL").bizType("CONTRACT")
                .build());

        register(NotificationTemplate.builder()
                .key("EXIT_APPROVED").type("BUSINESS")
                .titlePattern("退场审批通过 - {bizNo}")
                .contentPattern("退场申请 {bizNo} 已全部审批通过，合同已终止")
                .linkPattern("/contract/rent?tab=termination")
                .recipientRoles(Arrays.asList("finance_manager", "recruitment_manager"))
                .notifyCreator(true).priority("NORMAL").bizType("CONTRACT")
                .build());

        register(NotificationTemplate.builder()
                .key("EXIT_REJECTED").type("APPROVAL")
                .titlePattern("退场审批驳回 - {bizNo}")
                .contentPattern("退场申请 {bizNo} 审批被驳回，原因：{comment}")
                .linkPattern("/contract/rent?tab=termination")
                .recipientRoles(Collections.<String>emptyList())
                .notifyCreator(true).priority("NORMAL").bizType("CONTRACT")
                .build());

        // ===== 商户账号 =====
        register(NotificationTemplate.builder()
                .key("MERCHANT_ACCOUNT_CREATED").type("SYSTEM")
                .titlePattern("商户账号已开通")
                .contentPattern("您的商户账号已开通，请使用微信小程序扫码登录。合同编号：{bizNo}")
                .linkPattern("/profile")
                .recipientRoles(Collections.<String>emptyList())
                .notifyCreator(false).priority("HIGH").bizType("CONTRACT")
                .build());

        register(NotificationTemplate.builder()
                .key("MERCHANT_FEATURE_UNLOCKED").type("SYSTEM")
                .titlePattern("功能已解锁 - 铺位已开业")
                .contentPattern("您的铺位已确认开业，销售填报、账单查询等功能已解锁")
                .linkPattern("/")
                .recipientRoles(Collections.<String>emptyList())
                .notifyCreator(false).priority("NORMAL").bizType("RENOVATION")
                .build());

        // ===== 退场通知（商户侧） =====
        register(NotificationTemplate.builder()
                .key("TERMINATION_NOTIFY").type("BUSINESS")
                .titlePattern("退场通知 - {bizNo}")
                .contentPattern("您的铺位已发起退场流程（编号：{bizNo}），请关注退场进度")
                .linkPattern("/pagesOperation/termination/detail?id={bizId}")
                .recipientRoles(Collections.<String>emptyList())
                .notifyCreator(false).priority("HIGH").bizType("CONTRACT")
                .build());

        register(NotificationTemplate.builder()
                .key("TERMINATION_PROGRESS").type("BUSINESS")
                .titlePattern("退场进度更新 - {bizNo}")
                .contentPattern("退场申请 {bizNo} 审批进度已更新，请查看最新状态")
                .linkPattern("/pagesOperation/termination/detail?id={bizId}")
                .recipientRoles(Collections.<String>emptyList())
                .notifyCreator(false).priority("NORMAL").bizType("CONTRACT")
                .build());

        register(NotificationTemplate.builder()
                .key("TERMINATION_COMPLETED").type("BUSINESS")
                .titlePattern("退场已完成 - {bizNo}")
                .contentPattern("退场申请 {bizNo} 已全部审批通过，请配合完成物品交还")
                .linkPattern("/pagesOperation/termination/detail?id={bizId}")
                .recipientRoles(Collections.<String>emptyList())
                .notifyCreator(false).priority("HIGH").bizType("CONTRACT")
                .build());

        // ===== 销售填报 =====
        register(NotificationTemplate.builder()
                .key("SALES_REMIND").type("SYSTEM")
                .titlePattern("销售日报填报提醒")
                .contentPattern("请及时填报今日销售数据")
                .linkPattern("/pagesOperation/sales/index")
                .recipientRoles(Collections.<String>emptyList())
                .notifyCreator(false).priority("NORMAL").bizType("BILLING")
                .build());

        register(NotificationTemplate.builder()
                .key("SALES_APPROVED").type("BUSINESS")
                .titlePattern("销售数据已通过 - {bizNo}")
                .contentPattern("您提交的销售数据（{bizNo}）已审核通过")
                .linkPattern("/pagesOperation/sales/detail?id={bizId}")
                .recipientRoles(Collections.<String>emptyList())
                .notifyCreator(true).priority("NORMAL").bizType("BILLING")
                .build());

        register(NotificationTemplate.builder()
                .key("SALES_REJECTED").type("BUSINESS")
                .titlePattern("销售数据被驳回 - {bizNo}")
                .contentPattern("您提交的销售数据（{bizNo}）被驳回，请修改后重新提交。原因：{comment}")
                .linkPattern("/pagesOperation/sales/detail?id={bizId}")
                .recipientRoles(Collections.<String>emptyList())
                .notifyCreator(true).priority("NORMAL").bizType("BILLING")
                .build());

        log.info("通知模板注册中心初始化完成，已注册 {} 个模板", templates.size());
    }

    /**
     * 注册模板
     */
    public void register(NotificationTemplate template) {
        templates.put(template.getKey(), template);
    }

    /**
     * 根据模板Key获取模板
     */
    public NotificationTemplate getTemplate(String key) {
        return templates.get(key);
    }

    /**
     * 获取所有已注册模板Key
     */
    public Set<String> getAllKeys() {
        return Collections.unmodifiableSet(templates.keySet());
    }
}
