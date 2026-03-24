#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Execute remaining migration scripts"""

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

def column_exists(conn, table, column):
    """Check if column exists in table"""
    cursor = conn.cursor()
    cursor.execute(f"SHOW COLUMNS FROM {table} LIKE '{column}'")
    result = cursor.fetchone()
    cursor.close()
    return result is not None

def execute_statement(conn, sql, description):
    """Execute a single SQL statement"""
    try:
        cursor = conn.cursor()
        cursor.execute(sql)
        conn.commit()
        cursor.close()
        print(f"  [OK] {description}")
        return True
    except Exception as e:
        print(f"  [ERR] {description}: {e}")
        conn.rollback()
        return False

def main():
    conn = pymysql.connect(**DB_CONFIG)

    print("=" * 60)
    print("Migration Script Execution")
    print("=" * 60)

    # 1. Department category expansion
    print("\n[1] Department Category Expansion...")

    # Add dept_category column (if not exists)
    if not column_exists(conn, 'sys_dept', 'dept_category'):
        execute_statement(conn, """
            ALTER TABLE sys_dept
            ADD COLUMN dept_category VARCHAR(20) DEFAULT 'NORMAL' COMMENT 'Department Type' AFTER status
        """, "Added dept_category column")
    else:
        print("  [SKIP] dept_category column already exists")

    # Insert department type dict
    execute_statement(conn, """
        INSERT INTO sys_dict (id, dict_name, dict_type, status, remark, create_by, create_time, update_by, update_time)
        VALUES (7, 'Department Type', 'dept_category', 1, 'Department category classification', 'admin', NOW(), 'admin', NOW())
        ON DUPLICATE KEY UPDATE dict_name = 'Department Type'
    """, "Inserted department type dict")

    # Insert dict items
    dict_items = [
        (1, 7, 1, 'Headquarters', 'HEADQUARTERS', 'Group/Company HQ management dept'),
        (2, 7, 2, 'Project',      'PROJECT',       'Project/Mall level management dept'),
        (3, 7, 3, 'Store',        'STORE',         'Store level management dept'),
        (4, 7, 4, 'Normal',       'NORMAL',        'General functional dept'),
        (5, 7, 5, 'Sales',        'SALES',         'Sales business dept'),
        (6, 7, 6, 'Purchase',     'PURCHASE',      'Purchase business dept'),
        (7, 7, 7, 'Warehouse',    'WAREHOUSE',     'Warehouse management dept'),
        (8, 7, 8, 'Finance',      'FINANCE',       'Finance management dept'),
        (9, 7, 9, 'Operation',    'OPERATION',     'Operation management dept')
    ]

    for item_id, dict_id, sort, label, value, remark in dict_items:
        execute_statement(conn, f"""
            INSERT IGNORE INTO sys_dict_item (id, dict_id, dict_sort, dict_label, dict_value, status, remark, create_by, create_time, update_by, update_time)
            VALUES ({item_id}, {dict_id}, {sort}, '{label}', '{value}', 1, '{remark}', 'admin', NOW(), 'admin', NOW())
        """, f"Inserted dict item: {label}")

    # Update existing departments
    execute_statement(conn, """
        UPDATE sys_dept SET dept_category = 'NORMAL' WHERE dept_category IS NULL OR dept_category = ''
    """, "Updated existing departments' dept_category")

    # 2. Payment plan enhancement
    print("\n[2] Payment Plan Table Enhancement...")

    if not column_exists(conn, 'contract_payment_plan', 'merchant_confirmed_time'):
        execute_statement(conn, """
            ALTER TABLE contract_payment_plan
            ADD COLUMN merchant_confirmed_time DATETIME DEFAULT NULL COMMENT 'Merchant confirmed time'
            AFTER paid_time
        """, "Added merchant_confirmed_time column")
    else:
        print("  [SKIP] merchant_confirmed_time column already exists")

    if not column_exists(conn, 'contract_payment_plan', 'invoice_status'):
        execute_statement(conn, """
            ALTER TABLE contract_payment_plan
            ADD COLUMN invoice_status VARCHAR(20) DEFAULT 'NONE' COMMENT 'Invoice status: NONE-Not invoiced, APPLIED-Applied, INVOICING-Invoicing, INVOICED-Invoiced, FAILED-Failed, RED_FLUSHED-Red flushed'
            AFTER merchant_confirmed_time
        """, "Added invoice_status column")
    else:
        print("  [SKIP] invoice_status column already exists")

    # Verify
    print("\n" + "=" * 60)
    print("Verification Results")
    print("=" * 60)

    cursor = conn.cursor()

    # Check dept_category
    cursor.execute("SHOW COLUMNS FROM sys_dept LIKE 'dept_category'")
    result = cursor.fetchone()
    print(f"\nsys_dept.dept_category: {'EXISTS' if result else 'NOT EXISTS'}")

    # Check dict items
    cursor.execute("SELECT COUNT(*) FROM sys_dict_item WHERE dict_id = 7")
    count = cursor.fetchone()[0]
    print(f"Department type dict items count: {count}")

    # Check payment plan columns
    cursor.execute("SHOW COLUMNS FROM contract_payment_plan LIKE 'merchant_confirmed_time'")
    result = cursor.fetchone()
    print(f"contract_payment_plan.merchant_confirmed_time: {'EXISTS' if result else 'NOT EXISTS'}")

    cursor.execute("SHOW COLUMNS FROM contract_payment_plan LIKE 'invoice_status'")
    result = cursor.fetchone()
    print(f"contract_payment_plan.invoice_status: {'EXISTS' if result else 'NOT EXISTS'}")

    # Check invoice tables
    cursor.execute("SHOW TABLES LIKE 'bill_invoice%'")
    tables = cursor.fetchall()
    print(f"\nInvoice tables: {[t[0] for t in tables]}")

    cursor.close()
    conn.close()

    print("\n" + "=" * 60)
    print("Migration Complete!")
    print("=" * 60)

if __name__ == '__main__':
    main()
