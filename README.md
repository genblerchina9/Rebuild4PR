# 购物中心运营管理系统

基于 Spring Boot + Vue.js 开发的购物中心运营管理系统，为购物中心提供全面的数字化管理解决方案。

## 项目概述

购物中心运营管理系统是一个功能完整的企业级应用，涵盖了购物中心运营管理的全流程，包括：

- **系统管理**: 用户权限、基础数据配置
- **项目资产管理**: 铺位、广告位、共享空间等资产的全生命周期管理
- **招商管理**: 从招商政策到商户签约的全流程管理
- **合同管理**: 各类资产合同的签订、变更、终止管理
- **营运管理**: 商户进场、装修、开业、退场等现场管理
- **缴费管理**: 费用计算、账单生成、收款核销等财务管理
- **能源计量管理**: 能源设备和设施设备的管理
- **报表查询**: 多维度数据分析和驾驶舱展示

## 技术架构

### 后端技术栈
- **框架**: Spring Boot 2.7.18
- **数据库**: MySQL 8.0.33
- **ORM**: MyBatis Plus 3.5.3.1
- **连接池**: Druid 1.2.16
- **缓存**: Redis
- **认证**: Spring Security + JWT
- **API文档**: Swagger + Knife4j
- **工具类**: Hutool 5.8.20

### 前端技术栈
- **框架**: Vue.js 3.x
- **UI组件库**: Element Plus 2.x
- **构建工具**: Vite 4.x
- **路由管理**: Vue Router 4.x
- **状态管理**: Pinia 2.x
- **HTTP客户端**: Axios
- **图表库**: ECharts + Vue-ECharts

## 项目结构

```
mall-manage-system/
├── backend/                    # 后端项目
│   ├── src/
│   │   ├── main/java/com/mallmanagesystem/
│   │   │   ├── common/          # 通用类
│   │   │   ├── config/          # 配置类
│   │   │   ├── controller/      # 控制器
│   │   │   ├── service/         # 服务层
│   │   │   ├── mapper/          # 数据访问层
│   │   │   ├── entity/          # 实体类
│   │   │   ├── dto/             # 数据传输对象
│   │   │   └── vo/              # 视图对象
│   │   └── main/resources/
│   │       ├── application.yml   # 应用配置
│   │       └── mapper/          # MyBatis映射文件
│   └── pom.xml                 # Maven配置
├── frontend/                   # 前端项目
│   ├── src/
│   │   ├── api/                # API接口
│   │   ├── assets/             # 静态资源
│   │   ├── components/         # 公共组件
│   │   ├── layouts/            # 页面布局
│   │   ├── router/             # 路由配置
│   │   ├── stores/             # 状态管理
│   │   ├── utils/              # 工具函数
│   │   └── views/              # 页面组件
│   ├── public/                 # 静态资源
│   ├── package.json            # 项目依赖
│   └── vite.config.js          # Vite配置
├── database/                  # 数据库相关
│   ├── sql/                   # SQL脚本
│   │   ├── 01_create_database.sql
│   │   ├── 02_sys_tables.sql
│   │   ├── 03_base_tables.sql
│   │   ├── 04_asset_tables.sql
│   │   ├── 05_merchant_tables.sql
│   │   └── 99_init_data.sql
│   └── README.md              # 数据库文档
├── docs/                      # 项目文档
│   └── 购物中心运营管理系统/
│       ├── ALIGNMENT_购物中心运营管理系统.md
│       ├── CONSENSUS_购物中心运营管理系统.md
│       ├── DESIGN_购物中心运营管理系统.md
│       └── TASK_购物中心运营管理系统.md
├── CLAUDE.md                  # 项目指导文档
└── README.md                  # 项目说明
```

## 快速开始

### 环境要求

- **JDK**: 11+
- **Node.js**: 16.0+
- **MySQL**: 8.0+
- **Redis**: 6.0+ (可选)

### 安装步骤

1. **克隆项目**
   ```bash
   git clone [repository-url]
   cd mall-manage-system
   ```

2. **数据库配置**
   ```bash
   # 创建数据库
   mysql -u root -p
   source database/sql/01_create_database.sql

   # 导入表结构和初始化数据
   source database/sql/02_sys_tables.sql
   source database/sql/03_base_tables.sql
   source database/sql/04_asset_tables.sql
   source database/sql/05_merchant_tables.sql
   source database/sql/99_init_data.sql
   ```

3. **后端配置**
   ```bash
   cd backend
   # 修改 application.yml 中的数据库连接信息
   vim src/main/resources/application.yml

   # 启动后端服务
   mvn clean install
   mvn spring-boot:run
   ```

4. **前端配置**
   ```bash
   cd frontend
   # 安装依赖
   npm install

   # 启动前端开发服务
   npm run dev
   ```

5. **访问应用**
   - 前端地址: http://localhost:3000
   - 后端地址: http://localhost:8080
   - API文档: http://localhost:8080/api/doc.html

### 默认账号

- **用户名**: admin
- **密码**: 123456

## 部署说明

### 开发环境部署

1. **后端部署**
   ```bash
   cd backend
   mvn clean package
   java -jar target/mall-manage-system-1.0.0.jar
   ```

2. **前端部署**
   ```bash
   cd frontend
   npm run build
   # 将 dist 目录部署到 web 服务器
   ```

### 生产环境部署

1. **使用 Docker Compose**
   ```yaml
   version: '3.8'
   services:
     mysql:
       image: mysql:8.0
       environment:
         MYSQL_ROOT_PASSWORD: your_password
         MYSQL_DATABASE: mall_manage_system
       ports:
         - "3306:3306"
       volumes:
         - ./database/sql:/docker-entrypoint-initdb.d

     redis:
       image: redis:6.2-alpine
       ports:
         - "6379:6379"

     backend:
       build: ./backend
       ports:
         - "8080:8080"
       depends_on:
         - mysql
         - redis

     frontend:
       build: ./frontend
       ports:
         - "80:80"
       depends_on:
         - backend
   ```

2. **部署命令**
   ```bash
   docker-compose up -d
   ```

## API文档

启动后端服务后，可以通过以下地址访问API文档：

- **Swagger UI**: http://localhost:8080/api/doc.html
- **健康检查**: http://localhost:8080/api/health

## 开发指南

### 代码规范

- **后端**: 遵循阿里巴巴Java开发手册
- **前端**: 使用 ESLint + Prettier 进行代码格式化
- **数据库**: 表名使用下划线命名，字段使用下划线命名
- **API**: 遵循 RESTful API 设计规范

### Git工作流

1. **创建特性分支**
   ```bash
   git checkout -b feature/feature-name
   ```

2. **提交代码**
   ```bash
   git add .
   git commit -m "feat: 添加新功能"
   ```

3. **推送分支**
   ```bash
   git push origin feature/feature-name
   ```

4. **创建 Pull Request**

### 测试规范

- **单元测试**: 覆盖率 > 80%
- **接口测试**: 覆盖所有API接口
- **集成测试**: 覆盖主要业务流程

## 系统功能

### 系统管理
- ✅ 用户管理
- ✅ 角色管理
- ✅ 菜单管理
- ✅ 部门管理
- ✅ 数据字典
- ✅ 操作日志

### 资产管理
- ✅ 建筑物管理
- ✅ 楼层管理
- ✅ 铺位管理
- ✅ 广告位管理
- ✅ 共享空间管理
- ✅ 车位管理
- ✅ 仓库管理
- ✅ 可视化管理

### 招商管理
- ✅ 招商政策
- ✅ 品牌管理
- ✅ 商户管理
- ✅ 招商计划
- ✅ 商户洽谈
- ✅ 意向管理

### 合同管理
- ✅ 租赁合同
- ✅ 广告位合同
- ✅ 共享空间合同
- ✅ 车位合同
- ✅ 仓库合同
- ✅ 合同台账
- ✅ 补充协议

### 营运管理
- ✅ 商户进场
- ✅ 商户装修
- ✅ 商户开业
- ✅ 商户退场
- ✅ 商户报修
- ✅ 业绩填报

### 缴费管理
- ✅ 费用管理
- ✅ 账单管理
- ✅ 收款管理
- ✅ 保证金管理
- ✅ 发票管理

### 能源计量管理
- ✅ 能源设备管理
- ✅ 设备抄表
- ✅ 设备设施管理

### 报表查询
- ✅ 总经理驾驶舱
- ✅ 运营分析报表
- ✅ 财务分析报表
- ✅ 招商报表

## 性能指标

- **并发用户数**: 支持50+用户同时在线
- **响应时间**: API接口响应时间 < 3秒
- **系统可用性**: 99.9%+
- **数据处理**: 支持百万级数据查询

## 安全特性

- **身份认证**: JWT Token 认证
- **权限控制**: RBAC权限模型
- **数据加密**: 敏感数据加密存储
- **操作审计**: 完整的操作日志记录
- **SQL注入防护**: 使用参数化查询
- **XSS防护**: 前端输入过滤和输出转义

## 更新日志

### v1.0.0 (2025-10-25)

- 🎉 项目初始发布
- ✨ 完成系统架构设计
- ✨ 实现用户认证和权限管理
- ✨ 完成资产管理模块
- ✨ 完成招商管理模块
- ✨ 完成合同管理模块
- ✨ 完成营运管理模块
- ✨ 完成缴费管理模块
- ✨ 完成能源计量模块
- ✨ 完成报表查询模块

## 贡献指南

欢迎贡献代码！请遵循以下步骤：

1. Fork 本仓库
2. 创建特性分支
3. 提交你的修改
4. 创建 Pull Request

## 联系我们

- **项目地址**: [GitHub Repository]
- **问题反馈**: [Issues]
- **技术交流**: [Discussions]

## 许可证

本项目采用 MIT 许可证。详见 [LICENSE](LICENSE) 文件。

---

**开发团队**: 购物中心运营管理系统开发组
**技术支持**: support@mall-manage.com
**文档版本**: v1.0.0
**最后更新**: 2025-10-25