#!/bin/bash
# ============================================================
# 步骤 2/3：创建本地独立数据库并从源库克隆完整结构与数据
# 共享服务器：共用本机 MySQL 实例，mall_demo 用独立库 + 独立用户
# 前提：01 已执行；本机能访问 SOURCE_DB_HOST:SOURCE_DB_PORT（公网）
# 用法：sudo bash scripts/02-clone-db.sh
# 配置：config/.env 的 DB_* / SOURCE_DB_* / MYSQL_ROOT_PASSWORD
# ============================================================
set -e

GREEN='\033[0;32m'; YELLOW='\033[1;33m'; RED='\033[0;31m'; NC='\033[0m'
info()  { echo -e "${GREEN}[INFO]${NC} $1"; }
warn()  { echo -e "${YELLOW}[WARN]${NC} $1"; }
error() { echo -e "${RED}[ERROR]${NC} $1"; }

[ "$EUID" -ne 0 ] && { error "请使用 root 运行：sudo bash scripts/02-clone-db.sh"; exit 1; }

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
APP_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"

ENV_FILE="$APP_DIR/config/.env"
if [ ! -f "$ENV_FILE" ]; then
    cp "$APP_DIR/config/.env.example" "$ENV_FILE"
    warn "已从模板生成 $ENV_FILE，请先编辑后再运行本脚本"
    exit 1
fi
set -a; source "$ENV_FILE"; set +a

: "${DB_NAME:?config/.env 缺少 DB_NAME}"
: "${DB_USERNAME:?config/.env 缺少 DB_USERNAME}"
: "${DB_PASSWORD:?config/.env 缺少 DB_PASSWORD}"
: "${SOURCE_DB_HOST:?config/.env 缺少 SOURCE_DB_HOST}"
: "${SOURCE_DB_NAME:?config/.env 缺少 SOURCE_DB_NAME}"

# ---- 确定 MySQL 管理员连接方式（auth_socket 优先，否则用 root 密码）----
info "确认 MySQL 管理员连接 ..."
if sudo mysql -e "SELECT 1;" >/dev/null 2>&1; then
    MYSQL_ADMIN=(sudo mysql)
    info "  → 使用 auth_socket（sudo mysql）"
elif [ -n "${MYSQL_ROOT_PASSWORD}" ]; then
    if mysql -uroot -p"${MYSQL_ROOT_PASSWORD}" -e "SELECT 1;" >/dev/null 2>&1; then
        MYSQL_ADMIN=(mysql -uroot -p"${MYSQL_ROOT_PASSWORD}")
        info "  → 使用 root 密码认证"
    else
        error "MYSQL_ROOT_PASSWORD 不正确"; exit 1; fi
else
    error "无法以 root 连入本机 MySQL。请在 config/.env 设置 MYSQL_ROOT_PASSWORD，或确保 sudo mysql 可用"
    exit 1
fi

# ---- 检查库是否已存在（避免误覆盖其他系统的库）----
EXISTING="$("${MYSQL_ADMIN[@]}" -N -e "SELECT SCHEMA_NAME FROM information_schema.schemata WHERE SCHEMA_NAME='${DB_NAME}';" 2>/dev/null)"
if [ -n "$EXISTING" ]; then
    warn "库 [${DB_NAME}] 已存在！若属于其他系统请立即中止。"
    read -p "确认 [${DB_NAME}] 可被重建（将清空原数据）？输入 yes 继续: " ans
    [ "$ans" = "yes" ] || { info "已取消"; exit 0; }
fi

info "创建/重建库 [${DB_NAME}] + 用户 [${DB_USERNAME}] ..."
"${MYSQL_ADMIN[@]}" <<SQL
CREATE DATABASE IF NOT EXISTS \`${DB_NAME}\` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
DROP USER IF EXISTS '${DB_USERNAME}'@'%';
DROP USER IF EXISTS '${DB_USERNAME}'@'localhost';
CREATE USER '${DB_USERNAME}'@'%'        IDENTIFIED BY '${DB_PASSWORD}';
CREATE USER '${DB_USERNAME}'@'localhost' IDENTIFIED BY '${DB_PASSWORD}';
GRANT ALL PRIVILEGES ON \`${DB_NAME}\`.* TO '${DB_USERNAME}'@'%';
GRANT ALL PRIVILEGES ON \`${DB_NAME}\`.* TO '${DB_USERNAME}'@'localhost';
FLUSH PRIVILEGES;
SQL

# ---- 源库连通性预检 ----
info "测试源库 ${SOURCE_DB_HOST}:${SOURCE_DB_PORT:-6603} 连通性 ..."
if ! mysql -h "${SOURCE_DB_HOST}" -P "${SOURCE_DB_PORT:-6603}" \
        -u "${SOURCE_DB_USERNAME}" -p"${SOURCE_DB_PASSWORD}" \
        -e "SELECT 1;" "${SOURCE_DB_NAME}" >/dev/null 2>&1; then
    error "无法连接源库 ${SOURCE_DB_HOST}:${SOURCE_DB_PORT:-6603}/${SOURCE_DB_NAME}"
    warn "请检查：1) 网络可达；2) config/.env 的 SOURCE_DB_* 凭证；3) 源库白名单"
    exit 1
fi

# ---- 克隆（mysqldump 管道直达本地库）----
info "开始克隆（结构与数据），数据量较大时请耐心等待 ..."
mysqldump \
    -h "${SOURCE_DB_HOST}" -P "${SOURCE_DB_PORT:-6603}" \
    -u "${SOURCE_DB_USERNAME}" -p"${SOURCE_DB_PASSWORD}" \
    --single-transaction --routines --triggers --events \
    --default-character-set=utf8mb4 \
    --no-tablespaces \
    "${SOURCE_DB_NAME}" | "${MYSQL_ADMIN[@]}" "${DB_NAME}"

# ---- 验证 ----
TABLE_COUNT=$("${MYSQL_ADMIN[@]}" "${DB_NAME}" -N -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='${DB_NAME}';" 2>/dev/null)
info "克隆完成，库 [${DB_NAME}] 表数量：${TABLE_COUNT}"
if [ "${TABLE_COUNT:-0}" -lt 50 ]; then
    warn "表数量偏少（<50），可能克隆不完整，请检查源库或网络"
fi
echo ""
info "========== 数据库准备完成 =========="
warn "下一步：sudo bash scripts/03-deploy-app.sh"
