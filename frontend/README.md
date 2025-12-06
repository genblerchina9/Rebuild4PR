# 购物中心运营管理系统 - 前端

基于 Vue.js 3 + Element Plus + Vite 开发的购物中心运营管理系统前端应用。

## 技术栈

- **框架**: Vue.js 3.x
- **UI组件库**: Element Plus 2.x
- **构建工具**: Vite 4.x
- **路由管理**: Vue Router 4.x
- **状态管理**: Pinia 2.x
- **HTTP客户端**: Axios
- **图表库**: ECharts + Vue-ECharts
- **工具库**: Lodash-es, Day.js, JS-Cookie

## 功能模块

- **系统管理**: 用户管理、角色管理、菜单管理、部门管理
- **资产管理**: 铺位管理、广告位管理、共享空间管理
- **招商管理**: 品牌管理、商户管理、招商政策
- **合同管理**: 租赁合同、广告位合同、其他合同
- **营运管理**: 现场管理、商户报修、业绩填报
- **缴费管理**: 账单管理、费用管理、收款管理
- **能源计量**: 能源设备管理、设备抄表
- **报表查询**: 数据驾驶舱、运营分析报表

## 项目结构

```
frontend/
├── public/                      # 静态资源
├── src/
│   ├── api/                     # API接口
│   ├── assets/                  # 静态资源
│   │   ├── images/              # 图片资源
│   │   ├── styles/              # 样式文件
│   │   └── icons/               # 图标资源
│   ├── components/              # 公共组件
│   │   ├── common/              # 通用组件
│   │   ├── layout/              # 布局组件
│   │   └── business/            # 业务组件
│   ├── layouts/                 # 页面布局
│   ├── router/                  # 路由配置
│   ├── stores/                  # 状态管理
│   ├── utils/                   # 工具函数
│   └── views/                   # 页面组件
│       ├── system/               # 系统管理页面
│       ├── asset/               # 资产管理页面
│       ├── merchant/            # 招商管理页面
│       ├── contract/            # 合同管理页面
│       ├── operation/           # 营运管理页面
│       ├── payment/             # 缴费管理页面
│       ├── energy/              # 能源计量页面
│       └── report/              # 报表查询页面
├── .env.development            # 开发环境配置
├── .env.production             # 生产环境配置
├── index.html                  # HTML模板
├── package.json                # 项目依赖
├── vite.config.js             # Vite配置
└── README.md                  # 项目说明
```

## 快速开始

### 环境要求

- Node.js 16.0+
- npm 8.0+ 或 yarn 1.22+

### 安装依赖

```bash
# 使用npm
npm install

# 或使用yarn
yarn install
```

### 开发环境运行

```bash
# 使用npm
npm run dev

# 或使用yarn
yarn dev
```

应用将在 http://localhost:3000 启动

### 生产环境构建

```bash
# 使用npm
npm run build

# 或使用yarn
yarn build
```

构建文件将输出到 `dist` 目录

### 代码规范检查

```bash
# ESLint检查
npm run lint

# Prettier格式化
npm run format
```

### 测试

```bash
# 运行测试
npm run test

# 测试UI界面
npm run test:ui
```

## 环境配置

### 开发环境 (.env.development)

```bash
NODE_ENV = 'development'
VITE_APP_TITLE = '购物中心运营管理系统'
VITE_API_BASE_URL = http://localhost:8080
VITE_UPLOAD_URL = /api/common/upload
```

### 生产环境 (.env.production)

```bash
NODE_ENV = 'production'
VITE_APP_TITLE = '购物中心运营管理系统'
VITE_API_BASE_URL = /api
VITE_UPLOAD_URL = /api/common/upload
```

## 开发规范

### 组件命名规范

- **页面组件**: 使用 PascalCase，如 `UserManagement.vue`
- **通用组件**: 使用 PascalCase，以 `App` 开头，如 `AppTable.vue`
- **业务组件**: 使用 PascalCase，以模块名开头，如 `AssetShopCard.vue`

### 目录命名规范

- **views**: 按功能模块划分，使用小写字母，如 `system/`, `asset/`
- **components**: 按类型划分，使用小写字母，如 `common/`, `business/`

### 文件命名规范

- **Vue文件**: 使用 PascalCase
- **JS文件**: 使用 camelCase
- **CSS文件**: 使用 kebab-case

### 代码风格

- 使用 ESLint + Prettier 进行代码格式化
- 遵循 Vue.js 官方风格指南
- 使用 TypeScript (可选)

## 部署说明

### Nginx配置

```nginx
server {
    listen 80;
    server_name your-domain.com;
    root /path/to/dist;
    index index.html;

    location / {
        try_files $uri $uri/ /index.html;
    }

    location /api {
        proxy_pass http://localhost:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    }

    # 静态资源缓存
    location ~* \.(js|css|png|jpg|jpeg|gif|ico|svg)$ {
        expires 1y;
        add_header Cache-Control "public, immutable";
    }
}
```

### Docker部署

```dockerfile
# 构建阶段
FROM node:16-alpine as build-stage
WORKDIR /app
COPY package*.json ./
RUN npm install
COPY . .
RUN npm run build

# 生产阶段
FROM nginx:alpine as production-stage
COPY --from=build-stage /app/dist /usr/share/nginx/html
COPY nginx.conf /etc/nginx/nginx.conf
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
```

## 性能优化

### 构建优化

- 使用 Vite 的代码分割功能
- 启用 Gzip 压缩
- 使用 CDN 加速静态资源
- 配置浏览器缓存策略

### 运行时优化

- 路由懒加载
- 组件按需引入
- 图片懒加载
- 使用虚拟滚动处理大列表

## 浏览器支持

- Chrome >= 87
- Firefox >= 78
- Safari >= 14
- Edge >= 88

## 常见问题

### 1. 开发环境跨域问题

在 `vite.config.js` 中配置代理：

```javascript
proxy: {
  '/api': {
    target: 'http://localhost:8080',
    changeOrigin: true,
    rewrite: (path) => path.replace(/^\/api/, '/api')
  }
}
```

### 2. Element Plus 图标不显示

确保正确导入图标：

```javascript
import * as ElementPlusIconsVue from '@element-plus/icons-vue'

app.component(key, component)
```

### 3. 路由跳转权限问题

检查路由守卫中的权限验证逻辑，确保用户信息已正确获取。

## 更新日志

### v1.0.0 (2025-10-25)

- 🎉 初始版本发布
- ✨ 完成基础架构搭建
- ✨ 实现用户认证和权限管理
- ✨ 集成 Element Plus UI 组件库

## 贡献指南

1. Fork 本仓库
2. 创建特性分支: `git checkout -b feature/AmazingFeature`
3. 提交代码: `git commit -m 'Add some AmazingFeature'`
4. 推送分支: `git push origin feature/AmazingFeature`
5. 提交 Pull Request

## 联系方式

如有问题或建议，请联系开发团队。

## 许可证

本项目采用 MIT 许可证。