# 数据库安装指南

## 环境要求
- MySQL 8.0+
- 用户名：root
- 密码：123456（可在application.yml中修改）

## 安装步骤

### 1. 创建数据库
```sql
-- 连接MySQL
mysql -u root -p

-- 创建数据库
CREATE DATABASE IF NOT EXISTS `mall_manage_system`
DEFAULT CHARACTER SET utf8mb4
DEFAULT COLLATE utf8mb4_unicode_ci;
```

### 2. 执行初始化脚本
```bash
# 进入项目目录
cd D:\Rebuild4PR

# 执行完整初始化脚本
mysql -u root -p123456 mall_manage_system < database/sql/init_database.sql
```

### 3. 验证安装
```sql
-- 连接数据库验证
mysql -u root -p123456 mall_manage_system

-- 检查表是否创建成功
SHOW TABLES;

-- 验证管理员用户
SELECT id, username, realname, status FROM sys_user WHERE username = 'admin';
```

## 默认账户信息
- **用户名**: admin
- **密码**: 123456
- **角色**: 超级管理员

## 注意事项
1. 确保MySQL服务已启动
2. 确保端口号3306可访问
3. 如果密码不是123456，请同步修改`backend/src/main/resources/application.yml`中的数据库配置

## 故障排除
如果遇到连接问题，请检查：
1. MySQL服务是否运行
2. 用户名密码是否正确
3. 防火墙是否阻止3306端口
4. MySQL是否允许远程连接