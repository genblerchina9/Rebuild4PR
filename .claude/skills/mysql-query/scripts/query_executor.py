# -*- coding: utf-8 -*-
"""
MySQL查询执行器
用于Claude Skills中的MySQL查询功能
"""

import sys
import json
import argparse
from mysql_connector import MySQLConnector, validate_sql


def main():
    """主函数"""
    parser = argparse.ArgumentParser(description='MySQL查询执行器')
    parser.add_argument('--sql', required=True, help='要执行的SQL语句')
    parser.add_argument('--config', default='default', help='数据库配置名称')
    parser.add_argument('--host', help='覆盖配置文件中的主机')
    parser.add_argument('--port', type=int, help='覆盖配置文件中的端口')
    parser.add_argument('--database', help='覆盖配置文件中的数据库名')
    parser.add_argument('--user', help='覆盖配置文件中的用户名')
    parser.add_argument('--password', help='覆盖配置文件中的密码')

    args = parser.parse_args()

    # 验证SQL安全性
    is_valid, message = validate_sql(args.sql)
    if not is_valid:
        result = {
            'success': False,
            'error': f'SQL验证失败: {message}',
            'sql': args.sql
        }
        print(json.dumps(result, ensure_ascii=False))
        sys.exit(1)

    # 准备覆盖参数
    override_params = {}
    if args.host:
        override_params['host'] = args.host
    if args.port:
        override_params['port'] = args.port
    if args.database:
        override_params['database'] = args.database
    if args.user:
        override_params['user'] = args.user
    if args.password:
        override_params['password'] = args.password

    # 创建连接器
    connector = MySQLConnector(config_name=args.config, **override_params)

    try:
        # 执行查询
        result = connector.execute_query(args.sql)
        result['sql'] = args.sql

        # 格式化输出
        if result['success']:
            if 'data' in result:
                print(f"[SUCCESS] 查询成功，返回 {result['count']} 行数据")
                print(f"[SQL] {args.sql}")
                print("-" * 60)

                # 显示表格数据
                data = result['data']
                if data:
                    # 表头
                    headers = list(data[0].keys())
                    header_line = " | ".join(f"{h}" for h in headers)
                    print(header_line)
                    print("-" * len(header_line))

                    # 数据行（最多显示20行）
                    for row in data[:20]:
                        row_values = []
                        for header in headers:
                            value = str(row.get(header, ''))
                            row_values.append(f"{value}")
                        print(" | ".join(row_values))

                    if len(data) > 20:
                        print(f"... 还有 {len(data) - 20} 行数据未显示")

                else:
                    print("查询结果为空")
            else:
                print(f"[SUCCESS] 执行成功，影响 {result.get('affected_rows', 0)} 行")
        else:
            print(f"[ERROR] 查询失败: {result['error']}")

    except Exception as e:
        error_result = {
            'success': False,
            'error': f'执行异常: {str(e)}',
            'sql': args.sql
        }
        print(json.dumps(error_result, ensure_ascii=False))
        sys.exit(1)

    finally:
        connector.close()


if __name__ == "__main__":
    main()