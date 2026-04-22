#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
为剩余21个租赁合同生成完整数据链:
  1. DELETE 旧数据（monthly_fee, payment_plan）
  2. INSERT contract_period
  3. INSERT contract_payment_plan
  4. INSERT contract_monthly_fee
  5. UPDATE merchant_contract 缺失字段

避免的问题:
  - UTF-8 编码输出
  - rent_unit = 'SQM_MONTHLY'（不是 YUAN_MONTH）
  - bill_generate_type = 'CURRENT'（不是 MONTHLY）
  - contract_period.status = 1（tinyint）
  - payment_plan 的 period_num, bill_date, period_start, period_end 都有值
"""

from datetime import date
import calendar
import sys
import io

# 强制 UTF-8 输出
sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8')

# ==================== 合同数据 ====================
# (id, contract_no, contract_start, contract_end, rent_calc, standard_rent,
#  management_fee, merchant_name, brand_name, shop_name,
#  business_type, business_type_name, category_id, category_name,
#  sales_dept_id, sales_dept_name, deposit_months)
CONTRACTS = [
    # B1F - 零售/服装鞋帽
    (8000000000000000001, 'HT-B1F-001', '2025-01-01', '2027-12-31', 'FIXED', 45000.00, 9000.00,
     '万达商业管理有限公司', '优衣库', '铺位SP-01',
     'RETAIL', '零售', 101, '服装鞋帽',
     2042066018625847297, 'Dior', 3),
    (8000000000000000002, 'HT-B1F-002', '2025-03-01', '2028-02-29', 'FIXED', 35000.00, 6000.00,
     '华为终端有限公司', '华为旗舰店', '铺位SP-02',
     'RETAIL', '零售', 103, '珠宝钟表',
     2042067272630468610, '优衣库', 2),
    (8000000000000000003, 'HT-B1F-003', '2025-06-01', '2028-05-31', 'GUARANTEED_HIGHER', 15000.00, 2400.00,
     '丝芙兰化妆品有限公司', '丝芙兰', '铺位SP-03',
     'RETAIL', '零售', 102, '化妆品',
     2042066655069536258, 'YSL', 2),
    (8000000000000000004, 'HT-B1F-004', '2025-04-01', '2027-03-31', 'FIXED', 12000.00, 2400.00,
     '西贝餐饮管理有限公司', '西贝莜面村', '铺位SP-04',
     'RETAIL', '零售', 105, '家居建材',
     2042067378691833858, 'MUJI', 2),
    (8000000000000000005, 'HT-B1F-005', '2025-01-01', '2027-12-31', 'FIXED', 25000.00, 5000.00,
     '优衣库服饰有限公司', '优衣库', '铺位SP-05',
     'RETAIL', '零售', 101, '服装鞋帽',
     2042066018625847297, 'Dior', 2),
    (8000000000000000006, 'HT-B1F-006', '2025-02-01', '2027-01-31', 'FIXED', 30000.00, 6000.00,
     '星巴克咖啡有限公司', '星巴克', '铺位SP-07',
     'RETAIL', '零售', 101, '服装鞋帽',
     2042068525905281025, '肯德基', 2),
    (8000000000000000007, 'HT-B1F-007', '2024-06-01', '2026-05-31', 'FIXED', 28000.00, 5600.00,
     '海底捞餐饮有限公司', '海底捞', '铺位SP-08',
     'RETAIL', '零售', 101, '服装鞋帽',
     2042067272630468610, '优衣库', 2),
    (8000000000000000008, 'HT-B1F-008', '2025-01-01', '2027-12-31', 'FIXED', 22000.00, 4400.00,
     '屈臣氏个人用品有限公司', '屈臣氏', '铺位SP-09',
     'RETAIL', '零售', 102, '化妆品',
     2042066655069536258, 'YSL', 2),
    (8000000000000000009, 'HT-B1F-009', '2025-03-01', '2028-02-29', 'COMMISSION', 0.00, 4000.00,
     '耐克体育用品有限公司', '耐克', '铺位SP-10',
     'RETAIL', '零售', 101, '服装鞋帽',
     2042066018625847297, 'Dior', 0),
    # 1F - 零售/化妆品
    (8000000000000000010, 'HT-1F-001', '2024-09-01', '2026-08-31', 'FIXED', 18000.00, 3600.00,
     '华为终端有限公司', '华为旗舰店', '铺位SP-02',
     'RETAIL', '零售', 102, '化妆品',
     2042067272630468610, '优衣库', 2),
    (8000000000000000011, 'HT-1F-002', '2025-01-01', '2027-12-31', 'FIXED', 20000.00, 4000.00,
     '优衣库服饰有限公司', '优衣库', '铺位SP-05',
     'RETAIL', '零售', 102, '化妆品',
     2042067272630468610, '优衣库', 2),
    (8000000000000000012, 'HT-1F-003', '2025-02-01', '2028-01-31', 'FIXED', 42000.00, 8400.00,
     '万达商业管理有限公司', '优衣库', '铺位SP-01',
     'RETAIL', '零售', 102, '化妆品',
     2042067378691833858, 'MUJI', 2),
    (8000000000000000013, 'HT-1F-004', '2025-05-01', '2027-04-30', 'FIXED', 15000.00, 3000.00,
     '丝芙兰化妆品有限公司', '丝芙兰', '铺位SP-03',
     'RETAIL', '零售', 102, '化妆品',
     2042066655069536258, 'YSL', 2),
    # 2F - 餐饮/中餐
    (8000000000000000014, 'HT-2F-001', '2025-04-01', '2027-03-31', 'FIXED', 20000.00, 4000.00,
     '西贝餐饮管理有限公司', '西贝莜面村', '铺位SP-04',
     'FOOD', '餐饮', 201, '中餐',
     2042067378691833858, 'MUJI', 2),
    (8000000000000000015, 'HT-2F-002', '2025-02-01', '2028-01-31', 'FIXED', 18000.00, 3600.00,
     '海底捞餐饮有限公司', '海底捞', '铺位SP-08',
     'FOOD', '餐饮', 202, '快餐',
     2042068525905281025, '肯德基', 2),
    (8000000000000000016, 'HT-2F-003', '2025-06-01', '2028-05-31', 'FIXED', 22000.00, 4400.00,
     '星巴克咖啡有限公司', '星巴克', '铺位SP-07',
     'FOOD', '餐饮', 203, '日韩料理',
     2042066018625847297, 'Dior', 2),
    (8000000000000000017, 'HT-2F-004', '2025-03-01', '2027-02-28', 'FIXED', 16000.00, 3200.00,
     '肯德基餐饮有限公司', '肯德基', '铺位SP-10',
     'FOOD', '餐饮', 201, '中餐',
     2042068525905281025, '肯德基', 2),
    (8000000000000000018, 'HT-2F-005', '2025-05-01', '2027-04-30', 'FIXED', 12000.00, 2400.00,
     '必胜客餐饮有限公司', '必胜客', '铺位SP-06',
     'FOOD', '餐饮', 202, '快餐',
     2042067272630468610, '优衣库', 2),
    # 3F - 娱乐/影院 + 保底取高
    (8000000000000000019, 'HT-3F-001', '2025-01-01', '2027-12-31', 'FIXED', 25000.00, 5000.00,
     '万达影院管理有限公司', '万达影院', '铺位SP-01',
     'ENTERTAINMENT', '娱乐', 301, '影院',
     2042066655069536258, 'YSL', 2),
    (8000000000000000020, 'HT-3F-002', '2024-12-01', '2027-11-30', 'GUARANTEED_HIGHER', 55000.00, 11000.00,
     '大玩家娱乐有限公司', '大玩家', '铺位SP-03',
     'ENTERTAINMENT', '娱乐', 303, '电玩城',
     2042067378691833858, 'MUJI', 2),
    # 4F - 服务/教育培训
    (8000000000000000021, 'HT-4F-001', '2025-01-01', '2028-12-31', 'FIXED', 60000.00, 12000.00,
     '新东方教育集团', '新东方', '铺位SP-05',
     'SERVICE', '服务', 402, '教育培训',
     2042068525905281025, '肯德基', 3),
]

TODAY = date.today()
PAID_CUTOFF = date(TODAY.year, TODAY.month, 1)

def fmt(d):
    return d.strftime('%Y-%m-%d')

def next_month(d):
    return date(d.year + 1, 1, 1) if d.month == 12 else date(d.year, d.month + 1, 1)

def months_between(start, end):
    """计算月数列表"""
    months = []
    cur = start
    while cur <= end:
        months.append(cur)
        cur = next_month(cur)
    return months

# ==================== 输出 SQL ====================

# 1. DELETE 旧数据
print("-- =====================================================")
print("-- 剩余21个合同完整数据链修复（UTF-8）")
print("-- =====================================================\n")

print("-- 0. 清理旧数据")
ids_list = ','.join(str(c[0]) for c in CONTRACTS)
print(f"DELETE FROM contract_monthly_fee WHERE contract_id IN ({ids_list});")
print(f"DELETE FROM contract_payment_plan WHERE contract_id IN ({ids_list});")
print(f"DELETE FROM contract_period WHERE contract_id IN ({ids_list});")
print()

# 2. UPDATE merchant_contract 缺失字段
print("-- 1. 补齐 merchant_contract 缺失字段")
print("UPDATE merchant_contract SET")
print("  dept_id = 2,")
print("  sign_person = '系统管理员',")
print("  sign_person_id = 1,")
print("  sign_company = '北京华茂商业管理有限公司',")
print("  sign_company_ids = '1',")
print("  sales_collection_method = 'POS',")
print("  payment_collection_type = 'UNIFIED'")
print(f"WHERE id IN ({ids_list});\n")

# 逐合同 UPDATE 个别字段
print("-- 1b. 逐合同设置业态、分类、销售部门")
for c in CONTRACTS:
    cid, cno, _, _, _, _, _, _, _, _, btype, btype_name, cat_id, cat_name, sd_id, sd_name, dmonths = c
    dm_val = f"deposit_months = {dmonths}," if dmonths else ""
    print(f"UPDATE merchant_contract SET {dm_val} business_type = '{btype}', business_type_name = '{btype_name}', "
          f"category_id = {cat_id}, category_name = '{cat_name}', "
          f"sales_dept_id = {sd_id}, sales_dept_name = '{sd_name}' "
          f"WHERE id = {cid};")
print()

# 特殊合同 UPDATE
print("-- 1c. 特殊合同参数")
print("UPDATE merchant_contract SET commission_rate = 15.00 WHERE id = 8000000000000000009;")
print("UPDATE merchant_contract SET commission_rate = 8.00, guaranteed_amount = 15000.00 WHERE id = 8000000000000000003;")
print("UPDATE merchant_contract SET commission_rate = 6.00, guaranteed_amount = 55000.00 WHERE id = 8000000000000000020;")
print()

# 3. contract_period
print("-- 2. contract_period（每个合同1条）")
period_values = []
for i, c in enumerate(CONTRACTS):
    cid, cno, cs, ce, rcalc, srent, mfee, *_ = c
    pid = 7000000000003000001 + i
    period_values.append(
        f"  ({pid}, {cid}, 1, '第一期', '{cs}', '{ce}',\n"
        f"   'NONE', 'PERCENT', 0.00, NULL,\n"
        f"   '{rcalc}', {srent}, 'SQM_MONTHLY',\n"
        f"   NULL, NULL, NULL,\n"
        f"   NULL, 'MONTHLY',\n"
        f"   'CURRENT', NULL, 1,\n"
        f"   15, 1, 'FIXED', 0.05, 0.20, 3,\n"
        f"   1, 0, 'admin', NOW(), NULL, NOW(), NULL)"
    )
print("INSERT INTO contract_period")
print("  (id, contract_id, period_index, period_name, start_date, end_date,")
print("   increase_type, increase_method, increase_value, base_period_id,")
print("   rent_calc_type, rent_standard, rent_unit,")
print("   commission_rate, commission_calc_type, guaranteed_amount,")
print("   payment_method_id, payment_cycle,")
print("   bill_generate_type, bill_generate_month, bill_generate_day,")
print("   payment_due_days, late_fee_enabled, late_fee_type, late_fee_value, late_fee_cap, grace_days,")
print("   status, deleted, create_by, create_time, update_by, update_time, remark)")
print("VALUES")
print(',\n'.join(period_values))
print(";\n")

# 4. contract_payment_plan + contract_monthly_fee（逐合同生成）
print("-- 3 & 4. contract_payment_plan + contract_monthly_fee")
all_plan_values = []
all_fee_values = []

plan_id = 5100000000003000001
fee_id = 6100000000003000001

for i, c in enumerate(CONTRACTS):
    cid, cno, cs, ce, rcalc, srent, mfee, mname, bname, sname, *_ = c
    period_id = 7000000000003000001 + i
    cs_date = date.fromisoformat(cs)
    ce_date = date.fromisoformat(ce)

    # COMMISSION 特殊：月费基于抽成，这里简化为固定金额+抽成费项
    # GUARANTEED_HIGHER：固定租金+保底+可能抽成

    monthly_total = srent + mfee  # 对于 COMMISSION (srent=0)，只有 mfee

    for month_date in months_between(cs_date, ce_date):
        ym_compact = month_date.strftime('%Y%m')
        ym_dash = month_date.strftime('%Y-%m')
        last_day = calendar.monthrange(month_date.year, month_date.month)[1]
        month_end = date(month_date.year, month_date.month, last_day)
        due_date = date(month_date.year, month_date.month, 15)

        paid = month_date < PAID_CUTOFF
        status = 'PAID' if paid else 'PENDING'
        paid_amount = monthly_total if paid else 0.00
        paid_time = f"'{fmt(month_date.replace(day=10))} 10:00:00'" if paid else 'NULL'

        # payment_plan
        all_plan_values.append(
            f"  ({plan_id}, 'PP-{cno}-{ym_compact}', 'CONTRACT', "
            f"{cid}, '{cno}', "
            f"'{mname}', '{bname}', '{sname}', "
            f"1, '{fmt(month_date)}', '{fmt(month_date)}', '{fmt(due_date)}', "
            f"'{fmt(month_date)}', '{fmt(month_end)}', "
            f"{monthly_total}, {paid_amount}, 0.00, '{status}', "
            f"NULL, NULL, 0, {paid_time}, "
            f"0, NULL, NULL, NULL, "
            f"'NONE', 0, 'admin', NOW(), NULL, NOW(), NULL)"
        )

        # Fee 1: 固定租金（COMMISSION 合同没有固定租金）
        if rcalc != 'COMMISSION':
            paid_r = srent if paid else 0
            all_fee_values.append(
                f"  ({fee_id}, {cid}, NULL, 'CONTRACT', 'NORMAL', {period_id},\n"
                f"   '{ym_dash}', '{fmt(month_date)}', '{fmt(month_end)}', 1, {plan_id},\n"
                f"   '{fmt(month_date)}', '{fmt(due_date)}', NULL, '固定租金', 'FIXED', NULL,\n"
                f"   NULL, NULL, {srent}, NULL, 0,\n"
                f"   {srent}, 100.00, {srent}, 0, 0,\n"
                f"   NULL, NULL, {last_day}, {last_day},\n"
                f"   '{status}', {paid_r}, {paid_time}, 0,\n"
                f"   'admin', NOW(), NULL, NOW(), NULL,\n"
                f"   NULL, 0, 'NONE', NULL, NULL, NULL)"
            )
            fee_id += 1

        # Fee 2: 物业管理费
        paid_m = mfee if paid else 0
        all_fee_values.append(
            f"  ({fee_id}, {cid}, NULL, 'CONTRACT', 'NORMAL', {period_id},\n"
            f"   '{ym_dash}', '{fmt(month_date)}', '{fmt(month_end)}', 1, {plan_id},\n"
            f"   '{fmt(month_date)}', '{fmt(due_date)}', NULL, '物业管理费', 'FIXED', NULL,\n"
            f"   NULL, NULL, NULL, NULL, 0,\n"
            f"   {mfee}, 100.00, {mfee}, 0, 0,\n"
            f"   NULL, NULL, {last_day}, {last_day},\n"
            f"   '{status}', {paid_m}, {paid_time}, 0,\n"
            f"   'admin', NOW(), NULL, NOW(), NULL,\n"
            f"   NULL, 0, 'NONE', NULL, NULL, NULL)"
        )
        fee_id += 1

        # Fee 3: 抽成租金（COMMISSION 和 GUARANTEED_HIGHER 合同）
        if rcalc in ('COMMISSION', 'GUARANTEED_HIGHER'):
            # 简化：固定抽成金额作为测试数据
            commission_amt = srent if rcalc == 'GUARANTEED_HIGHER' else 8000
            paid_c = commission_amt if paid else 0
            all_fee_values.append(
                f"  ({fee_id}, {cid}, NULL, 'CONTRACT', 'NORMAL', {period_id},\n"
                f"   '{ym_dash}', '{fmt(month_date)}', '{fmt(month_end)}', 1, {plan_id},\n"
                f"   '{fmt(month_date)}', '{fmt(due_date)}', NULL, '抽成租金', 'COMMISSION', NULL,\n"
                f"   NULL, {commission_amt}, NULL, NULL, 0,\n"
                f"   {commission_amt}, 100.00, {commission_amt}, 0, 0,\n"
                f"   NULL, NULL, {last_day}, {last_day},\n"
                f"   '{status}', {paid_c}, {paid_time}, 0,\n"
                f"   'admin', NOW(), NULL, NOW(), NULL,\n"
                f"   NULL, 0, 'NONE', NULL, NULL, NULL)"
            )
            fee_id += 1

        plan_id += 1

# 输出 payment_plan
print(f"-- {len(all_plan_values)} 条 payment_plan")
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
print(',\n'.join(all_plan_values))
print(";\n")

# 输出 monthly_fee
print(f"-- {len(all_fee_values)} 条 monthly_fee")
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
print(',\n'.join(all_fee_values))
print(";")

# 统计
print(f"\n-- =====================================================")
print(f"-- 统计: {len(CONTRACTS)} 个合同")
print(f"--   contract_period: {len(period_values)} 条")
print(f"--   contract_payment_plan: {len(all_plan_values)} 条")
print(f"--   contract_monthly_fee: {len(all_fee_values)} 条")
print(f"-- =====================================================")
