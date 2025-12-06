@echo off
echo ========================================
echo 购物中心运营管理系统 - 快速启动脚本
echo ========================================

echo.
echo 正在检查Java环境...
java -version >nul 2>&1
if %errorlevel% neq 0 (
    echo [错误] 未找到Java环境，请先安装JDK 8或更高版本
    pause
    exit /b 1
)
echo [OK] Java环境检查通过

echo.
echo 正在检查Maven环境...
mvn -version >nul 2>&1
if %errorlevel% neq 0 (
    echo [错误] 未找到Maven环境，请先安装Maven
    pause
    exit /b 1
)
echo [OK] Maven环境检查通过

echo.
echo 正在编译后端项目...
cd backend
mvn clean compile -q
if %errorlevel% neq 0 (
    echo [错误] 后端项目编译失败
    pause
    exit /b 1
)
echo [OK] 后端项目编译成功

echo.
echo 正在启动后端服务...
echo 后端服务将在 http://localhost:8092/api 启动
echo API文档将在 http://localhost:8092/api/doc.html 可用
echo.
echo 按Ctrl+C停止服务
echo.

start "后端服务" mvn spring-boot:run -Dspring-boot.run.arguments="--server.port=8092"

echo.
echo 正在启动前端服务...
cd ..\frontend

echo 检查Node.js环境...
node --version >nul 2>&1
if %errorlevel% neq 0 (
    echo [错误] 未找到Node.js环境，请先安装Node.js
    pause
    exit /b 1
)
echo [OK] Node.js环境检查通过

echo 检查npm依赖...
if not exist node_modules (
    echo 正在安装npm依赖...
    npm install
)

echo.
echo 启动前端开发服务器...
echo 前端应用将在 http://localhost:3001 启动
echo.
echo 按Ctrl+C停止服务
echo.

start "前端服务" npm run dev

echo.
echo ========================================
echo 系统启动完成！
echo ========================================
echo.
echo 前端应用: http://localhost:3001
echo 后端API:  http://localhost:8092/api
echo API文档:  http://localhost:8092/api/doc.html
echo.
echo 默认登录信息:
echo 用户名: admin
echo 密码: 123456
echo.
echo 按任意键退出...
pause >nul