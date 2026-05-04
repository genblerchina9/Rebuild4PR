#!/usr/bin/env python3
"""Update Hiprint templates in DB to add new fields (signCompanyName, brandName, feeItemCode, etc.)"""

import json
import mysql.connector
import sys

DB_CONFIG = {
    'host': '124.222.222.13',
    'port': 6603,
    'database': 'mall_manage_system_test',
    'user': 'SYSTEM',
    'password': 'alayadata123',
    'charset': 'utf8mb4',
}


def update_bill_template():
    """Update BILL print template: add signCompanyName, brandName, fee table columns"""
    conn = mysql.connector.connect(**DB_CONFIG)
    cursor = conn.cursor(dictionary=True)
    cursor.execute("SELECT template_json FROM print_template WHERE id = 1002")
    row = cursor.fetchone()
    if not row:
        print("BILL template not found")
        return

    template = json.loads(row['template_json'])
    panel = template['panels'][0]
    elements = panel['printElements']

    # Build new elements list
    new_elements = []

    for el in elements:
        opts = el['options']
        el_type = el.get('printElementType', {}).get('type', '')

        # Skip the QR code element (催缴通知单 text at bottom)
        if el_type == 'text' and opts.get('title') == '催缴通知单':
            continue

        # Update static text elements - change labels
        test_data = opts.get('testData', '')
        if isinstance(test_data, str):
            # 原→应收
            if '原' in test_data and '合计' in test_data:
                continue  # Remove 原价合计
            if '实际' in test_data and '合计' in test_data:
                opts['testData'] = '应收合计：'
                continue

        # Handle the fees table - rebuild columns
        if el_type == 'table' and opts.get('field') == 'fees':
            # New columns: 序号, 编码, 费用项目, 月份, 计费标准, 应收金额, 已收金额, 未收金额
            total_width = 553.5
            cols = [
                {"width": 35, "title": "序号", "field": "index", "checked": True, "columnId": "index", "fixed": False, "rowspan": 1, "colspan": 1, "align": "center"},
                {"width": 55, "title": "编码", "field": "feeItemCode", "checked": True, "columnId": "feeItemCode", "fixed": False, "rowspan": 1, "colspan": 1, "align": "center"},
                {"width": 100, "title": "费用项目", "field": "feeItemName", "checked": True, "columnId": "feeItemName", "fixed": False, "rowspan": 1, "colspan": 1},
                {"width": 70, "title": "月份", "field": "yearMonth", "checked": True, "columnId": "yearMonth", "fixed": False, "rowspan": 1, "colspan": 1, "align": "center"},
                {"width": 90, "title": "计费标准", "field": "calcDesc", "checked": True, "columnId": "calcDesc", "fixed": False, "rowspan": 1, "colspan": 1},
                {"width": 68, "title": "应收(元)", "field": "actualAmount", "checked": True, "columnId": "actualAmount", "fixed": False, "rowspan": 1, "colspan": 1, "align": "right"},
                {"width": 68, "title": "已收(元)", "field": "paidAmount", "checked": True, "columnId": "paidAmount", "fixed": False, "rowspan": 1, "colspan": 1, "align": "right"},
                {"width": 68, "title": "未收(元)", "field": "unpaidAmount", "checked": True, "columnId": "unpaidAmount", "fixed": False, "rowspan": 1, "colspan": 1, "align": "right"},
            ]
            opts['columns'] = [cols]
            el['printElementType'] = {"type": "table", "editable": True, "columnDisplayEditable": True, "columnDisplayIndexEditable": True, "columnTitleEditable": True, "columnResizable": True, "columnAlignEditable": True, "isEnableEditField": True, "isEnableContextMenu": True, "isEnableInsertRow": True, "isEnableDeleteRow": True, "isEnableInsertColumn": True, "isEnableDeleteColumn": True, "isEnableMergeCell": True}

        new_elements.append(el)

    # Now insert new fields before the table:
    # Find the index of the 致: merchantName element (top ~82)
    # We need to add: 品牌, 签约公司
    insert_index = None
    for i, el in enumerate(new_elements):
        opts = el['options']
        if opts.get('field') == 'merchantName':
            insert_index = i + 1
            # Change the testData prefix
            break

    if insert_index:
        # Insert brandName after merchantName at top ~82
        # The "致:" + merchantName is at top=82, we need to shift things down
        # Let's reorganize: put brandName and signCompanyName in the info grid
        # Shift everything below down by 20px for new fields
        for el in new_elements:
            top = el['options'].get('top', 0)
            if top >= 100:  # Below the merchantName row
                el['options']['top'] = top + 22

        # Insert brandName at top=82, left=110
        brand_el = {
            "options": {"left": 110, "top": 82, "height": 13, "width": 20, "testData": "品牌：", "fontSize": 9, "color": "#666666"},
            "printElementType": {"type": "text"}
        }
        brand_val = {
            "options": {"left": 130, "top": 82, "height": 13, "width": 65, "field": "brandName", "testData": "示例品牌", "fontSize": 9},
            "printElementType": {"type": "text"}
        }
        new_elements.insert(insert_index, brand_el)
        new_elements.insert(insert_index + 1, brand_val)

        # Insert signCompanyName at a new row (top=100, before the shifted contractNo)
        sign_label = {
            "options": {"left": 15, "top": 100, "height": 11, "width": 40, "testData": "签约公司：", "fontSize": 9, "color": "#666666"},
            "printElementType": {"type": "text"}
        }
        sign_val = {
            "options": {"left": 55, "top": 100, "height": 11, "width": 140, "field": "signCompanyName", "testData": "凯达弘盛商业管理有限公司", "fontSize": 9},
            "printElementType": {"type": "text"}
        }
        new_elements.insert(insert_index + 2, sign_label)
        new_elements.insert(insert_index + 3, sign_val)

    # Update the summary section: change 原价合计/实际合计 to 应收/已收/未收
    # Find and update total elements
    for el in new_elements:
        opts = el['options']
        td = opts.get('testData', '')
        # Change original total label
        if td == '原价合计：':
            opts['testData'] = '应收合计：'
            opts['left'] = 15
        # Change the actual total field - keep it
        if td == '实际合计：':
            opts['testData'] = '已收合计：'
            opts['left'] = 75

    # Add 未收合计 after 已收合计
    paid_total_el = None
    for i, el in enumerate(new_elements):
        if el['options'].get('testData') == '已收合计：':
            paid_total_el = i
            break

    if paid_total_el is not None:
        unpaid_label = {
            "options": {"left": 135, "top": new_elements[paid_total_el]['options']['top'], "height": 11, "width": 30, "testData": "未收合计：", "fontSize": 9, "color": "#666666"},
            "printElementType": {"type": "text"}
        }
        unpaid_val = {
            "options": {"left": 165, "top": new_elements[paid_total_el]['options']['top'], "height": 11, "width": 50, "field": "totalUnpaid", "testData": "0.00", "fontSize": 9, "fontWeight": "bold", "color": "#cc0000"},
            "printElementType": {"type": "text"}
        }
        new_elements.insert(paid_total_el + 1, unpaid_label)
        new_elements.insert(paid_total_el + 2, unpaid_val)

    panel['printElements'] = new_elements

    new_json = json.dumps(template, ensure_ascii=False)
    cursor.execute("UPDATE print_template SET template_json = %s WHERE id = 1002", (new_json,))
    print(f"BILL template updated, {cursor.rowcount} row(s) affected")

    conn.commit()
    cursor.close()
    conn.close()


def update_collection_template():
    """Update COLLECTION_NOTICE print template: add signCompanyName, brandName, assetName"""
    conn = mysql.connector.connect(**DB_CONFIG)
    cursor = conn.cursor(dictionary=True)
    cursor.execute("SELECT template_json FROM print_template WHERE id = 1005")
    row = cursor.fetchone()
    if not row:
        print("COLLECTION_NOTICE template not found")
        return

    template = json.loads(row['template_json'])
    panel = template['panels'][0]
    elements = panel['printElements']

    # Find the merchantName field element position to insert new fields nearby
    new_elements = []

    for el in elements:
        opts = el['options']
        new_elements.append(el)

        # After the merchantName element, add brandName
        if opts.get('field') == 'merchantName':
            new_elements.append({
                "options": {"left": opts.get('left', 15) + 95, "top": opts.get('top', 82), "height": 13, "width": 20, "testData": "品牌：", "fontSize": 9, "color": "#666666"},
                "printElementType": {"type": "text"}
            })
            new_elements.append({
                "options": {"left": opts.get('left', 15) + 115, "top": opts.get('top', 82), "height": 13, "width": 65, "field": "brandName", "testData": "示例品牌", "fontSize": 9},
                "printElementType": {"type": "text"}
            })

        # After contractNo field, add signCompanyName
        if opts.get('field') == 'contractNo':
            new_elements.append({
                "options": {"left": 15, "top": opts.get('top', 100) + 18, "height": 11, "width": 40, "testData": "签约公司：", "fontSize": 9, "color": "#666666"},
                "printElementType": {"type": "text"}
            })
            new_elements.append({
                "options": {"left": 55, "top": opts.get('top', 100) + 18, "height": 11, "width": 140, "field": "signCompanyName", "testData": "凯达弘盛商业管理有限公司", "fontSize": 9},
                "printElementType": {"type": "text"}
            })

    panel['printElements'] = new_elements

    new_json = json.dumps(template, ensure_ascii=False)
    cursor.execute("UPDATE print_template SET template_json = %s WHERE id = 1005", (new_json,))
    print(f"COLLECTION_NOTICE template updated, {cursor.rowcount} row(s) affected")

    conn.commit()
    cursor.close()
    conn.close()


if __name__ == '__main__':
    print("Updating BILL template...")
    update_bill_template()
    print("\nUpdating COLLECTION_NOTICE template...")
    update_collection_template()
    print("\nDone!")
