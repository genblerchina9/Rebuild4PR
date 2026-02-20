# 融商智管系统 - Docker 部署指南

## 服务器要求

| 项目 | 最低要求 |
|------|----------|
| CPU | 2核 |
| 内存 | 4GB |
| 磁盘 | 40GB |
| 系统 | CentOS 7+ / Ubuntu 20.04+ |
| Docker | 20.10+ |
| Docker Compose | 2.0+ |

## 架构

```
用户浏览器 ──▶ Nginx(:80)
                ├─ /          → 前端静态文件
                ├─ /api/      → 反向代理 → Spring Boot(:9092)
                └─ /files/    → 上传文件目录
```

## 快速部署

### 1. 安装 Docker（如尚未安装）

```bash
# CentOS
curl -fsSL https://get.docker.com | bash -s docker
systemctl enable docker && systemctl start docker

# 安装 Docker Compose（如使用旧版 Docker）
curl -L "https://github.com/docker/compose/releases/latest/download/docker-compose-$(uname -s)-$(uname -m)" \
  -o /usr/local/bin/docker-compose
chmod +x /usr/local/bin/docker-compose
```

### 2. 上传项目代码到服务器

```bash
# 方式一：Git 克隆
git clone <你的仓库地址> /opt/mall-manage
cd /opt/mall-manage

# 方式二：本地打包上传
# 本地执行
tar czf project.tar.gz --exclude=node_modules --exclude=target --exclude=.git .
scp project.tar.gz root@你的服务器IP:/opt/mall-manage/
# 服务器执行
cd /opt/mall-manage && tar xzf project.tar.gz
```

### 3. 配置环境变量

```bash
cd /opt/mall-manage/deploy
cp .env.example .env
vim .env
```

必须修改的配置项：
```bash
# 数据库（填入你的外部数据库信息）
DB_HOST=你的数据库IP
DB_PORT=数据库端口
DB_NAME=mall_manage_system
DB_USERNAME=数据库用户名
DB_PASSWORD=数据库密码

# Redis
REDIS_HOST=你的Redis地址
REDIS_PORT=6379
REDIS_PASSWORD=Redis密码
```

### 4. 启动服务

```bash
bash deploy.sh start
```

首次构建需要下载依赖，耗时约 5-10 分钟。构建完成后访问：`http://服务器IP`

## 常用命令

```bash
cd /opt/mall-manage/deploy

bash deploy.sh start     # 构建并启动
bash deploy.sh stop      # 停止
bash deploy.sh restart   # 重启（不重新构建）
bash deploy.sh rebuild   # 重新构建并启动（代码更新后使用）
bash deploy.sh logs      # 查看所有日志
bash deploy.sh logs backend  # 查看后端日志
bash deploy.sh status    # 查看状态和资源占用
```

## 更新部署

```bash
cd /opt/mall-manage

# 拉取最新代码
git pull

# 重新构建并启动
cd deploy
bash deploy.sh rebuild
```

## 目录说明

```
deploy/
├── docker-compose.yml    # 服务编排
├── .env.example          # 环境变量模板
├── .env                  # 实际环境变量（不提交 Git）
├── .dockerignore         # Docker 构建排除
├── deploy.sh             # 部署脚本
├── nginx/
│   ├── Dockerfile        # 前端构建 + Nginx 镜像
│   └── default.conf      # Nginx 配置
├── backend/
│   └── Dockerfile        # 后端构建 + JRE 运行镜像
└── logs/                 # 后端日志（自动生成）
```

## 资源占用

| 容器 | 内存限制 | 实际占用 |
|------|----------|----------|
| mall-nginx | 128MB | ~20MB |
| mall-backend | 1536MB | ~500-800MB |
| **合计** | - | **~600-900MB** |

## 注意事项

1. **防火墙**：确保服务器开放 80 端口（如使用云服务商，需在安全组中放行）
2. **数据库连通性**：确保服务器能访问外部数据库和 Redis 的端口
3. **日志**：后端日志存储在 `deploy/logs/` 目录，自动按日轮转
4. **文件上传**：上传文件存储在 Docker volume `upload-data` 中，容器重建不丢失
5. **HTTPS**：如需启用，修改 nginx 配置添加 SSL 证书，或在前面加一层云厂商负载均衡
