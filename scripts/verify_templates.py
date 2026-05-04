import json, mysql.connector
conn = mysql.connector.connect(host='124.222.222.13', port=6603, database='mall_manage_system_test', user='SYSTEM', password='alayadata123', charset='utf8mb4')
cursor = conn.cursor(dictionary=True)

for tid, name in [(1002, 'BILL'), (1005, 'COLLECTION_NOTICE')]:
    cursor.execute('SELECT template_json FROM print_template WHERE id = %s', (tid,))
    row = cursor.fetchone()
    obj = json.loads(row['template_json'])
    print(f'\n=== {name} (id={tid}) ===')
    fields_found = []
    for el in obj['panels'][0]['printElements']:
        opts = el['options']
        field = opts.get('field', '')
        eltype = el.get('printElementType', {}).get('type', '')
        if field:
            fields_found.append(field)
        if eltype == 'table':
            cols = opts.get('columns', [[]])[0]
            print(f'  TABLE columns: {[c["title"] + "->" + c["field"] for c in cols]}')
    print(f'  Fields: {fields_found}')

cursor.close()
conn.close()
