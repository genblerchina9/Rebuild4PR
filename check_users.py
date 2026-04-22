import pymysql

conn = pymysql.connect(
    host='localhost',
    user='root',
    password='root',
    database='mall_manage_system_test',
    charset='utf8mb4'
)

cursor = conn.cursor()
cursor.execute("SELECT id, username, org_id FROM sys_user LIMIT 10")
rows = cursor.fetchall()
for row in rows:
    print(row)

conn.close()