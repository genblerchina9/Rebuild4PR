#!/usr/bin/env python3
"""
临时脚本：修复菜单1006的parent_id
"""
import pymysql

# 数据库连接配置
db_config = {
    "host": "101.43.23.158",
    "port": 15000,
    "database": "mall_manage_system",
    "user": "SYSTEM",
    "password": "alayadata123",
    "charset": "utf8mb4",
    "connect_timeout": 30
}

def fix_menu():
    conn = pymysql.connect(**db_config)
    try:
        with conn.cursor() as cursor:
            # 检查修复前状态
            cursor.execute("SELECT id, menu_name, parent_id FROM sys_menu WHERE id = 1006")
            before = cursor.fetchone()
            print(f"修复前: id={before[0]}, menu_name={before[1]}, parent_id={before[2]}")

            # 执行修复
            cursor.execute("UPDATE sys_menu SET parent_id = 1 WHERE id = 1006")
            conn.commit()
            print(f"已更新 {cursor.rowcount} 条记录")

            # 检查修复后状态
            cursor.execute("SELECT id, menu_name, parent_id FROM sys_menu WHERE id = 1006")
            after = cursor.fetchone()
            print(f"修复后: id={after[0]}, menu_name={after[1]}, parent_id={after[2]}")

            # 显示系统管理下的所有子菜单
            cursor.execute("SELECT id, menu_name, order_num FROM sys_menu WHERE parent_id = 1 ORDER BY order_num")
            children = cursor.fetchall()
            print(f"\n系统管理下的子菜单 ({len(children)} 个):")
            for child in children:
                print(f"  - {child[0]}: {child[1]} (order_num={child[2]})")

    finally:
        conn.close()

if __name__ == "__main__":
    fix_menu()
