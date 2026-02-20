# ===========================================
# 阶段1: 构建前端
# ===========================================
FROM node:18-alpine AS builder

WORKDIR /app

# 先复制依赖文件，利用 Docker 缓存层
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci --registry=https://registry.npmmirror.com

# 复制源码并构建
COPY frontend/ ./
RUN npm run build

# ===========================================
# 阶段2: Nginx 运行
# ===========================================
FROM nginx:alpine

# 清理默认页面
RUN rm -rf /usr/share/nginx/html/*

# 复制前端构建产物
COPY --from=builder /app/dist /usr/share/nginx/html

# 复制 Nginx 配置
COPY deploy/nginx/default.conf /etc/nginx/conf.d/default.conf

# 创建上传目录
RUN mkdir -p /usr/share/nginx/upload

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]
