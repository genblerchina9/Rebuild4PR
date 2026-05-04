# -*- coding: utf-8 -*-
"""
MySQL DDL 执行器（用于 Phase 0-A 等结构性迁移）
区别于 query_executor.py 的只读限制，本工具允许 ALTER/RENAME/CREATE/DROP/UPDATE 等。
仅用于受控迁移场景，慎用。
"""

import sys
import json
import argparse
import os
import pymysql


def load_config(config_name='default'):
    config_path = os.path.join(os.path.dirname(__file__), '..', 'config', 'databases.json')
    with open(config_path, 'r', encoding='utf-8') as f:
        configs = json.load(f)
    if config_name not in configs:
        raise ValueError(f"配置 '{config_name}' 不存在")
    return configs[config_name]


def execute_ddl(sql, config_name='default'):
    config = load_config(config_name)
    conn = pymysql.connect(
        host=config['host'],
        port=config['port'],
        user=config['user'],
        password=config['password'],
        database=config['database'],
        charset=config.get('charset', 'utf8mb4'),
        connect_timeout=config.get('connect_timeout', 30),
        autocommit=False,
    )
    try:
        with conn.cursor() as cursor:
            # 先按行去掉 -- 注释行，再按 ; 分句
            cleaned_lines = []
            for line in sql.splitlines():
                stripped = line.strip()
                if stripped.startswith('--') or not stripped:
                    continue
                cleaned_lines.append(line)
            cleaned_sql = '\n'.join(cleaned_lines)
            statements = [s.strip() for s in cleaned_sql.split(';') if s.strip()]
            executed = 0
            for stmt in statements:
                cursor.execute(stmt)
                executed += 1
            conn.commit()
        return {'success': True, 'statements_executed': executed, 'database': config['database']}
    except Exception as e:
        conn.rollback()
        return {'success': False, 'error': str(e), 'database': config['database']}
    finally:
        conn.close()


def main():
    parser = argparse.ArgumentParser(description='MySQL DDL 执行器')
    parser.add_argument('--sql', help='要执行的 SQL 语句')
    parser.add_argument('--sql-file', help='SQL 文件路径')
    parser.add_argument('--config', default='default', help='数据库配置名称')
    args = parser.parse_args()

    if args.sql_file:
        with open(args.sql_file, 'r', encoding='utf-8') as f:
            sql = f.read()
    elif args.sql:
        sql = args.sql
    else:
        print(json.dumps({'success': False, 'error': '需要 --sql 或 --sql-file'}, ensure_ascii=False))
        sys.exit(1)

    result = execute_ddl(sql, args.config)
    print(json.dumps(result, ensure_ascii=False))
    sys.exit(0 if result['success'] else 1)


if __name__ == '__main__':
    main()
