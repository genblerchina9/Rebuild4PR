# 演示环境部署方案

> 适用场景：客户演示 / 自行试用
> 服务器配置：Ubuntu 22.04 LTS 4C4G
> 部署架构：Nginx + Jar（不用 Docker）

---

## 架构一览

```
┌─────────────────────────────────────────────────────┐
│  云服务器 (Ubuntu 22.04)                            │
│                                                     │
│  Nginx (端口 80)                                    │
│   ├─ /          → 前端静态文件 (dist/)             │
│   └─ /api/*     → 反代到后端 (localhost:9092)     │
│                                                     │
│  Java 后端 (端口 9092)                              │
│   └─ 连接云数据库 MySQL (3306)                     │
└─────────────────────────────────────────────────────┘
```

---

## 一、服务器环境准备

### 1.1 SSH 登录服务器

```bash
ssh root@你的服务器公网IP
```

### 1.2 安装依赖

```bash
# 更新系统
sudo apt update && sudo apt upgrade -y

# 安装 Java 8 (项目要求 JDK8)
sudo apt install openjdk-8-jdk -y

# 安装 Maven
sudo apt install maven -y

# 安装 Nginx
sudo apt install nginx -y

# 验证安装
java -version
mvn -version
nginx -v
```

### 1.3 创建项目目录

```bash
mkdir -p /opt/mall-demo
```

---

## 二、数据库准备

> 数据库已在云服务器上，直接连接即可。

### 2.1 创建演示数据库（使用已有数据库，跳过此步）

```sql
-- 在云数据库执行，创建演示专用库
CREATE DATABASE mall_demo DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 创建演示用户
CREATE USER 'demo_user'@'%' IDENTIFIED BY '你的密码';
GRANT ALL PRIVILEGES ON mall_demo.* TO 'demo_user'@'%';
FLUSH PRIVILEGES;
```

### 2.2 确认数据库连接信息

准备好以下信息，后续配置后端需要用到：

| 配置项 | 示例值 |
|--------|--------|
| 数据库地址 | `localhost` 或 `127.0.0.1` |
| 数据库端口 | `3306` |
| 数据库名称 | `mall_demo` |
| 数据库用户名 | `demo_user` |
| 数据库密码 | `xxxxxx` |

---

## 三、后端配置

### 3.1 创建后端配置文件

```bash
# 在服务器上创建
nano /opt/mall-demo/backend/src/main/resources/application-demo.yml
```

内容如下（按实际情况修改数据库连接信息）：

```yaml
server:
  port: 9092

spring:
  datasource:
    url: jdbc:mysql://localhost:3306/你的数据库名?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
    username: 你的数据库用户名
    password: 你的数据库密码
    driver-class-name: com.mysql.cj.jdbc.Driver
  profiles:
    active: demo
```

### 3.2 编写 systemd 服务文件

```bash
sudo nano /etc/systemd/system/mall-demo.service
```

内容如下：

```ini
[Unit]
Description=Mall Demo Backend
After=network.target

[Service]
Type=simple
User=root
WorkingDirectory=/opt/mall-demo/backend
ExecStart=/usr/lib/jvm/java-8-openjdk-amd64/bin/java -Xms512m -Xmx1024m -jar /opt/mall-demo/backend/target/*.jar --spring.profiles.active=demo
Restart=always
RestartSec=10

[Install]
WantedBy=multi-user.target
```

```bash
# 重载 systemd 并启动后端
sudo systemctl daemon-reload
sudo systemctl start mall-demo
sudo systemctl enable mall-demo
```

### 3.3 验证后端启动

```bash
# 查看状态
sudo systemctl status mall-demo

# 测试接口（应返回 401，表示后端正常响应）
curl http://localhost:9092/api/auth/captcha
```

---

## 四、前端构建与上传

> 在**本地电脑**执行（非服务器）

### 4.1 本地构建前端

```bash
cd frontend
npm install
npx vite build --mode production
```

构建产物在 `frontend/dist/` 目录。

### 4.2 上传前端到服务器

```bash
# 在本机执行（非服务器）
scp -r frontend/dist user@服务器公网IP:/opt/mall-demo/
```

### 4.3 本地构建后端

```bash
cd backend

# 修改数据库连接配置（指向服务器）
# 编辑 src/main/resources/application-demo.yml

# 打包（跳过测试加快速度）
mvn clean package -DskipTests -q
```

### 4.4 上传后端 JAR 到服务器

```bash
scp backend/target/*.jar user@服务器公网IP:/opt/mall-demo/backend/target/
```

> ⚠️ 上传后端 JAR 前，确认 `application-demo.yml` 中的数据库连接信息已修改为服务器实际值。

---

## 五、Nginx 配置

### 5.1 编写 Nginx 配置

```bash
sudo nano /etc/nginx/sites-available/mall-demo
```

内容如下：

```nginx
server {
    listen 80;
    server_name _;

    # 前端静态文件
    root /opt/mall-demo/dist;
    index index.html;

    # 支持 Vue Router SPA 路由
    location / {
        try_files $uri $uri/ /index.html;
    }

    # API 反代到后端
    location /api/ {
        proxy_pass http://127.0.0.1:9092;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        client_max_body_size 50m;
    }

    # 静态资源缓存
    location ~* \.(js|css|png|jpg|jpeg|gif|ico|svg|woff|woff2)$ {
        expires 30d;
        add_header Cache-Control "public, immutable";
    }
}
```

### 5.2 启用配置

```bash
# 清理默认站点（避免冲突）
sudo rm /etc/nginx/sites-enabled/default

# 启用本项目站点
sudo ln -sf /etc/nginx/sites-available/mall-demo /etc/nginx/sites-enabled/

# 测试配置并重载
sudo nginx -t
sudo systemctl reload nginx
```

---

## 六、服务器端口开放

在云服务器控制台的安全组中，添加以下规则：

| 端口 | 协议 | 说明 |
|-------|------|------|
| 80 | TCP | HTTP 访问前端 |

> 如果云数据库和 Web 服务器在同一台服务器上，数据库端口（3306）只需对内开放，无需对外。

---

## 七、验证部署

在浏览器访问：

```
http://你的服务器公网IP
```

### 检查清单

| 检查项 | 命令/操作 | 预期结果 |
|--------|----------|---------|
| 前端可访问 | 浏览器打开 `http://IP` | 显示登录页 |
| 后端 API 正常 | `curl http://localhost:9092/api/auth/captcha` | 返回 401 |
| Nginx 反代正常 | 浏览器登录操作 | API 请求不报错 |

---

## 八、迭代更新流程

> 后续代码更新后，按以下步骤部署

### 8.1 前端更新

```bash
# 本地重新构建
cd frontend
npx vite build --mode production

# 上传到服务器
scp -r frontend/dist user@服务器公网IP:/opt/mall-demo/dist

# 重载 Nginx（加载新静态文件）
sudo systemctl reload nginx
```

### 8.2 后端更新

```bash
# 本地重新构建
cd backend
mvn clean package -DskipTests -q

# 上传到服务器（覆盖旧 JAR）
scp backend/target/*.jar user@服务器公网IP:/opt/mall-demo/backend/target/

# 重启后端服务
sudo systemctl restart mall-demo
```

> 两次 `scp` 可以并行执行，减少等待时间。

---

## 九、常用运维命令

```bash
# 查看后端状态
sudo systemctl status mall-demo

# 重启后端
sudo systemctl restart mall-demo

# 查看后端日志
sudo journalctl -u mall-demo -f

# 重载 Nginx
sudo systemctl reload nginx

# 查看 Nginx 错误日志
sudo tail -f /var/log/nginx/error.log
```

---

## 十、目录结构（服务器上）

```
/opt/mall-demo/
├── dist/                    # 前端静态文件（由本地上传）
│   ├── index.html
│   └── assets/
│
└── backend/
    └── target/
        └── *.jar           # 后端 JAR 包（由本地上传）
```

---

## 十一、注意事项

1. **不要上传源码到服务器**，服务器上只保留运行时产物
2. **修改数据库密码**时，同步更新 `application-demo.yml` 和数据库
3. **演示数据**如需初始化，在本地连接服务器数据库执行 SQL 脚本
4. 服务器磁盘空间紧张时，可定期清理 `git pull` 产生的临时文件

---

## 附录：快速检查清单

部署完成后，逐项确认：

- [ ] `sudo systemctl status mall-demo` 显示 `active (running)`
- [ ] `curl http://localhost:9092/api/auth/captcha` 返回 401
- [ ] `curl http://localhost` 返回 HTML 页面
- [ ] 浏览器访问 `http://公网IP` 正常显示
- [ ] 开放了 80 端口的安全组规则
- [ ] 数据库连接配置中的密码与创建用户时一致
