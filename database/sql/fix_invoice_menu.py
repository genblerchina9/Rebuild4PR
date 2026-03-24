#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Fix invoice menu parent_id"""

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
    print("Fixing Invoice Menu Structure")
    print("=" * 60)

    # Update invoice management parent_id to 50 (缴费管理)
    print("\n[1] Moving invoice management to Payment Management...")
    cursor.execute("UPDATE sys_menu SET parent_id = 50 WHERE id = 1800")
    conn.commit()
    print("  Done: Invoice Management (1800) -> parent_id = 50 (Payment Management)")

    # Verify
    print("\n[2] Verification:")
    cursor.execute("""
        SELECT id, menu_name, parent_id,
               (SELECT menu_name FROM sys_menu m2 WHERE m2.id = m1.parent_id) as parent_name
        FROM sys_menu m1 WHERE id BETWEEN 1800 AND 1810 ORDER BY id
    """)
    menus = cursor.fetchall()
    for menu_id, menu_name, parent_id, parent_name in menus:
        print(f"  [{menu_id}] {menu_name} -> parent: {parent_name or 'Root'} ({parent_id})")

    # Check admin role permissions
    print("\n[3] Checking admin role permissions...")
    cursor.execute("""
        SELECT COUNT(*) as count FROM sys_role_menu rm
        JOIN sys_menu m ON rm.menu_id = m.id
        WHERE rm.role_id = 1 AND m.id BETWEEN 1800 AND 1899
    """)
    count = cursor.fetchone()[0]
    print(f"  Admin role has {count} invoice menu permissions")

    cursor.close()
    conn.close()

    print("\n" + "=" * 60)
    print("Fix Complete! Please logout and login again to see the menu.")
    print("=" * 60)

if __name__ == '__main__':
    main()
