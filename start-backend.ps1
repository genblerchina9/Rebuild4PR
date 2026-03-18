# start-backend.ps1
# 从项目根目录的 .env 文件加载环境变量，然后启动后端服务
# 用法：在项目根目录执行  .\start-backend.ps1

$ErrorActionPreference = "Stop"
$ProjectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$EnvFile = Join-Path $ProjectRoot ".env"

# ---------- 加载 .env 文件 ----------
if (Test-Path $EnvFile) {
    Write-Host "[INFO] 加载环境变量: $EnvFile" -ForegroundColor Cyan
    Get-Content $EnvFile | ForEach-Object {
        # 跳过注释行和空行
        if ($_ -match '^\s*#' -or $_ -match '^\s*$') { return }
        # 解析 KEY=VALUE
        if ($_ -match '^([^=]+)=(.*)$') {
            $key   = $Matches[1].Trim()
            $value = $Matches[2].Trim()
            # 去除值两端的引号
            $value = $value -replace '^["\x27]|["\x27]$', ''
            [System.Environment]::SetEnvironmentVariable($key, $value, "Process")
            Write-Host "  SET $key" -ForegroundColor DarkGray
        }
    }
    Write-Host "[OK] 环境变量加载完成`n" -ForegroundColor Green
} else {
    Write-Host "[WARN] 未找到 .env 文件，使用 application.yml 默认值" -ForegroundColor Yellow
    Write-Host "       请参考 .env.example 创建 .env 文件`n"
}

# ---------- 启动后端 ----------
$BackendDir = Join-Path $ProjectRoot "backend"
$JavaHome   = "D:\java\jdk1.8.0_251"
$MavenBin   = "D:\apache-maven-3.9.11\bin"

$env:JAVA_HOME = $JavaHome
$env:PATH      = "$JavaHome\bin;$MavenBin;$env:PATH"

Write-Host "[INFO] 启动后端服务 (http://localhost:9092/api)" -ForegroundColor Cyan
Set-Location $BackendDir
& mvn spring-boot:run
