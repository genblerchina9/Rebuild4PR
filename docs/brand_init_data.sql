-- ============================================================
-- 品牌初始化数据 - 基于 品牌表_20260415.csv 生成
-- 生成时间: 2026-04-15
-- 说明: industry_id 映射关系 - 1:餐饮 2:零售 3:娱乐 4:服务 5:儿童 6:其他
--       brand_type 映射 - ANCHOR:主力店 SUB_ANCHOR:次主力 STANDARD:散铺
--       brand_level 映射 - INTERNATIONAL:国际品牌 NATIONAL:国内品牌 ORDINARY:普通品牌
--       cooperation_status 统一为 AVAILABLE（可合作），后续由招商流程自动推进
-- ============================================================

-- 同步序列号：让后续系统自动生成的编码从 00022 开始
INSERT INTO sys_code_sequence (rule_id, sequence_key, current_val)
SELECT id, '', 21
FROM sys_code_rule
WHERE rule_code = 'BRAND'
ON DUPLICATE KEY UPDATE current_val = 21;

INSERT INTO merchant_brand
  (id, brand_code, brand_name, brand_type, industry_id, brand_level, min_area, max_area, cooperation_status, approval_status, status, deleted, sort_order, is_preferred, is_alternative, remark, create_by, create_time, update_by, update_time)
VALUES
-- 00001 优衣库 - 零售/服饰鞋包 → industry_id=2
(1895000000000000001, '00001', '优衣库（Uniqlo）', 'ANCHOR', 2, 'INTERNATIONAL', 300.00, 300.00, 'AVAILABLE', 'APPROVED', 1, 0, 1, 0, 0,
 '引流型品牌，需预留主入口优质铺位。目标落位：商业1F主通道 1F-A01', 'admin', NOW(), 'admin', NOW()),

-- 00002 丝芙兰 - 零售/美妆护肤 → industry_id=2
(1895000000000000002, '00002', '丝芙兰（Sephora）', 'SUB_ANCHOR', 2, 'INTERNATIONAL', 150.00, 150.00, 'AVAILABLE', 'APPROVED', 1, 0, 2, 0, 0,
 '需配备独立化妆体验区，电力需求较高。目标落位：商业1F美妆区 1F-A08', 'admin', NOW(), 'admin', NOW()),

-- 00003 华为旗舰店 - 零售/数码家电 → industry_id=2
(1895000000000000003, '00003', '华为旗舰店', 'ANCHOR', 2, 'NATIONAL', 200.00, 200.00, 'AVAILABLE', 'APPROVED', 1, 0, 3, 0, 0,
 '需预留展示橱窗，支持产品体验和售后。目标落位：商业1F科技区 1F-B05', 'admin', NOW(), 'admin', NOW()),

-- 00004 西贝莜面村 - 餐饮/商务宴请 → industry_id=1
(1895000000000000004, '00004', '西贝莜面村', 'ANCHOR', 1, 'NATIONAL', 400.00, 400.00, 'AVAILABLE', 'APPROVED', 1, 0, 4, 0, 0,
 '需配备独立排烟管道，厨房面积≥80㎡。目标落位：商业5F正餐区 5F-C02', 'admin', NOW(), 'admin', NOW()),

-- 00005 古丽么么虾 - 餐饮/特色餐饮 → industry_id=1
(1895000000000000005, '00005', '古丽么么虾', 'STANDARD', 1, 'ORDINARY', 120.00, 120.00, 'AVAILABLE', 'APPROVED', 1, 0, 5, 0, 0,
 '清真餐饮，需符合宗教饮食规范，带表演区。目标落位：商业B1小吃街 B1-D18', 'admin', NOW(), 'admin', NOW()),

-- 00006 星巴克 - 餐饮/咖啡茶饮 → industry_id=1
(1895000000000000006, '00006', '星巴克（甄选店）', 'SUB_ANCHOR', 1, 'INTERNATIONAL', 80.00, 80.00, 'AVAILABLE', 'APPROVED', 1, 0, 6, 1, 0,
 '需预留外摆区域，电力需求30kw。目标落位：商业1F入口旁 1F-A02', 'admin', NOW(), 'admin', NOW()),

-- 00007 万达影城 - 娱乐/影院 → industry_id=3
(1895000000000000007, '00007', '万达影城', 'ANCHOR', 3, 'NATIONAL', 2000.00, 2000.00, 'AVAILABLE', 'APPROVED', 1, 0, 7, 1, 0,
 '需层高≥9m，预留放映机房和休息区。目标落位：商业6F整层 6F-01', 'admin', NOW(), 'admin', NOW()),

-- 00008 meland club - 娱乐/亲子游乐 → industry_id=5（儿童）
(1895000000000000008, '00008', 'meland club', 'SUB_ANCHOR', 5, 'INTERNATIONAL', 800.00, 800.00, 'AVAILABLE', 'APPROVED', 1, 0, 8, 0, 0,
 '需配备软包防护，消防等级B1级以上。目标落位：商业3F亲子区 3F-E01', 'admin', NOW(), 'admin', NOW()),

-- 00009 蔚来 NIO House - 娱乐/运动健身 → industry_id=3
(1895000000000000009, '00009', '蔚来 NIO House', 'STANDARD', 3, 'NATIONAL', 500.00, 500.00, 'AVAILABLE', 'APPROVED', 1, 0, 9, 0, 0,
 '含车辆展示+用户活动区，需独立出入口。目标落位：商业1F展厅区 1F-C01', 'admin', NOW(), 'admin', NOW()),

-- 00010 西西弗书店 - 生活服务/教育培训 → industry_id=4
(1895000000000000010, '00010', '西西弗书店', 'SUB_ANCHOR', 4, 'NATIONAL', 250.00, 250.00, 'AVAILABLE', 'APPROVED', 1, 0, 10, 0, 0,
 '需预留阅读区和文创售卖区，安静性要求高。目标落位：商业2F文创区 2F-B08', 'admin', NOW(), 'admin', NOW()),

-- 00011 瑞尔齿科 - 生活服务/医疗健康 → industry_id=4
(1895000000000000011, '00011', '瑞尔齿科', 'STANDARD', 4, 'NATIONAL', 180.00, 180.00, 'AVAILABLE', 'APPROVED', 1, 0, 11, 0, 0,
 '需独立诊室，符合医疗行业卫生标准。目标落位：写字楼B1层 B1-Office01', 'admin', NOW(), 'admin', NOW()),

-- 00012 洁丰干洗 - 生活服务/便民服务 → industry_id=4
(1895000000000000012, '00012', '洁丰干洗', 'STANDARD', 4, 'ORDINARY', 60.00, 60.00, 'AVAILABLE', 'APPROVED', 1, 0, 12, 0, 0,
 '需预留干洗设备区，排水需求较高。目标落位：写字楼1F配套区 1F-Service05', 'admin', NOW(), 'admin', NOW()),

-- 00013 腾讯科技 - 企业办公 → industry_id=6（其他）
(1895000000000000013, '00013', '腾讯科技（区域总部）', 'ANCHOR', 6, 'NATIONAL', 3000.00, 3000.00, 'AVAILABLE', 'APPROVED', 1, 0, 13, 1, 0,
 '需独立电梯厅，网络带宽≥1000M。目标落位：写字楼20-22层 Office2001-2208', 'admin', NOW(), 'admin', NOW()),

-- 00014 金杜律师事务所 - 专业服务 → industry_id=6
(1895000000000000014, '00014', '金杜律师事务所', 'STANDARD', 6, 'NATIONAL', 1200.00, 1200.00, 'AVAILABLE', 'APPROVED', 1, 0, 14, 0, 0,
 '需配备接待区和会议室，私密性要求高。目标落位：写字楼15-16层 Office1501-1606', 'admin', NOW(), 'admin', NOW()),

-- 00015 字节跳动 - 企业办公 → industry_id=6
(1895000000000000015, '00015', '字节跳动（分部）', 'ANCHOR', 6, 'NATIONAL', 1800.00, 1800.00, 'AVAILABLE', 'APPROVED', 1, 0, 15, 1, 0,
 '需预留员工休息区，电力需求≥500kw。目标落位：写字楼18-19层 Office1801-1908', 'admin', NOW(), 'admin', NOW()),

-- 00016 WeWork 中国 - 共享办公 → industry_id=6
(1895000000000000016, '00016', 'WeWork 中国', 'SUB_ANCHOR', 6, 'INTERNATIONAL', 2500.00, 2500.00, 'AVAILABLE', 'APPROVED', 1, 0, 16, 0, 0,
 '需灵活分割工位，配备公共会议室和休闲区。目标落位：写字楼8-10层 Office0801-1008', 'admin', NOW(), 'admin', NOW()),

-- 00017 德事（TEC）- 商务服务 → industry_id=6
(1895000000000000017, '00017', '德事（TEC）', 'STANDARD', 6, 'INTERNATIONAL', 800.00, 800.00, 'AVAILABLE', 'APPROVED', 1, 0, 17, 0, 0,
 '服务大企业高管，需精装交付。目标落位：写字楼6层 Office0601-0608', 'admin', NOW(), 'admin', NOW()),

-- 00018 智联招聘 - 商务服务 → industry_id=6
(1895000000000000018, '00018', '智联招聘（区域总部）', 'STANDARD', 6, 'NATIONAL', 1000.00, 1000.00, 'AVAILABLE', 'APPROVED', 1, 0, 18, 0, 0,
 '需配备培训室，容纳50人以上。目标落位：写字楼12层 Office1201-1206', 'admin', NOW(), 'admin', NOW()),

-- 00019 凯悦酒店 - 酒店连锁 → industry_id=6
(1895000000000000019, '00019', '凯悦酒店（Hyatt）', 'ANCHOR', 6, 'INTERNATIONAL', 15000.00, 15000.00, 'AVAILABLE', 'APPROVED', 1, 0, 19, 1, 0,
 '含客房、宴会厅、健身房，需独立配套设施。目标落位：综合体独立楼栋 Hotel01-20层', 'admin', NOW(), 'admin', NOW()),

-- 00020 7-Eleven - 零售/便利店 → industry_id=2
(1895000000000000020, '00020', '7-Eleven 便利店', 'STANDARD', 2, 'INTERNATIONAL', 120.00, 120.00, 'AVAILABLE', 'APPROVED', 1, 0, 20, 0, 0,
 '24小时营业，需预留冷藏设备区域。目标落位：写字楼1F入口旁 1F-Service01', 'admin', NOW(), 'admin', NOW()),

-- 00021 中信银行 - 金融服务 → industry_id=6
(1895000000000000021, '00021', '中信银行（网点）', 'STANDARD', 6, 'NATIONAL', 200.00, 200.00, 'AVAILABLE', 'APPROVED', 1, 0, 21, 0, 0,
 '需配备ATM机区域，安防要求较高。目标落位：商业1F金融区 1F-A10', 'admin', NOW(), 'admin', NOW());
