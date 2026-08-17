# 太仓站蓝卡心跳推送接入

## 对外接口

- 方法：`POST`
- 路径：`/api/v1/public/integrations/bluecard/heartbeat`
- Content-Type：`application/json; charset=UTF-8`
- 请求头：`sign: md5(key + parkNumber)`，必须为 32 位小写十六进制
- 生产地址：`https://<太仓交通正式域名>/api/v1/public/integrations/bluecard/heartbeat`

成功响应与蓝卡 v2.6.6 文档一致：

```json
{
  "status": "success",
  "datas": {
    "timeStamp": "1785812400000"
  }
}
```

## POST 测试脚本

项目提供了 `scripts/test-bluecard-heartbeat.ps1`。脚本会自动计算签名、发送完整示例数据并校验响应，不会打印密钥或签名。

本地测试（本地服务需将 `BLUECARD_REQUIRE_HTTPS=false`，并允许 `127.0.0.1`）：

```powershell
$env:BLUECARD_PARK_NUMBER="蓝卡分配的场库编号"
$env:BLUECARD_SIGN_KEY="蓝卡分配的签名密钥"
.\scripts\test-bluecard-heartbeat.ps1
```

校验错误签名是否会被拒绝：

```powershell
.\scripts\test-bluecard-heartbeat.ps1 -Mode invalid-signature
```

测试正式 HTTPS 地址：

> 注意：正常签名测试会把脚本中的示例数据写成该场库的最新快照。确认目标和数据无误后，才可显式加入 `-AllowRemoteWrite`。

```powershell
.\scripts\test-bluecard-heartbeat.ps1 `
  -Url "https://正式域名/api/v1/public/integrations/bluecard/heartbeat" `
  -AllowRemoteWrite
```

失败响应：

```json
{
  "status": "fail",
  "errorCode": "失败原因"
}
```

## 上线前必须配置

接口采用安全默认值：以下配置不完整时不会接收推送。

```text
BLUECARD_PARK_NUMBER=蓝卡分配的太仓站场库编号
BLUECARD_SIGN_KEY=蓝卡分配的签名密钥
BLUECARD_ALLOWED_REMOTE_ADDRESSES=可信来源IP或CIDR，多个值用英文逗号分隔
BLUECARD_TRUSTED_PROXY_ADDRESSES=可信反向代理IP或CIDR，直连HTTPS时留空
BLUECARD_REQUIRE_IP_ALLOWLIST=true
BLUECARD_REQUIRE_HTTPS=true
```

如果后端位于反向代理或 Ingress 后面，应用看到的来源地址可能是代理地址。应同时：

1. 在公网防火墙、WAF 或 Ingress 上只允许蓝卡提供的固定出口 IP 调用该路径。
2. 让代理删除客户端自行提供的 `Forwarded`、`X-Forwarded-*` 请求头后重新生成。
3. 将应用层 `BLUECARD_ALLOWED_REMOTE_ADDRESSES` 配置为应用实际看到的可信代理地址或可信网段。
4. 将 `BLUECARD_TRUSTED_PROXY_ADDRESSES` 配置为该代理的直连地址；应用仅在直连来源命中此列表时接受其 `X-Forwarded-Proto: https`，不会信任任意客户端伪造的转发头。
5. 正式环境只提供 HTTPS，不要把后端 8080 端口直接暴露到公网。

## 数据库迁移

在正式 `wechat` 数据库执行一次：

```text
src/main/resources/bluecard_parking_migration.sql
```

数据表只保存每个场库、每个区域的最新快照。30 秒心跳会更新固定行，不会每天新增数千条历史记录。

## 已实现的安全措施

- 精确开放一个 POST 路径，其他 Integration 路径仍由 Spring Security 拒绝。
- 未配置场库编号、密钥或必需的 IP 白名单时关闭接口。
- HTTPS 强制检查；代理转发的 HTTPS 标志只接受显式配置的可信代理。
- 可信源 IP/CIDR 白名单，来源始终取当前 TCP 连接地址，不信任请求中的 `X-Forwarded-For`。
- JSON Content-Type 和 64KB 请求体硬限制，包含分块传输请求。
- 反序列化前进行入口限流和签名校验。
- 签名必须为文档要求的 32 位小写 MD5，并使用常量时间比较。
- 只接受配置的唯一 `parkNumber`，错误响应不区分“场库错误”还是“签名错误”。
- DTO 白名单绑定，拒绝未知字段、控制字符、超长文本、负数和超大数值。
- 校验空闲数、预约数不能超过总数，拒绝重复 `areaId`。
- 来源地址级与停车场级双重限流。
- 5 秒内完全相同的重复请求直接成功返回但不重复写库。
- 场库快照和区域快照在同一数据库事务中更新。
- 不记录密钥、签名或完整请求体，异常响应不暴露内部堆栈和数据库信息。
- 响应禁止缓存，并设置 `nosniff`。

## 协议本身的安全边界

蓝卡文档规定的签名仅为 `md5(key + parkNumber)`，请求中没有参与签名的时间戳或随机数，因此仅靠该协议无法从密码学上彻底识别“截获后重放”。当前实现通过 HTTPS、源 IP 白名单、频率限制、短时间重复抑制和最新快照覆盖降低风险。

如果蓝卡支持协议增强，优先要求其改为：

```text
HMAC-SHA256(key, timestamp + nonce + rawBody)
```

并在服务端校验时间窗口和一次性 nonce。若蓝卡不能修改协议，建议在网关层增加双向 TLS（mTLS），并为多实例部署配置网关级共享限流。
