# -*- coding: utf-8 -*-
"""修复菜单顺序脚本"""
import json
import os
import sys
sys.path.insert(0, os.path.dirname(__file__))

from mysql_connector import MySQLConnector

def fix_menu_order():
    conn = MySQLConnector()
    
    # 1. 读取所有菜单
    menus = conn.fetch_all("SELECT id, menu_name, parent_id, order_num FROM sys_menu ORDER BY parent_id, order_num, id")
    print(f"读取到 {len(menus)} 条菜单")
    
    # 2. 检查孤儿节点
    all_ids = set(m['id'] for m in menus)
    orphans = [m for m in menus if m['parent_id'] != 0 and m['parent_id'] not in all_ids]
    print(f"孤儿菜单: {[m['id'] for m in orphans]}")
    
    # 3. 修复孤儿节点 parent_id -> 0
    if orphans:
        orphan_ids = [m['id'] for m in orphans]
        conn.execute(f"UPDATE sys_menu SET parent_id = 0 WHERE id IN ({','.join(str(i) for i in orphan_ids)})")
        print(f"已修复 {len(orphan_ids)} 条孤儿菜单的 parent_id")
    
    # 4. 重新读取所有菜单
    menus = conn.fetch_all("SELECT id, parent_id FROM sys_menu ORDER BY parent_id, order_num, id")
    
    # 5. 按 parent_id 分组，计算新的顺序
    from collections import defaultdict
    groups = defaultdict(list)
    for m in menus:
        groups[m['parent_id']].append(m['id'])
    
    # 6. 生成 UPDATE 语句
    updates = []
    for parent_id, ids in groups.items():
        for order_num, menu_id in enumerate(ids):
            updates.append((order_num, menu_id))
    
    # 7. 执行批量更新
    conn.execute_batch("UPDATE sys_menu SET order_num = %s WHERE id = %s", updates)
    print(f"已更新 {len(updates)} 条菜单的 order_num")
    
    # 8. 验证
    result = conn.fetch_all("""
        SELECT parent_id, COUNT(*) as cnt, GROUP_CONCAT(order_num ORDER BY order_num) as orders 
        FROM sys_menu 
        GROUP BY parent_id 
        HAVING cnt > 1 
        ORDER BY parent_id 
        LIMIT 20
    """)
    if result:
        print("仍有重复 order_num:")
        for r in result:
            print(f"  parent_id={r['parent_id']}: {r['orders']}")
    else:
        print("所有 order_num 已无重复！")
    
    conn.close()

if __name__ == '__main__':
    fix_menu_order()
