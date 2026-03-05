#!/bin/bash
# ============================================================
# 融商智管系统 - 构建产物部署脚本
# 使用预构建的 JAR 包和前端文件，无需在服务器上编译
#
# 用法: bash deploy-artifact.sh [命令]
#   bash deploy-artifact.sh start    - 首次部署/重新构建并启动
#   bash deploy-artifact.sh stop     - 停止服务
#   bash deploy-artifact.sh restart  - 重启服务
#   bash deploy-artifact.sh logs     - 查看日志
#   bash deploy-artifact.sh status   - 查看服务状态
# ============================================================

set -e

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$SCRIPT_DIR"

# 颜色输出
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m'

info()  { echo -e "${GREEN}[INFO]${NC} $1"; }
warn()  { echo -e "${YELLOW}[WARN]${NC} $1"; }
error() { echo -e "${RED}[ERROR]${NC} $1"; }

# 检查必要文件
check_files() {
    local missing=0

    if [ ! -f "mall-manage-system-1.0.0.jar" ]; then
        error "缺少后端 JAR 包: mall-manage-system-1.0.0.jar"
        missing=1
    fi

    if [ ! -d "frontend-dist" ]; then
        error "缺少前端构建目录: frontend-dist/"
        missing=1
    fi

    if [ ! -f "application-docker.yml" ]; then
        error "缺少 Docker 配置: application-docker.yml"
        missing=1
    fi

    if [ $missing -eq 1 ]; then
        echo ""
        info "请确保以下文件存在:"
        echo "  - mall-manage-system-1.0.0.jar  (后端 JAR 包)"
        echo "  - frontend-dist/                 (前端构建目录)"
        echo "  - application-docker.yml         (Docker 配置)"
        exit 1
    fi

    info "文件检查通过"
}

# 检查 .env 文件
check_env() {
    if [ ! -f .env ]; then
        error ".env 文件不存在！"
        info "请先复制并编辑环境变量配置："
        echo "  cp .env.example .env"
        echo "  vim .env"
        exit 1
    fi
    info ".env 文件检查通过"
}

# 检查 Docker 环境
check_docker() {
    if ! command -v docker &> /dev/null; then
        error "Docker 未安装，请先安装 Docker"
        exit 1
    fi
    if ! command -v docker-compose &> /dev/null && ! docker compose version &> /dev/null; then
        error "Docker Compose 未安装"
        exit 1
    fi
    info "Docker 环境检查通过"
}

# Docker Compose 命令兼容
dc() {
    if docker compose version &> /dev/null 2>&1; then
        docker compose -f docker-compose.artifact.yml "$@"
    else
        docker-compose -f docker-compose.artifact.yml "$@"
    fi
}

case "${1:-start}" in
    start)
        info "========== 开始部署（构建产物模式） =========="
        check_docker
        check_files
        check_env
        info "构建镜像并启动服务..."
        dc up -d --build
        info "========== 部署完成 =========="
        info "访问地址: http://$(hostname -I | awk '{print $1}'):$(grep NGINX_PORT .env 2>/dev/null | cut -d= -f2 || echo 80)"
        dc ps
        ;;
    stop)
        info "停止服务..."
        dc down
        info "服务已停止"
        ;;
    restart)
        info "重启服务..."
        dc restart
        dc ps
        ;;
    logs)
        dc logs -f --tail=100 ${2:-}
        ;;
    status)
        dc ps
        echo ""
        info "容器资源使用:"
        docker stats --no-stream --format "table {{.Name}}\t{{.CPUPerc}}\t{{.MemUsage}}" $(dc ps -q 2>/dev/null) 2>/dev/null || true
        ;;
    *)
        echo "用法: bash deploy-artifact.sh {start|stop|restart|logs|status}"
        echo ""
        echo "  start    - 首次部署/构建并启动"
        echo "  stop     - 停止所有服务"
        echo "  restart  - 重启服务"
        echo "  logs     - 查看日志（可指定服务: logs backend）"
        echo "  status   - 查看服务状态"
        exit 1
        ;;
esac
