# 构建产物部署方案（B 方案）

> 本地构建，上传产物，服务器直接运行，无需在服务器上编译

---

## 第一阶段：本地构建

### 1.1 构建后端 JAR 包

```bash
# Windows PowerShell 或 Git Bash
cd D:\Rebuild4PR\backend

# 设置 Java 环境
export JAVA_HOME="/d/java/jdk1.8.0_251"
export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH"

# 打包（跳过测试）
mvn clean package -DskipTests

# 构建产物: backend/target/mall-manage-system-1.0.0.jar
```

### 1.2 构建前端静态文件

```bash
cd D:\Rebuild4PR\frontend

# 安装依赖（如果还没有）
npm install

# 生产构建
npm run build

# 构建产物: frontend/dist/
```

### 1.3 准备部署包

将以下文件整理到 `deploy/` 目录：

```
deploy/
├── mall-manage-system-1.0.0.jar    # 后端 JAR 包
├── frontend-dist/                   # 前端构建目录（复制 frontend/dist/ 内容）
│   ├── index.html
│   ├── assets/
│   └── ...
├── application-docker.yml           # Docker 配置
├── .env.example                     # 环境变量模板
├── docker-compose.artifact.yml      # Docker Compose 配置
├── deploy-artifact.sh               # 部署脚本
├── backend/Dockerfile.artifact      # 后端 Dockerfile
└── nginx/
    ├── Dockerfile.artifact          # 前端 Dockerfile
    └── default.conf                 # Nginx 配置
```

**操作命令**：

```bash
cd D:\Rebuild4PR

# 复制 JAR 包到 deploy 目录
cp backend/target/mall-manage-system-1.0.0.jar deploy/

# 复制前端构建产物
cp -r frontend/dist deploy/frontend-dist

# 复制 Docker 配置
cp backend/src/main/resources/application-docker.yml deploy/
```

### 1.4 打包上传

```bash
# 打包 deploy 目录
cd D:\Rebuild4PR

# PowerShell
Compress-Archive -Path deploy\* -DestinationPath deploy-artifact.zip -Force

# 或 Git Bash
cd deploy && tar -czvf ../deploy-artifact.tar.gz * && cd ..
```

---

## 第二阶段：上传到服务器

```bash
# 上传到服务器
scp deploy-artifact.zip root@<服务器IP>:/opt/

# 或使用 tar.gz
scp deploy-artifact.tar.gz root@<服务器IP>:/opt/
```

---

## 第三阶段：服务器部署

### 3.1 解压并进入目录

```bash
# SSH 登录服务器
ssh root@<服务器IP>

# 解压
cd /opt
unzip deploy-artifact.zip -d mall-manage-system
# 或: tar -xzvf deploy-artifact.tar.gz -C mall-manage-system

cd mall-manage-system
```

### 3.2 确认文件结构

```bash
ls -la

# 应该看到:
# mall-manage-system-1.0.0.jar
# frontend-dist/
# application-docker.yml
# docker-compose.artifact.yml
# deploy-artifact.sh
# .env.example
# backend/Dockerfile.artifact
# nginx/Dockerfile.artifact
# nginx/default.conf
```

### 3.3 配置环境变量

```bash
cp .env.example .env
vim .env
```

确认以下配置（已预填）：

```bash
NGINX_PORT=80

DB_HOST=124.222.222.13
DB_PORT=6603
DB_NAME=mall_manage_system
DB_USERNAME=SYSTEM
DB_PASSWORD=alayadata123

REDIS_HOST=124.222.222.13
REDIS_PORT=6379
REDIS_PASSWORD=Alayadata
REDIS_DATABASE=0

JWT_SECRET=mallManageSystemSecretKeyForJWT2025ThisIsASecureKeyLongEnoughForHMACSHA256AndHMACSHA512Algorithm
UPLOAD_PATH=/app/upload/
```

### 3.4 执行部署

```bash
# 添加执行权限
chmod +x deploy-artifact.sh

# 部署
bash deploy-artifact.sh start
```

---

## 第四阶段：验证

```bash
# 查看容器状态
docker ps

# 健康检查
curl http://localhost/api/actuator/health

# 查看日志
bash deploy-artifact.sh logs
```

浏览器访问：`http://<服务器IP>`

---

## 常用命令

```bash
bash deploy-artifact.sh status   # 查看状态
bash deploy-artifact.sh logs     # 查看日志
bash deploy-artifact.sh logs backend  # 仅后端日志
bash deploy-artifact.sh restart  # 重启服务
bash deploy-artifact.sh stop     # 停止服务
```

---

## 文件清单

| 文件 | 来源 | 说明 |
|------|------|------|
| `mall-manage-system-1.0.0.jar` | `backend/target/` | 后端 JAR 包 |
| `frontend-dist/` | `frontend/dist/` | 前端构建产物 |
| `application-docker.yml` | `backend/src/main/resources/` | Docker 环境配置 |
| `.env.example` | 已存在 | 环境变量模板 |
| `docker-compose.artifact.yml` | 已创建 | Docker Compose 配置 |
| `deploy-artifact.sh` | 已创建 | 部署脚本 |
| `backend/Dockerfile.artifact` | 已创建 | 后端 Dockerfile |
| `nginx/Dockerfile.artifact` | 已创建 | 前端 Dockerfile |
| `nginx/default.conf` | 已存在 | Nginx 配置 |
