#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Fix invoice menu visibility"""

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
    print("Fixing Invoice Menu Visibility")
    print("=" * 60)

    # Fix visible field (0=hidden, 1=visible)
    print("\n[1] Setting visible=1 for all invoice menus...")
    cursor.execute("UPDATE sys_menu SET visible = '1' WHERE id BETWEEN 1800 AND 1899")
    conn.commit()
    affected = cursor.rowcount
    print(f"  Updated {affected} menus")

    # Verify
    print("\n[2] Verification:")
    cursor.execute("""
        SELECT id, menu_name, parent_id, visible, status, menu_type
        FROM sys_menu WHERE id BETWEEN 1800 AND 1810 ORDER BY id
    """)
    menus = cursor.fetchall()
    for menu_id, menu_name, parent_id, visible, status, menu_type in menus:
        v_status = "VISIBLE" if visible == '1' else "HIDDEN"
        s_status = "ENABLED" if status == 1 else "DISABLED"
        print(f"  [{menu_id}] {menu_name}: {v_status}, {s_status}, type={menu_type}")

    # Verify role permissions
    print("\n[3] Checking role_id=1 (admin) permissions:")
    cursor.execute("""
        SELECT COUNT(*) as count FROM sys_role_menu
        WHERE role_id = 1 AND menu_id BETWEEN 1800 AND 1899
    """)
    count = cursor.fetchone()[0]
    print(f"  Admin has {count} invoice menu permissions")

    # Also check if any invoice menus are missing from role_menu
    cursor.execute("""
        SELECT m.id, m.menu_name FROM sys_menu m
        WHERE m.id BETWEEN 1800 AND 1899
        AND NOT EXISTS (SELECT 1 FROM sys_role_menu rm WHERE rm.role_id = 1 AND rm.menu_id = m.id)
    """)
    missing = cursor.fetchall()
    if missing:
        print("\n[4] Adding missing permissions for admin role:")
        for menu_id, menu_name in missing:
            cursor.execute(f"INSERT INTO sys_role_menu (role_id, menu_id) VALUES (1, {menu_id})")
            print(f"  Added: {menu_name} ({menu_id})")
        conn.commit()
    else:
        print("\n[4] All invoice menus already assigned to admin role")

    cursor.close()
    conn.close()

    print("\n" + "=" * 60)
    print("Fix Complete! Please:")
    print("1. Clear browser cache or use incognito mode")
    print("2. Logout and login again")
    print("=" * 60)

if __name__ == '__main__':
    main()
