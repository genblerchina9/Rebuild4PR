# AI 智能体 - 待办事项

> 部署前必须完成的配置

## 必须处理

### 1. 执行建表 SQL
```bash
# 在 MySQL 中执行
mysql -u root -p your_database < backend/src/main/resources/sql/ai_chat_tables.sql
```
创建 `ai_chat_session` 和 `ai_chat_message` 两张表。

### 2. 配置 LLM API Key
编辑 `backend/.env`：
```
AI_API_KEY=sk-your-actual-api-key-here
```

### 3. 启用 AI 功能
编辑 `backend/src/main/resources/application.yml`：
```yaml
ai:
  enabled: true   # 改为 true
```

### 4. 选择 LLM 模型和 Base URL
`application.yml` 中修改：
```yaml
ai:
  llm:
    base-url: https://api.openai.com/v1   # 或国内代理地址
    model: gpt-4o-mini                     # 或其他模型
```

### 5. 安装前端新增依赖
```bash
cd frontend
npm install
```
新增依赖：`marked`、`highlight.js`、`dompurify`

## 可选配置

### 6. Spring Security 放行
如果 JWT 过滤器已全局拦截，检查 `SecurityConfig` 是否需要为 `/api/ai/**` 添加白名单。

### 7. Nginx SSE 支持（生产环境）
```nginx
location /api/ai/chat {
    proxy_pass http://backend:9092;
    proxy_buffering off;
    proxy_cache off;
    proxy_set_header Connection '';
    proxy_http_version 1.1;
    chunked_transfer_encoding off;
}
```

### 8. Redis 确认
速率限制依赖 Redis，确保生产环境 Redis 连接正常。

## 快速启动步骤

```bash
# 1. 建表
mysql -u root -p mall_management < backend/src/main/resources/sql/ai_chat_tables.sql

# 2. 配置 API Key
echo "AI_API_KEY=sk-xxx" > backend/.env

# 3. 修改 enabled=true
# 编辑 application.yml

# 4. 安装前端依赖
cd frontend && npm install

# 5. 启动后端
cd backend && mvn spring-boot:run

# 6. 启动前端
cd frontend && npx vite
```
