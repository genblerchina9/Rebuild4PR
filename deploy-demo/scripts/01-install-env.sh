#!/bin/bash
# ============================================================
# 步骤 1/3：首次环境准备（Ubuntu 24.04 LTS）
# 作用：安装 JDK8(Temurin) + MySQL8 + Nginx + Redis，创建目录结构
# 前提：服务器可联网（apt）、以 root 身份运行
# 用法：sudo bash scripts/01-install-env.sh
#
# 说明：Ubuntu 24.04 官方仓库已移除 openjdk-8-jdk，故 JDK8 采用
#       Eclipse Temurin 8（Adoptium 官方源），与 OpenJDK 8 完全兼容。
# ============================================================
set -e

GREEN='\033[0;32m'; YELLOW='\033[1;33m'; RED='\033[0;31m'; NC='\033[0m'
info()  { echo -e "${GREEN}[INFO]${NC} $1"; }
warn()  { echo -e "${YELLOW}[WARN]${NC} $1"; }
error() { echo -e "${RED}[ERROR]${NC} $1"; }

[ "$EUID" -ne 0 ] && { error "请使用 root 运行：sudo bash scripts/01-install-env.sh"; exit 1; }

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
APP_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
info "应用目录：$APP_DIR"

# ---- 识别系统 ----
. /etc/os-release
info "操作系统：$PRETTY_NAME ($VERSION_CODENAME)"
if [ "$VERSION_CODENAME" != "noble" ]; then
    warn "本脚本面向 Ubuntu 24.04 (noble)，当前为 $VERSION_CODENAME，继续执行但可能需调整"
fi

export DEBIAN_FRONTEND=noninteractive

# ---- 1. 基础工具 + Nginx + Redis ----
info "安装基础工具 / Nginx / Redis ..."
apt update -y
apt install -y wget apt-transport-https gpg curl ca-certificates nginx redis-server

# ---- 2. MySQL 8（24.04 仓库可用） ----
info "安装 MySQL 8 ..."
if ! apt install -y mysql-server; then
    error "apt 安装 mysql-server 失败。Ubuntu 24.04 请改用 MySQL 官方 APT 源："
    echo "  参考 https://dev.mysql.com/downloads/repo/apt/ 下载 mysql-apt-config 后 dpkg -i 再 apt install mysql-server"
    exit 1
fi
systemctl enable --now mysql
systemctl enable --now redis-server

# ---- 3. JDK 8 —— Eclipse Temurin（24.04 无 openjdk-8） ----
if [ -x /usr/lib/jvm/temurin-8-jdk-amd64/bin/java ]; then
    info "Temurin JDK 8 已安装，跳过"
else
    info "添加 Adoptium 源并安装 Temurin JDK 8 ..."
    install -m 0755 -d /etc/apt/keyrings
    wget -qO - https://packages.adoptium.net/artifactory/api/gpg/key/public \
        | gpg --dearmor -o /etc/apt/keyrings/adoptium.gpg
    chmod a+r /etc/apt/keyrings/adoptium.gpg
    echo "deb [signed-by=/etc/apt/keyrings/adoptium.gpg] https://packages.adoptium.net/artifactory/deb ${VERSION_CODENAME} main" \
        > /etc/apt/sources.list.d/adoptium.list
    apt update -y
    apt install -y temurin-8-jdk
fi

# 共享服务器：不修改系统默认 java（update-alternatives），避免影响 POS/会员等已有系统
# mall-demo 通过 mall-demo.service 中的绝对路径调用 Temurin 8，与系统默认 java 完全隔离

# ---- 4. 验证 ----
info "验证安装结果："
echo "--- Java（应为 1.8.x）---"
java -version
echo "--- Nginx ---"; nginx -v
echo "--- MySQL ---"; mysqld --version
echo "--- Redis ---"; redis-server --version

# ---- 5. 目录结构 ----
info "创建目录结构 ..."
mkdir -p "$APP_DIR/dist" "$APP_DIR/config" "$APP_DIR/uploads"
mkdir -p /var/log/mall-demo
chmod 755 "$APP_DIR/uploads" /var/log/mall-demo

echo ""
info "========== 环境准备完成 =========="
warn "下一步："
echo "  1) 加固 MySQL（设置 root 密码）：sudo mysql_secure_installation"
echo "  2) 编辑配置：cp $APP_DIR/config/.env.example $APP_DIR/config/.env && vim $APP_DIR/config/.env"
echo "  3) 克隆数据库：sudo bash scripts/02-clone-db.sh"
