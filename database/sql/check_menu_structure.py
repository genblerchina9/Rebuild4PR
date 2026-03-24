import sys
sys.path.insert(0, 'C:/Users/46125/AppData/Roaming/Python/Python313/site-packages')
import pymysql

conn = pymysql.connect(host='localhost', user='root', password='12345678', database='mall_manage')
cursor = conn.cursor()
cursor.execute('DESCRIBE sys_menu')
for row in cursor.fetchall():
    print(row)
cursor.close()
conn.close()
