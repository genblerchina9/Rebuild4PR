# -*- coding: utf-8 -*-
"""生成自营商品导入 Excel 模板"""
import openpyxl
from openpyxl.styles import Font, PatternFill, Alignment, Border, Side
from openpyxl.utils import get_column_letter
from openpyxl.worksheet.datavalidation import DataValidation

wb = openpyxl.Workbook()
ws = wb.active
ws.title = "自营商品导入"

# 样式定义
header_font = Font(name='微软雅黑', bold=True, size=11, color='FFFFFF')
header_fill = PatternFill(start_color='4472C4', end_color='4472C4', fill_type='solid')
required_fill = PatternFill(start_color='FF6B6B', end_color='FF6B6B', fill_type='solid')
hint_font = Font(name='微软雅黑', size=9, color='808080', italic=True)
thin_border = Border(
    left=Side(style='thin', color='D9D9D9'),
    right=Side(style='thin', color='D9D9D9'),
    top=Side(style='thin', color='D9D9D9'),
    bottom=Side(style='thin', color='D9D9D9'),
)

# 列定义：(列名, 是否必填, 宽度, 填充提示, 数据校验)
columns = [
    ("商品编码", True, 18, "手动输入，如 SP001", None),
    ("商品名称", True, 25, "必填", None),
    ("商品全称", False, 30, "可选，完整名称", None),
    ("拼音码", False, 12, "自动取首字母，可手填", None),
    ("规格型号", False, 18, "如 500ml、XL", None),
    ("条形码", False, 18, "国际条码/EAN码", None),
    ("条码类型", False, 12, "EAN13 / EAN8 / UPC / 自定义", DataValidation(type="list", formula1='"EAN13,EAN8,UPA,自定义"', allow_blank=True)),
    ("SKU编码", False, 16, "可选", None),
    ("品牌名称", False, 16, "填写已有品牌名称", None),
    ("计量单位", True, 10, "件/个/箱/瓶/袋/kg", DataValidation(type="list", formula1='"件,个,箱,瓶,袋,kg,g,升,米,套"', allow_blank=True)),
    ("产地", False, 12, "如 广东、浙江", None),
    ("季节", False, 10, "春/夏/秋/冬/四季", None),
    ("保质期(天)", False, 12, "数字，如 365", None),
    ("净重(kg)", False, 12, "数字，如 0.5", None),
    ("花色", False, 12, "可选", None),
    ("质量等级", False, 12, "合格品/一等品/优等品", None),
    ("质地含量", False, 12, "如 100%棉", None),
    ("商品类型", False, 12, "SINGLE=单品 / CATEGORY=品类", DataValidation(type="list", formula1='"SINGLE,CATEGORY"', allow_blank=True)),
    ("是否散装", False, 10, "1=是, 0=否", DataValidation(type="list", formula1='"0,1"', allow_blank=True)),
    ("是否特价", False, 10, "1=是, 0=否", DataValidation(type="list", formula1='"0,1"', allow_blank=True)),
    ("允许小数", False, 10, "1=是, 0=否", DataValidation(type="list", formula1='"0,1"', allow_blank=True)),
    ("是否生鲜", False, 10, "1=是, 0=否", DataValidation(type="list", formula1='"0,1"', allow_blank=True)),
    ("进项税率(%)", False, 14, "如 13、9、6", None),
    ("销项税率(%)", False, 14, "如 13、9、6", None),
    ("关税税率(%)", False, 14, "如 0、5、10", None),
    ("消费税率(%)", False, 14, "如 0、5", None),
    ("税收分类", False, 14, "可选", None),
    ("默认进价", False, 14, "数字，如 15.00", None),
    ("默认零售价", False, 14, "数字，如 29.90", None),
    ("管理库存", False, 10, "自营填1, 联营填0", DataValidation(type="list", formula1='"0,1"', allow_blank=True)),
    ("核算方式", False, 14, "FIFO=先进先出 / WA=加权平均", DataValidation(type="list", formula1='"FIFO,WA"', allow_blank=True)),
    ("备注", False, 20, "可选", None),
]

# 写标题行
for col_idx, (col_name, required, width, hint, validation) in enumerate(columns, 1):
    cell = ws.cell(row=1, column=col_idx, value=col_name)
    cell.font = header_font
    cell.fill = required_fill if required else header_fill
    cell.alignment = Alignment(horizontal='center', vertical='center', wrap_text=True)
    cell.border = thin_border
    ws.column_dimensions[get_column_letter(col_idx)].width = width

# 写提示行
for col_idx, (col_name, required, width, hint, validation) in enumerate(columns, 1):
    cell = ws.cell(row=2, column=col_idx, value=hint)
    cell.font = hint_font
    cell.alignment = Alignment(horizontal='center', vertical='center')
    cell.border = thin_border

# 数据校验（从第3行开始）
for col_idx, (col_name, required, width, hint, validation) in enumerate(columns, 1):
    if validation:
        validation.sqref = f"{get_column_letter(col_idx)}3:{get_column_letter(col_idx)}1000"
        ws.add_data_validation(validation)

# 冻结首行
ws.freeze_panes = 'A2'

# 写入示例数据
example = [
    "SP-001", "可口可乐330ml", "可口可乐330ml罐装", "KKKL", "330ml",
    "6901939621066", "EAN13", "", "可口可乐", "瓶",
    "广东", "四季", "365", "0.35", "", "合格品", "",
    "SINGLE", "0", "0", "0", "0",
    "13", "13", "0", "0", "",
    "2.00", "3.50", "1", "FIFO", ""
]
for col_idx, val in enumerate(example, 1):
    cell = ws.cell(row=3, column=col_idx, value=val)
    cell.alignment = Alignment(vertical='center')
    cell.border = thin_border

output_path = "templates/自营商品导入模板.xlsx"
import os
os.makedirs("templates", exist_ok=True)
wb.save(output_path)
print(f"模板已生成: {output_path}")
