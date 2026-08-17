# 阶段 1：构建项目（使用 Node 环境）
FROM swr.cn-north-4.myhuaweicloud.com/ddn-k8s/docker.io/node:18-alpine AS builder
WORKDIR /app
# 复制 package.json 和 package-lock.json（或 yarn.lock）
COPY package*.json ./
# 安装依赖
RUN npm install
# 复制项目所有文件到工作目录
COPY . .
# 执行打包命令
RUN npm run build

# 阶段 2：运行项目（使用 Nginx 环境）
FROM swr.cn-north-4.myhuaweicloud.com/ddn-k8s/docker.io/nginx:alpine3.22-slim
# 从构建阶段复制打包后的 dist 目录到 Nginx 的静态资源目录
COPY --from=builder /app/dist /usr/share/nginx/html
# 复制自定义 Nginx 配置（可选，用于解决路由、跨域等问题）
COPY nginx.conf /etc/nginx/conf.d/default.conf
# 暴露 80 端口（Nginx 默认端口）
EXPOSE 80
# 启动 Nginx 服务
CMD ["nginx", "-g", "daemon off;"]