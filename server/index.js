/**
 * 瓜条社区后端（Render Web Service + Prisma Postgres）。
 *
 * 接口：
 *   GET  /api/health
 *   POST /api/auth/register  { inviteCode, username, password, displayName? }
 *   POST /api/auth/login     { username, password }
 *   GET  /api/me
 *   GET  /api/state          拉取社区全量状态（已合并当前用户的点赞/收藏/关注/加入等个人覆盖）
 *   PUT  /api/state          上传客户端最新全量状态，服务端拆分为共享状态 + 个人覆盖
 *   POST /api/report         { targetType, targetId, reason }
 *   POST /api/admin/invites  管理员生成邀请码（请求头 x-admin-token）
 *   GET  /api/admin/reports  管理员查看举报（请求头 x-admin-token）
 */
import http from "node:http";
import crypto from "node:crypto";
import pg from "pg";

const { Pool } = pg;

const PORT = Number(process.env.PORT || 3000);
const DATABASE_URL = process.env.DATABASE_URL || "";
const JWT_SECRET = process.env.JWT_SECRET || "guatiao-dev-secret-change-me";
const ADMIN_TOKEN = process.env.ADMIN_TOKEN || "";
const DEFAULT_INVITE_CODES = (process.env.INVITE_CODES || "GUATIAO-VIP")
  .split(",")
  .map((s) => s.trim())
  .filter(Boolean);
const DEFAULT_INVITE_MAX_USES = Number(process.env.INVITE_MAX_USES || 100);

if (!DATABASE_URL) {
  console.error("DATABASE_URL is required");
  process.exit(1);
}

const pool = new Pool({
  connectionString: DATABASE_URL,
  ssl: { rejectUnauthorized: false },
  max: 5,
});

const SCHEMA_SQL = `
CREATE TABLE IF NOT EXISTS app_state (
  id INTEGER PRIMARY KEY,
  data JSONB NOT NULL,
  updated_at BIGINT NOT NULL
);
CREATE TABLE IF NOT EXISTS accounts (
  id TEXT PRIMARY KEY,
  username TEXT NOT NULL,
  username_lower TEXT NOT NULL UNIQUE,
  password_hash TEXT NOT NULL,
  display_name TEXT NOT NULL,
  invite_code TEXT,
  created_at BIGINT NOT NULL
);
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
`;

async function initDb() {
  await pool.query(SCHEMA_SQL);
  for (const code of DEFAULT_INVITE_CODES) {
    await pool.query(
      "INSERT INTO invites(code, max_uses, uses, created_at) VALUES($1,$2,0,$3) ON CONFLICT (code) DO NOTHING",
      [code, DEFAULT_INVITE_MAX_USES, Date.now()]
    );
  }
}

function json(res, status, body) {
  const data = JSON.stringify(body);
  res.writeHead(status, {
    "content-type": "application/json; charset=utf-8",
    "access-control-allow-origin": "*",
    "access-control-allow-headers": "content-type, authorization, x-admin-token",
    "access-control-allow-methods": "GET,POST,PUT,OPTIONS",
    "cache-control": "no-store",
  });
  res.end(data);
}

async function readBody(req, limit = 8 * 1024 * 1024) {
  const chunks = [];
  let size = 0;
  for await (const chunk of req) {
    size += chunk.length;
    if (size > limit) throw new Error("BODY_TOO_LARGE");
    chunks.push(chunk);
  }
  if (!chunks.length) return {};
  return JSON.parse(Buffer.concat(chunks).toString("utf8"));
}

function hashPassword(password) {
  const salt = crypto.randomBytes(16).toString("hex");
  const hash = crypto.scryptSync(password, salt, 64).toString("hex");
  return `${salt}:${hash}`;
}

function verifyPassword(password, stored) {
  const [salt, hash] = String(stored || "").split(":");
  if (!salt || !hash) return false;
  const test = crypto.scryptSync(password, salt, 64);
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
  const r = await pool.query("SELECT id, username, display_name, invite_code, created_at FROM accounts WHERE id=$1", [uid]);
  return r.rows[0] || null;
}

function defaultOverlay() {
  return {
    likedPosts: [],
    favPosts: [],
    likedComments: [],
    followedUserIds: [],
    joinedCommunityIds: [],
    wallet: { balance: 0, frozen: 0, lastRewardDate: null, streak: 0 },
    ledger: [],
    messages: [],
  };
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

function splitState(state, account) {
  const posts = state.posts || [];
  const likedPosts = [];
  const favPosts = [];
  const likedComments = [];
  const sharedPosts = posts.map((p) => {
    if (p.likedByMe) likedPosts.push(p.id);
    if (p.favoritedByMe) favPosts.push(p.id);
    return {
      ...p,
      likedByMe: false,
      favoritedByMe: false,
      comments: (p.comments || []).map((c) => {
        if (c.likedByMe) likedComments.push(c.id);
        return { ...c, likedByMe: false };
      }),
    };
  });
  let users = state.users || [];
  if (account && !users.some((u) => u.id === account.id)) {
    users = [
      ...users,
      {
        id: account.id,
        name: account.display_name || account.username,
        handle: "@" + account.username,
        bio: "瓜条社区用户",
        badge: "社区成员",
        followers: 0,
        following: 0,
        palette: 2,
        isTestData: false,
      },
    ];
  }
  return {
    shared: {
      ...state,
      users,
      posts: sharedPosts,
      followedUserIds: [],
      joinedCommunityIds: [],
      wallet: defaultOverlay().wallet,
      ledger: [],
      messages: [],
    },
    overlay: {
      likedPosts,
      favPosts,
      likedComments,
      followedUserIds: state.followedUserIds || [],
      joinedCommunityIds: state.joinedCommunityIds || [],
      wallet: state.wallet || defaultOverlay().wallet,
      ledger: state.ledger || [],
      messages: state.messages || [],
    },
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
  if (!inviteCode) return json(res, 400, { error: "请输入邀请码" });
  if (!username) return json(res, 400, { error: "账号需为 2-20 位中文、字母、数字或下划线" });
  if (password.length < 6) return json(res, 400, { error: "密码至少 6 位" });

  const client = await pool.connect();
  try {
    await client.query("BEGIN");
    const inv = await client.query("SELECT * FROM invites WHERE code=$1 FOR UPDATE", [inviteCode]);
    if (!inv.rows.length) {
      await client.query("ROLLBACK");
      return json(res, 400, { error: "邀请码无效" });
    }
    if (inv.rows[0].uses >= inv.rows[0].max_uses) {
      await client.query("ROLLBACK");
      return json(res, 400, { error: "邀请码使用次数已满" });
    }
    const exists = await client.query("SELECT 1 FROM accounts WHERE username_lower=$1", [username.toLowerCase()]);
    if (exists.rows.length) {
      await client.query("ROLLBACK");
      return json(res, 409, { error: "账号已存在" });
    }
    const id = "u_" + crypto.randomBytes(5).toString("hex");
    const now = Date.now();
    await client.query(
      "INSERT INTO accounts(id, username, username_lower, password_hash, display_name, invite_code, created_at) VALUES($1,$2,$3,$4,$5,$6,$7)",
      [id, username, username.toLowerCase(), hashPassword(password), displayName, inviteCode, now]
    );
    await client.query("UPDATE invites SET uses = uses + 1 WHERE code=$1", [inviteCode]);
    await client.query("COMMIT");
    return json(res, 200, {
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
  if (!username || !password) return json(res, 400, { error: "请输入账号和密码" });
  const r = await pool.query("SELECT * FROM accounts WHERE username_lower=$1", [username]);
  const account = r.rows[0];
  if (!account || !verifyPassword(password, account.password_hash)) {
    return json(res, 401, { error: "账号或密码错误" });
  }
  return json(res, 200, {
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

async function handleGetState(account, res) {
  const st = await pool.query("SELECT data FROM app_state WHERE id=1");
  if (!st.rows.length) return json(res, 200, { state: null });
  const ov = await pool.query("SELECT data FROM overlays WHERE user_id=$1", [account.id]);
  const merged = mergeState(st.rows[0].data, ov.rows[0]?.data || {});
  return json(res, 200, { state: merged });
}

async function handlePutState(req, res, account) {
  const body = await readBody(req);
  const state = body.state;
  if (!state || typeof state !== "object") return json(res, 400, { error: "state is required" });
  const { shared, overlay } = splitState(state, account);
  await pool.query(
    "INSERT INTO app_state(id, data, updated_at) VALUES(1,$1,$2) ON CONFLICT (id) DO UPDATE SET data=EXCLUDED.data, updated_at=EXCLUDED.updated_at",
    [JSON.stringify(shared), Date.now()]
  );
  await pool.query(
    "INSERT INTO overlays(user_id, data, updated_at) VALUES($1,$2,$3) ON CONFLICT (user_id) DO UPDATE SET data=EXCLUDED.data, updated_at=EXCLUDED.updated_at",
    [account.id, JSON.stringify(overlay), Date.now()]
  );
  return json(res, 200, { state: mergeState(shared, overlay) });
}

const server = http.createServer(async (req, res) => {
  try {
    if (req.method === "OPTIONS") {
      res.writeHead(204, {
        "access-control-allow-origin": "*",
        "access-control-allow-headers": "content-type, authorization, x-admin-token",
        "access-control-allow-methods": "GET,POST,PUT,OPTIONS",
      });
      return res.end();
    }
    const url = new URL(req.url, "http://localhost");
    const path = url.pathname;

    if (req.method === "GET" && path === "/api/health") {
      return json(res, 200, { ok: true, time: Date.now() });
    }
    if (req.method === "POST" && path === "/api/auth/register") return await handleRegister(req, res);
    if (req.method === "POST" && path === "/api/auth/login") return await handleLogin(req, res);

    if (req.method === "POST" && path === "/api/admin/invites") {
      if (!ADMIN_TOKEN || req.headers["x-admin-token"] !== ADMIN_TOKEN) return json(res, 403, { error: "forbidden" });
      const body = await readBody(req);
      const code = String(body.code || ("GT" + crypto.randomBytes(4).toString("hex").toUpperCase())).trim();
      const maxUses = Number(body.maxUses || 1);
      await pool.query(
        "INSERT INTO invites(code, max_uses, uses, created_at) VALUES($1,$2,0,$3) ON CONFLICT (code) DO UPDATE SET max_uses=EXCLUDED.max_uses",
        [code, maxUses, Date.now()]
      );
      return json(res, 200, { code, maxUses });
    }
    if (req.method === "GET" && path === "/api/admin/reports") {
      if (!ADMIN_TOKEN || req.headers["x-admin-token"] !== ADMIN_TOKEN) return json(res, 403, { error: "forbidden" });
      const r = await pool.query("SELECT * FROM reports ORDER BY id DESC LIMIT 200");
      return json(res, 200, { reports: r.rows });
    }

    const account = await authAccount(req);
    if (!account) return json(res, 401, { error: "请先登录" });

    if (req.method === "GET" && path === "/api/me") {
      return json(res, 200, {
        user: {
          id: account.id,
          username: account.username,
          displayName: account.display_name,
          inviteCode: account.invite_code,
          createdAt: Number(account.created_at),
        },
      });
    }
    if (req.method === "GET" && path === "/api/state") return await handleGetState(account, res);
    if (req.method === "PUT" && path === "/api/state") return await handlePutState(req, res, account);
    if (req.method === "POST" && path === "/api/report") {
      const body = await readBody(req);
      await pool.query(
        "INSERT INTO reports(reporter_id, target_type, target_id, reason, created_at) VALUES($1,$2,$3,$4,$5)",
        [account.id, String(body.targetType || ""), String(body.targetId || ""), String(body.reason || "").slice(0, 500), Date.now()]
      );
      return json(res, 200, { ok: true });
    }
    return json(res, 404, { error: "not found" });
  } catch (e) {
    console.error(e);
    if (e.message === "BODY_TOO_LARGE") return json(res, 413, { error: "内容过大" });
    return json(res, 500, { error: "服务器开小差了，请稍后再试" });
  }
});

initDb()
  .then(() => server.listen(PORT, "0.0.0.0", () => console.log(`guatiao server listening on ${PORT}`)))
  .catch((e) => {
    console.error("initDb failed", e);
    process.exit(1);
  });