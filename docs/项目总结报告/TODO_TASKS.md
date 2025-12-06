# TODO任务清单 - Dual Hierarchy Management System

## 🚨 紧急待办事项

### 1. ResourceManagementController完整测试
**状态**: 需要解决Controller注册问题
**优先级**: 🔴 高
**预估工时**: 2-4小时
**具体任务**:
- [ ] 调查为什么ResourceManagementController无法被Spring Boot正确注册
- [ ] 检查IResourceDepartmentService和SecurityUtils的依赖注入
- [ ] 确保所有必需的@Bean都已正确配置
- [ ] 完成所有API端点的功能测试
- [ ] 验证@PreAuthorize权限注解是否正常工作

**技术指引**:
```bash
# 检查Spring Boot启动日志
cd backend
mvn clean compile spring-boot:run -Dspring-boot.run.arguments="--server.port=8091"

# 检查Controller是否注册成功
curl -X GET http://localhost:8091/api/rm/resource-types

# 测试登录获取JWT Token
curl -X POST http://localhost:8091/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"123456"}'
```

---

## 🔧 技术改进任务

### 2. 权限验证拦截器开发
**状态**: 待开始
**优先级**: 🟡 中
**预估工时**: 4-6小时
**具体任务**:
- [ ] 创建ResourcePermissionInterceptor类
- [ ] 实现基于用户部门的自动数据过滤
- [ ] 配置Spring Security拦截器链
- [ ] 编写单元测试验证权限逻辑
- [ ] 集成到现有的API端点

**实现要点**:
```java
@Component
public class ResourcePermissionInterceptor implements HandlerInterceptor {
    @Override
    public boolean preHandle(HttpServletRequest request,
                           HttpServletResponse response,
                           Object handler) throws Exception {
        // 实现资源访问权限验证逻辑
    }
}
```

### 3. 资产管理实体扩展
**状态**: 待开始
**优先级**: 🟡 中
**预估工时**: 3-4小时
**具体任务**:
- [ ] 修改Building实体添加管辖部门信息字段
- [ ] 更新Floor实体支持部门关联
- [ ] 扩展Shop实体添加管理部门信息
- [ ] 创建相应的DTO类用于数据传输
- [ ] 更新数据库表结构（如需要）

### 4. JWT Token黑名单机制
**状态**: 待开始
**优先级**: 🟢 低
**预估工时**: 3-5小时
**具体任务**:
- [ ] 设计Token黑名单存储方案（Redis/数据库）
- [ ] 实现Token撤销功能
- [ ] 创建Token清理定时任务
- [ ] 更新登出逻辑添加Token到黑名单
- [ ] 编写黑名单查询和验证接口

---

## 🎨 前端开发任务

### 5. 权限分配界面开发
**状态**: 待开始
**优先级**: 🟡 中
**预估工时**: 8-12小时
**具体任务**:
- [ ] 设计权限分配页面布局
- [ ] 实现资源选择树形组件
- [ ] 开发部门选择器
- [ ] 创建权限分配表单
- [ ] 实现批量分配功能
- [ ] 添加权限验证和提交逻辑

**页面路径**: `/system/permission-assign`

### 6. 资产可视化展示
**状态**: 待开始
**优先级**: 🟢 低
**预估工时**: 12-16小时
**具体任务**:
- [ ] 集成ECharts或D3.js图表库
- [ ] 实现楼层平面图展示
- [ ] 开发铺位状态可视化
- [ ] 创建资产统计图表
- [ ] 实现交互式数据筛选
- [ ] 添加导出功能

**页面路径**: `/asset/visualization`

### 7. 部门管辖管理界面
**状态**: 待开始
**优先级**: 🟡 中
**预估工时**: 6-8小时
**具体任务**:
- [ ] 创建部门管辖列表页面
- [ ] 实现资源分配弹窗
- [ ] 开发管辖关系编辑功能
- [ ] 添加批量操作功能
- [ ] 实现管辖统计展示

**页面路径**: `/system/dept-resources`

---

## 📊 功能增强任务

### 8. 统计报表功能
**状态**: 待开始
**优先级**: 🟢 低
**预估工时**: 6-10小时
**具体任务**:
- [ ] 设计报表数据模型
- [ ] 实现部门资产统计API
- [ ] 开发管辖情况报表
- [ ] 创建数据导出功能（Excel/PDF）
- [ ] 实现报表缓存机制

**API端点**:
- `GET /api/rm/department/{deptId}/stats`
- `GET /api/rm/reports/asset-summary`
- `GET /api/rm/reports/jurisdiction-overview`

### 9. 数据过滤功能
**状态**: 待开始
**优先级**: 🟡 中
**预估工时**: 4-6小时
**具体任务**:
- [ ] 实现基于用户部门的数据自动过滤
- [ ] 创建数据过滤服务类
- [ ] 更新现有API添加过滤逻辑
- [ ] 实现前端数据过滤组件
- [ ] 添加过滤条件保存功能

---

## 🔍 测试和文档任务

### 10. 完整的API测试覆盖
**状态**: 待开始
**优先级**: 🟡 中
**预估工时**: 4-6小时
**具体任务**:
- [ ] 编写所有API端点的集成测试
- [ ] 创建测试数据初始化脚本
- [ ] 实现权限边界测试用例
- [ ] 添加性能测试
- [ ] 生成API文档（Swagger/OpenAPI）

### 11. 用户文档编写
**状态**: 待开始
**优先级**: 🟢 低
**预估工时**: 3-4小时
**具体任务**:
- [ ] 编写系统使用手册
- [ ] 创建权限管理操作指南
- [ ] 制作API接口文档
- [ ] 录制功能演示视频
- [ ] 编写故障排除指南

---

## 🚀 部署和运维

### 12. 生产环境部署准备
**状态**: 待开始
**优先级**: 🟢 低
**预估工时**: 6-8小时
**具体任务**:
- [ ] 配置生产环境数据库
- [ ] 设置环境变量管理
- [ ] 配置日志记录系统
- [ ] 实现健康检查端点
- [ ] 创建Docker容器化配置
- [ ] 设置CI/CD流水线

---

## 📋 任务优先级总结

### 🔴 高优先级（立即处理）
1. **ResourceManagementController测试** - 核心功能验证

### 🟡 中优先级（本周内完成）
2. 权限验证拦截器
3. 权限分配前端界面
4. 数据过滤功能
5. 部门管辖管理界面

### 🟢 低优先级（后续迭代）
6. JWT Token黑名单
7. 资产可视化展示
8. 统计报表功能
9. 完整API测试
10. 用户文档
11. 生产部署

---

## 🛠️ 开发环境配置

### 当前运行环境
- **后端端口**: 8091
- **前端端口**: 3003
- **数据库**: MySQL 8.0
- **JDK版本**: Java 8

### 快速启动命令
```bash
# 启动后端
cd backend
mvn clean compile spring-boot:run -Dspring-boot.run.arguments="--server.port=8091"

# 启动前端
cd frontend
npm run dev
```

### 数据库连接
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/mall_manage_system?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
    username: root
    password: [your_password]
```

---

## 📞 技术支持指引

### 常见问题解决
1. **Controller注册失败**: 检查包扫描路径和注解配置
2. **权限验证失败**: 确认JWT Token有效性和权限配置
3. **数据库连接问题**: 检查数据库服务状态和连接配置
4. **跨域问题**: 确认CORS配置和前端请求头设置

### 调试工具
- **Postman**: API测试
- **浏览器开发者工具**: 前端调试
- **MySQL Workbench**: 数据库管理
- **IDE Debug**: Java代码调试

---

*最后更新时间: 2025-01-29*
*预计总工时: 60-80小时*
*建议完成时间: 2-3周*