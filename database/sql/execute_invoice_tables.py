#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Execute DDL SQL statements on remote database"""

import pymysql
import sys

# Database connection
DB_CONFIG = {
    'host': '124.222.222.13',
    'port': 6603,
    'user': 'SYSTEM',
    'password': 'alayadata123',
    'database': 'mall_manage_system',
    'charset': 'utf8mb4'
}

def execute_sql_file(sql_file_path):
    """Execute SQL statements from file"""
    try:
        # Read SQL file
        with open(sql_file_path, 'r', encoding='utf-8') as f:
            sql_content = f.read()

        # Connect to database
        conn = pymysql.connect(**DB_CONFIG)
        cursor = conn.cursor()

        # Split by semicolon and execute each statement
        statements = [s.strip() for s in sql_content.split(';') if s.strip() and not s.strip().startswith('--')]

        for i, statement in enumerate(statements, 1):
            if statement:
                print(f"[{i}] Executing: {statement[:80]}...")
                try:
                    cursor.execute(statement)
                    conn.commit()
                    print(f"   Success")
                except Exception as e:
                    print(f"   Error: {e}")
                    # Continue with next statement
                    conn.rollback()

        cursor.close()
        conn.close()
        print("\nAll statements executed!")

    except Exception as e:
        print(f"Fatal error: {e}")
        sys.exit(1)

if __name__ == '__main__':
    if len(sys.argv) < 2:
        print("Usage: python execute_invoice_tables.py <sql_file_path>")
        sys.exit(1)

    execute_sql_file(sys.argv[1])
