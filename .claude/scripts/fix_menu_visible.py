#!/usr/bin/env python3
"""
修复菜单1006的visible字段，使其在侧边栏可见
"""
import pymysql

db_config = {
    "host": "101.43.23.158",
    "port": 15000,
    "database": "mall_manage_system",
    "user": "SYSTEM",
    "password": "alayadata123",
    "charset": "utf8mb4",
    "connect_timeout": 30
}

def fix_visible():
    conn = pymysql.connect(**db_config)
    try:
        with conn.cursor() as cursor:
            # 检查修复前状态
            cursor.execute("SELECT id, menu_name, visible FROM sys_menu WHERE id = 1006")
            before = cursor.fetchone()
            print(f"修复前: id={before[0]}, menu_name={before[1]}, visible={before[2]}")

            # 执行修复 - visible=1 表示显示
            cursor.execute("UPDATE sys_menu SET visible = 1 WHERE id = 1006")
            conn.commit()
            print(f"已更新 {cursor.rowcount} 条记录")

            # 检查修复后状态
            cursor.execute("SELECT id, menu_name, visible FROM sys_menu WHERE id = 1006")
            after = cursor.fetchone()
            print(f"修复后: id={after[0]}, menu_name={after[1]}, visible={after[2]}")

    finally:
        conn.close()

if __name__ == "__main__":
    fix_visible()
