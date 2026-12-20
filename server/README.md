# 瓜条社区后端（Render + Prisma Postgres）

## 部署方式
1. 在 Render 新建 Blueprint，选择本仓库，Render 会读取根目录的 `render.yaml`，服务名 `guatiao-api`，区域新加坡，免费计划。
2. 在 Render 服务环境变量中填写：
   - `DATABASE_URL`：Prisma Postgres 提供的连接串（`postgres://...`，需包含 `sslmode=require`）
   - `ADMIN_TOKEN`：自行设置一个管理密钥
   - `INVITE_CODES`：默认邀请码（默认 `GUATIAO-VIP`，默认可用 100 次）
3. 部署完成后地址为 `https://guatiao-api.onrender.com`，`/api/health` 返回 `{"ok":true}`。

## 接口
- `POST /api/auth/register`：`{ inviteCode, username, password, displayName? }`
- `POST /api/auth/login`：`{ username, password }`
- `GET /api/state` / `PUT /api/state`：社区共享状态 + 个人覆盖数据
- `POST /api/report`
- `POST /api/admin/invites`：请求头 `x-admin-token`，生成邀请码