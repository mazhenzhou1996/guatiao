# 瓜条社区后端（Render + Postgres）

## 部署

1. 在 Render 新建 Blueprint，选择本仓库，Render 会读取根目录的 `render.yaml`，服务名 `guatiao-api`，区域新加坡，免费计划。
2. 在 Render 服务环境变量中填写（不要把任何真实密钥写进仓库）：
   - `DATABASE_URL`（必填）：Postgres 连接串。
   - `JWT_SECRET`（必填）：至少 16 位随机字符串。缺失、太短或等于旧开发默认值时服务拒绝启动。`render.yaml` 已配置自动生成；更换它会使所有已登录 token 失效。
   - `ADMIN_TOKEN`（强烈建议必填）：管理员接口密钥。未设置时管理员接口一律禁用（403），服务本身仍可启动，以免部署卡死。
   - `INVITE_CODES`（必填，私有）：新的邀请码，多个用英文逗号分隔。**曾经写在公开仓库里的旧邀请码已视为泄露：启动时会自动从数据库撤销，除非你在这里显式重新填入它。部署前请在 Render 设置一个全新的私有邀请码，再发给内测用户。**
   - `INVITE_MAX_USES`（可选，默认 100）：每个环境变量邀请码的最大使用次数。
   - `CORS_ORIGIN`（可选，默认 `https://mazhenzhou1996.github.io`）：浏览器跨域来源。Android 原生请求无 Origin，不受影响。
   - `DATABASE_SSL_REJECT_UNAUTHORIZED`（可选，默认 `true`）：数据库 TLS 证书校验。仅当数据库证书无法校验时才设为 `false`。本地无 SSL 的数据库可设 `DATABASE_SSL=false`。
3. 部署完成后检查健康状态：`GET https://guatiao-api.onrender.com/api/health` 应返回 `{"ok":true,"time":...}`。若返回 `Not Found`，说明服务未部署成功或域名不对，先看 Render 的部署日志与环境变量，不要先发 APK。

## 接口

- `GET /api/health`
- `POST /api/auth/register`：`{ inviteCode, username, password, displayName? }`，密码至少 8 位。
- `POST /api/auth/login`：`{ username, password }`；封禁账号返回 403。
- `GET /api/me`
- `GET /api/state`：返回 `{ state, version }`。尚无共享状态时 `state=null, version=0`。
- `PUT /api/state`：请求体 `{ state, baseVersion }`。
  - `baseVersion` 必须等于上次 GET/PUT 返回的 `version`；首次播种时为 `0` 或 `null`。
  - 成功返回 `{ state, version }`，`version` 递增 1。客户端应保存新 version，并以返回的 state 为准刷新本地。
  - 版本不一致返回 **409** `{ error, state, version }`，其中是服务端最新状态。客户端应丢弃本地未同步的全量覆盖、采用返回状态后让用户重试，不要自动用旧状态反复覆盖。
  - 服务端以数据库旧状态为准合并（`stateGuard.js`）：既有帖子/评论/用户/社区不可由普通用户删除或改核心字段；新内容作者必须是当前账号；点赞、收藏、成员数、关注数、销量、评分由服务端按增量计算；钱包变化必须有对应账本。校验失败返回 400/403。
  - 请求体上限 2MB。
- `POST /api/report`：`{ targetType, targetId, reason }`
- `GET /api/notifications`、`POST /api/notifications/read`

## 管理员接口

都需请求头 `x-admin-token: <ADMIN_TOKEN>`，且有 IP 限流。

- `POST /api/admin/invites`：`{ code?, maxUses? }` 生成/更新邀请码。
- `POST /api/admin/invites/revoke`：`{ code }` 撤销邀请码。
- `GET /api/admin/reports`：查看最近 200 条举报。
- `POST /api/admin/posts/delete`：`{ postId }` 删除帖子及其关联悬赏/资源/评论（关联资源的购买与评价一并移除），共享状态 version +1。其他客户端下次 PUT 会收到 409 并刷新。
- `POST /api/admin/users/ban`：`{ userId }` 封禁账号；封禁后不能登录，已登录 token 调接口也返回 403。
- `POST /api/admin/users/unban`：`{ userId }` 解封。

## 限流

内存限流（单实例）：登录 10 次/10 分钟/IP、注册 5 次/小时/IP、举报 20 次/小时/IP、管理员接口 30 次/10 分钟/IP，超限返回 429。多实例部署时需换共享存储。

## 初始播种与已知限制

- 第一个用户在共享状态为空时可上传种子状态，但有规模上限：社区 ≤20、用户 ≤50、帖子 ≤100、悬赏/资源各 ≤50、购买/评价/账本/消息各 ≤100；所有帖子/悬赏/资源必须 `isSeed=true`；钱包余额 ≤1000、冻结 ≤100。超出会被拒绝。
- 普通用户不能新建社区、不能新增假用户、不能删除或改写既有内容；客户端“恢复内测初始数据”上传后不能覆盖共享数据（钱包不一致时整次 PUT 被拒绝）。
- 每日奖励按 Asia/Shanghai 日期校验，+20 瓜子；测试充值只接受 60/300/680/1280 档位。两者仍是模拟货币。
- 悬赏采纳只扣发布者冻结额，投稿人钱包不会自动到账（与当前客户端模拟结算一致）；资源购买也不给作者入账。接真实经济系统前需服务端记账改造。
- `schemaVersion` 必须为 4；`nextSeq` 以服务端 `max(旧值, 上传值)` 为准且有上限。

## 本地测试

```bash
cd server
npm test        # node --test stateGuard.test.js，不需要数据库
node --check index.js
```
