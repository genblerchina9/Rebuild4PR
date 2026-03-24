#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Update invoice menu names to Chinese"""

import pymysql
import sys

if sys.platform == 'win32':
    import codecs
    sys.stdout = codecs.getwriter('utf-8')(sys.stdout.buffer, 'strict')

DB_CONFIG = {
    'host': '124.222.222.13',
    'port': 6603,
    'user': 'SYSTEM',
    'password': 'alayadata123',
    'database': 'mall_manage_system',
    'charset': 'utf8mb4'
}

def main():
    conn = pymysql.connect(**DB_CONFIG)
    cursor = conn.cursor()

    print("=" * 60)
    print("Updating Invoice Menu Names to Chinese")
    print("=" * 60)

    # Update menu names
    updates = [
        (1800, '发票管理'),
        (1801, '开票申请'),
        (1802, '开票处理'),
        (1803, '发票记录'),
    ]

    for menu_id, chinese_name in updates:
        cursor.execute("UPDATE sys_menu SET menu_name = %s WHERE id = %s", (chinese_name, menu_id))
        print(f"  Updated {menu_id}: {chinese_name}")

    conn.commit()

    # Update button permission names too
    button_updates = [
        (180101, '查询申请'),
        (180102, '创建申请'),
        (180103, '申请详情'),
        (180201, '查询待开票'),
        (180202, '开具发票'),
        (180203, '查询状态'),
        (180301, '查询记录'),
        (180302, '查看详情'),
        (180303, '发票红冲'),
        (180304, '补交付'),
    ]

    print("\nUpdating button permissions:")
    for menu_id, chinese_name in button_updates:
        cursor.execute("UPDATE sys_menu SET menu_name = %s WHERE id = %s", (chinese_name, menu_id))
        print(f"  Updated {menu_id}: {chinese_name}")

    conn.commit()

    # Verification
    print("\nVerification:")
    cursor.execute("""
        SELECT id, menu_name, path FROM sys_menu WHERE id BETWEEN 1800 AND 1810 ORDER BY id
    """)
    menus = cursor.fetchall()
    for menu_id, menu_name, path in menus:
        print(f"  [{menu_id}] {menu_name} -> {path}")

    cursor.close()
    conn.close()

    print("\n" + "=" * 60)
    print("Done! Please logout and login again.")
    print("=" * 60)

if __name__ == '__main__':
    main()
