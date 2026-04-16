/**
 * 通用 Excel 导出工具
 * 依赖：xlsx (已安装)
 */
import * as XLSX from 'xlsx'

/**
 * 导出数据为 Excel 文件
 * @param {Array<Object>} data - 数据行数组
 * @param {Array<{key: string, title: string}>} columns - 列定义 [{key: 'name', title: '名称'}]
 * @param {string} filename - 文件名（不含扩展名）
 * @param {string} [sheetName] - 工作表名称
 */
export function exportToExcel(data, columns, filename, sheetName = 'Sheet1') {
  if (!data || data.length === 0) {
    return false
  }

  // 构建表头
  const header = columns.map(c => c.title)
  // 构建数据行
  const rows = data.map(row =>
    columns.map(c => {
      const val = row[c.key]
      return val != null ? val : ''
    })
  )

  const wsData = [header, ...rows]
  const ws = XLSX.utils.aoa_to_sheet(wsData)

  // 设置列宽
  ws['!cols'] = columns.map(c => ({ wch: Math.max(c.title.length * 2, 12) }))

  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, ws, sheetName)
  XLSX.writeFile(wb, `${filename}.xlsx`)
}

/**
 * 导出多个 sheet 的 Excel
 * @param {Array<{data, columns, sheetName}>} sheets
 * @param {string} filename
 */
export function exportMultiSheetExcel(sheets, filename) {
  const wb = XLSX.utils.book_new()
  for (const sheet of sheets) {
    const header = sheet.columns.map(c => c.title)
    const rows = (sheet.data || []).map(row =>
      sheet.columns.map(c => (row[c.key] != null ? row[c.key] : ''))
    )
    const ws = XLSX.utils.aoa_to_sheet([header, ...rows])
    ws['!cols'] = sheet.columns.map(c => ({ wch: Math.max(c.title.length * 2, 12) }))
    XLSX.utils.book_append_sheet(wb, ws, sheet.sheetName || 'Sheet1')
  }
  XLSX.writeFile(wb, `${filename}.xlsx`)
}
