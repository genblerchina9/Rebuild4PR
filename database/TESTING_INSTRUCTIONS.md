# 登录功能测试指导

## 🗄️ 第一步：数据库初始化

### 1. 连接数据库
- **服务器地址**: 101.43.23.158:6603
- **数据库名**: alayadata
- **用户名**: SYSTEM
- **密码**: alayadata123

### 2. 执行初始化脚本
请按顺序执行以下SQL文件：

1. **创建表结构**：
   ```bash
   # 在MySQL客户端中执行
   source D:/Rebuild4PR/database/sql/00_init_database_fixed.sql;
   ```

2. **插入初始化数据**：
   ```bash
   # 在MySQL客户端中执行
   source D:/Rebuild4PR/database/sql/99_init_data_final.sql;
   ```

### 3. 验证数据初始化
检查以下表是否有数据：
- `sys_user` (系统用户表) - 应该有admin用户
- `sys_role` (系统角色表) - 应该有角色数据
- `sys_menu` (系统菜单表) - 应该有菜单数据
- `sys_dept` (系统部门表) - 应该有部门数据

## 🖥️ 第二步：启动后端服务

### 1. 进入后端目录
```bash
cd D:/Rebuild4PR/backend
```

### 2. 使用Maven启动应用
```bash
# 方式一：使用Maven命令
mvn spring-boot:run

# 方式二：使用IDE运行
# 直接在IDE中运行MallManageSystemApplication.java

# 方式三：打包后运行
mvn clean package
java -jar target/mall-manage-system-1.0.0.jar
```

### 3. 验证后端启动
- **访问地址**: http://localhost:8080
- **API前缀**: http://localhost:8080/api
- **Swagger文档**: http://localhost:8080/doc.html
- **Druid监控**: http://localhost:8080/druid

## 🌐 第三步：启动前端服务

### 1. 进入前端目录
```bash
cd D:/Rebuild4PR/frontend
```

### 2. 安装依赖
```bash
npm install
# 或者使用
yarn install
```

### 3. 启动开发服务器
```bash
npm run dev
# 或者使用
yarn dev
```

### 4. 验证前端启动
- **访问地址**: http://localhost:3000
- **登录页面**: http://localhost:3000/login

## 🔐 第四步：登录功能测试

### 1. 测试账号
- **默认管理员**: admin / 123456
- **数据库中存储的密码是BCrypt加密格式**

### 2. 测试步骤
1. 打开浏览器访问: http://localhost:3000/login
2. 输入用户名: admin
3. 输入密码: 123456
4. 点击"登录"按钮

### 3. 预期结果
- ✅ 登录成功，显示成功提示
- ✅ 页面跳转到仪表盘页面
- ✅ Token正确保存到localStorage
- ✅ 用户信息正确显示

## 🐛 常见问题排查

### 1. 数据库连接问题
- **错误**: Could not connect to database
- **解决**: 检查数据库连接参数和网络连通性

### 2. 密码验证失败
- **错误**: 用户名或密码错误
- **解决**: 检查数据库中admin用户的密码哈希值

### 3. 前端启动失败
- **错误**: npm run dev失败
- **解决**: 检查Node.js版本和依赖安装

### 4. 跨域问题
- **错误**: CORS policy error
- **解决**: 检查后端CORS配置

## 📝 测试结果记录

请在测试过程中记录以下信息：
- [ ] 数据库连接状态：□ 成功 □ 失败
- [ ] 后端启动状态：□ 成功 □ 失败
- [ ] 前端启动状态：□ 成功 □ 失败
- [ ] 登录接口响应：□ 正常 □ 异常
- [ ] 登录认证结果：□ 成功 □ 失败
- [ ] 页面跳转：□ 正常 □ 异常

## 📞 遇到问题？

如果测试过程中遇到任何问题，请提供：
1. 具体的错误信息
2. 出现问题的步骤
3. 相关的日志输出
4. 环境信息（Java版本、Node版本等）

## ✅ 测试通过标准

登录功能测试通过的标准：
- ✅ 数据库连接成功
- ✅ 后端服务正常启动
- ✅ 前端服务正常启动
- ✅ 登录页面正常显示
- ✅ 登录接口响应正常
- ✅ 用户认证通过
- ✅ JWT Token生成正确
- ✅ 前端能正常跳转到主页
- ✅ 仪表盘页面数据正常显示