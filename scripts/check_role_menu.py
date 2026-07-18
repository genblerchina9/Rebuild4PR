# -*- coding: utf-8 -*-
import sys
sys.stdout.reconfigure(encoding='utf-8')
import json, pymysql
with open('.claude/skills/mysql-query/config/databases.json','r',encoding='utf-8') as f:
    db = json.load(f)['default']
conn = pymysql.connect(host=db['host'], port=db['port'], user=db['user'], password=db['password'], database=db['database'], charset='utf8mb4')
cur = conn.cursor()

# Check which roles have access to composite and self-report menus
menu_ids = ['2047690000000000001','2047690000000000011','2047690000000000012','2047690000000000013','2047690000000000014',
            '2047680000000000001','2047680000000000011','2047680000000000012','2047680000000000013','2047680000000000014',
            '2047680000000000015','2047680000000000016','2047680000000000017']

placeholders = ','.join(['%s'] * len(menu_ids))
cur.execute(f"""
    SELECT rm.role_id, r.role_name, rm.menu_id, m.menu_name
    FROM sys_role_menu rm
    JOIN sys_role r ON r.id = rm.role_id
    JOIN sys_menu m ON m.id = rm.menu_id
    WHERE rm.menu_id IN ({placeholders})
    ORDER BY r.role_name, m.menu_name
""", menu_ids)

rows = cur.fetchall()
if rows:
    print(f"=== 角色权限绑定 ({len(rows)} 条) ===")
    for r in rows:
        print(f"  角色: {r[1]} -> 菜单: {r[3]}")
else:
    print("=== 无任何角色绑定这些菜单！===")

print()

# Check all roles
cur.execute("SELECT id, role_name, role_key, status FROM sys_role WHERE deleted = 0")
roles = cur.fetchall()
print("=== 所有角色 ===")
for r in roles:
    print(f"  id={r[0]} name={r[1]} key={r[2]} status={r[3]}")

conn.close()
