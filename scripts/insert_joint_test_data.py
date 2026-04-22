# -*- coding: utf-8 -*-
"""Insert joint contract and settlement test data"""
import pymysql
import sys

conn = pymysql.connect(
    host='124.222.222.13',
    port=6603,
    database='mall_manage_system_test',
    user='SYSTEM',
    password='alayadata123',
    charset='utf8mb4',
    connect_timeout=30
)

try:
    cursor = conn.cursor()

    # ===== 1. joint_contract =====
    contracts = [
        # 合同1: 迅销(UNIQLO) - COMMISSION纯扣率 - EFFECTIVE
        """INSERT INTO joint_contract
        (id, contract_no, manual_no, merchant_id, merchant_name, business_type, business_type_name,
         main_brand, start_date, end_date, opening_date,
         settlement_mode, settlement_day, default_commission_rate,
         sign_department, sign_date, status, contract_type, remark, deleted,
         create_by, create_time, update_time)
        VALUES
        (3000000000000000001, 'JT2026030001', 'MANUAL-001',
         1895100001000000001, '迅销（中国）商贸有限公司', 'APPAREL', '服装',
         'UNIQLO', '2025-07-01', '2026-06-30', '2025-07-15',
         'COMMISSION', 31, 15.00,
         '招商部', '2025-06-20', 'EFFECTIVE', 'NEW', NULL, 0,
         'admin', NOW(), NOW())""",

        # 合同2: 丝芙兰(SEPHORA) - SALES_GUARANTEE销售保底 - EFFECTIVE
        """INSERT INTO joint_contract
        (id, contract_no, manual_no, merchant_id, merchant_name, business_type, business_type_name,
         main_brand, start_date, end_date, opening_date,
         settlement_mode, settlement_day, default_commission_rate,
         sign_department, sign_date, status, contract_type, remark, deleted,
         create_by, create_time, update_time)
        VALUES
        (3000000000000000002, 'JT2026030002', 'MANUAL-002',
         1895100001000000002, '丝芙兰（上海）化妆品销售有限公司', 'COSMETICS', '化妆品',
         'SEPHORA', '2025-01-01', '2026-12-31', '2025-01-10',
         'SALES_GUARANTEE', 15, 18.00,
         '招商部', '2024-12-15', 'EFFECTIVE', 'NEW', NULL, 0,
         'admin', NOW(), NOW())""",

        # 合同3: 华为 - GROSS_PROFIT_GUARANTEE毛利保底 - EFFECTIVE
        """INSERT INTO joint_contract
        (id, contract_no, manual_no, merchant_id, merchant_name, business_type, business_type_name,
         main_brand, start_date, end_date, opening_date,
         settlement_mode, settlement_day, default_commission_rate,
         sign_department, sign_date, status, contract_type, remark, deleted,
         create_by, create_time, update_time)
        VALUES
        (3000000000000000003, 'JT2026030003', NULL,
         1895100001000000003, '华为技术有限公司', 'DIGITAL', '数码电子',
         '华为', '2025-06-01', '2026-05-31', '2025-06-15',
         'GROSS_PROFIT_GUARANTEE', 10, 12.00,
         '招商部', '2025-05-20', 'EFFECTIVE', 'NEW', NULL, 0,
         'admin', NOW(), NOW())""",

        # 合同4: 西贝 - COMMISSION纯扣率 - DRAFT
        """INSERT INTO joint_contract
        (id, contract_no, manual_no, merchant_id, merchant_name, business_type, business_type_name,
         main_brand, start_date, end_date,
         settlement_mode, settlement_day, default_commission_rate,
         sign_department, status, contract_type, remark, deleted,
         create_by, create_time, update_time)
        VALUES
        (3000000000000000004, 'JT2026030004', 'MANUAL-004',
         1895100001000000004, '西贝餐饮集团有限公司', 'CATERING', '餐饮',
         '西贝', '2026-01-01', '2027-12-31',
         'COMMISSION', 31, 20.00,
         '招商部', 'DRAFT', 'NEW', '新签合同待提交审批', 0,
         'admin', NOW(), NOW())""",
    ]

    for sql in contracts:
        cursor.execute(sql)
        print(f"  joint_contract: {cursor.rowcount} row(s)")

    # ===== 2. joint_contract_shop =====
    shops = [
        """INSERT INTO joint_contract_shop (id, contract_id, shop_id, shop_code, shop_name, floor_id, building_id, area, deleted, create_time)
        VALUES (3000000000000010001, 3000000000000000001, 2042250707043012610, 'SP1775745486307', '铺位1', 2042237423061487617, 2042223609020600321, 200.00, 0, NOW())""",
        """INSERT INTO joint_contract_shop (id, contract_id, shop_id, shop_code, shop_name, floor_id, building_id, area, deleted, create_time)
        VALUES (3000000000000010002, 3000000000000000002, 2042250707693129729, 'SP1775745486308', '铺位2', 2042237423061487617, 2042223609020600321, 140.00, 0, NOW())""",
        """INSERT INTO joint_contract_shop (id, contract_id, shop_id, shop_code, shop_name, floor_id, building_id, area, deleted, create_time)
        VALUES (3000000000000010003, 3000000000000000002, 2042250708410355714, 'SP1775745486309', '铺位3', 2042237423061487617, 2042223609020600321, 70.00, 0, NOW())""",
        """INSERT INTO joint_contract_shop (id, contract_id, shop_id, shop_code, shop_name, floor_id, building_id, area, deleted, create_time)
        VALUES (3000000000000010004, 3000000000000000003, 2042250709068861441, 'SP1775745486310', '铺位4', 2042237423061487617, 2042223609020600321, 70.00, 0, NOW())""",
        """INSERT INTO joint_contract_shop (id, contract_id, shop_id, shop_code, shop_name, floor_id, building_id, area, deleted, create_time)
        VALUES (3000000000000010005, 3000000000000000004, 2042250709794476034, 'SP1775745486311', '铺位5', 2042237423061487617, 2042223609020600321, 70.00, 0, NOW())""",
    ]

    for sql in shops:
        cursor.execute(sql)
        print(f"  joint_contract_shop: {cursor.rowcount} row(s)")

    # ===== 3. joint_commission_rate =====
    rates = [
        """INSERT INTO joint_commission_rate (id, contract_id, rate_name, rate_group, applicable_stage, tier_amount_start, tier_amount_end, tier_index, commission_rate, deleted, create_time, update_time)
        VALUES (3000000000000020001, 3000000000000000001, '标准扣率', 1, '全部阶段', 0.00, 0.00, 1, 15.00, 0, NOW(), NOW())""",
        """INSERT INTO joint_commission_rate (id, contract_id, rate_name, rate_group, applicable_stage, tier_amount_start, tier_amount_end, tier_index, commission_rate, deleted, create_time, update_time)
        VALUES (3000000000000020002, 3000000000000000002, '阶梯扣率-基础', 1, '全部阶段', 0.00, 200000.00, 1, 18.00, 0, NOW(), NOW())""",
        """INSERT INTO joint_commission_rate (id, contract_id, rate_name, rate_group, applicable_stage, tier_amount_start, tier_amount_end, tier_index, commission_rate, deleted, create_time, update_time)
        VALUES (3000000000000020003, 3000000000000000002, '阶梯扣率-超额', 1, '全部阶段', 200000.00, 99999999.00, 2, 20.00, 0, NOW(), NOW())""",
        """INSERT INTO joint_commission_rate (id, contract_id, rate_name, rate_group, applicable_stage, tier_amount_start, tier_amount_end, tier_index, commission_rate, deleted, create_time, update_time)
        VALUES (3000000000000020004, 3000000000000000003, '标准扣率', 1, '全部阶段', 0.00, 0.00, 1, 12.00, 0, NOW(), NOW())""",
        """INSERT INTO joint_commission_rate (id, contract_id, rate_name, rate_group, applicable_stage, tier_amount_start, tier_amount_end, tier_index, commission_rate, deleted, create_time, update_time)
        VALUES (3000000000000020005, 3000000000000000004, '标准扣率', 1, '全部阶段', 0.00, 0.00, 1, 20.00, 0, NOW(), NOW())""",
    ]

    for sql in rates:
        cursor.execute(sql)
        print(f"  joint_commission_rate: {cursor.rowcount} row(s)")

    # ===== 4. joint_guarantee_period =====
    periods = [
        """INSERT INTO joint_guarantee_period (id, contract_id, period_index, start_date, end_date, monthly_guarantee_sales, guarantee_rate, preset_monthly_gross_profit, actual_monthly_gross_profit, total_guarantee, total_gross_profit, tier_count, create_time, update_time)
        VALUES (3000000000000030001, 3000000000000000002, 1, '2025-01-01', '2026-12-31', 150000.00, 18.00, 0.00, 0.00, 3600000.00, 0.00, 1, NOW(), NOW())""",
        """INSERT INTO joint_guarantee_period (id, contract_id, period_index, start_date, end_date, monthly_guarantee_sales, guarantee_rate, preset_monthly_gross_profit, actual_monthly_gross_profit, total_guarantee, total_gross_profit, tier_count, create_time, update_time)
        VALUES (3000000000000030002, 3000000000000000003, 1, '2025-06-01', '2026-05-31', 80000.00, 12.00, 8000.00, 0.00, 960000.00, 0.00, 1, NOW(), NOW())""",
    ]

    for sql in periods:
        cursor.execute(sql)
        print(f"  joint_guarantee_period: {cursor.rowcount} row(s)")

    # ===== 5. joint_guarantee_monthly =====
    monthlies = [
        # 合同2: 2026-03 (销售超额)
        """INSERT INTO joint_guarantee_monthly (id, contract_id, period_id, period_index, settle_month, month_index, guaranteed_sales, guaranteed_gross_profit, rate, actual_sales, cash_sales, wechat_sales, alipay_sales, bank_sales, other_sales, guarantee_met, period_settled, cumulative_settled, create_time, update_time)
        VALUES (3000000000000040001, 3000000000000000002, 3000000000000030001, 1, '2026-03', 14, 150000.00, 27000.00, 18.00, 185600.00, 30000.00, 68000.00, 52000.00, 28600.00, 7000.00, 1, 0, 0, NOW(), NOW())""",
        # 合同2: 2026-04
        """INSERT INTO joint_guarantee_monthly (id, contract_id, period_id, period_index, settle_month, month_index, guaranteed_sales, guaranteed_gross_profit, rate, actual_sales, cash_sales, wechat_sales, alipay_sales, bank_sales, other_sales, guarantee_met, period_settled, cumulative_settled, create_time, update_time)
        VALUES (3000000000000040002, 3000000000000000002, 3000000000000030001, 1, '2026-04', 15, 150000.00, 27000.00, 18.00, 172300.00, 25000.00, 62000.00, 48300.00, 27000.00, 10000.00, 1, 0, 0, NOW(), NOW())""",
        # 合同3: 2026-03 (销售未达标)
        """INSERT INTO joint_guarantee_monthly (id, contract_id, period_id, period_index, settle_month, month_index, guaranteed_sales, guaranteed_gross_profit, rate, actual_sales, cash_sales, wechat_sales, alipay_sales, bank_sales, other_sales, guarantee_met, period_settled, cumulative_settled, create_time, update_time)
        VALUES (3000000000000040003, 3000000000000000003, 3000000000000030002, 1, '2026-03', 9, 80000.00, 8000.00, 12.00, 65200.00, 10000.00, 25000.00, 15200.00, 12000.00, 3000.00, 0, 0, 0, NOW(), NOW())""",
        # 合同1: 2026-03
        """INSERT INTO joint_guarantee_monthly (id, contract_id, period_id, period_index, settle_month, month_index, guaranteed_sales, guaranteed_gross_profit, rate, actual_sales, cash_sales, wechat_sales, alipay_sales, bank_sales, other_sales, guarantee_met, period_settled, cumulative_settled, create_time, update_time)
        VALUES (3000000000000040004, 3000000000000000001, 0, 0, '2026-03', 8, 0.00, 0.00, 15.00, 286500.00, 50000.00, 120000.00, 80000.00, 26500.00, 10000.00, 1, 0, 0, NOW(), NOW())""",
        # 合同1: 2026-04
        """INSERT INTO joint_guarantee_monthly (id, contract_id, period_id, period_index, settle_month, month_index, guaranteed_sales, guaranteed_gross_profit, rate, actual_sales, cash_sales, wechat_sales, alipay_sales, bank_sales, other_sales, guarantee_met, period_settled, cumulative_settled, create_time, update_time)
        VALUES (3000000000000040005, 3000000000000000001, 0, 0, '2026-04', 9, 0.00, 0.00, 15.00, 312000.00, 55000.00, 130000.00, 82000.00, 30000.00, 15000.00, 1, 0, 0, NOW(), NOW())""",
    ]

    for sql in monthlies:
        cursor.execute(sql)
        print(f"  joint_guarantee_monthly: {cursor.rowcount} row(s)")

    # ===== 6. joint_payment_fee =====
    fees = [
        """INSERT INTO joint_payment_fee (id, contract_id, payment_method, fee_rate, fee_bearer, bearer_ratio, create_time)
        VALUES (3000000000000050001, 3000000000000000001, 'WECHAT', 0.60, 'MERCHANT', 100.00, NOW())""",
        """INSERT INTO joint_payment_fee (id, contract_id, payment_method, fee_rate, fee_bearer, bearer_ratio, create_time)
        VALUES (3000000000000050002, 3000000000000000001, 'ALIPAY', 0.60, 'MERCHANT', 100.00, NOW())""",
        """INSERT INTO joint_payment_fee (id, contract_id, payment_method, fee_rate, fee_bearer, bearer_ratio, create_time)
        VALUES (3000000000000050003, 3000000000000000002, 'WECHAT', 0.60, 'MERCHANT', 100.00, NOW())""",
        """INSERT INTO joint_payment_fee (id, contract_id, payment_method, fee_rate, fee_bearer, bearer_ratio, create_time)
        VALUES (3000000000000050004, 3000000000000000002, 'BANK', 0.50, 'MERCHANT', 100.00, NOW())""",
        """INSERT INTO joint_payment_fee (id, contract_id, payment_method, fee_rate, fee_bearer, bearer_ratio, create_time)
        VALUES (3000000000000050005, 3000000000000000003, 'WECHAT', 0.60, 'MERCHANT', 100.00, NOW())""",
    ]

    for sql in fees:
        cursor.execute(sql)
        print(f"  joint_payment_fee: {cursor.rowcount} row(s)")

    # ===== 7. joint_settlement =====
    settlements = [
        # 合同1: 2026-03 DRAFT
        """INSERT INTO joint_settlement
        (id, settlement_no, contract_id, merchant_id, merchant_name, settlement_month,
         segment_index, segment_count, settlement_start_date, settlement_end_date,
         total_sales, cash_sales, wechat_sales, alipay_sales, bank_sales, other_sales,
         applied_rate, guarantee_amount, guarantee_rate, guarantee_met,
         base_commission, excess_commission, total_commission,
         payment_fee, adjustment_amount, payable_amount,
         status, remark, deleted, create_by, create_time, update_time)
        VALUES
        (3000000000000060001, 'JS20260315001', 3000000000000000001, 1895100001000000001, '迅销（中国）商贸有限公司', '2026-03',
         1, 1, '2026-03-01', '2026-03-31',
         286500.00, 50000.00, 120000.00, 80000.00, 26500.00, 10000.00,
         15.00, NULL, NULL, NULL,
         42975.00, 0.00, 42975.00,
         1200.00, 0.00, 44175.00,
         'DRAFT', '', 0, 'system', NOW(), NOW())""",

        # 合同1: 2026-04 CONFIRMED
        """INSERT INTO joint_settlement
        (id, settlement_no, contract_id, merchant_id, merchant_name, settlement_month,
         segment_index, segment_count, settlement_start_date, settlement_end_date,
         total_sales, cash_sales, wechat_sales, alipay_sales, bank_sales, other_sales,
         applied_rate, guarantee_amount, guarantee_rate, guarantee_met,
         base_commission, excess_commission, total_commission,
         payment_fee, adjustment_amount, payable_amount,
         status, remark, deleted, create_by, create_time, update_time)
        VALUES
        (3000000000000060002, 'JS20260415002', 3000000000000000001, 1895100001000000001, '迅销（中国）商贸有限公司', '2026-04',
         1, 1, '2026-04-01', '2026-04-30',
         312000.00, 55000.00, 130000.00, 82000.00, 30000.00, 15000.00,
         15.00, NULL, NULL, NULL,
         46800.00, 0.00, 46800.00,
         1320.00, 0.00, 48120.00,
         'CONFIRMED', '', 0, 'system', NOW(), NOW())""",

        # 合同2: 2026-03 SETTLED
        """INSERT INTO joint_settlement
        (id, settlement_no, contract_id, merchant_id, merchant_name, settlement_month,
         segment_index, segment_count, settlement_start_date, settlement_end_date,
         total_sales, cash_sales, wechat_sales, alipay_sales, bank_sales, other_sales,
         applied_rate, guarantee_amount, guarantee_rate, guarantee_met, sales_shortfall,
         base_commission, excess_commission, total_commission,
         payment_fee, adjustment_amount, payable_amount,
         status, remark, deleted, create_by, create_time, update_time)
        VALUES
        (3000000000000060003, 'JS20260315003', 3000000000000000002, 1895100001000000002, '丝芙兰（上海）化妆品销售有限公司', '2026-03',
         1, 1, '2026-03-01', '2026-03-31',
         185600.00, 30000.00, 68000.00, 52000.00, 28600.00, 7000.00,
         18.00, 150000.00, 18.00, 1, NULL,
         33408.00, 1120.00, 34528.00,
         557.30, 0.00, 35085.30,
         'SETTLED', '3月销售超额，按阶梯扣率结算', 0, 'system', NOW(), NOW())""",

        # 合同2: 2026-04 PAID
        """INSERT INTO joint_settlement
        (id, settlement_no, contract_id, merchant_id, merchant_name, settlement_month,
         segment_index, segment_count, settlement_start_date, settlement_end_date,
         total_sales, cash_sales, wechat_sales, alipay_sales, bank_sales, other_sales,
         applied_rate, guarantee_amount, guarantee_rate, guarantee_met,
         base_commission, excess_commission, total_commission,
         payment_fee, adjustment_amount, payable_amount,
         status, payment_voucher, payment_time, payment_by,
         remark, deleted, create_by, create_time, update_time)
        VALUES
        (3000000000000060004, 'JS20260415004', 3000000000000000002, 1895100001000000002, '丝芙兰（上海）化妆品销售有限公司', '2026-04',
         1, 1, '2026-04-01', '2026-04-30',
         172300.00, 25000.00, 62000.00, 48300.00, 27000.00, 10000.00,
         18.00, 150000.00, 18.00, 1,
         31014.00, 0.00, 31014.00,
         521.50, 0.00, 31535.50,
         'PAID', '银行转账凭证-20260415', '2026-04-15 14:30:00', 'admin',
         '4月正常结算已付款', 0, 'system', NOW(), NOW())""",

        # 合同3: 2026-03 DRAFT (未达标)
        """INSERT INTO joint_settlement
        (id, settlement_no, contract_id, merchant_id, merchant_name, settlement_month,
         segment_index, segment_count, settlement_start_date, settlement_end_date,
         total_sales, cash_sales, wechat_sales, alipay_sales, bank_sales, other_sales,
         applied_rate, guarantee_amount, guarantee_rate, guarantee_met, sales_shortfall,
         base_commission, excess_commission, total_commission,
         payment_fee, adjustment_amount, payable_amount,
         status, remark, deleted, create_by, create_time, update_time)
        VALUES
        (3000000000000060005, 'JS20260315005', 3000000000000000003, 1895100001000000003, '华为技术有限公司', '2026-03',
         1, 1, '2026-03-01', '2026-03-31',
         65200.00, 10000.00, 25000.00, 15200.00, 12000.00, 3000.00,
         12.00, 80000.00, 12.00, 0, 14800.00,
         7824.00, 0.00, 7824.00,
         150.00, 0.00, 7974.00,
         'DRAFT', '3月销售未达保底', 0, 'system', NOW(), NOW())""",
    ]

    for sql in settlements:
        cursor.execute(sql)
        print(f"  joint_settlement: {cursor.rowcount} row(s)")

    conn.commit()
    print("\n=== ALL DATA INSERTED SUCCESSFULLY ===")

except Exception as e:
    conn.rollback()
    print(f"ERROR: {e}", file=sys.stderr)
    import traceback
    traceback.print_exc()
finally:
    conn.close()
