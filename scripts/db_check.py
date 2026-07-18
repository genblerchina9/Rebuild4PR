# -*- coding: utf-8 -*-
"""② 数据一致性校验 —— 连源库 dev（= demo 数据源）"""
import sys, subprocess
try:
    import pymysql
except ImportError:
    subprocess.check_call([sys.executable, "-m", "pip", "install", "pymysql", "-q"])
    import pymysql

conn = pymysql.connect(host="124.222.222.13", port=6603, user="SYSTEM",
                      password="alayadata123", database="mall_manage_system_dev", charset="utf8mb4")
cur = conn.cursor()

def q(sql):
    try:
        cur.execute(sql)
        return cur.fetchall()
    except Exception as e:
        return f"ERR: {e}"

def cnt(table):
    r = q(f"SELECT COUNT(*) FROM `{table}`")
    return r[0][0] if isinstance(r, list) and r else r

print("=" * 60)
print("数据一致性校验 · 源库 dev（= demo mall_demo 数据源）")
print("=" * 60)

# 1. 表概览
tabs = q("SHOW TABLES")
tabs = [t[0] for t in tabs] if isinstance(tabs, list) else []
print(f"\n[1] 表总数: {len(tabs)}")

# 2. 关键业务表记录数
print("\n[2] 关键业务表记录数:")
key = ["merchant_info","merchant_intention","merchant_brand","asset_shop","asset_building","asset_floor",
       "contract","contract_rent","merchant_contract","bill","payment_plan","payment_record",
       "business_settlement","sales_record","joint_contract","merchant_deposit","sys_user","sys_menu",
       "merchant_renovation","work_order"]
found = {}
for t in key:
    for real in tabs:
        if real == t or real.endswith("_"+t) or real.startswith(t+"_") or t in real:
            c = cnt(real)
            found[real] = c
            print(f"    {real:30s}: {c}")
            break

# 3. 金额异常检测（找 amount/fee 相关列）
print("\n[3] 金额异常检测（负值/NULL）:")
amount_tables = [t for t in tabs if any(k in t for k in ["bill","payment","fee","deposit","settlement","sales"]) and t in found]
for t in amount_tables[:8]:
    cols = q(f"SELECT column_name FROM information_schema.columns WHERE table_schema='mall_manage_system_dev' AND table_name='{t}' AND (column_name LIKE '%amount%' OR column_name LIKE '%fee%' OR column_name LIKE '%money%' OR column_name LIKE '%total%' OR column_name LIKE '%paid%' OR column_name LIKE '%due%')")
    cols = [c[0] for c in cols] if isinstance(cols, list) else []
    for col in cols[:3]:
        r = q(f"SELECT COUNT(*) FROM `{t}` WHERE `{col}` < 0")
        neg = r[0][0] if isinstance(r, list) and r else 0
        r2 = q(f"SELECT COUNT(*) FROM `{t}` WHERE `{col}` IS NULL")
        nl = r2[0][0] if isinstance(r2, list) and r2 else 0
        if neg or nl:
            print(f"    {t}.{col}: 负值={neg}, NULL={nl}")

# 4. 状态分布（合同/账单/意向）
print("\n[4] 关键状态分布:")
for t, col in [("contract","contract_status"),("bill","bill_status"),("merchant_intention","intention_status"),("asset_shop","status")]:
    if t in found and isinstance(found[t], int) and found[t] >= 0:
        r = q(f"SELECT `{col}`, COUNT(*) FROM `{t}` GROUP BY `{col}`")
        if isinstance(r, list) and r:
            dist = ", ".join(f"{k}={v}" for k, v in r)
            print(f"    {t}.{col}: {dist}")

# 5. 孤儿数据
print("\n[5] 孤儿数据检测:")
checks = [
    ("合同无商户", "SELECT COUNT(*) FROM contract c LEFT JOIN merchant_info m ON c.merchant_id=m.id WHERE c.merchant_id IS NOT NULL AND m.id IS NULL", "contract"),
    ("铺位无楼层", "SELECT COUNT(*) FROM asset_shop s LEFT JOIN asset_floor f ON s.floor_id=f.id WHERE s.floor_id IS NOT NULL AND f.id IS NULL", "asset_shop"),
]
for name, sql, t in checks:
    if t in found:
        r = q(sql)
        print(f"    {name}: {r[0][0] if isinstance(r,list) and r else r}")

# 6. 业务闭环校验（应收=实收+欠收）
print("\n[6] 业务闭环校验:")
r = q("""SELECT COUNT(*) as bad FROM bill
         WHERE amount_due IS NOT NULL AND amount_paid IS NOT NULL AND amount_unpaid IS NOT NULL
         AND ABS((amount_due - amount_paid - amount_unpaid)) > 0.01""")
print(f"    账单 应收≠实收+欠收 的异常数: {r[0][0] if isinstance(r,list) and r else '（字段不符，跳过）'}")

print("\n" + "=" * 60)
print("校验完成")
conn.close()
