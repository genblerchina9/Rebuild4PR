#!/usr/bin/env python3
"""
Rebuild Hiprint print templates from scratch with correct fields.
This is a clean rebuild - replaces the entire template JSON.
"""
import json
import mysql.connector

DB_CONFIG = {
    'host': '124.222.222.13',
    'port': 6603,
    'database': 'mall_manage_system_test',
    'user': 'SYSTEM',
    'password': 'alayadata123',
    'charset': 'utf8mb4',
}


def text_el(left, top, width, field=None, test_data='', font_size=9, bold=False, color=None, align=None):
    """Helper: create a text print element"""
    opts = {"left": left, "top": top, "height": 13, "width": width, "fontSize": font_size}
    if field:
        opts["field"] = field
        opts["testData"] = test_data
    else:
        opts["testData"] = test_data
    if bold:
        opts["fontWeight"] = "bold"
    if color:
        opts["color"] = color
    if align:
        opts["textAlign"] = align
    return {"options": opts, "printElementType": {"type": "text"}}


def table_el(left, top, height, width, field, columns):
    """Helper: create a table print element"""
    return {
        "options": {
            "left": left, "top": top, "height": height, "width": width,
            "field": field, "fontSize": 9, "columns": [columns]
        },
        "printElementType": {
            "type": "table", "editable": True, "columnDisplayEditable": True,
            "columnDisplayIndexEditable": True, "columnTitleEditable": True,
            "columnResizable": True, "columnAlignEditable": True,
            "isEnableEditField": True, "isEnableContextMenu": True,
            "isEnableInsertRow": True, "isEnableDeleteRow": True,
            "isEnableInsertColumn": True, "isEnableDeleteColumn": True,
            "isEnableMergeCell": True
        }
    }


def col(width, title, field, align=None):
    """Helper: create a table column definition"""
    c = {"width": width, "title": title, "field": field, "checked": True,
         "columnId": field, "fixed": False, "rowspan": 1, "colspan": 1}
    if align:
        c["align"] = align
    return c


def build_bill_template():
    """Build complete BILL template from scratch"""
    elements = []

    # ===== Company Header =====
    elements.append(text_el(15, 15, 180, test_data='____________商业管理有限公司', font_size=16, bold=True, align='center'))
    # Title
    elements.append(text_el(15, 40, 180, test_data='缴费通知单', font_size=20, bold=True, align='center'))
    # Bill No
    elements.append(text_el(120, 65, 75, field='billNo', test_data='BILL-2026-001', font_size=9, align='right', color='#666666'))

    # ===== 致函 =====
    elements.append(text_el(15, 82, 15, test_data='致：', font_size=10.5))
    elements.append(text_el(28, 82, 90, field='merchantName', test_data='示例商户名称有限公司', font_size=10.5, bold=True))

    # ===== Info Grid Row 1 =====
    # 品牌
    elements.append(text_el(120, 82, 20, test_data='品牌：', font_size=9, color='#666666'))
    elements.append(text_el(140, 82, 55, field='brandName', test_data='示例品牌', font_size=9))

    # ===== Info Grid Row 2: 签约公司 =====
    elements.append(text_el(15, 100, 40, test_data='签约公司：', font_size=9, color='#666666'))
    elements.append(text_el(55, 100, 140, field='signCompanyName', test_data='凯达弘盛商业管理有限公司', font_size=9))

    # ===== Info Grid Row 3 =====
    elements.append(text_el(15, 118, 30, test_data='合同编号：', font_size=9, color='#666666'))
    elements.append(text_el(55, 118, 60, field='contractNo', test_data='HT-2026-001', font_size=9))
    elements.append(text_el(120, 118, 30, test_data='租赁资产：', font_size=9, color='#666666'))
    elements.append(text_el(150, 118, 45, field='assetName', test_data='A区1层101铺', font_size=9))

    # ===== Info Grid Row 4 =====
    elements.append(text_el(15, 136, 30, test_data='计费周期：', font_size=9, color='#666666'))
    elements.append(text_el(55, 136, 100, field='periodRange', test_data='2026-01-01 ~ 2026-03-31', font_size=9))
    elements.append(text_el(120, 136, 25, test_data='期数：', font_size=9, color='#666666'))
    elements.append(text_el(145, 136, 50, field='periodNum', test_data='第1期', font_size=9))

    # ===== Info Grid Row 5 =====
    elements.append(text_el(15, 154, 30, test_data='出单日期：', font_size=9, color='#666666'))
    elements.append(text_el(55, 154, 60, field='billDate', test_data='2026-01-01', font_size=9))
    elements.append(text_el(120, 154, 30, test_data='缴费期限：', font_size=9, color='#666666'))
    elements.append(text_el(150, 154, 45, field='dueDate', test_data='2026-01-15', font_size=9, bold=True, color='#cc0000'))

    # ===== Fee Table =====
    elements.append(text_el(15, 178, 60, test_data='费用明细', font_size=11, bold=True))
    elements.append(table_el(15, 195, 100, 553.5, 'fees', [
        col(35, '序号', 'index', 'center'),
        col(55, '编码', 'feeItemCode', 'center'),
        col(100, '费用项目', 'feeItemName'),
        col(70, '月份', 'yearMonth', 'center'),
        col(90, '计费标准', 'calcDesc'),
        col(68, '应收(元)', 'actualAmount', 'right'),
        col(68, '已收(元)', 'paidAmount', 'right'),
        col(68, '未收(元)', 'unpaidAmount', 'right'),
    ]))

    # ===== Summary =====
    elements.append(text_el(15, 310, 40, test_data='大写金额：', font_size=10))
    elements.append(text_el(55, 310, 135, field='totalActualCN', test_data='壹万贰仟元整', font_size=10, bold=True))

    elements.append(text_el(15, 330, 30, test_data='应收合计：', font_size=9, color='#666666'))
    elements.append(text_el(45, 330, 50, field='totalActual', test_data='12,000.00', font_size=9, bold=True))
    elements.append(text_el(100, 330, 30, test_data='已收合计：', font_size=9, color='#666666'))
    elements.append(text_el(130, 330, 50, field='totalPaid', test_data='0.00', font_size=9))
    elements.append(text_el(185, 330, 30, test_data='未收合计：', font_size=9, color='#666666'))
    elements.append(text_el(215, 330, 50, field='totalUnpaid', test_data='12,000.00', font_size=9, bold=True, color='#cc0000'))

    # ===== Notice =====
    elements.append(text_el(15, 355, 180, test_data='请于缴费期限前完成缴纳，逾期将按合同约定收取滞纳金。', font_size=9, color='#666666'))

    # ===== Signature =====
    elements.append(text_el(15, 395, 80, test_data='出具单位：____________商业管理有限公司', font_size=9))
    elements.append(text_el(15, 415, 80, test_data='日期：____年____月____日', font_size=9))

    # ===== Receipt =====
    elements.append(text_el(15, 445, 180, test_data='- - - - - - - - - - 回执（由商户留存）- - - - - - - - - -', font_size=8, align='center', color='#999999'))
    elements.append(text_el(15, 462, 30, test_data='商户名称：', font_size=9, color='#666666'))
    elements.append(text_el(45, 462, 60, field='merchantName', test_data='示例商户', font_size=9))
    elements.append(text_el(110, 462, 30, test_data='应收金额：', font_size=9, color='#666666'))
    elements.append(text_el(140, 462, 55, field='totalActual', test_data='12,000.00', font_size=9, bold=True))
    elements.append(text_el(15, 477, 80, test_data='商户签收：______________', font_size=9))

    return {
        "panels": [{
            "name": None, "height": 296.6, "width": 210,
            "paperHeader": 0, "paperFooter": 840.7559055118112,
            "printElements": elements,
            "paperNumberDisabled": True, "paperNumberContinue": True,
            "watermarkOptions": {}, "panelLayoutOptions": {}
        }]
    }


def build_collection_template():
    """Build complete COLLECTION_NOTICE template from scratch"""
    elements = []

    # ===== Company Header =====
    elements.append(text_el(15, 15, 180, test_data='____________商业管理有限公司', font_size=16, bold=True, align='center'))
    # Title
    elements.append(text_el(15, 40, 180, test_data='催缴通知单', font_size=20, bold=True, align='center'))

    # ===== 致函 =====
    elements.append(text_el(15, 68, 15, test_data='致：', font_size=10.5))
    elements.append(text_el(28, 68, 90, field='merchantName', test_data='示例商户名称有限公司', font_size=10.5, bold=True))

    # ===== Info Grid =====
    # Row 1
    elements.append(text_el(120, 68, 20, test_data='品牌：', font_size=9, color='#666666'))
    elements.append(text_el(140, 68, 55, field='brandName', test_data='示例品牌', font_size=9))

    # Row 2
    elements.append(text_el(15, 88, 40, test_data='签约公司：', font_size=9, color='#666666'))
    elements.append(text_el(55, 88, 140, field='signCompanyName', test_data='凯达弘盛商业管理有限公司', font_size=9))

    # Row 3
    elements.append(text_el(15, 106, 40, test_data='合同编号：', font_size=9, color='#666666'))
    elements.append(text_el(55, 106, 60, field='contractNo', test_data='HT-2026-001', font_size=9))
    elements.append(text_el(120, 106, 30, test_data='租赁资产：', font_size=9, color='#666666'))
    elements.append(text_el(150, 106, 45, field='assetName', test_data='A区1层101铺', font_size=9))

    # ===== Description =====
    elements.append(text_el(15, 128, 180, test_data='根据贵司与我方签订的上述租赁合同，截至本通知出具日，贵司尚有以下费用逾期未缴：', font_size=9))

    # ===== Bills Table =====
    elements.append(table_el(15, 150, 80, 553.5, 'bills', [
        col(35, '序号', 'index', 'center'),
        col(120, '账单编号', 'billNo'),
        col(110, '费用周期', 'periodRange'),
        col(80, '应收金额(元)', 'planAmount', 'right'),
        col(80, '应收日期', 'dueDate'),
        col(55, '逾期天数', 'overdueDays', 'center'),
        col(75, '滞纳金(元)', 'lateFeeAmount', 'right'),
    ]))

    # ===== Summary =====
    elements.append(text_el(15, 260, 40, test_data='欠费总额：', font_size=10))
    elements.append(text_el(55, 260, 60, field='totalOwed', test_data='12,000.00', font_size=10, bold=True, color='#cc0000'))
    elements.append(text_el(120, 260, 15, test_data='元', font_size=10))

    elements.append(text_el(15, 280, 40, test_data='大写金额：', font_size=10))
    elements.append(text_el(55, 280, 135, field='totalOwedCN', test_data='壹万贰仟元整', font_size=10, bold=True))

    # ===== Notice =====
    elements.append(text_el(15, 305, 180, test_data='请贵司收到本通知后7个工作日内，将上述欠款汇至我方指定账户。逾期仍未缴纳的，我方将依据合同约定采取相应措施。', font_size=9, color='#666666'))
    elements.append(text_el(15, 325, 180, test_data='如贵司对上述费用有异议，请在收到本通知后3个工作日内与我方财务部门联系核实。', font_size=9, color='#666666'))

    # ===== Signature =====
    elements.append(text_el(15, 365, 80, test_data='出具单位：____________商业管理有限公司', font_size=9))
    elements.append(text_el(15, 385, 80, test_data='日期：____年____月____日', font_size=9))

    # ===== Receipt =====
    elements.append(text_el(15, 415, 180, test_data='- - - - - - - - - - 回执 - - - - - - - - - -', font_size=8, align='center', color='#999999'))
    elements.append(text_el(15, 435, 180, test_data='本单位已于____年____月____日收到催缴通知单，欠费金额为：', font_size=9))
    elements.append(text_el(195, 435, 50, field='totalOwed', test_data='12,000.00', font_size=9, bold=True))
    elements.append(text_el(245, 435, 15, test_data='元。', font_size=9))
    elements.append(text_el(15, 455, 80, test_data='签收人：________________', font_size=9))
    elements.append(text_el(120, 455, 80, test_data='签收日期：____年____月____日', font_size=9))

    return {
        "panels": [{
            "name": None, "height": 296.6, "width": 210,
            "paperHeader": 0, "paperFooter": 840.7559055118112,
            "printElements": elements,
            "paperNumberDisabled": True, "paperNumberContinue": True,
            "watermarkOptions": {}, "panelLayoutOptions": {}
        }]
    }


def main():
    conn = mysql.connector.connect(**DB_CONFIG)
    cursor = conn.cursor()

    # Update BILL template
    bill_json = json.dumps(build_bill_template(), ensure_ascii=False)
    cursor.execute("UPDATE print_template SET template_json = %s WHERE id = 1002", (bill_json,))
    print(f"BILL template rebuilt, {cursor.rowcount} row(s)")

    # Update COLLECTION_NOTICE template
    coll_json = json.dumps(build_collection_template(), ensure_ascii=False)
    cursor.execute("UPDATE print_template SET template_json = %s WHERE id = 1005", (coll_json,))
    print(f"COLLECTION_NOTICE template rebuilt, {cursor.rowcount} row(s)")

    conn.commit()
    cursor.close()
    conn.close()
    print("Done!")


if __name__ == '__main__':
    main()
