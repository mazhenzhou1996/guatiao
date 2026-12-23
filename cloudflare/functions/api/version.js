const CORS = {
  "access-control-allow-origin": "*",
  "access-control-allow-headers": "content-type, authorization, x-admin-token",
  "access-control-allow-methods": "GET,POST,PUT,OPTIONS",
};

export async function onRequestGet() {
  return Response.json(
    {
      versionName: "2.2.3",
      versionCode: 34,
      apkUrl: "https://guatiao.pages.dev/guatiao-v2.2.3.apk",
      notes:
        "图片/网盘按钮移到话题上方；正文图片支持点击全屏预览；移除帖子详情“猜你想搜”。",
    },
    { headers: { ...CORS, "cache-control": "no-store" } }
  );
}

export async function onRequestOptions() {
  return new Response(null, { status: 204, headers: CORS });
}