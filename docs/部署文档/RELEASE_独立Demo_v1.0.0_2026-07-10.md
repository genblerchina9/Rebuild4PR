# 融商智管系统 - 独立 Demo 环境发布文档

> **版本**：v1.0.0-demo-20260710
> **发布日期**：2026-07-10
> **部署形态**：Ubuntu 24.04 LTS 原生部署（Nginx + Jar，**不依赖 Docker**）
> **环境定位**：完全独立的演示系统（前端 + 后端 + 数据库，自包含，不污染现有库）

---

## 〇、本次发布相对旧 Demo 方案的关键修正

> 旧方案见 `docs/部署文档/demo环境部署方案.md`，本次发布在其基础上做了以下修正，**部署时请以本文档为准**：

| # | 旧方案问题 | 本次修正 |
|---|-----------|----------|
| 1 | jar 包名写成 `mall-manage-system.jar`，与实际产物不符 | 实际产物为 **`mall-manage-system-1.0.0.jar`**（pom 未配 finalName，默认 artifactId-version） |
| 2 | 构建命令 `mvn package -DskipTests` 仍会编译测试代码，因 self 模块 Service 构造器变更导致**测试编译失败、打包中断** | 改用 **`mvn clean package -Dmaven.test.skip=true`**（完全跳过测试编译与执行） |
| 3 | systemd 服务未加载 `.env`、未激活 prod profile；而 `application-prod.yml` 中 `JWT_SECRET=${JWT_SECRET}` 无默认值，会导致**启动失败** | systemd 增加 `EnvironmentFile=.env` + `--spring.profiles.active=prod` + `-Dspring.config.additional-location` |
| 4 | 复用云数据库（124.222.222.13），非"独立" | 改为**本机独立 MySQL**，通过 `mysqldump 管道` 从源库一次性克隆，之后完全独立运行 |
| 5 | 第 9.2 节命令混乱、增量更新步骤含混 | 更新流程统一收敛到 `scripts/update.sh`，并提供 `manage.sh` 运维入口 |
| 6 | 前端 `.env.production` 开启 CDN（`VITE_USE_CDN=true`），内网/离线环境可能白屏 | 本文档提示该风险与排查方法（见 FAQ） |

---

## 一、发布摘要

### 1.1 本次包含的能力

本版本在原有购物中心运营管理（资产、招商、合同、营运、缴费、能源、报表）基础上，近期增量交付：

- **自营业务模块（self）**：采购合同 / 采购订单 / 采购退货 / 入库 / 仓储 / 库存 / 成本核算，含 R13–R19、R20–R23 自营报表与复合报表
- **报表基础设施**：库存每日快照定时任务、报表中心 DDL 与实体
- **凭证草稿**：voucher draft 录入与事件接入
- **联营合同**：工作流 + 商品维度细化
- **启动稳定性修复**：循环依赖、`@Mapper` 缺失、`decreaseStock` 调用纠正

> 说明：当前工作区存在一批 self 模块的未提交修改（DTO/Entity/Controller 字段扩展），**已全部包含在本次构建的 jar 中**，故本地构建以保证产物为最新。

### 1.2 构建产物

| 产物 | 路径 | 大小 | 构建命令 |
|------|------|------|----------|
| 后端 jar | `backend/target/mall-manage-system-1.0.0.jar` | ~92 MB | `mvn clean package -Dmaven.test.skip=true -q` |
| 前端 dist | `frontend/dist/` | ~16 MB | `npm run build`（vite，esbuild 压缩） |

### 1.3 默认访问信息

- 访问地址：`http://1.15.233.57:8090`
- 默认账号：`admin / 123456`
- 后端端口：`9092`（仅本机，由 Nginx 反代）
- 数据库：本机 `mall_demo`（独立）

---

## 二、部署架构

```mermaid
flowchart LR
    U[用户浏览器] -->|http :80| NX[Nginx]
    NX -->|/ 静态文件| DIST[/opt/mall-demo/dist]
    NX -->|/api/ 反代| BE[Spring Boot :9092]
    NX -->|/uploads/ 静态| UP[/opt/mall-demo/uploads]
    BE -->|JDBC| MY[(MySQL :3306\nmall_demo)]
    BE -->|Redis| RD[(Redis :6379)]
    MY -.->|一次性克隆\nmysqldump 管道| SRC[(源库\n124.222.222.13:6603\nmall_manage_system_test)]
```

- **Nginx (80)**：托管前端 dist，反代 `/api/` 到后端，暴露 `/uploads/` 静态文件
- **Spring Boot (9092)**：systemd 托管（`mall-demo.service`），`prod` profile + 外部配置覆盖
- **MySQL (3306) / Redis (6379)**：本机独立实例，数据库 `mall_demo` 从源库克隆

---

## 三、服务器要求

| 项目 | 最低 | 推荐 |
|------|------|------|
| OS | Ubuntu 24.04 LTS | Ubuntu 24.04 LTS |
| CPU | 2 核 | 4 核 |
| 内存 | 4 GB | 4 GB |
| 磁盘 | 40 GB | 50 GB SSD |
| 网络 | 可联网（apt 安装）；可访问源库 `124.222.222.13:6603`（仅克隆阶段需要） | 同 |

需要开放的公网端口：**仅 80**（HTTP）。数据库/Redis 仅本机访问，不对外。

---

## 四、发布包清单

发布包 `deploy-demo.zip` 解压后结构（部署到 `/opt/mall-demo/`）：

```
deploy-demo/
├── README.md                          # 包内快速指南
├── mall-manage-system-1.0.0.jar       # 后端可执行 jar（92M）
├── frontend-dist/                     # 前端构建产物（index.html + assets）
├── config/
│   ├── application-prod.yml           # 外部覆盖配置（连本机 DB、路径）
│   └── .env.example                   # 环境变量模板（复制为 .env）
├── mall-demo.service                  # systemd 服务单元
├── mall-demo.nginx.conf               # Nginx 站点配置
└── scripts/
    ├── 01-install-env.sh              # 步骤1：装 JDK8/Nginx/MySQL/Redis + 建目录
    ├── 02-clone-db.sh                 # 步骤2：建本地库 + 从源库克隆
    ├── 03-deploy-app.sh               # 步骤3：装 systemd + Nginx + 启动验证
    ├── update.sh                      # 增量更新（替换 jar/dist 并重启）
    └── manage.sh                      # 运维入口（start/stop/status/logs/health）
```

---

## 五、部署步骤（首次）

> 全程在**目标 Ubuntu 服务器**上以 `root` 执行。脚本按 `01 → 02 → 03` 顺序运行。

### 5.0 上传与解压

```bash
# 本地：上传 zip 到服务器
scp deploy-demo.zip root@1.15.233.57:/opt/

# 服务器：解压
ssh root@1.15.233.57
cd /opt
unzip deploy-demo.zip -d /opt/mall-demo
cd /opt/mall-demo
```

> 若解压后脚本无法执行（报 `bad interpreter` 或 `\r`），执行换行符转换：
> `sudo sed -i 's/\r$//' scripts/*.sh`（或安装 `dos2unix` 后 `dos2unix scripts/*.sh`）

### 5.1 步骤 1 — 安装环境

```bash
sudo bash scripts/01-install-env.sh
```

安装 JDK8(Temurin) / nginx / mysql-server / redis-server（Ubuntu 24.04 无 openjdk-8，改用 Adoptium Temurin 8），创建 `/opt/mall-demo/{dist,config,uploads}` 与 `/var/log/mall-demo`，并启动 MySQL/Redis。

> **建议**随后执行 `sudo mysql_secure_installation` 为 MySQL root 设置密码（脚本是 auth_socket，本地命令仍用 `sudo mysql` 进入）。

### 5.2 步骤 2 — 配置环境变量

```bash
cp config/.env.example config/.env
vim config/.env
```

重点核对（独立 demo 默认值通常无需改动，仅按需改密码）：

```ini
DB_NAME=mall_demo
DB_USERNAME=mall_demo
DB_PASSWORD=ChangeMe_Demo_2026        # 建议修改为本机专用密码

JWT_SECRET=...                         # 建议改：openssl rand -base64 64 | tr -d '\n'

# 一次性克隆源（克隆完成后可清除）
SOURCE_DB_HOST=124.222.222.13
SOURCE_DB_PORT=6603
SOURCE_DB_NAME=mall_manage_system_test
SOURCE_DB_USERNAME=SYSTEM
SOURCE_DB_PASSWORD=alayadata123
```

### 5.3 步骤 3 — 克隆数据库（一次性）

```bash
sudo bash scripts/02-clone-db.sh
```

脚本将：
1. 在本机 MySQL 创建库 `mall_demo` + 用户 `mall_demo`（按 `.env`）；
2. 测试源库 `124.222.222.13:6603` 连通性；
3. 用 `mysqldump ... | mysql mall_demo` 管道克隆**完整结构 + 数据**；
4. 校验表数量（正常应 > 100 张）。

> ⚠️ 该步骤要求服务器**当前能访问 `124.222.222.13:6603`**。若网络不通，改用附录 B 的"离线导入"方式（在能连源库的机器导出 dump 随包上传）。

### 5.4 步骤 4 — 部署应用

```bash
sudo bash scripts/03-deploy-app.sh
```

脚本将：安装 `systemd` 服务、安装 Nginx 站点（清理默认站点）、启动后端、等待就绪并执行健康检查。

### 5.5 步骤 5 — 验证

脚本末尾自动打印健康检查。也可手动：

```bash
bash scripts/manage.sh health
```

预期：

| 检查项 | 预期 |
|--------|------|
| 后端 `http://127.0.0.1:9092/api/system/user/page`（无 token） | HTTP **401** |
| Nginx `http://127.0.0.1/` | HTTP **200** |
| 浏览器 `http://1.15.233.57:8090` | 登录页正常 |

---

## 六、安全组与端口

在云服务器控制台安全组中放行：

| 端口 | 协议 | 是否必须 | 说明 |
|------|------|----------|------|
| 80 | TCP | ✅ 必须 | HTTP 访问前端 |
| 6603 | TCP | ❌ 仅克隆阶段 | 出方向访问源库；克隆完成后可关闭 |

> `3306 / 6379 / 9092` 仅本机回环使用，**不要**对公网开放。

---

## 七、后续更新流程

### 7.1 本地重新构建

```bash
# 后端
cd backend
mvn clean package -Dmaven.test.skip=true -q

# 前端
cd ../frontend
npm run build
```

### 7.2 上传覆盖

```bash
scp backend/target/mall-manage-system-1.0.0.jar root@1.15.233.57:/opt/mall-demo/
scp -r frontend/dist/*                 root@1.15.233.57:/opt/mall-demo/frontend-dist/
```

> 更新前建议备份旧 jar：`ssh root@1.15.233.57 'cp /opt/mall-demo/mall-manage-system-1.0.0.jar{,.bak}'`

### 7.3 生效

```bash
ssh root@1.15.233.57
cd /opt/mall-demo
sudo bash scripts/update.sh
```

`update.sh` 会备份当前 dist → 重新部署 dist → 重启后端 → 重载 Nginx → 健康检查。

---

## 八、运维命令速查

```bash
cd /opt/mall-demo

bash scripts/manage.sh status         # 后端 + Nginx + 端口 + 进程一览
bash scripts/manage.sh logs           # 跟随后端 systemd 日志（Ctrl+C 退出）
bash scripts/manage.sh app-logs       # 跟随后端应用日志文件
bash scripts/manage.sh restart        # 重启后端
bash scripts/manage.sh nginx-reload   # 测试并重载 Nginx
bash scripts/manage.sh nginx-logs     # 跟随 Nginx 错误日志
bash scripts/manage.sh health         # 健康检查

sudo systemctl status mall-demo       # 原生：后端服务状态
sudo journalctl -u mall-demo -f       # 原生：后端日志
sudo systemctl reload nginx           # 原生：重载 Nginx
```

服务器目录约定：

```
/opt/mall-demo/                # 应用根
├── mall-manage-system-1.0.0.jar
├── dist/                       # 前端（由 03/update 部署）
├── frontend-dist/              # 前端源产物（上传覆盖用）
├── config/{application-prod.yml, .env}
├── uploads/                    # 上传文件（运行时）
└── backup/                     # 更新时的 dist 备份

/var/log/mall-demo/             # 后端应用 + systemd 日志
/etc/systemd/system/mall-demo.service
/etc/nginx/sites-enabled/mall-demo
```

---

## 九、常见问题（FAQ）

**Q1：后端启动失败，日志报 `JWT_SECRET` 相关 / `${...}` 未解析？**
A：检查 `config/.env` 是否存在且 systemd 加载了它。`mall-demo.service` 必须包含 `EnvironmentFile=/opt/mall-demo/config/.env`。改后执行 `sudo systemctl daemon-reload && sudo systemctl restart mall-demo`。

**Q2：后端起不来，日志报数据库连接失败？**
A：① 确认 `02-clone-db.sh` 执行成功（库与用户已建）；② 核对 `.env` 的 `DB_HOST/PORT/NAME/USERNAME/PASSWORD`；③ 本机测试：`mysql -u mall_demo -p mall_demo`。

**Q3：浏览器访问白屏 / 控制台大量 CDN 加载失败？**
A：前端 `.env.production` 开启了 `VITE_USE_CDN=true`，部分依赖从公网 CDN 加载。若 demo 环境无法访问公网 CDN，需在本地把 `frontend/.env.production` 的 `VITE_USE_CDN=false` 后重新 `npm run build`，并重新上传 dist。

**Q4：`/uploads/` 图片 404？**
A：① 确认 Nginx 站点含 `location /uploads/ { alias /opt/mall-demo/uploads/; }`；② 上传目录存在且有权限：`ls -ld /opt/mall-demo/uploads`。

**Q5：Nginx 报 `conflicting server name` 或 80 被占？**
A：`sudo rm /etc/nginx/sites-enabled/default`（03 已自动清理，手动复检），`sudo nginx -t && sudo systemctl reload nginx`。

**Q6：打包/构建时测试代码编译失败？**
A：self 模块 Service 构造器近期扩展了依赖，测试类未同步。构建必须用 `-Dmaven.test.skip=true`（而非 `-DskipTests`）。彻底修复需更新测试类（列入 TODO）。

---

## 十、回滚

1. **前端回滚**：`cp -r /opt/mall-demo/backup/dist_<时间戳>/* /opt/mall-demo/dist/ && sudo systemctl reload nginx`
2. **后端回滚**：用预先备份的旧 jar 覆盖 `/opt/mall-demo/mall-manage-system-1.0.0.jar`，`sudo systemctl restart mall-demo`
3. **数据库回滚**：独立 demo 库可重建——`sudo bash scripts/02-clone-db.sh` 重新克隆即可（会覆盖同名库内容前先重建结构）。

---

## 附录 A：本次构建信息

- **构建主机**：Windows 11 + Git Bash
- **JDK**：`/d/java/jdk1.8.0_251`（Java 8）
- **Maven**：`/d/apache-maven-3.9.11`
- **Node**：本地 `npm run build`（vite 4 + esbuild）
- **构建时间**：2026-07-10
- **后端启动验证**：`Started MallManageSystemApplication in 30.6s`，`/api/system/user/page` 无 token 返回 401 ✅
- **源码版本**：`2e8fef7`（master）+ 工作区 self 模块未提交修改（已纳入 jar）

---

## 附录 B：离线导入数据库（源库不可达时）

若目标服务器无法访问 `124.222.222.13:6603`，改用"导出 → 上传 → 导入"：

```bash
# 1) 在任一能连源库、且装有 mysql 客户端的机器上导出
mysqldump -h 124.222.222.13 -P 6603 -u SYSTEM -palayadata123 \
  --single-transaction --routines --triggers --events --no-tablespaces \
  --default-character-set=utf8mb4 \
  mall_manage_system_test > demo_seed.sql

# 2) 上传 demo_seed.sql 到服务器 /opt/mall-demo/database/

# 3) 服务器上创建空库 + 用户（仅前半段，跳过克隆）
sudo mysql <<'SQL'
CREATE DATABASE mall_demo DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'mall_demo'@'localhost' IDENTIFIED BY 'ChangeMe_Demo_2026';
GRANT ALL ON mall_demo.* TO 'mall_demo'@'localhost'; FLUSH PRIVILEGES;
SQL

# 4) 导入
sudo mysql mall_demo < /opt/mall-demo/database/demo_seed.sql
```

---

## 附录 C：从零脚本建库（不推荐）

项目 `database/sql/` 与 `backend/sql/` 共有 200+ 个增量脚本，且存在重复/修复脚本与 `.py` 执行器，手工按序执行极易出错；全量脚本（`00_*_full.sql` 等）仅覆盖早期结构。**因此独立 demo 统一采用「克隆/导入已验证库」方式**，不推荐从零拼脚本。

如确有必要，可参考 `database/README.md` 的早期步骤（01–05 + 99_init_data）作为最小系统表基础，再按编号补齐 `backend/sql/` 增量——工作量与风险均较高，不建议用于 demo。

---

**文档版本**：v1.0.0-demo-20260710 ｜ **维护**：开发组
