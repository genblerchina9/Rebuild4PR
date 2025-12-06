# 购物中心运营管理系统 - 后端

基于 Spring Boot 2.7.x + MyBatis Plus + MySQL 8.0 开发的购物中心运营管理系统后端服务。

## 技术栈

- **框架**: Spring Boot 2.7.18
- **数据库**: MySQL 8.0.33
- **ORM**: MyBatis Plus 3.5.3.1
- **连接池**: Druid 1.2.16
- **缓存**: Redis
- **认证**: Spring Security + JWT
- **API文档**: Swagger + Knife4j
- **工具类**: Hutool 5.8.20
- **Excel**: EasyExcel 3.3.2

## 项目结构

```
backend/
├── src/main/java/com/mallmanagesystem/
│   ├── MallManageSystemApplication.java     # 应用启动类
│   ├── common/                              # 通用类
│   │   ├── Result.java                      # 统一响应结果
│   │   ├── PageResult.java                  # 分页响应结果
│   │   └── exception/                       # 异常处理
│   │       ├── GlobalExceptionHandler.java   # 全局异常处理器
│   │       ├── BusinessException.java      # 业务异常
│   │       └── SystemException.java         # 系统异常
│   ├── config/                              # 配置类
│   │   ├── CorsConfig.java                  # 跨域配置
│   │   ├── MyBatisPlusConfig.java           # MyBatis Plus配置
│   │   └── SwaggerConfig.java               # Swagger配置
│   ├── controller/                          # 控制器
│   │   ├── HealthController.java            # 健康检查控制器
│   │   └── ...                              # 其他控制器
│   ├── service/                             # 服务层
│   │   ├── impl/                            # 服务实现类
│   │   └── ...                              # 其他服务
│   ├── mapper/                              # 数据访问层
│   ├── entity/                              # 实体类
│   ├── dto/                                 # 数据传输对象
│   ├── vo/                                  # 视图对象
│   └── utils/                               # 工具类
├── src/main/resources/
│   ├── application.yml                      # 应用配置
│   ├── mapper/                              # MyBatis映射文件
│   └── static/                              # 静态资源
└── src/test/                                # 测试代码
```

## 快速开始

### 环境要求

- JDK 11+
- Maven 3.6+
- MySQL 8.0+
- Redis (可选)

### 安装步骤

1. **克隆项目**
   ```bash
   git clone [repository-url]
   cd backend
   ```

2. **配置数据库**
   - 创建数据库：`mall_manage_system`
   - 修改 `application.yml` 中的数据库连接信息

3. **启动应用**
   ```bash
   mvn clean install
   mvn spring-boot:run
   ```

4. **访问应用**
   - 应用地址：http://localhost:8080/api
   - 健康检查：http://localhost:8080/api/health
   - API文档：http://localhost:8080/api/doc.html

## 配置说明

### 数据库配置

```yaml
spring:
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://localhost:3306/mall_manage_system?useUnicode=true&characterEncoding=utf8&zeroDateTimeBehavior=convertToNull&useSSL=true&serverTimezone=GMT%2B8
    username: root
    password: 123456
```

### Redis配置

```yaml
spring:
  redis:
    host: localhost
    port: 6379
    database: 0
```

### JWT配置

```yaml
jwt:
  secret: mallManageSystemSecretKey2025
  expiration: 86400000  # 24小时
  header: Authorization
  prefix: Bearer
```

## API文档

启动应用后，访问 http://localhost:8080/api/doc.html 查看详细的API文档。

## 开发规范

### 统一响应格式

```json
{
  "code": 200,
  "message": "操作成功",
  "data": {},
  "timestamp": 1666888888000
}
```

### 分页响应格式

```json
{
  "code": 200,
  "message": "查询成功",
  "data": {
    "records": [],
    "total": 100,
    "size": 10,
    "current": 1,
    "pages": 10
  },
  "timestamp": 1666888888000
}
```

### 异常处理

系统使用全局异常处理器统一处理各种异常：

- **业务异常**: BusinessException
- **系统异常**: SystemException
- **参数校验异常**: MethodArgumentNotValidException
- **认证异常**: AuthenticationException
- **授权异常**: AccessDeniedException

## 部署说明

### 打包部署

```bash
mvn clean package
java -jar target/mall-manage-system-1.0.0.jar
```

### Docker部署

```dockerfile
FROM openjdk:11-jre-slim
COPY target/mall-manage-system-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app.jar"]
```

## 联系方式

如有问题，请联系开发团队。