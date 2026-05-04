# -*- coding: utf-8 -*-
import sys, os, json
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from mysql_connector import MySQLConnector

DB_SOURCE = 'mall_manage_system'
DB_TARGET = 'mall_manage_system_test'
OUTPUT_FILE = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', '..', 'database', 'sql', 'test_init', '03_base_and_workflow_data.sql'))

def escape_sql_value(val):
    if val is None:
        return 'NULL'
    if isinstance(val, bool):
        return '1' if val else '0'
    if isinstance(val, (int,)):
        return str(val)
    if isinstance(val, float):
        return repr(val)
    if isinstance(val, bytes):
        return 'NULL'
    s = str(val)
    s = s.replace('\', '\\')
    s = s.replace(''', '\'')
    s = s.replace(chr(10), '\n')
    s = s.replace(chr(13), '\r')
    return ''' + s + '''
