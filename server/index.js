/**
 * 瓜条社区后端（Render Web Service + Postgres）。
 *
 * 安全模型：客户端仍上传全量 AppState，但服务端通过 stateGuard 以数据库
 * 旧状态为准合并，只接受当前账号有权做的增量；PUT 带 baseVersion 做
 * 乐观并发控制，版本不一致返回 409 与最新状态。
 *
 * 接口：
 *   GET  /api/health
 *   POST /api/auth/register  { inviteCode, username, password(>=8), displayName? }
 *   POST /api/auth/login     { username, password }
 *   GET  /api/me
 *   GET  /api/state          -> { state, version }
 *   PUT  /api/state          { state, baseVersion } -> { state, version } / 409
 *   POST /api/report         { targetType, targetId, reason }
 *   POST /api/admin/invites          生成邀请码（x-admin-token）
 *   POST /api/admin/invites/revoke   撤销邀请码 { code }
 *   GET  /api/admin/reports          查看举报
 *   POST /api/admin/posts/delete     删除帖子 { postId }
 *   POST /api/admin/users/ban        封禁账号 { userId }
 *   POST /api/admin/users/unban      解封账号 { userId }
 */
import http from "node:http";
import crypto from "node:crypto";
import { promisify } from "node:util";
import pg from "pg";
import { guardedTransition, defaultOverlay } from "./stateGuard.js";

const { Pool } = pg;
const scrypt = promisify(crypto.scrypt);

const PORT = Number(process.env.PORT || 3000);
const DATABASE_URL = process.env.DATABASE_URL || "";
const JWT_SECRET = process.env.JWT_SECRET || "";
const ADMIN_TOKEN = process.env.ADMIN_TOKEN || "";
const CORS_ORIGIN = process.env.CORS_ORIGIN || "https://mazhenzhou1996.github.io";
const INVITE_CODES = (process.env.INVITE_CODES || "")
  .split(",")
  .map((s) => s.trim())
  .filter(Boolean);
const INVITE_MAX_USES = Number(process.env.INVITE_MAX_USES || 100);
// 曾经写死在公开仓库里的邀请码：除非运维在环境变量里显式重新启用，
// 启动时一律从 invites 表撤销。
const LEGACY_PUBLIC_INVITE_CODE = "GUATIAO-VIP";
const LEGACY_DEV_JWT_SECRET = "guatiao-dev-secret-change-me";
const BODY_LIMIT = 2 * 1024 * 1024;
// 最新版本信息：发布新版本时同步更新这里，或在 Netlify 环境变量中覆盖。
const LATEST_APP_VERSION = {
  versionName: process.env.LATEST_APP_VERSION || "2.1.8",
  versionCode: Number(process.env.LATEST_APP_VERSION_CODE || 29),
  apkUrl: process.env.LATEST_APP_APK_URL || "https://github.com/mazhenzhou1996/guatiao/releases/download/v2.1.8/guatiao-v2.1.8.apk",
  notes: process.env.LATEST_APP_NOTES || "帖子详情页右下角新增红色删除按钮，点击后弹出确认框，确认后删除帖子并同步清理服务端数据。",
};

// 内容清理：全站只保留这一条帖子，其余测试帖与静态演示帖移入删除墓碑，防止旧客户端回传复活。
const SURVIVING_POST_ID = "p_u_785e6092dd_4001_f6f9986abc";
const SURVIVING_POST_TITLE = "如何办理移动大流量卡？";
const CONTENT_RESET_VERSION = 2;

if (!DATABASE_URL) {
  console.error("DATABASE_URL is required");
  process.exit(1);
}
if (!JWT_SECRET || JWT_SECRET === LEGACY_DEV_JWT_SECRET || JWT_SECRET.length < 16) {
  console.error("JWT_SECRET is required, must be at least 16 characters and must not be the old dev default");
  process.exit(1);
}
if (!Number.isInteger(INVITE_MAX_USES) || INVITE_MAX_USES < 1 || INVITE_MAX_USES > 10000) {
  console.error("INVITE_MAX_USES must be an integer between 1 and 10000");
  process.exit(1);
}
if (!ADMIN_TOKEN) {
  console.warn("ADMIN_TOKEN is not set: admin endpoints are disabled");
}
if (!INVITE_CODES.length) {
  console.warn("INVITE_CODES is not set: no new invite codes will be seeded; registration only works with existing unrevoked codes");
}

function databaseSsl() {
  if (process.env.DATABASE_SSL === "false") return false;
  try {
    const url = new URL(DATABASE_URL);
    // Render 内网连接串的主机名不含点，走私有网络，不做公网 TLS 校验。
    if (!url.hostname.includes(".") || url.searchParams.get("sslmode") === "disable") {
      return false;
    }
  } catch {
    // 连接串格式异常时交给 pg 报错，这里按默认 TLS 处理。
  }
  return { rejectUnauthorized: process.env.DATABASE_SSL_REJECT_UNAUTHORIZED !== "false" };
}

const pool = new Pool({
  connectionString: DATABASE_URL,
  ssl: databaseSsl(),
  max: process.env.VERCEL ? 1 : 5,
});

const SCHEMA_SQL = `
CREATE TABLE IF NOT EXISTS app_state (
  id INTEGER PRIMARY KEY,
  data JSONB NOT NULL,
  updated_at BIGINT NOT NULL,
  version BIGINT NOT NULL DEFAULT 0
);
ALTER TABLE app_state ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;
CREATE TABLE IF NOT EXISTS accounts (
  id TEXT PRIMARY KEY,
  username TEXT NOT NULL,
  username_lower TEXT NOT NULL UNIQUE,
  password_hash TEXT NOT NULL,
  display_name TEXT NOT NULL,
  invite_code TEXT,
  created_at BIGINT NOT NULL,
  banned BOOLEAN NOT NULL DEFAULT FALSE
);
ALTER TABLE accounts ADD COLUMN IF NOT EXISTS banned BOOLEAN NOT NULL DEFAULT FALSE;
CREATE TABLE IF NOT EXISTS invites (
  code TEXT PRIMARY KEY,
  max_uses INTEGER NOT NULL DEFAULT 1,
  uses INTEGER NOT NULL DEFAULT 0,
  created_at BIGINT NOT NULL
);
CREATE TABLE IF NOT EXISTS overlays (
  user_id TEXT PRIMARY KEY,
  data JSONB NOT NULL DEFAULT '{}'::jsonb,
  updated_at BIGINT NOT NULL
);
CREATE TABLE IF NOT EXISTS reports (
  id BIGSERIAL PRIMARY KEY,
  reporter_id TEXT,
  target_type TEXT,
  target_id TEXT,
  reason TEXT,
  created_at BIGINT NOT NULL,
  resolved BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE TABLE IF NOT EXISTS notifications (
  id BIGSERIAL PRIMARY KEY,
  user_id TEXT NOT NULL,
  actor_name TEXT,
  type TEXT NOT NULL,
  title TEXT NOT NULL,
  body TEXT NOT NULL,
  post_id TEXT,
  created_at BIGINT NOT NULL,
  read BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE INDEX IF NOT EXISTS idx_notifications_user ON notifications(user_id, id DESC);
`;

async function initDb() {
  await pool.query(SCHEMA_SQL);
  for (const code of INVITE_CODES) {
    await pool.query(
      "INSERT INTO invites(code, max_uses, uses, created_at) VALUES($1,$2,0,$3) ON CONFLICT (code) DO NOTHING",
      [code, INVITE_MAX_USES, Date.now()]
    );
  }
  if (!INVITE_CODES.includes(LEGACY_PUBLIC_INVITE_CODE)) {
    await pool.query("DELETE FROM invites WHERE code=$1", [LEGACY_PUBLIC_INVITE_CODE]);
  }
}

function corsHeaders(req) {
  const origin = req.headers.origin;
  const headers = {
    "access-control-allow-headers": "content-type, authorization, x-admin-token",
    "access-control-allow-methods": "GET,POST,PUT,OPTIONS",
    vary: "Origin",
  };
  // 无 Origin 的 Android 原生请求不受 CORS 影响；浏览器只放行配置的来源。
  if (!origin || origin === CORS_ORIGIN) {
    headers["access-control-allow-origin"] = origin || CORS_ORIGIN;
  }
  return headers;
}

function json(req, res, status, body) {
  const data = JSON.stringify(body);
  res.writeHead(status, {
    "content-type": "application/json; charset=utf-8",
    "cache-control": "no-store",
    ...corsHeaders(req),
  });
  res.end(data);
}

async function readBody(req, limit = BODY_LIMIT) {
  const chunks = [];
  let size = 0;
  for await (const chunk of req) {
    size += chunk.length;
    if (size > limit) {
      const error = new Error("内容过大");
      error.status = 413;
      throw error;
    }
    chunks.push(chunk);
  }
  if (!chunks.length) return {};
  try {
    return JSON.parse(Buffer.concat(chunks).toString("utf8"));
  } catch {
    const error = new Error("请求体不是合法 JSON");
    error.status = 400;
    throw error;
  }
}

// 内存限流：IP + 路径。单实例内测足够；多实例部署时需换共享存储。
const rateBuckets = new Map();
function clientIp(req) {
  const forwarded = String(req.headers["x-forwarded-for"] || "").split(",")[0].trim();
  return forwarded || req.socket.remoteAddress || "unknown";
}
function rateLimited(req, path, limit, windowMs) {
  const now = Date.now();
  if (rateBuckets.size > 10000) {
    for (const [key, bucket] of rateBuckets) {
      if (bucket.resetAt <= now) rateBuckets.delete(key);
    }
  }
  const key = `${clientIp(req)}\n${path}`;
  let bucket = rateBuckets.get(key);
  if (!bucket || bucket.resetAt <= now) {
    bucket = { count: 0, resetAt: now + windowMs };
    rateBuckets.set(key, bucket);
  }
  bucket.count += 1;
  return bucket.count > limit;
}
const RATE_LIMITS = [
  { match: (path) => path === "/api/auth/login", limit: 10, windowMs: 10 * 60 * 1000 },
  { match: (path) => path === "/api/auth/register", limit: 5, windowMs: 60 * 60 * 1000 },
  { match: (path) => path === "/api/report", limit: 20, windowMs: 60 * 60 * 1000 },
  { match: (path) => path.startsWith("/api/admin/"), limit: 30, windowMs: 10 * 60 * 1000 },
];

async function hashPassword(password) {
  const salt = crypto.randomBytes(16).toString("hex");
  const hash = (await scrypt(password, salt, 64)).toString("hex");
  return `${salt}:${hash}`;
}

async function verifyPassword(password, stored) {
  const [salt, hash] = String(stored || "").split(":");
  if (!salt || !hash) return false;
  const test = await scrypt(password, salt, 64);
  const expected = Buffer.from(hash, "hex");
  return expected.length === test.length && crypto.timingSafeEqual(expected, test);
}

function signToken(uid) {
  const payload = Buffer.from(JSON.stringify({ uid, exp: Date.now() + 30 * 24 * 3600 * 1000 })).toString("base64url");
  const sig = crypto.createHmac("sha256", JWT_SECRET).update(payload).digest("base64url");
  return `${payload}.${sig}`;
}

function verifyToken(token) {
  try {
    const [payload, sig] = String(token || "").split(".");
    if (!payload || !sig) return null;
    const expected = crypto.createHmac("sha256", JWT_SECRET).update(payload).digest("base64url");
    const a = Buffer.from(sig);
    const b = Buffer.from(expected);
    if (a.length !== b.length || !crypto.timingSafeEqual(a, b)) return null;
    const data = JSON.parse(Buffer.from(payload, "base64url").toString("utf8"));
    if (!data.uid || !data.exp || data.exp < Date.now()) return null;
    return data.uid;
  } catch {
    return null;
  }
}

async function authAccount(req) {
  const header = req.headers.authorization || "";
  const token = header.startsWith("Bearer ") ? header.slice(7) : "";
  const uid = verifyToken(token);
  if (!uid) return null;
  const r = await pool.query(
    "SELECT id, username, display_name, invite_code, created_at, banned FROM accounts WHERE id=$1",
    [uid]
  );
  return r.rows[0] || null;
}

function isAdmin(req) {
  if (!ADMIN_TOKEN) return false;
  const provided = Buffer.from(String(req.headers["x-admin-token"] || ""));
  const expected = Buffer.from(ADMIN_TOKEN);
  return provided.length === expected.length && crypto.timingSafeEqual(provided, expected);
}

function mergeState(shared, overlay) {
  const o = { ...defaultOverlay(), ...(overlay || {}) };
  const liked = new Set(o.likedPosts || []);
  const fav = new Set(o.favPosts || []);
  const likedC = new Set(o.likedComments || []);
  return {
    ...shared,
    posts: (shared.posts || []).map((p) => ({
      ...p,
      likedByMe: liked.has(p.id),
      favoritedByMe: fav.has(p.id),
      comments: (p.comments || []).map((c) => ({ ...c, likedByMe: likedC.has(c.id) })),
    })),
    followedUserIds: o.followedUserIds || [],
    joinedCommunityIds: o.joinedCommunityIds || [],
    wallet: o.wallet || defaultOverlay().wallet,
    ledger: o.ledger || [],
    messages: o.messages || [],
  };
}

function validateUsername(raw) {
  const name = String(raw || "").trim();
  if (!/^[a-zA-Z0-9_\u4e00-\u9fa5]{2,20}$/.test(name)) return null;
  return name;
}

async function handleRegister(req, res) {
  const body = await readBody(req);
  const inviteCode = String(body.inviteCode || "").trim();
  const username = validateUsername(body.username);
  const password = String(body.password || "");
  const displayName = String(body.displayName || "").trim() || username;
  if (!inviteCode) return json(req, res, 400, { error: "请输入邀请码" });
  if (!username) return json(req, res, 400, { error: "账号需为 2-20 位中文、字母、数字或下划线" });
  if (displayName.length > 40) return json(req, res, 400, { error: "昵称不能超过 40 个字" });
  if (password.length < 8) return json(req, res, 400, { error: "密码至少 8 位" });
  const passwordHash = await hashPassword(password);

  const client = await pool.connect();
  try {
    await client.query("BEGIN");
    const inv = await client.query("SELECT * FROM invites WHERE code=$1 FOR UPDATE", [inviteCode]);
    if (!inv.rows.length) {
      await client.query("ROLLBACK");
      return json(req, res, 400, { error: "邀请码无效" });
    }
    if (inv.rows[0].uses >= inv.rows[0].max_uses) {
      await client.query("ROLLBACK");
      return json(req, res, 400, { error: "邀请码使用次数已满" });
    }
    const exists = await client.query("SELECT 1 FROM accounts WHERE username_lower=$1", [username.toLowerCase()]);
    if (exists.rows.length) {
      await client.query("ROLLBACK");
      return json(req, res, 409, { error: "账号已存在" });
    }
    const id = "u_" + crypto.randomBytes(5).toString("hex");
    const now = Date.now();
    await client.query(
      "INSERT INTO accounts(id, username, username_lower, password_hash, display_name, invite_code, created_at) VALUES($1,$2,$3,$4,$5,$6,$7)",
      [id, username, username.toLowerCase(), passwordHash, displayName, inviteCode, now]
    );
    await client.query("UPDATE invites SET uses = uses + 1 WHERE code=$1", [inviteCode]);
    await client.query("COMMIT");
    return json(req, res, 200, {
      token: signToken(id),
      user: { id, username, displayName, inviteCode, createdAt: now },
    });
  } catch (e) {
    await client.query("ROLLBACK").catch(() => {});
    throw e;
  } finally {
    client.release();
  }
}

async function handleLogin(req, res) {
  const body = await readBody(req);
  const username = String(body.username || "").trim().toLowerCase();
  const password = String(body.password || "");
  if (!username || !password) return json(req, res, 400, { error: "请输入账号和密码" });
  const r = await pool.query("SELECT * FROM accounts WHERE username_lower=$1", [username]);
  const account = r.rows[0];
  if (!account || !(await verifyPassword(password, account.password_hash))) {
    return json(req, res, 401, { error: "账号或密码错误" });
  }
  if (account.banned) return json(req, res, 403, { error: "账号已被封禁" });
  return json(req, res, 200, {
    token: signToken(account.id),
    user: {
      id: account.id,
      username: account.username,
      displayName: account.display_name,
      inviteCode: account.invite_code,
      createdAt: Number(account.created_at),
    },
  });
}

async function handleGetState(req, res, account) {
  const st = await pool.query("SELECT data, version FROM app_state WHERE id=1");
  if (!st.rows.length) return json(req, res, 200, { state: null, version: 0 });
  const ov = await pool.query("SELECT data FROM overlays WHERE user_id=$1", [account.id]);
  const merged = mergeState(st.rows[0].data, ov.rows[0]?.data || {});
  return json(req, res, 200, { state: merged, version: Number(st.rows[0].version) });
}

async function notifyIfRealUser(client, userId, actorId, actorName, type, title, body, postId) {
  if (!userId || userId === actorId || !userId.startsWith("u_")) return;
  const real = await client.query("SELECT 1 FROM accounts WHERE id=$1", [userId]);
  if (!real.rows.length) return;
  await client.query(
    "INSERT INTO notifications(user_id, actor_name, type, title, body, post_id, created_at) VALUES($1,$2,$3,$4,$5,$6,$7)",
    [userId, actorName, type, title, String(body || "").slice(0, 300), postId || null, Date.now()]
  );
}

/** 基于服务端合并后的状态 diff：新评论、新点赞、新收藏 -> 给内容作者生成通知。 */
async function diffAndNotify(client, oldShared, oldOverlay, newShared, newOverlay, account) {
  const actorName = account.display_name || account.username;
  const oldPosts = new Map((oldShared?.posts || []).map((p) => [p.id, p]));
  const oldComments = new Map();
  for (const p of oldShared?.posts || []) for (const c of p.comments || []) oldComments.set(c.id, { ...c, post: p });

  for (const p of newShared.posts || []) {
    const oldP = oldPosts.get(p.id);
    const oldCommentIds = new Set((oldP?.comments || []).map((c) => c.id));
    for (const c of p.comments || []) {
      if (oldCommentIds.has(c.id) || c.authorId !== account.id) continue;
      await notifyIfRealUser(
        client, p.authorId, account.id, actorName, "comment",
        "有人评论了你的帖子", `${actorName}：${String(c.content || "").slice(0, 80)}`, p.id
      );
    }
    if (oldP) {
      const oldLiked = new Set(oldOverlay.likedPosts || []);
      const oldFav = new Set(oldOverlay.favPosts || []);
      if ((newOverlay.likedPosts || []).includes(p.id) && !oldLiked.has(p.id)) {
        await notifyIfRealUser(client, p.authorId, account.id, actorName, "like", "有人赞了你的帖子", `${actorName} 赞了《${p.title}》`, p.id);
      }
      if ((newOverlay.favPosts || []).includes(p.id) && !oldFav.has(p.id)) {
        await notifyIfRealUser(client, p.authorId, account.id, actorName, "favorite", "有人收藏了你的帖子", `${actorName} 收藏了《${p.title}》`, p.id);
      }
    }
  }
  const oldLikedC = new Set(oldOverlay.likedComments || []);
  for (const cid of newOverlay.likedComments || []) {
    if (oldLikedC.has(cid)) continue;
    const info = oldComments.get(cid);
    if (!info) continue;
    await notifyIfRealUser(
      client, info.authorId, account.id, actorName, "comment_like",
      "有人赞了你的评论", `${actorName} 赞了你的评论：${String(info.content || "").slice(0, 60)}`, info.post?.id
    );
  }
}

async function handlePutState(req, res, account) {
  const body = await readBody(req);
  const state = body.state;
  if (!state || typeof state !== "object") return json(req, res, 400, { error: "state is required" });
  const baseVersion = body.baseVersion;
  const client = await pool.connect();
  try {
    await client.query("BEGIN");
    const oldSt = await client.query("SELECT data, version FROM app_state WHERE id=1 FOR UPDATE");
    const oldOv = await client.query("SELECT data FROM overlays WHERE user_id=$1", [account.id]);
    const oldShared = oldSt.rows[0]?.data || null;
    const oldVersion = oldSt.rows.length ? Number(oldSt.rows[0].version) : 0;
    const oldOverlay = oldOv.rows[0]?.data || {};

    const versionOk = oldShared == null
      ? baseVersion == null || baseVersion === 0
      : baseVersion === oldVersion;
    if (!versionOk) {
      await client.query("ROLLBACK");
      return json(req, res, 409, {
        error: "状态已更新，请刷新后重试",
        state: oldShared ? mergeState(oldShared, oldOverlay) : null,
        version: oldVersion,
      });
    }

    let guarded;
    try {
      guarded = guardedTransition({
        oldShared,
        oldOverlay,
        proposedState: state,
        account,
        now: Date.now(),
      });
    } catch (e) {
      await client.query("ROLLBACK");
      return json(req, res, e.status || 400, { error: e.message || "状态校验失败" });
    }
    const { shared, overlay } = guarded;
    const newVersion = oldVersion + 1;
    await client.query(
      `INSERT INTO app_state(id, data, updated_at, version) VALUES(1,$1,$2,$3)
       ON CONFLICT (id) DO UPDATE SET data=EXCLUDED.data, updated_at=EXCLUDED.updated_at, version=EXCLUDED.version`,
      [JSON.stringify(shared), Date.now(), newVersion]
    );
    await client.query(
      "INSERT INTO overlays(user_id, data, updated_at) VALUES($1,$2,$3) ON CONFLICT (user_id) DO UPDATE SET data=EXCLUDED.data, updated_at=EXCLUDED.updated_at",
      [account.id, JSON.stringify(overlay), Date.now()]
    );
    if (oldShared) {
      const oldDeleted = new Set(Array.isArray(oldShared.deletedPostIds) ? oldShared.deletedPostIds : []);
      const newlyDeleted = (Array.isArray(shared.deletedPostIds) ? shared.deletedPostIds : [])
        .filter((id) => !oldDeleted.has(id));
      if (newlyDeleted.length) {
        await client.query("DELETE FROM notifications WHERE post_id = ANY($1::text[])", [newlyDeleted]);
      }
      await diffAndNotify(client, oldShared, oldOverlay, shared, overlay, account);
    }
    await client.query("COMMIT");
    return json(req, res, 200, { state: mergeState(shared, overlay), version: newVersion });
  } catch (e) {
    await client.query("ROLLBACK").catch(() => {});
    throw e;
  } finally {
    client.release();
  }
}

async function handleAdminDeletePost(req, res) {
  const body = await readBody(req);
  const postId = String(body.postId || "");
  if (!postId) return json(req, res, 400, { error: "postId is required" });
  const client = await pool.connect();
  try {
    await client.query("BEGIN");
    const st = await client.query("SELECT data, version FROM app_state WHERE id=1 FOR UPDATE");
    if (!st.rows.length) {
      await client.query("ROLLBACK");
      return json(req, res, 404, { error: "共享状态不存在" });
    }
    const shared = st.rows[0].data;
    const posts = shared.posts || [];
    if (!posts.some((p) => p.id === postId)) {
      await client.query("ROLLBACK");
      return json(req, res, 404, { error: "帖子不存在" });
    }
    const removedResourceIds = new Set((shared.resources || []).filter((r) => r.postId === postId).map((r) => r.id));
    shared.posts = posts.filter((p) => p.id !== postId);
    shared.bounties = (shared.bounties || []).filter((b) => b.postId !== postId);
    shared.resources = (shared.resources || []).filter((r) => r.postId !== postId);
    shared.purchases = (shared.purchases || []).filter((p) => !removedResourceIds.has(p.resourceId));
    shared.reviews = (shared.reviews || []).filter((r) => !removedResourceIds.has(r.resourceId));
    const newVersion = Number(st.rows[0].version) + 1;
    await client.query(
      "UPDATE app_state SET data=$1, updated_at=$2, version=$3 WHERE id=1",
      [JSON.stringify(shared), Date.now(), newVersion]
    );
    await client.query("COMMIT");
    return json(req, res, 200, { ok: true, postId, version: newVersion });
  } catch (e) {
    await client.query("ROLLBACK").catch(() => {});
    throw e;
  } finally {
    client.release();
  }
}

async function resetPostsToSingle() {
  const client = await pool.connect();
  try {
    await client.query("BEGIN");
    const st = await client.query("SELECT data, version FROM app_state WHERE id=1 FOR UPDATE");
    if (!st.rows.length) {
      await client.query("COMMIT");
      return;
    }
    const shared = st.rows[0].data || {};
    if (Number(shared.contentResetVersion || 0) >= CONTENT_RESET_VERSION) {
      await client.query("COMMIT");
      return;
    }
    const oldPosts = Array.isArray(shared.posts) ? shared.posts : [];
    const kept = oldPosts.find((p) => p && (p.id === SURVIVING_POST_ID || p.title === SURVIVING_POST_TITLE));
    const keptPostIds = new Set(kept ? [kept.id] : []);
    const keptResources = (shared.resources || []).filter((r) => keptPostIds.has(r.postId));
    const keptResourceIds = new Set(keptResources.map((r) => r.id));
    const removedPostIds = oldPosts.filter((p) => !keptPostIds.has(p.id)).map((p) => p.id);
    const removedResourceIds = (shared.resources || []).filter((r) => !keptResourceIds.has(r.id)).map((r) => r.id);
    const removedBountyIds = (shared.bounties || []).filter((b) => !keptPostIds.has(b.postId)).map((b) => b.id);
    shared.deletedPostIds = Array.from(new Set([
      ...(Array.isArray(shared.deletedPostIds) ? shared.deletedPostIds : []),
      ...removedPostIds,
      ...removedResourceIds,
      ...removedBountyIds,
    ]));
    shared.posts = kept ? [kept] : [];
    shared.bounties = (shared.bounties || []).filter((b) => keptPostIds.has(b.postId));
    shared.resources = keptResources;
    shared.purchases = (shared.purchases || []).filter((p) => keptResourceIds.has(p.resourceId));
    shared.reviews = (shared.reviews || []).filter((r) => keptResourceIds.has(r.resourceId));
    shared.contentResetVersion = CONTENT_RESET_VERSION;
    const newVersion = Number(st.rows[0].version) + 1;
    await client.query(
      "UPDATE app_state SET data=$1, updated_at=$2, version=$3 WHERE id=1",
      [JSON.stringify(shared), Date.now(), newVersion]
    );
    await client.query("DELETE FROM notifications WHERE post_id IS NOT NULL AND NOT (post_id = ANY($1::text[]))", [[...keptPostIds]]);
    await client.query("COMMIT");
  } catch (e) {
    await client.query("ROLLBACK").catch(() => {});
    throw e;
  } finally {
    client.release();
  }
}

let initPromise = null;
function ensureInit() {
  if (!initPromise) initPromise = initDb().then(resetPostsToSingle);
  return initPromise;
}

export default async function handler(req, res) {
  try {
    const url = new URL(req.url, "http://localhost");
    const path = url.pathname;

    if (req.method === "OPTIONS") {
      res.writeHead(204, corsHeaders(req));
      return res.end();
    }

    const rateRule = RATE_LIMITS.find((rule) => rule.match(path));
    if (rateRule && rateLimited(req, path, rateRule.limit, rateRule.windowMs)) {
      return json(req, res, 429, { error: "请求过于频繁，请稍后再试" });
    }

    if (req.method === "GET" && path === "/api/health") {
      return json(req, res, 200, { ok: true, time: Date.now() });
    }
    if (req.method === "GET" && path === "/api/version") {
      return json(req, res, 200, LATEST_APP_VERSION);
    }
    await ensureInit();
    if (req.method === "POST" && path === "/api/auth/register") return await handleRegister(req, res);
    if (req.method === "POST" && path === "/api/auth/login") return await handleLogin(req, res);

    if (path.startsWith("/api/admin/")) {
      if (!isAdmin(req)) return json(req, res, 403, { error: "forbidden" });
      if (req.method === "POST" && path === "/api/admin/invites") {
        const body = await readBody(req);
        const code = String(body.code || ("GT" + crypto.randomBytes(4).toString("hex").toUpperCase())).trim();
        const maxUses = Number(body.maxUses || 1);
        if (!code || code.length > 80 || !Number.isInteger(maxUses) || maxUses < 1 || maxUses > 10000) {
          return json(req, res, 400, { error: "邀请码或次数不合法" });
        }
        await pool.query(
          "INSERT INTO invites(code, max_uses, uses, created_at) VALUES($1,$2,0,$3) ON CONFLICT (code) DO UPDATE SET max_uses=EXCLUDED.max_uses",
          [code, maxUses, Date.now()]
        );
        return json(req, res, 200, { code, maxUses });
      }
      if (req.method === "POST" && path === "/api/admin/invites/revoke") {
        const body = await readBody(req);
        const code = String(body.code || "").trim();
        if (!code) return json(req, res, 400, { error: "code is required" });
        const r = await pool.query("DELETE FROM invites WHERE code=$1", [code]);
        return json(req, res, 200, { ok: true, code, revoked: r.rowCount > 0 });
      }
      if (req.method === "GET" && path === "/api/admin/reports") {
        const r = await pool.query("SELECT * FROM reports ORDER BY id DESC LIMIT 200");
        return json(req, res, 200, { reports: r.rows });
      }
      if (req.method === "POST" && path === "/api/admin/posts/delete") {
        return await handleAdminDeletePost(req, res);
      }
      if (req.method === "POST" && (path === "/api/admin/users/ban" || path === "/api/admin/users/unban")) {
        const body = await readBody(req);
        const userId = String(body.userId || "");
        if (!userId) return json(req, res, 400, { error: "userId is required" });
        const banned = path.endsWith("/ban");
        const r = await pool.query("UPDATE accounts SET banned=$1 WHERE id=$2", [banned, userId]);
        if (!r.rowCount) return json(req, res, 404, { error: "账号不存在" });
        return json(req, res, 200, { ok: true, userId, banned });
      }
      return json(req, res, 404, { error: "not found" });
    }

    const account = await authAccount(req);
    if (!account) return json(req, res, 401, { error: "请先登录" });
    if (account.banned) return json(req, res, 403, { error: "账号已被封禁" });

    if (req.method === "GET" && path === "/api/me") {
      return json(req, res, 200, {
        user: {
          id: account.id,
          username: account.username,
          displayName: account.display_name,
          inviteCode: account.invite_code,
          createdAt: Number(account.created_at),
        },
      });
    }
    if (req.method === "GET" && path === "/api/state") return await handleGetState(req, res, account);
    if (req.method === "GET" && path === "/api/notifications") {
      const r = await pool.query(
        "SELECT id, type, title, body, post_id, created_at, read FROM notifications WHERE user_id=$1 ORDER BY id DESC LIMIT 50",
        [account.id]
      );
      return json(req, res, 200, {
        items: r.rows.map((row) => ({
          id: Number(row.id),
          type: row.type,
          title: row.title,
          body: row.body,
          postId: row.post_id,
          createdAt: Number(row.created_at),
          read: row.read,
        })),
        latestId: r.rows.length ? Number(r.rows[0].id) : 0,
      });
    }
    if (req.method === "POST" && path === "/api/notifications/read") {
      const body = await readBody(req);
      const ids = Array.isArray(body.ids) ? body.ids.map(Number).filter(Number.isFinite) : [];
      if (ids.length) {
        await pool.query("UPDATE notifications SET read=TRUE WHERE user_id=$1 AND id = ANY($2::bigint[])", [account.id, ids]);
      } else {
        await pool.query("UPDATE notifications SET read=TRUE WHERE user_id=$1", [account.id]);
      }
      return json(req, res, 200, { ok: true });
    }
    if (req.method === "PUT" && path === "/api/state") return await handlePutState(req, res, account);
    if (req.method === "POST" && path === "/api/report") {
      const body = await readBody(req);
      await pool.query(
        "INSERT INTO reports(reporter_id, target_type, target_id, reason, created_at) VALUES($1,$2,$3,$4,$5)",
        [account.id, String(body.targetType || "").slice(0, 40), String(body.targetId || "").slice(0, 80), String(body.reason || "").slice(0, 500), Date.now()]
      );
      return json(req, res, 200, { ok: true });
    }
    return json(req, res, 404, { error: "not found" });
  } catch (e) {
    console.error(e);
    if (e.status) return json(req, res, e.status, { error: e.message });
    return json(req, res, 500, { error: "服务器开小差了，请稍后再试" });
  }
}

const isMainModule =
  process.argv[1] && import.meta.url === new URL(`file://${process.argv[1]}`).href;
if (isMainModule) {
  const server = http.createServer(handler);
  ensureInit()
    .then(() => server.listen(PORT, "0.0.0.0", () => console.log(`guatiao server listening on ${PORT}`)))
    .catch((e) => {
      console.error("initDb failed", e);
      process.exit(1);
    });
}
