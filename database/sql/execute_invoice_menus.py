#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Execute invoice menu initialization"""

import pymysql
import sys

# Set stdout to UTF-8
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
    print("Invoice Menu Initialization")
    print("=" * 60)

    # 1. Delete existing invoice menus
    print("\n[1] Cleaning existing invoice menus...")
    cursor.execute("DELETE FROM sys_role_menu WHERE menu_id BETWEEN 1800 AND 1899")
    cursor.execute("DELETE FROM sys_menu WHERE id BETWEEN 1800 AND 1899")
    conn.commit()
    print("  Done")

    # 2. Insert main menu - Invoice Management (under Payment Management 1500)
    print("\n[2] Creating main menu...")
    cursor.execute("""
        INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
        VALUES (1800, 'Invoice Management', 1500, 5, 'invoice', NULL, 'M', '0', 1, NULL, 'Receipt', 'system', NOW())
    """)
    conn.commit()
    print("  Created: Invoice Management (1800)")

    # 3. Insert sub-menus
    print("\n[3] Creating sub-menus...")

    # Invoice Request
    cursor.execute("""
        INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
        VALUES (1801, 'Invoice Request', 1800, 1, 'request', 'payment/invoice/request', 'C', '0', 1, 'invoice:request:list,invoice:request:query,invoice:request:create', 'FileEdit', 'system', NOW())
    """)
    print("  Created: Invoice Request (1801)")

    # Invoice Processing
    cursor.execute("""
        INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
        VALUES (1802, 'Invoice Processing', 1800, 2, 'process', 'payment/invoice/process', 'C', '0', 1, 'invoice:process:list,invoice:process:query,invoice:process:issue', 'FileCheck', 'system', NOW())
    """)
    print("  Created: Invoice Processing (1802)")

    # Invoice Record
    cursor.execute("""
        INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
        VALUES (1803, 'Invoice Record', 1800, 3, 'record', 'payment/invoice/record', 'C', '0', 1, 'invoice:record:list,invoice:record:query,invoice:record:detail,invoice:record:redFlush,invoice:record:deliver', 'FileText', 'system', NOW())
    """)
    print("  Created: Invoice Record (1803)")

    conn.commit()

    # 4. Insert button permissions (if not exist)
    print("\n[4] Creating button permissions...")

    button_permissions = [
        # Invoice Request buttons
        (180101, 1801, 'Query Request', 'invoice:request:query', 1),
        (180102, 1801, 'Create Request', 'invoice:request:create', 2),
        (180103, 1801, 'Request Detail', 'invoice:request:detail', 3),
        # Invoice Processing buttons
        (180201, 1802, 'Query Pending', 'invoice:process:query', 1),
        (180202, 1802, 'Issue Invoice', 'invoice:process:issue', 2),
        (180203, 1802, 'Query Status', 'invoice:process:status', 3),
        # Invoice Record buttons
        (180301, 1803, 'Query Record', 'invoice:record:query', 1),
        (180302, 1803, 'View Detail', 'invoice:record:detail', 2),
        (180303, 1803, 'Red Flush', 'invoice:redflush', 3),
        (180304, 1803, 'Deliver', 'invoice:deliver', 4),
    ]

    for menu_id, parent_id, menu_name, perms, order_num in button_permissions:
        # Check if menu exists
        cursor.execute(f"SELECT id FROM sys_menu WHERE id = {menu_id}")
        if cursor.fetchone() is None:
            cursor.execute("""
                INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
                VALUES (%s, %s, %s, %s, '', '', 'F', '0', 1, %s, '#', 'system', NOW())
            """, (menu_id, menu_name, parent_id, order_num, perms))
            print(f"  Created: {menu_name} ({menu_id})")
        else:
            print(f"  Skip: {menu_name} ({menu_id}) - already exists")

    conn.commit()

    # 5. Assign permissions to roles (use INSERT IGNORE to avoid duplicates)
    print("\n[5] Assigning permissions to roles...")

    # Super admin (role_id=1) gets all permissions
    cursor.execute("""
        INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
        SELECT 1, id FROM sys_menu WHERE id BETWEEN 1800 AND 1899
    """)
    print("  Assigned: Super Admin (all permissions)")

    # Operation Manager (role_id=2) - only invoice record view
    cursor.execute("""
        INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
        SELECT 2, id FROM sys_menu WHERE id IN (1800, 1803) OR id BETWEEN 180301 AND 180302
    """)
    print("  Assigned: Operation Manager (view records only)")

    conn.commit()

    # Verification
    print("\n" + "=" * 60)
    print("Verification")
    print("=" * 60)

    cursor.execute("SELECT COUNT(*) FROM sys_menu WHERE id BETWEEN 1800 AND 1899")
    count = cursor.fetchone()[0]
    print(f"\nTotal menus created: {count}")

    cursor.execute("SELECT id, menu_name, parent_id FROM sys_menu WHERE id BETWEEN 1800 AND 1899 ORDER BY id")
    menus = cursor.fetchall()
    print("\nMenu structure:")
    for menu_id, menu_name, parent_id in menus:
        indent = "  " if parent_id == 1800 else "    " if parent_id > 1800 else ""
        print(f"{indent}[{menu_id}] {menu_name}")

    cursor.execute("SELECT rm.role_id, m.menu_name FROM sys_role_menu rm LEFT JOIN sys_menu m ON rm.menu_id = m.id WHERE rm.menu_id BETWEEN 1800 AND 1899 ORDER BY rm.role_id, rm.menu_id LIMIT 20")
    role_menus = cursor.fetchall()
    print(f"\nRole assignments (showing first 20):")
    for role_id, menu_name in role_menus:
        print(f"  Role {role_id}: {menu_name}")

    cursor.close()
    conn.close()

    print("\n" + "=" * 60)
    print("Invoice Menu Initialization Complete!")
    print("=" * 60)

if __name__ == '__main__':
    main()
