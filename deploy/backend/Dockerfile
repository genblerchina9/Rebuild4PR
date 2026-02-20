# ===========================================
# 阶段1: 构建后端
# ===========================================
FROM maven:3.8-openjdk-8 AS builder

WORKDIR /app

# 先复制 pom.xml，利用 Docker 缓存层下载依赖
COPY backend/pom.xml ./
RUN mvn dependency:go-offline -B

# 复制源码并打包
COPY backend/src ./src
RUN mvn clean package -DskipTests -B

# ===========================================
# 阶段2: 运行环境
# ===========================================
FROM openjdk:8-jre-slim

# 安装 curl（健康检查用）和时区
RUN apt-get update && apt-get install -y --no-install-recommends curl tzdata \
    && ln -sf /usr/share/zoneinfo/Asia/Shanghai /etc/localtime \
    && echo "Asia/Shanghai" > /etc/timezone \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app

# 创建必要目录
RUN mkdir -p /app/upload /app/logs

# 复制构建产物
COPY --from=builder /app/target/mall-manage-system-1.0.0.jar app.jar

# 复制 Docker 专用配置
COPY backend/src/main/resources/application-docker.yml /app/config/application-docker.yml

EXPOSE 9092

ENTRYPOINT ["java", \
    "-Xms512m", "-Xmx1024m", \
    "-XX:+UseG1GC", \
    "-Dfile.encoding=UTF-8", \
    "-Dspring.config.additional-location=file:/app/config/", \
    "-jar", "app.jar"]
