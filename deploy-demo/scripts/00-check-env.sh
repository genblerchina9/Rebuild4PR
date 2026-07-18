#!/bin/bash
# ============================================================
# 步骤 0（推荐最先执行）：共享服务器环境探测
# 作用：部署前摸清端口/服务/JDK/数据库占用，避免与现有 POS/会员系统冲突
# 用法：sudo bash scripts/00-check-env.sh
# ============================================================

GREEN='\033[0;32m'; YELLOW='\033[1;33m'; RED='\033[0;31m'; NC='\033[0m'
info()  { echo -e "${GREEN}[INFO]${NC} $1"; }
warn()  { echo -e "${YELLOW}[WARN]${NC} $1"; }

echo "============================================================"
echo "  共享服务器环境探测（不会改动任何配置）"
echo "============================================================"

echo ""
echo "【1】关键端口占用情况"
for p in 80 8080 8090 9092 3306 6379; do
    line=$(ss -tlnp 2>/dev/null | grep ":$p " | head -1)
    if [ -n "$line" ]; then
        proc=$(echo "$line" | sed 's/.*users:(("([^"]*).*/\1/' | head -1)
        echo -e "  端口 $p: ${RED}已占用${NC} ($proc)"
    else
        echo -e "  端口 $p: ${GREEN}空闲${NC}"
    fi
done

echo ""
echo "【2】已安装服务"
for svc in nginx mysql redis-server; do
    state=$(systemctl is-active "$svc" 2>/dev/null)
    [ "$state" = "active" ] && echo -e "  $svc: ${GREEN}active${NC}" || echo "  $svc: $state（可能未装/未运行）"
done

echo ""
echo "【3】Java 版本（系统默认，本脚本不会修改）"
java -version 2>&1 | head -1 | sed 's/^/  系统默认: /'
if [ -x /usr/lib/jvm/temurin-8-jdk-amd64/bin/java ]; then
    echo -e "  Temurin 8: ${GREEN}已装${NC}（mall-demo 将用它，不影响系统默认）"
else
    echo "  Temurin 8: 未装（01-install-env.sh 会安装）"
fi

echo ""
echo "【4】MySQL 现有数据库（检查 mall_demo 是否已存在 / 是否共用）"
if sudo mysql -e "SHOW DATABASES;" >/dev/null 2>&1; then
    sudo mysql -e "SHOW DATABASES;" 2>/dev/null | sed 's/^/  - /'
elif [ -f /opt/mall-demo/config/.env ] && grep -q '^MYSQL_ROOT_PASSWORD=..*' /opt/mall-demo/config/.env; then
    pw=$(grep '^MYSQL_ROOT_PASSWORD=' /opt/mall-demo/config/.env | cut -d= -f2)
    mysql -uroot -p"$pw" -e "SHOW DATABASES;" 2>/dev/null | sed 's/^/  - /' || echo "  (root 密码不正确)"
else
    echo "  无法列出（MySQL 需 root 密码或 auth_socket；请在 .env 设 MYSQL_ROOT_PASSWORD 后重试）"
fi

echo ""
echo "【5】Redis 现有 DB 键数（粗略判断哪个 DB 编号空闲）"
if redis-cli ping >/dev/null 2>&1; then
    for db in 0 1 2 3 4 5; do
        n=$(redis-cli -n "$db" dbsize 2>/dev/null | awk '{print $2}')
        echo "  db $db: ${n:-0} keys"
    done
    echo "  → mall-demo 默认用 db 5；若被占请改 .env 的 REDIS_DATABASE"
else
    echo "  Redis 需密码或未运行（redis-cli ping 失败）"
fi

echo ""
echo "============================================================"
warn "建议："
echo "  • mall-demo Nginx 端口：8090（若被占，改 nginx.conf + 03/manage 脚本）"
echo "  • 后端 9092 若被占：改 application-prod.yml 的 server.port + nginx proxy_pass"
echo "  • MySQL 3306 若已占：共用实例，mall_demo 用独立库+用户（02 脚本已处理）"
echo "  • Redis 6379 若已占：共用实例，用独立 DB 编号（默认 5）"
echo "  • 内存：多系统共存时确认剩余内存 ≥ 2GB（mall-demo 后端约 768MB）"
echo "============================================================"
