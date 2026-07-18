# -*- coding: utf-8 -*-
import sys
sys.stdout.reconfigure(encoding='utf-8')
import json, pymysql
with open('.claude/skills/mysql-query/config/databases.json','r',encoding='utf-8') as f:
    db = json.load(f)['default']
conn = pymysql.connect(host=db['host'], port=db['port'], user=db['user'], password=db['password'], database=db['database'], charset='utf8mb4')
cur = conn.cursor()

# Check composite report menus
cur.execute("""
    SELECT id, parent_id, menu_name, path, menu_type, visible, status, deleted
    FROM sys_menu
    WHERE id = '2047690000000000001' OR parent_id = '2047690000000000001'
    ORDER BY parent_id, order_num
""")
rows = cur.fetchall()
print("=== 综合报表 (id=2047690000000000001) 及子菜单 ===")
for r in rows:
    print(f"id={r[0]} parent={r[1]} name={r[2]} path={r[3]} type={r[4]} visible={r[5]} status={r[6]} deleted={r[7]}")

if not rows:
    print("(无记录)")

print()

# Also check self-report
cur.execute("""
    SELECT id, parent_id, menu_name, path, menu_type, visible, status, deleted
    FROM sys_menu
    WHERE id = '2047680000000000001' OR parent_id = '2047680000000000001'
    ORDER BY parent_id, order_num
""")
rows2 = cur.fetchall()
print("=== 自营报表 (id=2047680000000000001) 及子菜单 ===")
for r in rows2:
    print(f"id={r[0]} parent={r[1]} name={r[2]} path={r[3]} type={r[4]} visible={r[5]} status={r[6]} deleted={r[7]}")

conn.close()
