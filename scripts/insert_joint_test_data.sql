-- ============================================================
-- 联营合同 & 结算 测试数据
-- 生成时间: 2026-04-18
-- 说明: 4条合同 + 5条铺位关联 + 5条扣率 + 2条保底区段 + 5条月度数据 + 5条手续费 + 5条结算单
-- ============================================================

-- ===== 1. joint_contract (4条) =====

-- 合同1: 迅销(UNIQLO) - COMMISSION纯扣率 - EFFECTIVE
INSERT INTO joint_contract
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
 'admin', NOW(), NOW());

-- 合同2: 丝芙兰(SEPHORA) - SALES_GUARANTEE销售保底 - EFFECTIVE
INSERT INTO joint_contract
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
 'admin', NOW(), NOW());

-- 合同3: 华为 - GROSS_PROFIT_GUARANTEE毛利保底 - EFFECTIVE
INSERT INTO joint_contract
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
 'admin', NOW(), NOW());

-- 合同4: 西贝 - COMMISSION纯扣率 - DRAFT
INSERT INTO joint_contract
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
 'admin', NOW(), NOW());


-- ===== 2. joint_contract_shop (5条) =====

-- 合同1 → 铺位1 (200m²)
INSERT INTO joint_contract_shop (id, contract_id, shop_id, shop_code, shop_name, floor_id, building_id, area, deleted, create_time)
VALUES (3000000000000010001, 3000000000000000001, 2042250707043012610, 'SP1775745486307', '铺位1', 2042237423061487617, 2042223609020600321, 200.00, 0, NOW());

-- 合同2 → 铺位2 (140m²)
INSERT INTO joint_contract_shop (id, contract_id, shop_id, shop_code, shop_name, floor_id, building_id, area, deleted, create_time)
VALUES (3000000000000010002, 3000000000000000002, 2042250707693129729, 'SP1775745486308', '铺位2', 2042237423061487617, 2042223609020600321, 140.00, 0, NOW());

-- 合同2 → 铺位3 (70m²)
INSERT INTO joint_contract_shop (id, contract_id, shop_id, shop_code, shop_name, floor_id, building_id, area, deleted, create_time)
VALUES (3000000000000010003, 3000000000000000002, 2042250708410355714, 'SP1775745486309', '铺位3', 2042237423061487617, 2042223609020600321, 70.00, 0, NOW());

-- 合同3 → 铺位4 (70m²)
INSERT INTO joint_contract_shop (id, contract_id, shop_id, shop_code, shop_name, floor_id, building_id, area, deleted, create_time)
VALUES (3000000000000010004, 3000000000000000003, 2042250709068861441, 'SP1775745486310', '铺位4', 2042237423061487617, 2042223609020600321, 70.00, 0, NOW());

-- 合同4 → 铺位5 (70m²)
INSERT INTO joint_contract_shop (id, contract_id, shop_id, shop_code, shop_name, floor_id, building_id, area, deleted, create_time)
VALUES (3000000000000010005, 3000000000000000004, 2042250709794476034, 'SP1775745486311', '铺位5', 2042237423061487617, 2042223609020600321, 70.00, 0, NOW());


-- ===== 3. joint_commission_rate (5条) =====

-- 合同1: 标准扣率 15%
INSERT INTO joint_commission_rate (id, contract_id, rate_name, rate_group, applicable_stage, tier_amount_start, tier_amount_end, tier_index, commission_rate, deleted, create_time, update_time)
VALUES (3000000000000020001, 3000000000000000001, '标准扣率', 1, '全部阶段', 0.00, 0.00, 1, 15.00, 0, NOW(), NOW());

-- 合同2: 阶梯扣率-基础档 18% (0~20万)
INSERT INTO joint_commission_rate (id, contract_id, rate_name, rate_group, applicable_stage, tier_amount_start, tier_amount_end, tier_index, commission_rate, deleted, create_time, update_time)
VALUES (3000000000000020002, 3000000000000000002, '阶梯扣率-基础', 1, '全部阶段', 0.00, 200000.00, 1, 18.00, 0, NOW(), NOW());

-- 合同2: 阶梯扣率-超额档 20% (>20万)
INSERT INTO joint_commission_rate (id, contract_id, rate_name, rate_group, applicable_stage, tier_amount_start, tier_amount_end, tier_index, commission_rate, deleted, create_time, update_time)
VALUES (3000000000000020003, 3000000000000000002, '阶梯扣率-超额', 1, '全部阶段', 200000.00, 99999999.00, 2, 20.00, 0, NOW(), NOW());

-- 合同3: 标准扣率 12%
INSERT INTO joint_commission_rate (id, contract_id, rate_name, rate_group, applicable_stage, tier_amount_start, tier_amount_end, tier_index, commission_rate, deleted, create_time, update_time)
VALUES (3000000000000020004, 3000000000000000003, '标准扣率', 1, '全部阶段', 0.00, 0.00, 1, 12.00, 0, NOW(), NOW());

-- 合同4: 标准扣率 20%
INSERT INTO joint_commission_rate (id, contract_id, rate_name, rate_group, applicable_stage, tier_amount_start, tier_amount_end, tier_index, commission_rate, deleted, create_time, update_time)
VALUES (3000000000000020005, 3000000000000000004, '标准扣率', 1, '全部阶段', 0.00, 0.00, 1, 20.00, 0, NOW(), NOW());


-- ===== 4. joint_guarantee_period (2条) =====

-- 合同2: 销售保底 - 月保底15万
INSERT INTO joint_guarantee_period (id, contract_id, period_index, start_date, end_date, monthly_guarantee_sales, guarantee_rate, preset_monthly_gross_profit, actual_monthly_gross_profit, total_guarantee, total_gross_profit, tier_count, create_time, update_time)
VALUES (3000000000000030001, 3000000000000000002, 1, '2025-01-01', '2026-12-31', 150000.00, 18.00, 0.00, 0.00, 3600000.00, 0.00, 1, NOW(), NOW());

-- 合同3: 毛利保底 - 月保底销售8万
INSERT INTO joint_guarantee_period (id, contract_id, period_index, start_date, end_date, monthly_guarantee_sales, guarantee_rate, preset_monthly_gross_profit, actual_monthly_gross_profit, total_guarantee, total_gross_profit, tier_count, create_time, update_time)
VALUES (3000000000000030002, 3000000000000000003, 1, '2025-06-01', '2026-05-31', 80000.00, 12.00, 8000.00, 0.00, 960000.00, 0.00, 1, NOW(), NOW());


-- ===== 5. joint_guarantee_monthly (5条) =====

-- 合同2: 2026-03 (销售超额 185600 > 保底150000)
INSERT INTO joint_guarantee_monthly (id, contract_id, period_id, period_index, settle_month, month_index, guaranteed_sales, guaranteed_gross_profit, rate, actual_sales, cash_sales, wechat_sales, alipay_sales, bank_sales, other_sales, guarantee_met, period_settled, cumulative_settled, create_time, update_time)
VALUES (3000000000000040001, 3000000000000000002, 3000000000000030001, 1, '202603', 14, 150000.00, 27000.00, 18.00, 185600.00, 30000.00, 68000.00, 52000.00, 28600.00, 7000.00, 1, 0, 0, NOW(), NOW());

-- 合同2: 2026-04 (销售超额 172300 > 保底150000)
INSERT INTO joint_guarantee_monthly (id, contract_id, period_id, period_index, settle_month, month_index, guaranteed_sales, guaranteed_gross_profit, rate, actual_sales, cash_sales, wechat_sales, alipay_sales, bank_sales, other_sales, guarantee_met, period_settled, cumulative_settled, create_time, update_time)
VALUES (3000000000000040002, 3000000000000000002, 3000000000000030001, 1, '202604', 15, 150000.00, 27000.00, 18.00, 172300.00, 25000.00, 62000.00, 48300.00, 27000.00, 10000.00, 1, 0, 0, NOW(), NOW());

-- 合同3: 2026-03 (销售未达标 65200 < 保底80000)
INSERT INTO joint_guarantee_monthly (id, contract_id, period_id, period_index, settle_month, month_index, guaranteed_sales, guaranteed_gross_profit, rate, actual_sales, cash_sales, wechat_sales, alipay_sales, bank_sales, other_sales, guarantee_met, period_settled, cumulative_settled, create_time, update_time)
VALUES (3000000000000040003, 3000000000000000003, 3000000000000030002, 1, '202603', 9, 80000.00, 8000.00, 12.00, 65200.00, 10000.00, 25000.00, 15200.00, 12000.00, 3000.00, 0, 0, 0, NOW(), NOW());

-- 合同1: 2026-03 (纯扣率无保底)
INSERT INTO joint_guarantee_monthly (id, contract_id, period_id, period_index, settle_month, month_index, guaranteed_sales, guaranteed_gross_profit, rate, actual_sales, cash_sales, wechat_sales, alipay_sales, bank_sales, other_sales, guarantee_met, period_settled, cumulative_settled, create_time, update_time)
VALUES (3000000000000040004, 3000000000000000001, 0, 0, '202603', 8, 0.00, 0.00, 15.00, 286500.00, 50000.00, 120000.00, 80000.00, 26500.00, 10000.00, 1, 0, 0, NOW(), NOW());

-- 合同1: 2026-04 (纯扣率无保底)
INSERT INTO joint_guarantee_monthly (id, contract_id, period_id, period_index, settle_month, month_index, guaranteed_sales, guaranteed_gross_profit, rate, actual_sales, cash_sales, wechat_sales, alipay_sales, bank_sales, other_sales, guarantee_met, period_settled, cumulative_settled, create_time, update_time)
VALUES (3000000000000040005, 3000000000000000001, 0, 0, '202604', 9, 0.00, 0.00, 15.00, 312000.00, 55000.00, 130000.00, 82000.00, 30000.00, 15000.00, 1, 0, 0, NOW(), NOW());


-- ===== 6. joint_payment_fee (5条) =====

-- 合同1: 微信0.6% 商户承担
INSERT INTO joint_payment_fee (id, contract_id, payment_method, fee_rate, fee_bearer, bearer_ratio, create_time)
VALUES (3000000000000050001, 3000000000000000001, 'WECHAT', 0.60, 'MERCHANT', 100.00, NOW());

-- 合同1: 支付宝0.6% 商户承担
INSERT INTO joint_payment_fee (id, contract_id, payment_method, fee_rate, fee_bearer, bearer_ratio, create_time)
VALUES (3000000000000050002, 3000000000000000001, 'ALIPAY', 0.60, 'MERCHANT', 100.00, NOW());

-- 合同2: 微信0.6% 商户承担
INSERT INTO joint_payment_fee (id, contract_id, payment_method, fee_rate, fee_bearer, bearer_ratio, create_time)
VALUES (3000000000000050003, 3000000000000000002, 'WECHAT', 0.60, 'MERCHANT', 100.00, NOW());

-- 合同2: 银行卡0.5% 商户承担
INSERT INTO joint_payment_fee (id, contract_id, payment_method, fee_rate, fee_bearer, bearer_ratio, create_time)
VALUES (3000000000000050004, 3000000000000000002, 'BANK', 0.50, 'MERCHANT', 100.00, NOW());

-- 合同3: 微信0.6% 商户承担
INSERT INTO joint_payment_fee (id, contract_id, payment_method, fee_rate, fee_bearer, bearer_ratio, create_time)
VALUES (3000000000000050005, 3000000000000000003, 'WECHAT', 0.60, 'MERCHANT', 100.00, NOW());


-- ===== 7. joint_settlement (5条) =====

-- 结算单1: 合同1-迅销 2026-03 → DRAFT
-- 总销售286500, 扣率15%, 分成=42975, 手续费(微信120000*0.6%+支付宝80000*0.6%=1200), 应付=44175
INSERT INTO joint_settlement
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
 'DRAFT', '', 0, 'system', NOW(), NOW());

-- 结算单2: 合同1-迅销 2026-04 → CONFIRMED
-- 总销售312000, 扣率15%, 分成=46800, 手续费(微信130000*0.6%+支付宝82000*0.6%=1272→约1320含其他), 应付=48120
INSERT INTO joint_settlement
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
 'CONFIRMED', '', 0, 'system', NOW(), NOW());

-- 结算单3: 合同2-丝芙兰 2026-03 → SETTLED
-- 总销售185600(>保底150000), 基础扣率18%, 基础分成=150000*18%=27000, 超额=(185600-150000)*20%=7120→合计约34528
-- 手续费(微信68000*0.6%+银行卡28600*0.5%=557.30), 应付=35085.30
INSERT INTO joint_settlement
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
 'SETTLED', '3月销售超额，按阶梯扣率结算', 0, 'system', NOW(), NOW());

-- 结算单4: 合同2-丝芙兰 2026-04 → PAID
-- 总销售172300(>保底150000), 扣率18%, 分成=31014
-- 手续费(微信62000*0.6%+银行卡27000*0.5%=521.50), 应付=31535.50
INSERT INTO joint_settlement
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
 '4月正常结算已付款', 0, 'system', NOW(), NOW());

-- 结算单5: 合同3-华为 2026-03 → DRAFT (未达标)
-- 总销售65200(<保底80000), 扣率12%, 分成=7824, 差额=14800
-- 手续费(微信25000*0.6%=150), 应付=7974
INSERT INTO joint_settlement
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
 'DRAFT', '3月销售未达保底', 0, 'system', NOW(), NOW());


-- ===== 完成 =====
-- 验证:
-- SELECT COUNT(*) AS contract_count FROM joint_contract;
-- SELECT COUNT(*) AS settlement_count FROM joint_settlement;
