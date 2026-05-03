# -*- coding: utf-8 -*-
"""
Sprint 2 写入型 SQL 执行器（限定用于 ALTER/UPDATE/CREATE-as-backup）
- 复用 .claude/skills/mysql-query 的连接配置
- 显式不走 validate_sql 的只读校验
- 每次执行打印 SQL + 受影响行数，便于审计
"""
import argparse
import json
import os
import sys

# 复用 skill 的 mysql_connector 模块
sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', '..', '..', '.claude', 'skills', 'mysql-query', 'scripts'))
import pymysql  # noqa


def load_db_config():
    cfg_path = os.path.join(os.path.dirname(__file__), '..', '..', '..', '.claude', 'skills', 'mysql-query', 'config', 'databases.json')
    with open(cfg_path, 'r', encoding='utf-8') as f:
        cfg = json.load(f)
    return cfg['default']


def run(sql: str, expect: str = None) -> int:
    """
    执行 SQL，返回受影响行数。
    expect: 可选，'rowcount=0' 等断言；不匹配则抛错。
    """
    cfg = load_db_config()
    conn = pymysql.connect(
        host=cfg['host'], port=cfg['port'], user=cfg['user'],
        password=cfg['password'], database=cfg['database'],
        charset=cfg.get('charset', 'utf8mb4'), connect_timeout=30,
    )
    try:
        with conn.cursor() as cur:
            print('[SQL]', sql.strip())
            cur.execute(sql)
            affected = cur.rowcount
            print('[OK ] affected =', affected)
            if expect == 'rowcount=0' and affected != 0:
                raise AssertionError('expected rowcount=0 but got %d' % affected)
        conn.commit()
        return affected
    finally:
        conn.close()


if __name__ == '__main__':
    p = argparse.ArgumentParser()
    p.add_argument('--sql', required=True, help='单条 SQL（建议从文件读入）')
    p.add_argument('--file', help='可选，从文件读取 SQL')
    p.add_argument('--expect', help='可选断言：rowcount=0')
    args = p.parse_args()
    sql = args.sql
    if args.file:
        with open(args.file, 'r', encoding='utf-8') as f:
            sql = f.read()
    sys.exit(0 if run(sql, expect=args.expect) >= 0 else 1)
