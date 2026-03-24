import sys
sys.path.insert(0, 'C:/Users/46125/AppData/Roaming/Python/Python313/site-packages')
import pymysql

conn = pymysql.connect(host='localhost', port=3306, user='root', password='12345678', database='mall_manage')
cursor = conn.cursor()
print("=== 检查操作日志菜单 ===")
cursor.execute("SELECT id, menu_name, parent_id, path, component FROM sys_menu WHERE id = 109 OR parent_id = 109")
for row in cursor.fetchall():
    print(f"ID: {row[0]}, 名称: {row[1]}, 父级: {row[2]}, 路径: {row[3]}, 组件: {row[4]}")

print("\n=== 检查角色菜单权限 ===")
cursor.execute("SELECT role_id, menu_id FROM sys_role_menu WHERE menu_id IN (109, 10901, 10902, 10903)")
for row in cursor.fetchall():
    print(f"角色ID: {row[0]}, 菜单ID: {row[1]}")

cursor.close()
conn.close()
