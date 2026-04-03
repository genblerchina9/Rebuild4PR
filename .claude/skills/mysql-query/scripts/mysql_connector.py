# -*- coding: utf-8 -*-
"""
简化的MySQL连接器
用于Claude Skills中的MySQL查询功能
"""

import pymysql
import sys
import json
import os
from typing import Dict, Any, Optional


def load_database_config(config_name: str = 'default') -> Dict[str, Any]:
    """从配置文件加载数据库配置"""
    config_path = os.path.join(os.path.dirname(__file__), '..', 'config', 'databases.json')

    try:
        with open(config_path, 'r', encoding='utf-8') as f:
            configs = json.load(f)

        if config_name not in configs:
            raise ValueError(f"配置 '{config_name}' 不存在。可用配置: {list(configs.keys())}")

        return configs[config_name]
    except FileNotFoundError:
        raise FileNotFoundError(f"配置文件不存在: {config_path}")
    except json.JSONDecodeError as e:
        raise ValueError(f"配置文件格式错误: {e}")


class MySQLConnector:
    """简化的MySQL连接器"""

    def __init__(self, config_name: str = 'default', **kwargs):
        """初始化连接参数

        Args:
            config_name: 配置名称
            **kwargs: 覆盖配置的参数
        """
        # 从配置文件加载基础配置
        base_config = load_database_config(config_name)

        # 合并覆盖参数
        self.config = {**base_config, **kwargs}
        self.connection = None

    def connect(self) -> bool:
        """建立连接"""
        try:
            self.connection = pymysql.connect(**self.config)
            return True
        except Exception as e:
            print(f"连接失败: {e}", file=sys.stderr)
            return False

    def execute_query(self, sql: str) -> Dict[str, Any]:
        """执行查询"""
        if not self.connection:
            if not self.connect():
                return {'success': False, 'error': '无法建立数据库连接'}

        try:
            cursor = self.connection.cursor(pymysql.cursors.DictCursor)
            cursor.execute(sql)

            # 判断查询类型
            if sql.strip().upper().startswith(('SELECT', 'SHOW', 'DESCRIBE', 'DESC', 'EXPLAIN')):
                result = cursor.fetchall()
                return {'success': True, 'data': result, 'count': len(result)}
            else:
                # 非查询语句
                return {'success': True, 'affected_rows': cursor.rowcount}

        except Exception as e:
            return {'success': False, 'error': str(e)}
        finally:
            if 'cursor' in locals():
                cursor.close()

    def close(self):
        """关闭连接"""
        if self.connection:
            self.connection.close()


def validate_sql(sql: str) -> tuple[bool, str]:
    """简单的SQL安全验证"""
    sql_upper = sql.strip().upper()

    # 允许的关键词
    allowed_keywords = ['SELECT', 'SHOW', 'DESCRIBE', 'DESC', 'EXPLAIN']

    # 禁止的关键词
    forbidden_keywords = ['INSERT', 'UPDATE', 'DELETE', 'DROP', 'CREATE', 'ALTER', 'TRUNCATE']

    # 检查是否以允许的关键词开头
    if not any(sql_upper.startswith(keyword) for keyword in allowed_keywords):
        return False, "只允许SELECT、SHOW、DESCRIBE、EXPLAIN查询"

    # 检查是否包含禁止的关键词（使用单词边界匹配，避免误判 deleted 等字段名）
    import re
    for keyword in forbidden_keywords:
        pattern = r'\b' + keyword + r'\b'
        if re.search(pattern, sql_upper):
            return False, f"禁止使用关键词: {keyword}"

    # 检查多语句
    if ';' in sql[:-1]:  # 允许结尾的分号
        return False, "不允许执行多条SQL语句"

    return True, "SQL验证通过"


if __name__ == "__main__":
    # 命令行测试
    if len(sys.argv) > 1:
        sql = sys.argv[1]
        config_name = sys.argv[2] if len(sys.argv) > 2 else 'default'

        # 验证SQL
        is_valid, message = validate_sql(sql)
        if not is_valid:
            print(json.dumps({'success': False, 'error': message}, ensure_ascii=False))
            sys.exit(1)

        # 执行查询
        connector = MySQLConnector(config_name)
        try:
            result = connector.execute_query(sql)
            print(json.dumps(result, ensure_ascii=False, default=str))
        finally:
            connector.close()
    else:
        print("用法: python mysql_connector.py \"SQL语句\" [配置名称]")
        print("可用配置: default")