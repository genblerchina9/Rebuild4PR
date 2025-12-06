# Windows系统安装MySQL 8.0详细指南

## 准备工作

### 1. 下载MySQL 8.0安装包

访问MySQL官方下载页面：
- 官方安装程序下载地址：https://dev.mysql.com/downloads/windows/installer/8.0.html
- 社区版归档下载地址：https://downloads.mysql.com/archives/community/

推荐下载类型：
- **MSI安装包**（mysql-installer-community-8.0.x.xx.msi）- 适合大多数用户，提供图形化安装界面
- **ZIP压缩包** - 适合高级用户，需要手动配置

## 安装步骤（MSI安装包方式）

### 1. 运行安装程序

双击下载的.msi文件启动安装向导。

### 2. 选择安装类型

- **Developer Default**：包含开发所需的全部组件
- **Server Only**：仅安装服务器（推荐选项）
- **Client Only**：仅安装客户端
- **Full**：安装全部选项
- **Custom**：自定义安装

选择后点击"Next"。

### 3. 检查和安装依赖

点击"Execute"安装所需的依赖，完成后点击"Next"。

### 4. 安装MySQL产品

点击"Execute"开始安装，完成后点击"Next"。

## 配置MySQL

### 1. 配置服务器类型和网络

- 配置类型：保持默认的"Development Computer"
- 端口：默认3306（可根据需要修改）
- 点击"Next"

### 2. 配置认证方式

- 推荐选择"Use Strong Password Encryption for Authentication"（MySQL 8.0默认的强密码加密）
- 如需要兼容旧版本客户端，可选择"Use Legacy Authentication Method"
- 点击"Next"

### 3. 设置root密码

- 为root用户设置强密码（请牢记）
- 可选：点击"Add User"创建额外的用户账号
- 点击"Next"

### 4. 配置Windows服务

- 服务名称：默认MySQL80
- 勾选"Start the MySQL Server at System Startup"（开机启动）
- 选择"Standard System Account"
- 点击"Next"

### 5. 应用配置

点击"Execute"应用所有配置，配置完成后点击"Finish"。

## 安装步骤（ZIP压缩包方式）

### 1. 解压压缩包

将下载的ZIP文件解压到您选择的目录，例如：`D:\MySQL\MySQL Server 8.0`

### 2. 创建配置文件

在MySQL根目录下创建`my.ini`文件，添加以下配置：

```ini
[mysqld]
# 设置3306端口
port=3306
# 设置mysql的安装目录
basedir=D:\MySQL\MySQL Server 8.0
# 设置mysql数据库的数据的存放目录
datadir=D:\MySQL\MySQL Server 8.0\Data
# 允许最大连接数
max_connections=200
# 服务端使用的字符集默认为UTF8
character-set-server=utf8
# 创建新表时将使用的默认存储引擎
default-storage-engine=INNODB
# 默认使用"mysql_native_password"插件认证
default_authentication_plugin=mysql_native_password
[mysql]
# 设置mysql客户端默认字符集
default-character-set=utf8
[client]
# 设置mysql客户端连接服务端时默认使用的端口
port=3306
default-character-set=utf8
```

### 3. 配置环境变量

- 右键点击"此电脑" → "属性" → "高级系统设置" → "环境变量"
- 在系统变量中找到"Path"，点击"编辑"
- 添加MySQL的bin目录路径，例如：`D:\MySQL\MySQL Server 8.0\bin`

### 4. 初始化数据库

以管理员身份运行命令提示符(CMD)，执行以下命令：

```cmd
# 初始化数据库（会生成随机密码）
mysqld --initialize --console
```

注意记录初始化时生成的临时密码（在"root@localhost: "后面）。

### 5. 安装MySQL服务

```cmd
mysqld --install
```

### 6. 启动MySQL服务

```cmd
net start mysql
```

### 7. 登录MySQL并修改密码

```cmd
# 登录MySQL
mysql -u root -p
# 输入临时密码
# 修改密码
ALTER USER 'root'@'localhost' IDENTIFIED BY '新密码';
# 刷新权限
FLUSH PRIVILEGES;
```

## 验证安装

### 1. 检查MySQL服务状态

- 右键点击"此电脑" → "管理" → "服务和应用程序" → "服务"
- 查找"MySQL80"服务，确认其状态为"正在运行"

### 2. 命令行验证

打开命令提示符(CMD)，执行以下命令：

```cmd
mysql -u root -p
# 输入设置的密码
# 查看版本信息
SELECT VERSION();
# 查看数据库列表
SHOW DATABASES;
```

## 常见问题及解决方法

### 1. 服务启动失败

- 检查配置文件是否正确
- 确保端口3306未被占用
- 检查防火墙设置

### 2. 密码错误

- 检查是否输入正确的密码（注意区分大小写）
- 如果忘记密码，可以重置密码（需要停止服务并以特定方式重启）

### 3. 重新安装问题

如果之前安装过MySQL，重新安装可能遇到问题：

1. 停止MySQL服务：`net stop mysql`
2. 删除MySQL服务：`sc delete mysql`
3. 清理旧的MySQL安装目录和数据目录
4. 重新开始安装过程

## 后续操作：设置项目数据库

安装完成MySQL后，您需要为购物中心运营管理系统创建数据库并导入SQL脚本。项目的SQL脚本存放在`d:\Rebuild4PR\database\sql\`目录下。

### 1. 创建数据库

使用MySQL命令行工具或MySQL Workbench执行以下操作：

```cmd
mysql -u root -p
# 输入您设置的MySQL root密码

# 创建项目数据库
CREATE DATABASE IF NOT EXISTS mall_manage_system
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;

USE mall_manage_system;
```

或者直接导入数据库创建脚本：

```cmd
mysql -u root -p < d:\Rebuild4PR\database\sql\01_create_database.sql
```

### 2. 导入系统表

导入系统表结构：

```cmd
mysql -u root -p mall_manage_system < d:\Rebuild4PR\database\sql\02_sys_tables.sql
```

### 3. 导入基础数据表

导入基础数据表结构：

```cmd
mysql -u root -p mall_manage_system < d:\Rebuild4PR\database\sql\03_base_tables.sql
```

### 4. 导入资产表

导入资产相关表结构：

```cmd
mysql -u root -p mall_manage_system < d:\Rebuild4PR\database\sql\04_asset_tables.sql
```

### 5. 导入商户表

导入商户相关表结构：

```cmd
mysql -u root -p mall_manage_system < d:\Rebuild4PR\database\sql\05_merchant_tables.sql
```

### 6. 初始化数据

最后导入初始数据：

```cmd
mysql -u root -p mall_manage_system < d:\Rebuild4PR\database\sql\99_init_data.sql
```

### 7. 验证数据库设置

导入完成后，验证数据库是否正确设置：

```cmd
mysql -u root -p
# 输入密码

USE mall_manage_system;
SHOW TABLES;
```

如果能看到所有创建的表，则说明数据库设置成功。