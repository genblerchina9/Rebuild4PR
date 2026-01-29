@echo off
chcp 65001 >nul
echo ========================================
echo 资产管理系统 - 导入示例数据
echo ========================================
echo.
echo 正在导入15个示例铺位数据...
echo.

REM 导入铺位数据
curl -X POST "http://localhost:8092/api/test/data-import/import-demo-shops" -H "Content-Type: application/json"

echo.
echo.
echo ========================================
echo 导入完成！
echo ========================================
echo.
echo 现在可以访问以下地址查看效果：
echo http://localhost:3002/asset/index
echo.
echo 操作步骤：
echo 1. 点击左侧 "万达广场A座"
echo 2. 点击中间 "一层(F1)"
echo 3. 右侧将显示15个铺位的可视化效果
echo.
pause
