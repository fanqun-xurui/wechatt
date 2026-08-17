# WeChat 交通服务系统

一个由 Spring Boot 后端、Vue 3 用户端和 Vue 3 管理端组成的交通信息服务系统。

## 项目结构

- `back-wechat/wechat`：Spring Boot 后端
- `front-wechatfront`：用户端前台
- `front-wechatback`：管理后台

## 本地配置

仓库不包含数据库密码、JWT 密钥、对象存储凭据或第三方 API 密钥。

1. 复制 `back-wechat/wechat/config/application-local.example.properties` 为
   `back-wechat/wechat/config/application-local.properties`。
2. 在本地文件中填写真实配置；该文件已被 `.gitignore` 排除。
3. 如需前端地图和平台跳转功能，分别复制前端目录中的 `.env.example` 为 `.env.local`，
   再填写浏览器可公开的配置。

生产环境建议直接设置 `JWT_SECRET`、`DB_PASSWORD`、`MINIO_SECRET_KEY` 等环境变量，
并对浏览器端地图 Key 配置域名白名单。

## 启动

Windows 环境可在项目根目录运行：

```powershell
.\start.bat
```

也可以分别运行后端和两个前端项目。

## 验证

```powershell
cd back-wechat\wechat
mvn test

cd ..\..\front-wechatfront
npm run build

cd ..\front-wechatback
npm run build
```

## License

MIT

