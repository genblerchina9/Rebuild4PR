#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
为 HT-B1F-010 合同生成完整数据链:
  1. contract_period       — 1条（全周期）
  2. contract_payment_plan — 35条（每月一条，2025-02 ~ 2027-12）
  3. contract_monthly_fee  — 70条（每月两条：固定租金+物业管理费）

数据一致性约束:
  - payment_plan.plan_amount = 固定租金 + 物业管理费 = 48000
  - monthly_fee.payment_plan_id 指向同月的 payment_plan.id
  - monthly_fee.period_id 指向 contract_period.id
  - 2025-02 ~ 2026-03 标记 PAID，2026-04 起标记 PENDING
"""

from datetime import date
import calendar

# ==================== 合同参数 ====================
CONTRACT_ID    = 8000000000000000022
CONTRACT_NO    = 'HT-B1F-010'
MERCHANT_NAME  = '迅捷零售股份有限公司'
BRAND_NAME     = '肯德基'
SHOP_NAME      = '铺位SP-06'

CONTRACT_START = date(2025, 2, 1)
CONTRACT_END   = date(2027, 12, 31)

RENT_CALC      = 'FIXED'
STANDARD_RENT  = 40000.00
MANAGEMENT_FEE = 8000.00
MONTHLY_TOTAL  = STANDARD_RENT + MANAGEMENT_FEE  # 48000
DEPOSIT_AMOUNT = 80000.00
PAYMENT_METHOD = 'MONTHLY'

TODAY = date.today()
PAID_CUTOFF = date(TODAY.year, TODAY.month, 1)  # 当月1号之前=PAID

# ==================== ID 范围（避免与已有数据冲突） ====================
PERIOD_ID       = 7000000000002000001
PLAN_ID_START   = 5100000000002000001
FEE_ID_START    = 6100000000002000001

# ==================== 辅助函数 ====================
def is_paid(month_date):
    """month_date 是当月1号，判断是否在 PAID_CUTOFF 之前"""
    return month_date < PAID_CUTOFF

def fmt(d):
    return d.strftime('%Y-%m-%d')

def next_month(d):
    if d.month == 12:
        return date(d.year + 1, 1, 1)
    return date(d.year, d.month + 1, 1)

# ==================== 1. contract_period ====================
print(f"""-- =====================================================
-- HT-B1F-010 完整数据链修复
-- 合同: {CONTRACT_NO} | {CONTRACT_START} ~ {CONTRACT_END}
-- 租金: {RENT_CALC} {STANDARD_RENT}/月 | 物业: {MANAGEMENT_FEE}/月
-- =====================================================

-- 1. contract_period（租金条款分段）
INSERT INTO contract_period
  (id, contract_id, period_index, period_name, start_date, end_date,
   increase_type, increase_method, increase_value, base_period_id,
   rent_calc_type, rent_standard, rent_unit,
   commission_rate, commission_calc_type, guaranteed_amount,
   payment_method_id, payment_cycle,
   bill_generate_type, bill_generate_month, bill_generate_day,
   payment_due_days, late_fee_enabled, late_fee_type, late_fee_value, late_fee_cap, grace_days,
   status, deleted, create_by, create_time, update_by, update_time, remark)
VALUES
  ({PERIOD_ID}, {CONTRACT_ID}, 1, '第一期', '{fmt(CONTRACT_START)}', '{fmt(CONTRACT_END)}',
   'NONE', 'PERCENT', 0.00, NULL,
   '{RENT_CALC}', {STANDARD_RENT}, 'SQM_MONTHLY',
   NULL, NULL, NULL,
   NULL, '{PAYMENT_METHOD}',
   'CURRENT', NULL, 1,
   15, 1, 'FIXED', 0.05, 0.20, 3,
   1, 0, 'admin', NOW(), NULL, NOW(), NULL);
""")

# ==================== 2. contract_payment_plan ====================
plan_values = []
plan_id = PLAN_ID_START
current = CONTRACT_START
month_index = 0

while current <= CONTRACT_END:
    ym_compact = current.strftime('%Y%m')
    ym_dash = current.strftime('%Y-%m')
    last_day = calendar.monthrange(current.year, current.month)[1]
    month_end = date(current.year, current.month, last_day)
    due_date = date(current.year, current.month, 15)

    paid = is_paid(current)
    status = 'PAID' if paid else 'PENDING'
    paid_amount = MONTHLY_TOTAL if paid else 0.00
    paid_time = f"'{fmt(current.replace(day=10))} 10:00:00'" if paid else 'NULL'
    overdue_days = 0

    plan_values.append(
        f"  ({plan_id}, 'PP-{CONTRACT_NO}-{ym_compact}', 'CONTRACT', "
        f"{CONTRACT_ID}, '{CONTRACT_NO}', "
        f"'{MERCHANT_NAME}', '{BRAND_NAME}', '{SHOP_NAME}', "
        f"1, '{fmt(current)}', '{fmt(current)}', '{fmt(due_date)}', "
        f"'{fmt(current)}', '{fmt(month_end)}', "
        f"{MONTHLY_TOTAL}, {paid_amount}, 0.00, '{status}', "
        f"NULL, NULL, {overdue_days}, {paid_time}, "
        f"0, NULL, NULL, NULL, "
        f"'NONE', 0, 'admin', NOW(), NULL, NOW(), NULL)"
    )

    plan_id += 1
    current = next_month(current)
    month_index += 1

total_months = month_index
print(f"-- 2. contract_payment_plan（{total_months}条）")
print("INSERT INTO contract_payment_plan")
print("  (id, bill_no, fee_source, contract_id, contract_no,")
print("   merchant_name, brand_name, asset_name,")
print("   period_num, bill_date, plan_date, due_date,")
print("   period_start, period_end,")
print("   plan_amount, paid_amount, late_fee_amount, status,")
print("   approval_instance_id, approval_status, overdue_days, paid_time,")
print("   voucher_count, last_voucher_time, payment_channel, merchant_confirmed_time,")
print("   invoice_status, deleted, create_by, create_time, update_by, update_time, remark)")
print("VALUES")
print(',\n'.join(plan_values))
print(";\n")

# ==================== 3. contract_monthly_fee ====================
fee_values = []
fee_id = FEE_ID_START
plan_id = PLAN_ID_START
current = CONTRACT_START

while current <= CONTRACT_END:
    ym_dash = current.strftime('%Y-%m')
    last_day = calendar.monthrange(current.year, current.month)[1]
    month_end = date(current.year, current.month, last_day)
    due_date = date(current.year, current.month, 15)
    days_in_month = last_day

    paid = is_paid(current)
    status = 'PAID' if paid else 'PENDING'

    # Fee 1: 固定租金
    paid_amt_r = STANDARD_RENT if paid else 0
    paid_time = f"'{fmt(current.replace(day=10))} 10:00:00'" if paid else 'NULL'

    fee_values.append(
        f"  ({fee_id}, {CONTRACT_ID}, NULL, 'CONTRACT', 'NORMAL', {PERIOD_ID},\n"
        f"   '{ym_dash}', '{fmt(current)}', '{fmt(month_end)}', 1, {plan_id},\n"
        f"   '{fmt(current)}', '{fmt(due_date)}', NULL, '固定租金', 'FIXED', NULL,\n"
        f"   NULL, NULL, {STANDARD_RENT}, NULL, 0,\n"
        f"   {STANDARD_RENT}, 100.00, {STANDARD_RENT}, 0, 0,\n"
        f"   NULL, NULL, {days_in_month}, {days_in_month},\n"
        f"   '{status}', {paid_amt_r}, {paid_time}, 0,\n"
        f"   'admin', NOW(), NULL, NOW(), NULL,\n"
        f"   NULL, 0, 'NONE', NULL, NULL, NULL)"
    )
    fee_id += 1

    # Fee 2: 物业管理费
    paid_amt_m = MANAGEMENT_FEE if paid else 0

    fee_values.append(
        f"  ({fee_id}, {CONTRACT_ID}, NULL, 'CONTRACT', 'NORMAL', {PERIOD_ID},\n"
        f"   '{ym_dash}', '{fmt(current)}', '{fmt(month_end)}', 1, {plan_id},\n"
        f"   '{fmt(current)}', '{fmt(due_date)}', NULL, '物业管理费', 'FIXED', NULL,\n"
        f"   NULL, NULL, NULL, NULL, 0,\n"
        f"   {MANAGEMENT_FEE}, 100.00, {MANAGEMENT_FEE}, 0, 0,\n"
        f"   NULL, NULL, {days_in_month}, {days_in_month},\n"
        f"   '{status}', {paid_amt_m}, {paid_time}, 0,\n"
        f"   'admin', NOW(), NULL, NOW(), NULL,\n"
        f"   NULL, 0, 'NONE', NULL, NULL, NULL)"
    )
    fee_id += 1
    plan_id += 1
    current = next_month(current)

print(f"-- 3. contract_monthly_fee（{fee_id - FEE_ID_START}条 = {total_months}月 × 2项）")
print("INSERT INTO contract_monthly_fee")
print("  (id, contract_id, renovation_id, fee_source, fee_type, period_id,")
print("   `year_month`, month_start_date, month_end_date, period_num, payment_plan_id,")
print("   bill_date, due_date, fee_item_id, fee_item_name, calc_type, rent_calc_type,")
print("   sales_amount, commission_amount, fixed_rent_amount, guaranteed_amount, commission_settled,")
print("   original_amount, discount_rate, actual_amount, is_free, is_increase_applied,")
print("   increase_rate, increase_type, days_in_month, actual_days,")
print("   status, paid_amount, paid_time, deleted,")
print("   create_by, create_time, update_by, update_time, remark,")
print("   created_by, is_refundable, refund_status, refund_amount, refund_time, refund_remark)")
print("VALUES")
print(',\n'.join(fee_values))
print(";")

# ==================== 4. 更新 merchant_contract 缺失字段 ====================
print(f"""
-- 4. 补齐 merchant_contract 缺失字段
UPDATE merchant_contract SET
  deposit_months = 2,
  dept_id = 2,
  sign_person = '系统管理员',
  sign_person_id = 1,
  sign_company = '北京华茂商业管理有限公司',
  sign_company_ids = '1',
  sales_dept_id = 2042068525905281025,
  sales_dept_name = '肯德基',
  business_type = 'RETAIL',
  business_type_name = '零售',
  category_id = 101,
  category_name = '服装鞋帽',
  sales_collection_method = 'POS',
  payment_collection_type = 'UNIFIED'
WHERE id = {CONTRACT_ID};
""")
