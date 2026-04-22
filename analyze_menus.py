import json

with open('D:/menu_output.json', 'r', encoding='utf-8') as f:
    d = json.load(f)

menus = d['data']

# Find all buttons with parentId=0 and print their potential parents based on ID patterns
orphaned = []
for m in menus:
    if str(m.get('parentId')) == '0' and m.get('menuType') == 'F':
        orphaned.append(m)

# For each orphaned button, find menus with similar ID prefix
for btn in orphaned:
    btn_id = str(btn['id'])
    prefix = btn_id[:3]  # first 3 digits
    similar = [m for m in menus if str(m['id']).startswith(prefix) and m['id'] != btn['id']]
    print(f"Button: id={btn['id']}, name={btn['menuName']}")
    print(f"  Similar IDs (same prefix {prefix}): {[(m['id'], m['menuName'], m['menuType'], m['parentId']) for m in similar[:10]]}")
    print()
