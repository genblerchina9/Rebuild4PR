import mysql.connector

# 读取SQL文件
with open('D:/Rebuild4PR/database/sql/111_add_operation_log_menu.sql', 'r', encoding='utf-8') as f:
    sql_script = f.read()

# 连接数据库
conn = mysql.connector.connect(
    host='localhost',
    user='root',
    password='12345678',
    database='mall_manage'
)

cursor = conn.cursor()

# 分割SQL语句并执行
statements = [s.strip() for s in sql_script.split(';') if s.strip()]

for stmt in statements:
    if stmt:
        print(f"执行: {stmt[:50]}...")
        try:
            cursor.execute(stmt)
            conn.commit()
        except Exception as e:
            print(f"错误: {e}")

cursor.close()
conn.close()
print("菜单创建完成!")
