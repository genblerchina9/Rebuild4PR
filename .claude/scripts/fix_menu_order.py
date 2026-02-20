#!/usr/bin/env python3
"""
修复菜单1006的order_num，使其在系统管理中显示在正确位置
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

def fix_order():
    conn = pymysql.connect(**db_config)
    try:
        with conn.cursor() as cursor:
            # 先查看当前order_num分配情况
            cursor.execute("SELECT id, menu_name, order_num FROM sys_menu WHERE parent_id = 1 ORDER BY order_num")
            menus = cursor.fetchall()
            print("当前系统管理子菜单顺序:")
            for m in menus:
                print(f"  {m[2]}: {m[0]} - {m[1]}")

            # 将菜单8（系统日志）及之后的order_num都加1，给1006腾出位置
            cursor.execute("UPDATE sys_menu SET order_num = order_num + 1 WHERE parent_id = 1 AND order_num >= 8")
            conn.commit()
            print(f"\n已调整 {cursor.rowcount} 条记录的order_num")

            # 将菜单1006的order_num设为8（系统日志之前）
            cursor.execute("UPDATE sys_menu SET order_num = 8 WHERE id = 1006")
            conn.commit()
            print("已将菜单1006的order_num设为8")

            # 显示最终结果
            cursor.execute("SELECT id, menu_name, order_num FROM sys_menu WHERE parent_id = 1 ORDER BY order_num")
            menus = cursor.fetchall()
            print("\n最终系统管理子菜单顺序:")
            for m in menus:
                print(f"  {m[2]}: {m[0]} - {m[1]}")

    finally:
        conn.close()

if __name__ == "__main__":
    fix_order()
