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
│   └─ 连接云数据库 MySQL (124.222.222.13:6603)      │
└─────────────────────────────────────────────────────┘
```

---

## 一、服务器环境准备

> ⚠️ 以下步骤在**服务器**上执行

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

# 安装 Nginx
sudo apt install nginx -y

# 验证安装
java -version
nginx -v
```

### 1.3 创建必要目录

```bash
mkdir -p /opt/mall-demo/backend/target
mkdir -p /var/log/mall-demo
mkdir -p /opt/mall-demo/uploads
mkdir -p /opt/mall-demo/dist
```

---

## 二、数据库准备

> 数据库已在云服务器上（124.222.222.13:6603），**无需在服务器上操作**，直接使用现有配置即可。

当前使用 `mall_manage_system_test` 数据库，如需独立演示库请联系管理员创建。

---

## 三、后端 systemd 服务配置

> ⚠️ 以下步骤在**服务器**上执行

### 3.1 编写服务文件

```bash
sudo nano /etc/systemd/system/mall-demo.service
```

内容如下（不含 `[ini]` 标记）：

```
[Unit]
Description=Mall Demo Backend
After=network.target

[Service]
Type=simple
User=root
WorkingDirectory=/opt/mall-demo/backend
ExecStart=/usr/lib/jvm/java-8-openjdk-amd64/bin/java -Xms512m -Xmx1024m -jar /opt/mall-demo/backend/target/mall-manage-system.jar
Restart=always
RestartSec=10

[Install]
WantedBy=multi-user.target
```

按 `Ctrl+X` 退出，按 `Y` 保存，按回车确认。

### 3.2 启用并启动后端服务

```bash
# 重载 systemd 配置
sudo systemctl daemon-reload

# 启动后端（此时 JAR 还未上传，会启动失败，属于正常现象）
sudo systemctl start mall-demo

# 设置开机自启
sudo systemctl enable mall-demo
```

---

## 四、本地构建与上传

> ⚠️ 以下步骤在**本地电脑**执行（在 `D:\Rebuild4PR` 项目根目录下）

### 4.1 本地构建前端

```bash
cd frontend
npm install
npx vite build --mode production
```

### 4.2 上传前端到服务器

```bash
scp -r D:\Rebuild4PR\frontend/* root@124.222.222.13:/opt/mall-demo/dist/
```

### 4.3 本地构建后端

```bash
cd backend
mvn clean package -DskipTests -q
```

### 4.4 上传后端 JAR 到服务器

```bash
scp backend/target/mall-manage-system.jar root@你的服务器公网IP:/opt/mall-demo/backend/target/
```

> ⚠️ 如果上传后 JAR 名不是 `mall-manage-system.jar`，需同步修改服务器上 systemd 服务文件中的文件名。

---

## 五、服务器启动后端

> ⚠️ 以下步骤在**服务器**上执行

### 5.1 启动并验证后端

```bash
# 重启后端服务
sudo systemctl restart mall-demo

# 查看状态（按 q 退出）
sudo systemctl status mall-demo

# 测试接口（应返回 401，表示后端正常响应）
curl http://localhost:9092/api/auth/captcha
```

---

## 六、Nginx 配置

> ⚠️ 以下步骤在**服务器**上执行

### 6.1 编写 Nginx 配置

```bash
sudo nano /etc/nginx/sites-available/mall-demo
```

内容如下：

```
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

按 `Ctrl+X` 退出，按 `Y` 保存，按回车确认。

### 6.2 启用配置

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

## 七、服务器端口开放

在云服务器控制台的安全组中，添加以下规则：

| 端口 | 协议 | 说明 |
|-------|------|------|
| 80 | TCP | HTTP 访问前端 |

> 数据库端口（6603）只需对内开放，无需对外。

---

## 八、验证部署

> ⚠️ 以下步骤在**服务器**上执行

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

## 九、迭代更新流程

> ⚠️ 前端更新在**本地电脑**执行，后端更新也在**本地电脑**执行；服务重启在**服务器**执行

### 9.1 前端更新

**本地电脑执行：**

```bash
cd frontend
npx vite build --mode production
scp -r frontend/dist/* root@你的服务器公网IP:/opt/mall-demo/dist/
```

**服务器执行：**

```bash
sudo systemctl reload nginx
```

### 9.2 后端更新

**本地电脑执行：**

```bash
cd backend
mvn clean package -DskipTests -q
scp backend/target/mall-manage-system.jar root@你的服务器公网IP:/opt/mall-demo/backend/target/
scp .env root@服务器IP:/opt/mall-demo/
```

**服务器执行：**

```bash
sudo systemctl restart mall-demo
```

  # 改内网 IP
  sed -i 's/DB_HOST=124.222.222.13/DB_HOST=10.0.12.12/' /opt/mall-demo/backend/.env
  sed -i 's/REDIS_HOST=124.222.222.13/REDIS_HOST=10.0.12.12/' /opt/mall-demo/backend/.env
  


 # 停止后端服务
  sudo systemctl stop mall-demo

  # 移动后端 JAR
  sudo mv /home/ubuntu/mall-demo/mall-manage-system-1.0.0.jar /opt/mall-demo/backend/target/
  sudo mv /home/ubuntu/mall-demo/.env /opt/mall-demo

  # 移动前端（先清旧文件再移入）
  sudo rm -rf /opt/mall-demo/dist/*
  sudo cp -r /home/ubuntu/mall-demo/dist/* /opt/mall-demo/dist/

  # 启动后端服务
  sudo systemctl start mall-demo

  # 检查状态
  sudo systemctl status mall-demo
  
  
  
  
## 十、常用运维命令

> ⚠️ 以下步骤在**服务器**上执行

```bash
# 查看后端状态（按 q 退出）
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

## 十一、目录结构（服务器上）

```
/opt/mall-demo/
├── dist/                      # 前端静态文件
│   ├── index.html
│   └── assets/
│
├── backend/
│   └── target/
│       └── mall-manage-system.jar   # 后端 JAR 包
│
├── uploads/                   # 上传文件目录（运行时自动创建）
│
└── /var/log/mall-demo/       # 日志目录
```

---

## 十二、注意事项

1. **不要上传源码到服务器**，服务器上只保留运行时产物
2. JAR 内置配置指向云数据库（124.222.222.13:6603），无需修改
3. 如需调整配置（如数据库名），需在本地修改后重新打包上传
4. 服务器磁盘空间紧张时，可定期清理日志 `sudo truncate -s 0 /var/log/mall-demo/*.log`

---

## 附录：快速检查清单

部署完成后，逐项确认：

- [ ] `sudo systemctl status mall-demo` 显示 `active (running)`（按 q 退出）
- [ ] `curl http://localhost:9092/api/auth/captcha` 返回 401
- [ ] `curl http://localhost` 返回 HTML 页面
- [ ] 浏览器访问 `http://公网IP` 正常显示
- [ ] 开放了 80 端口的安全组规则
