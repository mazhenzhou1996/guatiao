const CORS = {
  "access-control-allow-origin": "*",
  "access-control-allow-headers": "content-type, authorization, x-admin-token",
  "access-control-allow-methods": "GET,POST,PUT,OPTIONS",
};

export async function onRequestGet() {
  return Response.json(
    {
      versionName: "2.2.0",
      versionCode: 31,
      apkUrl: "https://guatiao.pages.dev/guatiao-v2.2.0.apk",
      notes:
        "新增消息主页、赞和收藏与评论和@页面；评论/点赞改为数字角标提醒；我→评论可跳转到帖子评论位置；点击帖子阅读数+1；调整首页标签、社区与发帖社区选项。",
    },
    { headers: { ...CORS, "cache-control": "no-store" } }
  );
}

export async function onRequestOptions() {
  return new Response(null, { status: 204, headers: CORS });
}