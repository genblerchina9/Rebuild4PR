# 融商智管系统 - 独立 Demo 发布包

> 版本 **v1.0.0-demo-20260710** ｜ Ubuntu 24.04 原生部署（Nginx + Jar，不用 Docker）
> 完整说明见同目录 `RELEASE_独立Demo_v1.0.0_2026-07-10.md`

## 这是什么

一个**自包含的演示环境**：前端 + 后端 + 本机独立数据库。解压到 `/opt/mall-demo/`，按 3 个脚本顺序执行即可跑起来，访问 `http://1.15.233.57:8090`，用 `admin / 123456` 登录。

## 环境要求

Ubuntu 24.04 LTS，2C4G 起，能联网（apt 安装），克隆数据库阶段能访问 `124.222.222.13:6603`。

## 快速部署（5 步，全程 root）

```bash
# 0. 上传解压（在服务器上）
cd /opt && unzip deploy-demo.zip -d /opt/mall-demo && cd /opt/mall-demo
# 若脚本报 \r 错误：sudo sed -i 's/\r$//' scripts/*.sh

# 1. 装环境：JDK8 + Nginx + MySQL8 + Redis
sudo bash scripts/01-install-env.sh

# 2. 配置环境变量（核对密码即可）
cp config/.env.example config/.env && vim config/.env

# 3. 克隆数据库（从源库一次性导入本机 mall_demo）
sudo bash scripts/02-clone-db.sh

# 4. 部署应用（systemd + Nginx，自动启动并健康检查）
sudo bash scripts/03-deploy-app.sh

# 5. 验证
bash scripts/manage.sh health
# 浏览器访问 http://1.15.233.57:8090  → admin / 123456
```

> 云安全组放行 **80** 端口；`3306/6379/9092` 不要对公网开放。

## 文件说明

| 文件 | 作用 |
|------|------|
| `mall-manage-system-1.0.0.jar` | 后端可运行 jar |
| `frontend-dist/` | 前端构建产物（部署时拷到 `dist/`） |
| `config/application-prod.yml` | 外部覆盖配置（连本机 DB、日志/上传路径） |
| `config/.env.example` | 环境变量模板，复制为 `.env` |
| `mall-demo.service` | systemd 服务单元 |
| `mall-demo.nginx.conf` | Nginx 站点配置 |
| `scripts/01-install-env.sh` | 装 JDK/Nginx/MySQL/Redis + 建目录 |
| `scripts/02-clone-db.sh` | 建本地库 + 从源库克隆 |
| `scripts/03-deploy-app.sh` | 装 systemd + Nginx + 启动验证 |
| `scripts/update.sh` | 增量更新（覆盖 jar/dist 后执行） |
| `scripts/manage.sh` | 运维：status/logs/restart/health ... |

## 后续更新

本地 `mvn clean package -Dmaven.test.skip=true` + `npm run build`，把新 jar 与 `frontend/dist/*` 上传覆盖到 `/opt/mall-demo/`，然后 `sudo bash scripts/update.sh`。详见完整文档第七节。

## 常见问题

- **后端启动失败**：检查 `config/.env` 是否存在、`mall-demo.service` 是否含 `EnvironmentFile`，改后 `daemon-reload && restart`。
- **浏览器白屏**：前端默认走 CDN（`VITE_USE_CDN=true`），离线环境需本地改 `.env.production` 关闭后重新构建。
- **打包测试编译失败**：后端必须用 `-Dmaven.test.skip=true`（非 `-DskipTests`）。
- 更多见完整文档第九节 FAQ。
