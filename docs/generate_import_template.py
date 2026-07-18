"""生成自营采购合同商品导入模板"""
import openpyxl
from openpyxl.styles import Font, PatternFill, Alignment, Border, Side

wb = openpyxl.Workbook()

# ========== Sheet 1: 导入数据 ==========
ws = wb.active
ws.title = "商品导入"

# 表头样式
header_font = Font(bold=True, color="FFFFFF", size=11)
header_fill = PatternFill(start_color="4472C4", end_color="4472C4", fill_type="solid")
required_fill = PatternFill(start_color="C00000", end_color="C00000", fill_type="solid")
thin_border = Border(
    left=Side(style='thin'), right=Side(style='thin'),
    top=Side(style='thin'), bottom=Side(style='thin')
)

# 表头定义
headers = [
    ("商品名称*", True),
    ("商品类型", False),
    ("规格型号", False),
    ("计量单位", False),
    ("SKU编码", False),
    ("条形码", False),
    ("税率(%)", False),
    ("采购价(含税)", False),
    ("零售价", False),
    ("批发价", False),
    ("备注", False),
]

for col, (name, required) in enumerate(headers, 1):
    cell = ws.cell(row=1, column=col, value=name)
    cell.font = header_font
    cell.fill = required_fill if required else header_fill
    cell.alignment = Alignment(horizontal='center', vertical='center')
    cell.border = thin_border

# 列宽
widths = [25, 12, 15, 10, 15, 18, 10, 14, 12, 12, 20]
for i, w in enumerate(widths, 1):
    ws.column_dimensions[openpyxl.utils.get_column_letter(i)].width = w

# 示例数据（3行）
sample_data = [
    ["YSL口红小金条#21", "SINGLE", "3.5g", "支", "", "", "13", "280.00", "350.00", "300.00", ""],
    ["YSL恒久粉底液B20", "SINGLE", "30ml", "瓶", "", "", "13", "320.00", "420.00", "360.00", ""],
    ["YSL自由之水香水50ml", "SINGLE", "50ml", "瓶", "", "", "13", "480.00", "580.00", "520.00", ""],
]

data_font = Font(size=10)
for r, row_data in enumerate(sample_data, 2):
    for c, val in enumerate(row_data, 1):
        cell = ws.cell(row=r, column=c, value=val)
        cell.font = data_font
        cell.border = thin_border
        cell.alignment = Alignment(vertical='center')

# ========== Sheet 2: 填写说明 ==========
ws2 = wb.create_sheet("填写说明")
instructions = [
    ["字段", "是否必填", "说明", "示例"],
    ["商品名称", "必填", "商品的名称", "YSL口红小金条#21"],
    ["商品类型", "选填", "SINGLE(单品)或CATEGORY(品类)，默认SINGLE", "SINGLE"],
    ["规格型号", "选填", "商品规格描述", "3.5g"],
    ["计量单位", "选填", "默认'件'", "支"],
    ["SKU编码", "选填", "留空则自动生成（=商品编码）", ""],
    ["条形码", "选填", "留空则自动生成", ""],
    ["税率(%)", "选填", "销项税率，如13代表13%", "13"],
    ["采购价(含税)", "选填", "自营采购合同的采购单价", "280.00"],
    ["零售价", "选填", "商品零售价", "350.00"],
    ["批发价", "选填", "商品批发价", "300.00"],
    ["备注", "选填", "备注信息", ""],
    [],
    ["注意事项："],
    ["1. 带红色表头的字段为必填项"],
    ["2. 商品编码自动生成，无需填写"],
    ["3. 导入后商品状态为草稿，需手动审核后才能在采购明细中显示"],
    ["4. 税率为空时默认13%"],
    ["5. 示例数据仅供格式参考，请替换为实际数据"],
]

for r, row_data in enumerate(instructions, 1):
    for c, val in enumerate(row_data, 1):
        cell = ws2.cell(row=r, column=c, value=val)
        if r == 1:
            cell.font = header_font
            cell.fill = header_fill
        cell.border = thin_border

ws2.column_dimensions['A'].width = 15
ws2.column_dimensions['B'].width = 10
ws2.column_dimensions['C'].width = 45
ws2.column_dimensions['D'].width = 20

output_path = r"D:\Rebuild4PR\docs\自营采购合同商品导入模板.xlsx"
wb.save(output_path)
print(f"模板已生成: {output_path}")
