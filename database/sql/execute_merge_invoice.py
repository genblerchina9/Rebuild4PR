#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""执行发票菜单合并"""

import pymysql

def main():
    conn = pymysql.connect(
        host='124.222.222.13',
        port=6603,
        user='SYSTEM',
        password='alayadata123',
        database='mall_manage_system',
        charset='utf8mb4'
    )

    try:
        with conn.cursor() as cursor:
            # 1. 更新菜单1802（开票处理）-> 发票管理
            sql1 = """
            UPDATE sys_menu
            SET menu_name = '发票管理',
                component = 'payment/invoice/index',
                perms = 'invoice:process:list,invoice:process:query,invoice:process:issue,invoice:record:list,invoice:record:query,invoice:record:detail,invoice:record:redFlush,invoice:record:deliver'
            WHERE id = 1802
            """
            cursor.execute(sql1)
            print(f"Updated menu 1802: {cursor.rowcount} rows affected")

            # 2. 隐藏菜单1803（发票记录）
            sql2 = "UPDATE sys_menu SET visible = 0 WHERE id = 1803"
            cursor.execute(sql2)
            print(f"Hidden menu 1803: {cursor.rowcount} rows affected")

            conn.commit()
            print("Menu merge completed successfully!")

    except Exception as e:
        conn.rollback()
        print(f"Error: {e}")
        raise
    finally:
        conn.close()

if __name__ == '__main__':
    main()
