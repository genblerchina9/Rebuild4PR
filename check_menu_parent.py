import pymysql

conn = pymysql.connect(
    host='124.222.222.13',
    port=6603,
    user='root',
    password='root',
    database='mall_manage_system_test',
    charset='utf8mb4'
)

cursor = conn.cursor()

# Check menus with id < 100 (system management menus)
cursor.execute("SELECT id, menu_name, parent_id, menu_type FROM sys_menu WHERE id < 1000 ORDER BY id")
rows = cursor.fetchall()
print("=== System Management Menus (id < 1000) ===")
for row in rows[:30]:
    print(f"id={row[0]}, parent_id={row[2]}, type={row[3]}, name={row[1]}")

# Also check menu id=2 and 3 specifically
cursor.execute("SELECT id, menu_name, parent_id FROM sys_menu WHERE id IN (1,2,3,4,5)")
rows = cursor.fetchall()
print("\n=== Specific menus (1,2,3,4,5) ===")
for row in rows:
    print(f"id={row[0]}, parent_id={row[2]}, name={row[1]}")

conn.close()
