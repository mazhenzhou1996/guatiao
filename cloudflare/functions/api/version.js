const CORS = {
  "access-control-allow-origin": "*",
  "access-control-allow-headers": "content-type, authorization, x-admin-token",
  "access-control-allow-methods": "GET,POST,PUT,OPTIONS",
};

export async function onRequestGet() {
  return Response.json(
    {
      versionName: "2.2.2",
      versionCode: 33,
      apkUrl: "https://guatiao.pages.dev/guatiao-v2.2.2.apk",
      notes:
        "新增展开说说图文混排、评论置顶；正文图片仅在展开说说中显示；清理知乎假回答、假点赞与测试帖；支持账号 1-10 使用 123456 登录。",
    },
    { headers: { ...CORS, "cache-control": "no-store" } }
  );
}

export async function onRequestOptions() {
  return new Response(null, { status: 204, headers: CORS });
}