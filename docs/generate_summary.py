import re, os

output_file = 'D:/Rebuild4PR/docs/rpx_analysis_output.txt'
with open(output_file, 'r', encoding='utf-8') as f:
    content = f.read()

# Split by file separator
sections = content.split('=' * 80)

results = []
for sec in sections:
    sec = sec.strip()
    if not sec.startswith('FILE:'):
        continue

    lines = sec.split('\n')
    fname = ''
    chinese = []
    tables = []
    args = []
    sql_found = False

    for line in lines:
        if line.startswith('FILE:'):
            fname = line.replace('FILE:', '').strip()
        elif line.startswith('CHINESE:'):
            ch_text = line.replace('CHINESE:', '').strip()
            # Remove list brackets and quotes
            ch_text = ch_text.strip("[]'")
            chinese = [c.strip().strip("'\"") for c in ch_text.split("', '")]
        elif line.startswith('TABLES:'):
            tb_text = line.replace('TABLES:', '').strip()
            tb_text = tb_text.strip("[]'")
            tables = [t.strip().strip("'\"") for t in tb_text.split("', '")]
        elif line.startswith('ARGS:'):
            ar_text = line.replace('ARGS:', '').strip()
            ar_text = ar_text.strip("[]'")
            args = [a.strip().strip("'\"") for a in ar_text.split("', '")]
        elif line.startswith('SQL['):
            sql_found = True

    # Determine purpose from Chinese titles
    purpose = ''
    if chinese:
        # Filter out font names and generic words
        filtered = [c for c in chinese if c not in ('微软雅黑', '宋体', '新宋体', '等线 Light', '微软雅黑 Light')]
        purpose = filtered[0] if filtered else ''
        # Limit to reasonable length
        if len(purpose) > 30:
            purpose = purpose[:30] + '...'

    # Format tables
    table_str = ', '.join([t for t in tables if t])

    # Format args
    arg_str = ', '.join([a for a in args if a])

    if fname:
        results.append((fname, purpose, table_str, arg_str))

# Print as markdown table
print('| 文件名 | 报表用途（根据中文列标题和SQL推断） | 涉及数据库表 | 查询参数 |')
print('|--------|------|------|------|')
for fname, purpose, tables, args in sorted(results):
    print(f'| {fname} | {purpose} | {tables} | {args} |')
