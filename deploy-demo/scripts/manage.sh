#!/bin/bash
# ============================================================
# 运维统一入口
# 用法：bash scripts/manage.sh <命令>
#   start        启动后端
#   stop         停止后端
#   restart      重启后端
#   status       查看后端 + Nginx + 端口状态
#   logs         跟随后端 systemd 日志（Ctrl+C 退出）
#   app-logs     跟随后端应用日志文件
#   nginx-reload 测试并重载 Nginx 配置
#   nginx-logs   跟随 Nginx 错误日志
#   health       健康检查
# ============================================================

GREEN='\033[0;32m'; YELLOW='\033[1;33m'; RED='\033[0;31m'; NC='\033[0m'
info()  { echo -e "${GREEN}[INFO]${NC} $1"; }
warn()  { echo -e "${YELLOW}[WARN]${NC} $1"; }
error() { echo -e "${RED}[ERROR]${NC} $1"; }

case "${1:-status}" in
    start)
        sudo systemctl start mall-demo
        info "后端已启动";;
    stop)
        sudo systemctl stop mall-demo
        info "后端已停止";;
    restart)
        sudo systemctl restart mall-demo
        info "后端已重启";;
    status)
        echo "==== 后端服务 ===="
        sudo systemctl status mall-demo --no-pager -l | head -15 || true
        echo ""
        echo "==== Nginx ===="
        sudo systemctl is-active nginx && echo "nginx: running" || echo "nginx: not running"
        echo ""
        echo "==== 端口监听 ===="
        sudo ss -tlnp | grep -E ':80|:9092|:3306|:6379' || true
        echo ""
        echo "==== 后端进程 ===="
        pgrep -af 'mall-manage-system' || warn "未发现后端进程";;
    logs)
        sudo journalctl -u mall-demo -f --tail=100;;
    app-logs)
        sudo tail -f /var/log/mall-demo/mall-manage-system.log 2>/dev/null \
            || error "日志文件不存在：/var/log/mall-demo/mall-manage-system.log";;
    nginx-reload)
        sudo nginx -t && sudo systemctl reload nginx && info "Nginx 已重载";;
    nginx-logs)
        sudo tail -f /var/log/nginx/error.log;;
    health)
        echo -n "后端 9092 (受保护接口无 token, 期望 401): "
        curl -s -o /dev/null -w "HTTP %{http_code}\n" http://127.0.0.1:9092/api/system/user/page || true
        echo -n "Nginx 8090 首页 (期望 200): "
        curl -s -o /dev/null -w "HTTP %{http_code}\n" http://127.0.0.1:8090/ || true
        echo -n "后端服务状态: "
        sudo systemctl is-active mall-demo;;
    *)
        echo "用法：bash scripts/manage.sh {start|stop|restart|status|logs|app-logs|nginx-reload|nginx-logs|health}"
        exit 1;;
esac
