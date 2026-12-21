const CORS = {
  "access-control-allow-origin": "*",
  "access-control-allow-headers": "content-type, authorization, x-admin-token",
  "access-control-allow-methods": "GET,POST,PUT,OPTIONS",
};

export async function onRequestGet() {
  return Response.json(
    {
      versionName: "2.2.1",
      versionCode: 32,
      apkUrl: "https://guatiao.pages.dev/guatiao-v2.2.1.apk",
      notes:
        "清理全部测试帖子；知乎单列展示并只保留一条；社区标签精简为帖子/商店；优化界面交互与细节。",
    },
    { headers: { ...CORS, "cache-control": "no-store" } }
  );
}

export async function onRequestOptions() {
  return new Response(null, { status: 204, headers: CORS });
}