#!/bin/bash
# ============================================================
# 步骤 3/3：部署应用（systemd 后端 + Nginx 前端站点 + 启动验证）
# 共享服务器：仅新增 mall-demo 站点（端口 8090），不删除/不改动现有 Nginx 配置
# 前提：01、02 已执行成功
# 用法：sudo bash scripts/03-deploy-app.sh
# ============================================================
set -e

GREEN='\033[0;32m'; YELLOW='\033[1;33m'; RED='\033[0;31m'; NC='\033[0m'
info()  { echo -e "${GREEN}[INFO]${NC} $1"; }
warn()  { echo -e "${YELLOW}[WARN]${NC} $1"; }
error() { echo -e "${RED}[ERROR]${NC} $1"; }

[ "$EUID" -ne 0 ] && { error "请使用 root 运行：sudo bash scripts/03-deploy-app.sh"; exit 1; }

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
APP_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
JAR_NAME="mall-manage-system-1.0.0.jar"
NGINX_PORT=8090   # 与 mall-demo.nginx.conf 的 listen 一致

cd "$APP_DIR"

# ---- 1. 校验关键文件 ----
[ -f "$APP_DIR/$JAR_NAME" ]        || { error "缺少 $JAR_NAME"; exit 1; }
[ -d "$APP_DIR/frontend-dist" ]    || { error "缺少 frontend-dist/"; exit 1; }
[ -f "$APP_DIR/config/application-prod.yml" ] || { error "缺少 config/application-prod.yml"; exit 1; }
[ -f "$APP_DIR/config/.env" ]      || { cp "$APP_DIR/config/.env.example" "$APP_DIR/config/.env"; warn "已生成 config/.env（默认值），建议稍后核对"; }
[ -f "$APP_DIR/mall-demo.service" ]        || { error "缺少 mall-demo.service"; exit 1; }
[ -f "$APP_DIR/mall-demo.nginx.conf" ]     || { error "缺少 mall-demo.nginx.conf"; exit 1; }

# JDK8（Temurin）存在性校验（不改系统默认 java）
[ -x /usr/lib/jvm/temurin-8-jdk-amd64/bin/java ] || { error "未找到 Temurin JDK 8，请先执行 scripts/01-install-env.sh"; exit 1; }

# ---- 2. 目录就位 ----
mkdir -p "$APP_DIR/dist" "$APP_DIR/uploads" /var/log/mall-demo

# ---- 3. 前端 dist 部署 ----
info "部署前端 dist ..."
rm -rf "$APP_DIR/dist"
cp -r "$APP_DIR/frontend-dist" "$APP_DIR/dist"
chmod -R 755 "$APP_DIR/dist"

# ---- 4. 安装 systemd 服务 ----
info "安装 systemd 服务 mall-demo ..."
cp "$APP_DIR/mall-demo.service" /etc/systemd/system/mall-demo.service
systemctl daemon-reload
systemctl enable mall-demo

# ---- 5. 安装 Nginx 站点（共享环境：仅新增，不删默认）----
info "安装 Nginx 站点（端口 ${NGINX_PORT}，不影响现有站点）..."
cp "$APP_DIR/mall-demo.nginx.conf" /etc/nginx/sites-available/mall-demo
ln -sf /etc/nginx/sites-available/mall-demo /etc/nginx/sites-enabled/mall-demo
# 注意：不删除 sites-enabled/default，避免破坏会员系统等已有站点
if ! nginx -t 2>&1; then
    error "Nginx 配置测试失败，请检查是否与现有站点冲突（端口/server_name）"
    exit 1
fi
systemctl reload nginx
systemctl enable nginx

# ---- 6. 启动后端 ----
info "启动后端服务 ..."
systemctl restart mall-demo

# ---- 7. 等待启动并验证 ----
info "等待后端就绪（最多 60 秒）..."
for i in $(seq 1 30); do
    CODE=$(curl -s -o /dev/null -w '%{http_code}' http://127.0.0.1:9092/api/auth/login 2>/dev/null)
    [ "$CODE" != "000" ] && [ -n "$CODE" ] && { info "后端已响应"; break; }
    sleep 2
done

echo ""
echo "---- 健康检查 ----"
echo -n "后端 9092 (受保护接口无 token) : "
curl -s -o /dev/null -w "HTTP %{http_code}（期望 401）\n" http://127.0.0.1:9092/api/system/user/page || true
echo -n "Nginx ${NGINX_PORT} 首页       : "
curl -s -o /dev/null -w "HTTP %{http_code}（期望 200）\n" http://127.0.0.1:${NGINX_PORT}/ || true

echo ""
info "========== 应用部署完成 =========="
warn "浏览器访问：http://<服务器公网IP>:${NGINX_PORT}   （默认账号：admin / 123456）"
warn "记得在云安全组放行 TCP ${NGINX_PORT} 端口"
warn "常用运维：bash scripts/manage.sh status | logs | restart"
