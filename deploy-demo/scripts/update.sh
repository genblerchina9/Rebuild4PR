#!/bin/bash
# ============================================================
# 增量更新（后端 jar + 前端 dist）
# 适用：已部署过，仅需更新代码到新版本
#
# 使用流程：
#   1) 本地重新构建产物：
#        cd backend && mvn clean package -Dmaven.test.skip=true -q
#        cd frontend && npm run build
#   2) 将新版产物上传覆盖到服务器 /opt/mall-demo/：
#        scp backend/target/mall-manage-system-1.0.0.jar root@<IP>:/opt/mall-demo/
#        scp -r frontend/dist/* root@<IP>:/opt/mall-demo/frontend-dist/
#   3) 执行本脚本：
#        sudo bash scripts/update.sh
#
# 注意：更新前建议自行备份旧 jar（如 cp mall-manage-system-1.0.0.jar{,.bak}）
# ============================================================
set -e

GREEN='\033[0;32m'; YELLOW='\033[1;33m'; RED='\033[0;31m'; NC='\033[0m'
info()  { echo -e "${GREEN}[INFO]${NC} $1"; }
warn()  { echo -e "${YELLOW}[WARN]${NC} $1"; }
error() { echo -e "${RED}[ERROR]${NC} $1"; }

[ "$EUID" -ne 0 ] && { error "请使用 root 运行：sudo bash scripts/update.sh"; exit 1; }

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
APP_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
JAR_NAME="mall-manage-system-1.0.0.jar"

cd "$APP_DIR"
[ -f "$APP_DIR/$JAR_NAME" ] || { error "缺少 $JAR_NAME"; exit 1; }

# ---- 1. 备份当前 dist ----
BACKUP_DIR="$APP_DIR/backup"
mkdir -p "$BACKUP_DIR"
STAMP="$(date +%Y%m%d_%H%M%S)"
if [ -d "$APP_DIR/dist" ]; then
    info "备份当前 dist → backup/dist_${STAMP}"
    cp -r "$APP_DIR/dist" "$BACKUP_DIR/dist_${STAMP}"
fi

# ---- 2. 更新前端 dist（若 frontend-dist 存在） ----
if [ -d "$APP_DIR/frontend-dist" ]; then
    info "更新前端 dist ..."
    rm -rf "$APP_DIR/dist"
    cp -r "$APP_DIR/frontend-dist" "$APP_DIR/dist"
    chmod -R 755 "$APP_DIR/dist"
fi

# ---- 3. 重启后端（加载新 jar） ----
info "重启后端服务以加载新 jar ..."
systemctl restart mall-demo

# ---- 4. 重载 Nginx ----
info "重载 Nginx ..."
nginx -t && systemctl reload nginx

# ---- 5. 等待并验证 ----
info "等待后端就绪 ..."
for i in $(seq 1 30); do
    CODE=$(curl -s -o /dev/null -w '%{http_code}' http://127.0.0.1:9092/api/auth/login 2>/dev/null)
    [ "$CODE" != "000" ] && break
    sleep 2
done
echo -n "后端健康（期望非 000/401）: HTTP ${CODE}\n"
echo -n "前端首页（期望 200）       : "
curl -s -o /dev/null -w "HTTP %{http_code}\n" http://127.0.0.1/ || true

echo ""
info "========== 更新完成 =========="
warn "如需回滚：恢复 backup/dist_* 并使用旧 jar 重启（systemctl restart mall-demo）"
