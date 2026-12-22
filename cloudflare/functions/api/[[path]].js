const UPSTREAM = "https://guatiao-api.netlify.app";

const CORS = {
  "access-control-allow-origin": "*",
  "access-control-allow-headers": "content-type, authorization, x-admin-token",
  "access-control-allow-methods": "GET,POST,PUT,OPTIONS",
};

// 1-10 号账号在数据库中使用 01-09 作为登录名，密码追加固定后缀绕过上游 8 位限制。
// 对外统一暴露为 1-10 和 123456，用户无感。
const DIGIT_ALIASES = {
  "1": { username: "01", displayUsername: "1" },
  "2": { username: "02", displayUsername: "2" },
  "3": { username: "03", displayUsername: "3" },
  "4": { username: "04", displayUsername: "4" },
  "5": { username: "05", displayUsername: "5" },
  "6": { username: "06", displayUsername: "6" },
  "7": { username: "07", displayUsername: "7" },
  "8": { username: "08", displayUsername: "8" },
  "9": { username: "09", displayUsername: "9" },
  "10": { username: "10", displayUsername: "10" },
};
const PUBLIC_PASSWORD = "123456";
const STORED_PASSWORD = "123456__gt";

function normalizeUsername(value) {
  const s = String(value || "");
  return /^0[1-9]$/.test(s) ? s.slice(1) : s;
}

function normalizeUserPayload(text) {
  try {
    const data = JSON.parse(text);
    if (data && data.user && typeof data.user.username === "string") {
      data.user.username = normalizeUsername(data.user.username);
    }
    if (Array.isArray(data && data.users)) {
      for (const u of data.users) {
        if (u && typeof u.username === "string") u.username = normalizeUsername(u.username);
      }
    }
    return JSON.stringify(data);
  } catch {
    return text;
  }
}

export async function onRequest(context) {
  const { request } = context;
  if (request.method === "OPTIONS") {
    return new Response(null, { status: 204, headers: CORS });
  }

  const url = new URL(request.url);
  const target = new URL(url.pathname + url.search, UPSTREAM);
  const headers = new Headers(request.headers);
  headers.delete("host");

  const init = {
    method: request.method,
    headers,
    redirect: "manual",
  };

  const isLogin = url.pathname === "/api/auth/login" && request.method === "POST";
  const isMe = url.pathname === "/api/me" && request.method === "GET";
  const isState = url.pathname === "/api/state" && request.method === "GET";
  let aliasDisplayUsername = null;

  if (isLogin) {
    const raw = await request.text();
    let body = null;
    try {
      body = JSON.parse(raw);
    } catch {}
    const inputName = String((body && body.username) || "").trim();
    const inputPassword = String((body && body.password) || "");
    const alias = DIGIT_ALIASES[inputName];
    if (alias && inputPassword === PUBLIC_PASSWORD) {
      body.username = alias.username;
      body.password = STORED_PASSWORD;
      aliasDisplayUsername = alias.displayUsername;
    }
    init.body = JSON.stringify(body || {});
  } else if (!["GET", "HEAD"].includes(request.method)) {
    init.body = request.body;
  }

  const response = await fetch(target, init);
  const outHeaders = new Headers(response.headers);
  for (const [key, value] of Object.entries(CORS)) {
    outHeaders.set(key, value);
  }

  if (isLogin || isMe) {
    const text = await response.text();
    let outText = normalizeUserPayload(text);
    if (isLogin && response.ok && aliasDisplayUsername) {
      try {
        const data = JSON.parse(outText);
        if (data && data.user) data.user.username = aliasDisplayUsername;
        outText = JSON.stringify(data);
      } catch {}
    }
    outHeaders.delete("content-length");
    outHeaders.set("content-type", "application/json; charset=utf-8");
    return new Response(outText, {
      status: response.status,
      statusText: response.statusText,
      headers: outHeaders,
    });
  }

  if (isState && response.ok) {
    const text = await response.text();
    const outText = normalizeUserPayload(text);
    outHeaders.delete("content-length");
    outHeaders.set("content-type", "application/json; charset=utf-8");
    return new Response(outText, {
      status: response.status,
      statusText: response.statusText,
      headers: outHeaders,
    });
  }

  return new Response(response.body, {
    status: response.status,
    statusText: response.statusText,
    headers: outHeaders,
  });
}