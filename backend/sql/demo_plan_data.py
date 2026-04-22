# -*- coding: utf-8 -*-
"""
购物中心计划管理模块 - 展示数据生成脚本
基于行业最佳实践，为北京朝阳店(门店)和上海浦东店(门店)生成完整的计划管理演示数据

数据模型：
- 年度计划 → 部门KPI目标 → 季度执行计划 → 执行任务 → KPI快照 → 复盘/调整
"""

import pymysql
from datetime import date, datetime, timedelta

conn = pymysql.connect(
    host='124.222.222.13', port=6603, user='SYSTEM',
    password='alayadata123', database='mall_manage_system_test',
    charset='utf8mb4'
)
cur = conn.cursor()
now = datetime.now()
today = date.today()
admin = 'admin'

# ============================================================
# 0. 清理旧数据
# ============================================================
print(">>> 清理旧数据...")
for t in ['plan_kpi_snapshot', 'plan_task', 'plan_review', 'plan_adjustment',
          'plan_dept_target', 'plan_quarterly', 'plan_annual']:
    cur.execute(f'DELETE FROM {t}')
conn.commit()
print("    旧数据已清理")

# ============================================================
# 固定ID生成器（避免ID冲突）
# ============================================================
_id_counter = 2050000000000000000
def next_id():
    global _id_counter
    _id_counter += 1
    return _id_counter

# ============================================================
# 1. 年度计划 (plan_annual)
# ============================================================
print(">>> 生成年度计划...")

# 北京朝阳店 2026 - ACTIVE（核心展示数据）
BJ_PLAN_ID = next_id()
cur.execute("""INSERT INTO plan_annual
    (id, plan_no, plan_name, plan_year, org_id, plan_status,
     target_start_date, target_end_date,
     total_income_target, noi_target, overall_lease_rate_target, budget_total,
     description, prepared_by, approved_by, approval_date,
     sort_order, status, deleted, create_by, create_time, update_by, update_time)
VALUES (%s,%s,%s,%s,%s,%s, %s,%s, %s,%s,%s,%s, %s,%s,%s,%s, %s,%s,%s,%s,%s,%s,%s)""",
    [BJ_PLAN_ID, 'AP-2026-001', '2026年度经营计划-北京朝阳Mall', 2026, 1001, 'ACTIVE',
     date(2026,1,1), date(2026,12,31),
     135000000.00, 95000000.00, 93.00, 40000000.00,
     '聚焦招商品质提升、运营效率优化、财务健康管控三大核心目标，打造区域标杆购物中心',
     '张总经理', '王董事长', datetime(2026,1,5,10,0,0),
     1, 1, 0, admin, now, admin, now])

# 上海浦东店 2026 - APPROVED（待激活）
SH_PLAN_ID = next_id()
cur.execute("""INSERT INTO plan_annual
    (id, plan_no, plan_name, plan_year, org_id, plan_status,
     target_start_date, target_end_date,
     total_income_target, noi_target, overall_lease_rate_target, budget_total,
     description, prepared_by, approved_by, approval_date,
     sort_order, status, deleted, create_by, create_time, update_by, update_time)
VALUES (%s,%s,%s,%s,%s,%s, %s,%s, %s,%s,%s,%s, %s,%s,%s,%s, %s,%s,%s,%s,%s,%s,%s)""",
    [SH_PLAN_ID, 'AP-2026-002', '2026年度经营计划-上海浦东Mall', 2026, 1002, 'APPROVED',
     date(2026,1,1), date(2026,12,31),
     110000000.00, 78000000.00, 91.00, 32000000.00,
     '新年度开业运营计划，重点推进品牌升级与会员体系建设',
     '李总经理', None, None,
     2, 1, 0, admin, now, admin, now])

# 总部 2026 - DRAFT（战略规划中）
HQ_PLAN_ID = next_id()
cur.execute("""INSERT INTO plan_annual
    (id, plan_no, plan_name, plan_year, org_id, plan_status,
     target_start_date, target_end_date,
     description, prepared_by,
     sort_order, status, deleted, create_by, create_time, update_by, update_time)
VALUES (%s,%s,%s,%s,%s,%s, %s,%s, %s,%s, %s,%s,%s,%s,%s,%s,%s)""",
    [HQ_PLAN_ID, 'AP-2026-003', '2026年度集团战略计划', 2026, 1, 'DRAFT',
     date(2026,1,1), date(2026,12,31),
     '集团层面年度战略规划，统筹各门店经营目标与资源配置',
     '董事长',
     3, 1, 0, admin, now, admin, now])

print(f"    北京朝阳店(id={BJ_PLAN_ID}) ACTIVE")
print(f"    上海浦东店(id={SH_PLAN_ID}) APPROVED")
print(f"    总部(id={HQ_PLAN_ID}) DRAFT")

# ============================================================
# 2. 部门KPI目标 (plan_dept_target) - 北京朝阳店
# ============================================================
print(">>> 生成部门KPI目标（北京朝阳店）...")

# 部门ID映射
INV_DEPT_1 = 2043879935589146626  # 招商一部（商业）
INV_DEPT_2 = 2043880048139100161  # 招商二部（商务）
OPR_DEPT_1 = 1101                  # 运营部
OPR_DEPT_2 = 2026527362544771074  # 信息部
OPR_DEPT_3 = 2028704130064146433  # 总经办
FIN_DEPT   = 1103                  # 财务部

# dept_targets 数据: (dept_id, indicator_id, annual, q1, q2, q3, q4, weight, person, rule)
# INVESTMENT indicators: 1-出租率, 2-招商完成率, 3-平均租金单价, 4-品牌引进数
inv_targets = [
    # 招商一部 - 主攻国际精品、高端品牌
    (INV_DEPT_1, 1,  94.00, 93.00, 94.00, 95.00, 94.00, 30.0, '王明', '已租面积/总可租面积×100%'),
    (INV_DEPT_1, 2,  90.00, 85.00, 90.00, 92.00, 93.00, 20.0, '王明', '已签约商户数/目标商户数×100%'),
    (INV_DEPT_1, 3,  260.00, 255.00, 258.00, 265.00, 262.00, 25.0, '王明', '月租金总额/总可租面积'),
    (INV_DEPT_1, 4,  8, 2, 2, 3, 1, 25.0, '王明', '期间新签约品牌数量'),
    # 招商二部 - 主攻生活方式、餐饮
    (INV_DEPT_2, 1,  92.00, 91.00, 92.00, 93.00, 92.00, 30.0, '赵刚', '已租面积/总可租面积×100%'),
    (INV_DEPT_2, 2,  88.00, 82.00, 88.00, 90.00, 92.00, 20.0, '赵刚', '已签约商户数/目标商户数×100%'),
    (INV_DEPT_2, 3,  180.00, 175.00, 178.00, 185.00, 182.00, 25.0, '赵刚', '月租金总额/总可租面积'),
    (INV_DEPT_2, 4,  7, 2, 2, 2, 1, 25.0, '赵刚', '期间新签约品牌数量'),
]

# OPERATION indicators: 5-销售额达成率, 6-客流量, 7-租售比, 8-商户满意度
opr_targets = [
    # 运营部 - 核心运营部门
    (OPR_DEPT_1, 5,  95.00, 93.00, 95.00, 97.00, 95.00, 35.0, '李芳', '实际销售额/目标销售额×100%'),
    (OPR_DEPT_1, 6,  5000000, 1100000, 1300000, 1400000, 1200000, 25.0, '李芳', '商场总客流人次'),
    (OPR_DEPT_1, 7,  15.00, 15.50, 15.00, 14.50, 15.00, 20.0, '李芳', '月租金总额/月销售额总额×100%'),
    (OPR_DEPT_1, 8,  90.00, 88.00, 90.00, 92.00, 90.00, 20.0, '李芳', '年度商户满意度调查评分'),
    # 信息部 - 支撑部门，目标适度
    (OPR_DEPT_2, 5,  None, None, None, None, None, 35.0, '陈伟', '系统支撑销售达成'),
    (OPR_DEPT_2, 6,  None, None, None, None, None, 25.0, '陈伟', '客流系统数据准确性'),
    (OPR_DEPT_2, 7,  None, None, None, None, None, 20.0, '陈伟', '信息系统成本控制'),
    (OPR_DEPT_2, 8,  85.00, 83.00, 85.00, 87.00, 85.00, 20.0, '陈伟', '内部系统满意度'),
    # 总经办 - 管理协调
    (OPR_DEPT_3, 5,  None, None, None, None, None, 35.0, '刘洋', '统筹协调运营达成'),
    (OPR_DEPT_3, 6,  None, None, None, None, None, 25.0, '刘洋', '统筹客流目标'),
    (OPR_DEPT_3, 7,  None, None, None, None, None, 20.0, '刘洋', '统筹租售比控制'),
    (OPR_DEPT_3, 8,  88.00, 86.00, 88.00, 90.00, 88.00, 20.0, '刘洋', '跨部门协调满意度'),
]

# FINANCE indicators: 9-收入达成率, 10-收缴率, 11-费用控制率, 12-NOI
fin_targets = [
    (FIN_DEPT, 9,   98.00, 96.00, 97.00, 99.00, 100.00, 30.0, '周洁', '实际收入/目标收入×100%'),
    (FIN_DEPT, 10,  95.00, 94.00, 95.00, 96.00, 95.00, 25.0, '周洁', '已收金额/应收金额×100%'),
    (FIN_DEPT, 11,  92.00, 93.00, 92.00, 91.00, 92.00, 20.0, '周洁', '预算费用/实际费用×100%'),
    (FIN_DEPT, 12,  95000000.00, 22000000.00, 24000000.00, 26000000.00, 23000000.00, 25.0, '周洁', '总收入-运营成本'),
]

# 插入所有 dept_targets
dept_target_ids = {}  # key: (dept_id, indicator_id) -> target_id
for dept_id, ind_id, annual, q1, q2, q3, q4, weight, person, rule in inv_targets + opr_targets + fin_targets:
    tid = next_id()
    dept_target_ids[(dept_id, ind_id)] = tid
    cur.execute("""INSERT INTO plan_dept_target
        (id, annual_plan_id, department, dept_id, indicator_id,
         annual_target, q1_target, q2_target, q3_target, q4_target,
         weight, measurement_rule, responsible_person, target_status,
         sort_order, status, deleted, create_by, create_time, update_by, update_time)
VALUES (%s,%s,%s,%s,%s, %s,%s,%s,%s,%s, %s,%s,%s,%s, %s,%s,%s,%s,%s,%s,%s)""",
        [tid, BJ_PLAN_ID, 'INVESTMENT' if ind_id <= 4 else ('FINANCE' if ind_id >= 9 else 'OPERATION'),
         dept_id, ind_id, annual, q1, q2, q3, q4,
         weight, rule, person, 'ACTIVE',
         ind_id, 1, 0, admin, now, admin, now])

print(f"    已生成 {len(inv_targets) + len(opr_targets) + len(fin_targets)} 条部门目标")

# ============================================================
# 3. 季度执行计划 (plan_quarterly) - 北京朝阳店
# ============================================================
print(">>> 生成季度计划（北京朝阳店）...")

quarters = [
    (1, 'Q1', date(2026,1,1), date(2026,3,31), 'COMPLETED',
     'Q1为全年开局，重点完成春节营销活动、品牌续约谈判启动、年初客流提升',
     '春节档期客流集中，需加强安保和现场管理；新品牌入驻装修工期紧张',
     '张总经理'),
    (2, 'Q2', date(2026,4,1), date(2026,6,30), 'ACTIVE',
     'Q2聚焦五一黄金周营销、夏季品牌调整、会员体系升级推广',
     '部分商户租约到期需续签谈判；夏季装修影响客流',
     '张总经理'),
    (3, 'Q3', date(2026,7,1), date(2026,9,30), 'DRAFT',
     'Q3暑期营销活动策划、秋季新品发布、KPI中期考核评估',
     '暑期客流波动大；台风暴雨天气应急预案', ''),
    (4, 'Q4', date(2026,10,1), date(2026,12,31), 'DRAFT',
     'Q4双11/圣诞营销冲刺、年度目标收官、年终复盘与下年度规划',
     '年底商户流失风险；年度费用结算压力', ''),
]

quarter_ids = {}
for q_num, yq, start, end, status, tasks, risks, person in quarters:
    qid = next_id()
    quarter_ids[q_num] = qid
    cur.execute("""INSERT INTO plan_quarterly
        (id, annual_plan_id, quarter, plan_name, year_quarter,
         start_date, end_date, quarter_status,
         key_tasks, key_risks, responsible_person,
         sort_order, status, deleted, create_by, create_time, update_by, update_time)
VALUES (%s,%s,%s,%s,%s, %s,%s,%s, %s,%s,%s, %s,%s,%s,%s,%s,%s,%s)""",
        [qid, BJ_PLAN_ID, q_num, f'2026-{yq}季度执行计划', f'2026-{yq}',
         start, end, status, tasks, risks, person,
         q_num, 1, 0, admin, now, admin, now])

print(f"    已生成 4 个季度计划（Q1=COMPLETED, Q2=ACTIVE, Q3/Q4=DRAFT）")

# ============================================================
# 4. 执行任务 (plan_task) - 北京朝阳店
# ============================================================
print(">>> 生成执行任务（北京朝阳店）...")

tasks_data = [
    # Q1 已完成的任务
    ('TASK-2026-001', '春节档期营销活动执行', 'INVESTMENT', 1, 2043879935589146626,
     'HIGH', 'COMPLETED', 100, '2026-02-28', '王明',
     '完成春节主题装饰、满减促销、抽奖活动，活动期间客流同比增长12%',
     dept_target_ids.get((INV_DEPT_1, 1))),
    ('TASK-2026-002', 'Q1品牌续约谈判', 'INVESTMENT', 1, 2043880048139100161,
     'HIGH', 'COMPLETED', 100, '2026-03-15', '赵刚',
     '完成5个到期品牌续约谈判，续约率100%，平均租金上调3%',
     dept_target_ids.get((INV_DEPT_2, 2))),
    ('TASK-2026-003', 'Q1商户满意度调查', 'OPERATION', 1, 1101,
     'NORMAL', 'COMPLETED', 100, '2026-03-31', '李芳',
     '完成全量商户满意度调查，综合得分88.5分，较去年同期提升2.3分',
     dept_target_ids.get((OPR_DEPT_1, 8))),
    ('TASK-2026-004', 'Q1费用预算执行', 'FINANCE', 1, 1103,
     'NORMAL', 'COMPLETED', 100, '2026-03-31', '周洁',
     'Q1实际费用980万元，预算执行率93%，低于预算目标',
     dept_target_ids.get((FIN_DEPT, 11))),
    # Q2 进行中的任务
    ('TASK-2026-005', '五一黄金周营销策划', 'OPERATION', 2, 1101,
     'HIGH', 'IN_PROGRESS', 75, '2026-05-05', '李芳',
     '策划五一7天狂欢活动，目标客流提升20%，销售额提升15%',
     dept_target_ids.get((OPR_DEPT_1, 5))),
    ('TASK-2026-006', '新品牌Dior入驻装修跟进', 'INVESTMENT', 2, 2043879935589146626,
     'HIGH', 'IN_PROGRESS', 60, '2026-05-15', '王明',
     '跟进Dior专柜装修进度，协调物业、消防审批流程',
     dept_target_ids.get((INV_DEPT_1, 4))),
    ('TASK-2026-007', '会员体系V2.0上线', 'OPERATION', 2, 2026527362544771074,
     'NORMAL', 'IN_PROGRESS', 45, '2026-06-30', '陈伟',
     '升级会员积分体系，新增会员等级权益和专属活动',
     None),
    ('TASK-2026-008', 'Q2租金催收专项行动', 'FINANCE', 2, 1103,
     'HIGH', 'IN_PROGRESS', 50, '2026-06-15', '周洁',
     '针对Q2到期货款进行专项催收，目标收缴率达到96%',
     dept_target_ids.get((FIN_DEPT, 10))),
    # Q2 待开始的任务
    ('TASK-2026-009', '夏季品牌招商推广', 'INVESTMENT', 2, 2043880048139100161,
     'NORMAL', 'PENDING', 0, '2026-06-30', '赵刚',
     '针对餐饮和生活方式品类进行夏季招商推广，目标引进2个新品牌',
     dept_target_ids.get((INV_DEPT_2, 4))),
    ('TASK-2026-010', '半年度NOI核算分析', 'FINANCE', 2, 1103,
     'NORMAL', 'PENDING', 0, '2026-07-15', '周洁',
     '完成上半年NOI核算，分析收入结构并优化成本管控方案',
     dept_target_ids.get((FIN_DEPT, 12))),
    # 已逾期（展示告警场景）
    ('TASK-2026-011', '停车场智能改造方案', 'OPERATION', 1, 2026527362544771074,
     'LOW', 'OVERDUE', 30, '2026-03-31', '陈伟',
     '停车场智能化升级方案设计，含车牌识别、无感支付功能',
     None),
    # 已取消（展示取消场景）
    ('TASK-2026-012', '屋顶花园改造项目', 'OPERATION', 1, 2028704130064146433,
     'LOW', 'CANCELLED', 10, '2026-04-30', '刘洋',
     '因预算调整，屋顶花园改造项目暂缓执行',
     None),
]

task_ids = []
for task_no, name, dept, q_num, assigned_dept, priority, status, progress, deadline, assigned_to, desc, dt_id in tasks_data:
    tid = next_id()
    task_ids.append(tid)
    q_id = quarter_ids.get(q_num)
    cur.execute("""INSERT INTO plan_task
        (id, annual_plan_id, quarterly_plan_id, dept_target_id,
         task_no, task_name, department, task_type,
         target_value, deadline, assigned_to, assigned_dept_id,
         priority, task_status, progress, description,
         sort_order, status, deleted, create_by, create_time, update_by, update_time)
VALUES (%s,%s,%s,%s, %s,%s,%s,%s, %s,%s,%s,%s, %s,%s,%s,%s, %s,%s,%s,%s,%s,%s,%s)""",
        [tid, BJ_PLAN_ID, q_id, dt_id,
         task_no, name, dept, 'KEY',
         None, deadline, assigned_to, assigned_dept,
         priority, status, progress, desc,
         len(task_ids)+1, 1, 0, admin, now, admin, now])

print(f"    已生成 {len(tasks_data)} 条任务（COMPLETED×4, IN_PROGRESS×4, PENDING×2, OVERDUE×1, CANCELLED×1）")

# ============================================================
# 5. KPI快照 (plan_kpi_snapshot) - Q1实际值
# ============================================================
print(">>> 生成KPI快照（Q1实际数据）...")

# Q1 snapshots for key indicators (showing actual vs target)
snapshots_data = [
    # (dept_target_id, snapshot_date, period, target, actual)
    # 招商一部 Q1
    (dept_target_ids.get((INV_DEPT_1, 1)), date(2026,3,31), '2026-Q1', 93.00, 93.20),    # 出租率略超目标
    (dept_target_ids.get((INV_DEPT_1, 2)), date(2026,3,31), '2026-Q1', 85.00, 83.50),    # 招商完成率略低
    (dept_target_ids.get((INV_DEPT_1, 3)), date(2026,3,31), '2026-Q1', 255.00, 258.00),  # 租金单价超预期
    (dept_target_ids.get((INV_DEPT_1, 4)), date(2026,3,31), '2026-Q1', 2, 2),            # 品牌引进达标
    # 招商二部 Q1
    (dept_target_ids.get((INV_DEPT_2, 1)), date(2026,3,31), '2026-Q1', 91.00, 90.80),    # 出租率略低
    (dept_target_ids.get((INV_DEPT_2, 2)), date(2026,3,31), '2026-Q1', 82.00, 80.00),    # 招商完成率未达标
    # 运营部 Q1
    (dept_target_ids.get((OPR_DEPT_1, 5)), date(2026,3,31), '2026-Q1', 93.00, 94.20),    # 销售达成超预期
    (dept_target_ids.get((OPR_DEPT_1, 6)), date(2026,3,31), '2026-Q1', 1100000, 1150000),# 客流超预期
    (dept_target_ids.get((OPR_DEPT_1, 7)), date(2026,3,31), '2026-Q1', 15.50, 15.20),    # 租售比良好
    (dept_target_ids.get((OPR_DEPT_1, 8)), date(2026,3,31), '2026-Q1', 88.00, 88.50),    # 满意度达标
    # 财务部 Q1
    (dept_target_ids.get((FIN_DEPT, 9)), date(2026,3,31), '2026-Q1', 96.00, 97.30),      # 收入达成超预期
    (dept_target_ids.get((FIN_DEPT, 10)), date(2026,3,31), '2026-Q1', 94.00, 94.80),      # 收缴率达标
    (dept_target_ids.get((FIN_DEPT, 11)), date(2026,3,31), '2026-Q1', 93.00, 93.50),      # 费用控制良好
    (dept_target_ids.get((FIN_DEPT, 12)), date(2026,3,31), '2026-Q1', 22000000, 22800000),# NOI超预期
]

for dt_id, snap_date, period, target, actual in snapshots_data:
    if dt_id is None:
        continue
    rate = round((actual / target * 100) if target and target != 0 else 0, 2)
    sid = next_id()
    cur.execute("""INSERT INTO plan_kpi_snapshot
        (id, annual_plan_id, dept_target_id, snapshot_date, snapshot_type,
         period_label, target_value, actual_value, achievement_rate,
         calc_method, snapshot_by, create_time, deleted)
VALUES (%s,%s,%s,%s,%s, %s,%s,%s,%s, %s,%s,%s,%s)""",
        [sid, BJ_PLAN_ID, dt_id, snap_date, 'QUARTERLY',
         period, target, actual, rate,
         'AUTO', admin, now, 0])

print(f"    已生成 {len([s for s in snapshots_data if s[0]])} 条Q1 KPI快照")

# ============================================================
# 6. 计划复盘 (plan_review) - 北京朝阳店
# ============================================================
print(">>> 生成复盘记录...")

reviews = [
    (BJ_PLAN_ID, quarter_ids[1], 'QUARTERLY', '2026-Q1', date(2026,4,5),
     '张总经理、王明、赵刚、李芳、周洁',
     'Q1整体经营平稳开局。出租率93.2%超额完成目标，Dior等高端品牌入驻提升项目调性；'
     '春节营销活动客流同比增长12%，销售额达成率94.2%表现优异。NOI 2280万超预算目标。',
     '招商二部完成率80%未达预期，部分品牌谈判周期过长；停车场智能改造项目进度滞后；'
     '屋顶花园项目因预算不足暂缓，影响顾客体验提升计划。',
     '招商谈判需提前2个月启动，预留充分审批时间；'
     '建立月度KPI预警机制，低于90%达成率的指标需提交改善方案；'
     '跨部门协作需加强，建立周例会制度。',
     '1. 启动Q2品牌招商加速计划\n2. 建立KPI月度预警机制\n3. 推进停车场改造重启评估',
     87.5, 'PUBLISHED', '张总经理'),

    (BJ_PLAN_ID, None, 'MONTHLY', '2026-03', date(2026,4,3),
     '李芳、陈伟',
     '3月为春节后淡季，通过女神节、开学季等主题活动有效稳住客流。'
     '线上会员小程序DAU突破5000，会员消费占比提升至35%。',
     '会员体系功能不够完善，缺少积分兑换商城；'
     '部分区域WIFI信号弱影响顾客体验。',
     '加速会员体系V2.0开发，重点完善积分商城；'
     'WIFI覆盖方案纳入Q2基础设施改造计划。',
     '1. 4月底前完成会员V2.0需求评审\n2. Q2启动WIFI覆盖优化',
     82.0, 'PUBLISHED', '李芳'),

    (BJ_PLAN_ID, None, 'WEEKLY', '2026-W15', date(2026,4,11),
     '各部门负责人',
     '本周五一活动策划进入执行阶段，已对接15家商户参与联合促销；'
     'Dior装修进度正常，预计5月10日完工。',
     'Dior装修期间相邻商户反映噪音和粉尘问题，需加强管理。',
     '装修施工时间调整为夜间，减少对营业影响。',
     '1. 跟进五一物料制作\n2. 协调Dior装修施工时间',
     None, 'DRAFT', '刘洋'),
]

for ann_id, q_id, r_type, period, r_date, participants, summary, issues, lessons, actions, score, r_status, prepared_by in reviews:
    rid = next_id()
    cur.execute("""INSERT INTO plan_review
        (id, annual_plan_id, quarterly_plan_id,
         review_type, review_period, review_date, participants,
         summary, issues, lessons, action_items, score,
         review_status, prepared_by,
         sort_order, deleted, create_by, create_time, update_by, update_time)
VALUES (%s,%s,%s, %s,%s,%s,%s, %s,%s,%s,%s,%s, %s,%s, %s,%s,%s,%s,%s,%s)""",
        [rid, ann_id, q_id,
         r_type, period, r_date, participants,
         summary, issues, lessons, actions, score,
         r_status, prepared_by,
         len(reviews), 0, admin, now, admin, now])

print(f"    已生成 {len(reviews)} 条复盘记录（QUARTERLY×1, MONTHLY×1, WEEKLY×1）")

# ============================================================
# 7. 目标调整 (plan_adjustment) - 北京朝阳店
# ============================================================
print(">>> 生成目标调整记录...")

adjustments = [
    # 已通过的调整：Q1实际出租率超预期，Q2目标上调
    (dept_target_ids.get((INV_DEPT_1, 1)), 'ADJ-2026-001',
     94.00, 95.00, 'Q1实际出租率达93.2%超预期，结合五一营销活动预期，建议将Q2目标从94%上调至95%',
     date(2026,4,15), 'APPROVED', '王董事长', datetime(2026,4,16,14,30,0), '同意，五一活动期间应抓住客流高峰提升出租率'),

    # 审批中的调整：招商二部品牌引进目标调整
    (dept_target_ids.get((INV_DEPT_2, 4)), 'ADJ-2026-002',
     7, 6, '市场环境变化，餐饮品牌引进难度增大，建议将全年品牌引进数从7调整为6，确保引进质量',
     date(2026,4,17), 'PENDING_APPROVAL', None, None, None),

    # 已驳回的调整：费用控制率下调申请
    (dept_target_ids.get((FIN_DEPT, 11)), 'ADJ-2026-003',
     92.00, 88.00, '因物业设备老化维修费用增加，建议下调费用控制率目标',
     date(2026,4,10), 'REJECTED', '王董事长', datetime(2026,4,12,9,0,0), '设备维修应通过专项预算解决，不影响年度费用控制目标'),
]

for dt_id, adj_no, orig_val, prop_val, reason, eff_date, status, approver, appr_date, comments in adjustments:
    if dt_id is None:
        continue
    aid = next_id()
    cur.execute("""INSERT INTO plan_adjustment
        (id, annual_plan_id, dept_target_id,
         adjustment_no, original_value, proposed_value, adjustment_reason,
         effective_date, adjustment_status,
         approved_by, approval_date, approval_comments,
         deleted, create_by, create_time, update_by, update_time)
VALUES (%s,%s,%s, %s,%s,%s,%s, %s,%s, %s,%s,%s, %s,%s,%s,%s,%s)""",
        [aid, BJ_PLAN_ID, dt_id,
         adj_no, orig_val, prop_val, reason,
         eff_date, status,
         approver, appr_date, comments,
         0, admin, now, admin, now])

print(f"    已生成 {len([a for a in adjustments if a[0]])} 条调整记录（APPROVED×1, PENDING×1, REJECTED×1）")

# ============================================================
# 8. 上海浦东店基础数据
# ============================================================
print(">>> 生成上海浦东店基础数据...")

# 上海的季度计划（APPROVED状态，有季度但未激活）
SH_DEPT_INV = 1202  # 招商部
SH_DEPT_OPR = 1201  # 运营部
SH_DEPT_FIN = 1203  # 财务部

for q in range(1, 5):
    qid = next_id()
    cur.execute("""INSERT INTO plan_quarterly
        (id, annual_plan_id, quarter, plan_name, year_quarter,
         start_date, end_date, quarter_status,
         sort_order, status, deleted, create_by, create_time, update_by, update_time)
VALUES (%s,%s,%s,%s,%s, %s,%s,%s, %s,%s,%s,%s,%s,%s,%s)""",
        [qid, SH_PLAN_ID, q, f'2026-Q{q}季度执行计划', f'2026-Q{q}',
         date(2026, 3*q-2, 1), date(2026, 3*q, 30) if q < 4 else date(2026, 12, 31),
         'DRAFT',
         q, 1, 0, admin, now, admin, now])

# 上海的 dept_targets（部分填写，APPROVED但未完全填满）
sh_targets = [
    (SH_DEPT_INV, 1, 91.00, 90.00, 91.00, 92.00, 91.00, 30.0, '李强', '已租面积/总可租面积×100%'),
    (SH_DEPT_INV, 2, 85.00, None, None, None, None, 20.0, '李强', '已签约商户数/目标商户数×100%'),
    (SH_DEPT_INV, 3, 170.00, None, None, None, None, 25.0, '李强', '月租金总额/总可租面积'),
    (SH_DEPT_INV, 4, 5, None, None, None, None, 25.0, '李强', '期间新签约品牌数量'),
    (SH_DEPT_OPR, 5, 93.00, None, None, None, None, 35.0, '张敏', '实际销售额/目标销售额×100%'),
    (SH_DEPT_OPR, 6, 3800000, None, None, None, None, 25.0, '张敏', '商场总客流人次'),
    (SH_DEPT_OPR, 7, 16.00, None, None, None, None, 20.0, '张敏', '月租金总额/月销售额总额×100%'),
    (SH_DEPT_OPR, 8, 88.00, None, None, None, None, 20.0, '张敏', '年度商户满意度调查评分'),
    (SH_DEPT_FIN, 9,  97.00, None, None, None, None, 30.0, '吴丽', '实际收入/目标收入×100%'),
    (SH_DEPT_FIN, 10, 94.00, None, None, None, None, 25.0, '吴丽', '已收金额/应收金额×100%'),
    (SH_DEPT_FIN, 11, 90.00, None, None, None, None, 20.0, '吴丽', '预算费用/实际费用×100%'),
    (SH_DEPT_FIN, 12, 78000000.00, None, None, None, None, 25.0, '吴丽', '总收入-运营成本'),
]

for dept_id, ind_id, annual, q1, q2, q3, q4, weight, person, rule in sh_targets:
    tid = next_id()
    cur.execute("""INSERT INTO plan_dept_target
        (id, annual_plan_id, department, dept_id, indicator_id,
         annual_target, q1_target, q2_target, q3_target, q4_target,
         weight, measurement_rule, responsible_person, target_status,
         sort_order, status, deleted, create_by, create_time, update_by, update_time)
VALUES (%s,%s,%s,%s,%s, %s,%s,%s,%s,%s, %s,%s,%s,%s, %s,%s,%s,%s,%s,%s,%s)""",
        [tid, SH_PLAN_ID, 'INVESTMENT' if ind_id <= 4 else ('FINANCE' if ind_id >= 9 else 'OPERATION'),
         dept_id, ind_id, annual, q1, q2, q3, q4,
         weight, rule, person, 'ACTIVE',
         ind_id, 1, 0, admin, now, admin, now])

print(f"    已生成上海浦东店 {len(sh_targets)} 条部门目标 + 4 个季度计划")

# ============================================================
# 提交所有数据
# ============================================================
conn.commit()
conn.close()

print()
print("=" * 60)
print("  展示数据生成完成！")
print("=" * 60)
print()
print("数据概览：")
print(f"  年度计划: 3条（北京ACTIVE / 上海APPROVED / 总部DRAFT）")
print(f"  部门目标: 北京24条 + 上海12条")
print(f"  季度计划: 北京4条(Q1完成/Q2执行中) + 上海4条(草稿)")
print(f"  执行任务: 12条（完成4/进行4/待始2/逾期1/取消1）")
print(f"  KPI快照: Q1实际值14条")
print(f"  计划复盘: 3条（季度/月度/周度）")
print(f"  目标调整: 3条（通过/审批中/驳回）")
