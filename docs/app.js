/* 瓜条 · 在线网页版（竖屏优先，纯静态演示数据，与 App 当前界面结构对齐，不连接后端） */
(function () {
  'use strict';

  var SEED = window.GUATIAO_SEED;
  var GT = window.GT;
  var PALETTES = SEED.PALETTES;
  var AUTHORS = SEED.AUTHORS;
  var COMMUNITIES = SEED.COMMUNITIES;

  var NOW = Date.now();
  var COMMUNITY_MAP = {};
  COMMUNITIES.forEach(function (c) { COMMUNITY_MAP[c.id] = c; });

  /* ---------------------------------------------------------------------
   * 图标
   * ------------------------------------------------------------------- */
  var IC = {
    search: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="11" cy="11" r="7"/><path d="M20 20l-3.3-3.3"/></svg>',
    back: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M15 5l-7 7 7 7"/></svg>',
    close: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round"><path d="M6 6l12 12M18 6L6 18"/></svg>',
    heart: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linejoin="round"><path d="M12 20s-7-4.4-7-10a4 4 0 0 1 7-2.6A4 4 0 0 1 19 10c0 5.6-7 10-7 10z"/></svg>',
    heartFill: '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M12 20s-7-4.4-7-10a4 4 0 0 1 7-2.6A4 4 0 0 1 19 10c0 5.6-7 10-7 10z"/></svg>',
    star: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linejoin="round"><path d="M12 3.6l2.6 5.3 5.8.8-4.2 4.1 1 5.8L12 16.9l-5.2 2.7 1-5.8-4.2-4.1 5.8-.8z"/></svg>',
    starFill: '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M12 3.6l2.6 5.3 5.8.8-4.2 4.1 1 5.8L12 16.9l-5.2 2.7 1-5.8-4.2-4.1 5.8-.8z"/></svg>',
    comment: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linejoin="round"><path d="M20 12a7 7 0 0 1-7 7H9l-4 3v-5.2A7 7 0 0 1 6 5h7a7 7 0 0 1 7 7z"/></svg>',
    headset: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="M4 14v-2a8 8 0 0 1 16 0v2"/><rect x="3" y="13" width="4" height="6" rx="1.6"/><rect x="17" y="13" width="4" height="6" rx="1.6"/></svg>',
    plus: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M12 5v14M5 12h14"/></svg>',
    home: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linejoin="round" stroke-linecap="round"><path d="M4 11l8-7 8 7v8a1.5 1.5 0 0 1-1.5 1.5h-13A1.5 1.5 0 0 1 4 19z"/><path d="M9.5 20.5V14h5v6.5"/></svg>',
    shop: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linejoin="round" stroke-linecap="round"><path d="M4 9l1.4-4.4h13.2L20 9"/><path d="M4 9h16v9.5A1.5 1.5 0 0 1 18.5 20h-13A1.5 1.5 0 0 1 4 18.5z"/><path d="M9 12a3 3 0 0 0 6 0"/></svg>',
    bell: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linejoin="round" stroke-linecap="round"><path d="M6 16.5V11a6 6 0 0 1 12 0v5.5l1.6 2H4.4z"/><path d="M10 20.5a2.2 2.2 0 0 0 4 0"/></svg>',
    user: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linejoin="round" stroke-linecap="round"><circle cx="12" cy="8" r="3.8"/><path d="M4.5 20a7.5 7.5 0 0 1 15 0"/></svg>',
    more: '<svg viewBox="0 0 24 24" fill="currentColor"><circle cx="5" cy="12" r="1.8"/><circle cx="12" cy="12" r="1.8"/><circle cx="19" cy="12" r="1.8"/></svg>',
    image: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round"><rect x="3" y="4" width="18" height="16" rx="2.5"/><circle cx="8.5" cy="9.5" r="1.5"/><path d="M4 17l5-5 4 4 2.5-2.5L20 18"/></svg>',
    camera: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round"><path d="M4 8h3l1.5-2h7L17 8h3a1 1 0 0 1 1 1v9a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V9a1 1 0 0 1 1-1z"/><circle cx="12" cy="13.5" r="3.4"/></svg>',
    edit: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round" stroke-linecap="round"><path d="M4 20h4l10-10-4-4L4 16z"/><path d="M13.5 6.5l4 4"/></svg>',
    send: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linejoin="round" stroke-linecap="round"><path d="M20 4L3 11l7 3 3 7z"/><path d="M10 14l10-10"/></svg>',
    thumbUp: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linejoin="round" stroke-linecap="round" style="width:14px;height:14px"><path d="M7 10v10H4V10z"/><path d="M7 10l4-7a2 2 0 0 1 2 2v4h5.2a1.8 1.8 0 0 1 1.7 2.2l-1.4 6.6A2 2 0 0 1 16.6 20H7"/></svg>',
    arrowRight: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 5l7 7-7 7"/></svg>',
    code: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M8 7l-5 5 5 5M16 7l5 5-5 5M13.5 5l-3 14"/></svg>',
    bolt: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round"><path d="M13 3L5 13.5h6L10 21l8-10.5h-6z"/></svg>',
    chat: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round"><path d="M20 11.5a7.5 7.5 0 0 1-11 6.6L4 20l1.6-4.4A7.5 7.5 0 1 1 20 11.5z"/></svg>',
    reward: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linejoin="round"><circle cx="12" cy="9" r="5"/><path d="M8.5 13.5L7 21l5-2.6L17 21l-1.5-7.5"/></svg>',
    gear: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linejoin="round"><circle cx="12" cy="12" r="3.2"/><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.9l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.9-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1-1.5 1.7 1.7 0 0 0-1.9.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.9 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1 1.7 1.7 0 0 0-.3-1.9l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.9.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.9-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.9V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z"/></svg>',
    lock: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round"><rect x="5" y="10" width="14" height="10" rx="2"/><path d="M8 10V7a4 4 0 0 1 8 0v3"/></svg>',
    refresh: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M20 11a8 8 0 0 0-14.3-4.9L4 8"/><path d="M4 4v4h4"/><path d="M4 13a8 8 0 0 0 14.3 4.9L20 16"/><path d="M20 20v-4h-4"/></svg>',
    chevron: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 5l7 7-7 7"/></svg>'
  };

  /* 与 APK v2.2.0 对齐的版本信息 */
  var APP_VERSION = '2.2.0';
  var APP_VERSION_CODE = 31;
  var LATEST_VERSION = {
    versionName: '2.2.0',
    versionCode: 31,
    apkUrl: 'https://guatiao-api.netlify.app/guatiao-v2.2.0.apk',
    notes: '新增消息主页、赞和收藏与评论和@页面；评论/点赞改为数字角标提醒；我→评论可跳转到帖子评论位置；点击帖子阅读数+1；调整首页标签、社区与发帖社区选项。'
  };
  // 仅用于原型预览红点：在地址后加 ?previewUpdate=1 可模拟发现新版本
  try {
    if (new URLSearchParams(window.location.search).get('previewUpdate') === '1') {
      LATEST_VERSION = {
        versionName: '2.2.1',
        versionCode: 32,
        apkUrl: LATEST_VERSION.apkUrl,
        notes: '模拟发现新版本：设置入口与更新版本后显示红点。'
      };
    }
  } catch (err) {}

  var COMM_ICON = {
    all: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round"><rect x="4" y="4" width="7" height="7" rx="1.6"/><rect x="13" y="4" width="7" height="7" rx="1.6"/><rect x="4" y="13" width="7" height="7" rx="1.6"/><rect x="13" y="13" width="7" height="7" rx="1.6"/></svg>',
    gossip: IC.chat,
    code: IC.code,
    bolt: IC.bolt,
    zhihu: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round"><path d="M5 4h14a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1h-8l-4.5 3.5V16H5a1 1 0 0 1-1-1V5a1 1 0 0 1 1-1z"/><path d="M8 8.5h8M8 11.8h5"/></svg>'
  };

  /* ---------------------------------------------------------------------
   * 帖子数据规整
   * ------------------------------------------------------------------- */
  var ALL_POSTS = SEED.POSTS.map(function (p) {
    var copy = {};
    Object.keys(p).forEach(function (k) { copy[k] = p[k]; });
    copy.comments = (p.comments || []).map(function (c) {
      return { authorId: c.authorId, authorName: c.authorName, color: c.color, text: c.text, likes: c.likes || 0, createdAt: p.createdAt || null };
    });
    copy.createdAt = NOW - (p.ageMinutes || 60) * 60000;
    copy.hotScore = (p.likes || 0) * 2 + (p.favorites || 0) * 3 + copy.comments.length * 6 + Math.max(0, 4000 - (p.ageMinutes || 60)) / 30;
    return copy;
  });

  var DISCOVER_TABS = [
    ['RECOMMEND', '推荐'],
    ['HOT', '热点'],
    ['GOSSIP', '吃瓜'],
    ['RESOURCE', '资源'],
    ['WOOL', '羊毛'],
    ['ZHIHU', '知乎']
  ];
  var HOT_RANGES = [
    ['24小时', 1440],
    ['每周', 10080],
    ['每月', 43200],
    ['年度', 525600]
  ];
  var MARKET_CATS = ['推荐', '穿搭', '运动', '食饮', '生鲜', '潮玩', '家居', '文玩', '数码', '美护', '亲子', '宠物'];
  var SERVICES = [
    ['📺', '直播广场'], ['🛍️', '买手橱窗'], ['✨', '美妙商店'], ['🎁', '好货市场'], ['🍪', '办公零食'],
    ['📦', '我的订单'], ['🛒', '购物车'], ['🎫', '优惠券'], ['💬', '客服消息'], ['👣', '商品足迹']
  ];
  var GOODS = [
    { emoji: '🌶️', bg: 'linear-gradient(135deg,#FFE4DC,#FFC9B8)', title: '麻辣王子辣条零食大礼包', price: '5.8', quote: '券后 ¥', promo: '满2件8折', extra: '香辣味 · 20包', sold: '已售 1.2万+' },
    { emoji: '🧤', bg: 'linear-gradient(135deg,#EDE9FF,#D9D2FF)', title: '韩女手套针织保暖手套', price: '6.68', quote: '券后 ¥', promo: '限时秒杀', extra: '多色可选 · 均码', sold: '已售 8600+' },
    { emoji: '✈️', bg: 'linear-gradient(135deg,#E2F1FF,#C7E2FF)', title: '去哪儿机票次卡 单次兑换券', price: '299', quote: '券后 ¥', promo: '百亿补贴', extra: '有效期 180 天', sold: '已售 3200+' },
    { emoji: '🥛', bg: 'linear-gradient(135deg,#EAF6EC,#D2ECD9)', title: '青海纯牛奶整箱装', price: '39.9', quote: '券后 ¥', promo: '买一送一', extra: '250ml×12盒', sold: '已售 2.4万+' },
    { emoji: '🎧', bg: 'linear-gradient(135deg,#F2EFEA,#E0DACE)', title: '主动降噪蓝牙耳机', price: '89', quote: '券后 ¥', promo: '领券减30', extra: '长续航 · 低延迟', sold: '已售 6900+' },
    { emoji: '🕯️', bg: 'linear-gradient(135deg,#FFF0E2,#FFDCC2)', title: '香薰蜡烛礼盒 三杯装', price: '29.9', quote: '券后 ¥', promo: '第二件半价', extra: '雪松 / 白茶 / 柑橘', sold: '已售 5100+' },
    { emoji: '👟', bg: 'linear-gradient(135deg,#F1EEE9,#DED8CE)', title: '德训鞋复古休闲板鞋', price: '69', quote: '券后 ¥', promo: '官方立减', extra: '男女同款 · 35-44', sold: '已售 1.1万+' },
    { emoji: '🍊', bg: 'linear-gradient(135deg,#FFF1DB,#FFDDAE)', title: '赣南脐橙新鲜现摘', price: '19.9', quote: '券后 ¥', promo: '坏果包赔', extra: '5斤装 · 中大果', sold: '已售 3.6万+' },
    { emoji: '🧸', bg: 'linear-gradient(135deg,#FFEAF0,#FFD4E0)', title: '毛绒抱枕靠垫', price: '24.8', quote: '券后 ¥', promo: '满39减8', extra: '45cm · 可拆洗', sold: '已售 7400+' },
    { emoji: '☕', bg: 'linear-gradient(135deg,#EFE7DD,#DCCFBE)', title: '挂耳咖啡 混合口味', price: '32', quote: '券后 ¥', promo: '新客再减5', extra: '10g×20袋', sold: '已售 9200+' }
  ];
  var MESSAGES = [
    { type: 'like', emoji: '❤️', bg: '#FFE8E4', title: '林檎同学 赞了你的帖子', text: '《周末去海边拍了一组照片，平板修图居然也够用》', time: '10 分钟前', unread: true },
    { type: 'reply', emoji: '💬', bg: '#E8F1FF', title: '瓜田观察员 回复了你的评论', text: '“只认公开来源，截图最好带上发布时间。”', time: '1 小时前', unread: true },
    { type: 'system', emoji: '📣', bg: '#FFF3E2', title: '欢迎来到瓜条内测', text: '网页版展示的是静态演示数据，所有互动只保存在当前页面，刷新后恢复初始状态。', time: '昨天', unread: true }
  ];

  /* ---------------------------------------------------------------------
   * 状态
   * ------------------------------------------------------------------- */
  var state = {
    view: 'home',               // home | market | messages | profile | publish | settings
    homeTab: 'DISCOVER',        // FOLLOW | DISCOVER | COMMUNITY
    discoverTab: 'RECOMMEND',
    channelCommunityId: null,   // 社区频道内打开的社区主页
    openedCommunityId: null,    // 详情页里点开的社区（覆盖层）
    openedFromDetail: false,
    commOverlayOnTop: false,
    commTab: 1,
    commHotRange: 0,
    commSearch: '',
    hotRange: 0,
    detailPostId: null,
    marketCat: '推荐',
    profileTab: 'NOTES',
    searchOpen: false,
    searchQuery: '',
    sheetOpen: false,
    publishCommunity: 'c_resource',
    composeCommunity: 'c_resource',
    liked: {},
    favorites: {},
    following: {},
    joined: { c_all: true, c_gossip: true, c_resource: true, c_wool: true, c_zhihu: true },
    commentsAdded: {},
    commentLikes: {},
    voted: {},
    userPosts: [],
    messages: MESSAGES.map(function (m) { var o = {}; Object.keys(m).forEach(function (k) { o[k] = m[k]; }); return o; }),
    subbarHidden: false,
    latestAppVersion: null,
    updateAvailable: false,
    checkingUpdate: false,
    updateDialogVisible: false
  };

  var scrollPos = {};
  var detailScrollPos = 0;
  var commOverlayPos = 0;
  var lastY = 0;
  var toastTimer = null;
  var elTop = document.getElementById('topbars');
  var elContent = document.getElementById('content');
  var elBottom = document.getElementById('bottomBar');
  var elOverlays = document.getElementById('overlays');
  var elToast = document.getElementById('toast');
  var elRefresh = document.getElementById('refreshIndicator');
  var refreshTimer = null;
  var refreshHideTimer = null;
  var suppressClickUntil = 0;

  /* ---------------------------------------------------------------------
   * 工具函数
   * ------------------------------------------------------------------- */
  function esc(s) {
    return String(s == null ? '' : s).replace(/[&<>"']/g, function (m) {
      return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[m];
    });
  }
  function formatCount(n) {
    n = Number(n) || 0;
    if (n >= 100000000) return (n / 100000000).toFixed(1).replace(/\.0$/, '') + '亿';
    if (n >= 10000) return (n / 10000).toFixed(1).replace(/\.0$/, '') + '万';
    return String(n);
  }
  function formatAge(minutes) {
    var m = Math.max(0, Math.floor(minutes));
    if (m < 1) return '刚刚';
    if (m < 60) return m + '分钟前';
    if (m < 1440) return Math.floor(m / 60) + '小时前';
    if (m < 43200) return Math.floor(m / 1440) + '天前';
    return Math.floor(m / 43200) + '个月前';
  }
  function formatDateTime(ts) {
    var d = new Date(ts);
    function pad(x) { return (x < 10 ? '0' : '') + x; }
    return pad(d.getMonth() + 1) + '-' + pad(d.getDate()) + ' ' + pad(d.getHours()) + ':' + pad(d.getMinutes());
  }
  function allPosts() {
    return state.userPosts.concat(ALL_POSTS);
  }
  function getPost(id) {
    var list = allPosts();
    for (var i = 0; i < list.length; i++) if (list[i].id === id) return list[i];
    return null;
  }
  function authorOf(post) {
    var a = AUTHORS[post.authorId];
    if (a) return { id: post.authorId, name: a.name, color: a.color, badge: a.badge || '', palette: a.palette || 0 };
    return { id: post.authorId, name: '瓜条瓜友', color: '#958D82', badge: '', palette: 0 };
  }
  function communityOf(id) {
    return COMMUNITY_MAP[id] || COMMUNITY_MAP.c_all;
  }
  function ageMinutesOf(post) {
    return Math.max(0, (Date.now() - post.createdAt) / 60000);
  }
  function lastReplyMinutes(post) {
    var age = ageMinutesOf(post);
    var cm = commentsOf(post).length;
    if (!cm) return age;
    var span = Math.min(age, 6 + (post.likes % 40));
    return Math.max(0, age - span);
  }
  function commentsOf(post) {
    return post.comments.concat(state.commentsAdded[post.id] || []);
  }
  function likesOf(post) {
    return (post.likes || 0) + (state.liked[post.id] ? 1 : 0);
  }
  function favsOf(post) {
    return (post.favorites || 0) + (state.favorites[post.id] ? 1 : 0);
  }
  function viewsOf(post) {
    if (post.authorId === 'u_me' && post.isLocal) return Math.max(0, post.views || 0);
    return Math.max(0, (post.likes || 0) * 150 + 520);
  }
  function avatarHtml(a, size) {
    var color = a.color || '#958D82';
    return '<span class="avatar ' + (size || 'md') + '" style="background:' + color + '">' + esc((a.name || '瓜').slice(0, 1)) + '</span>';
  }
  function commAvatarHtml(c, extraClass, iconOnly) {
    var p = GT.paletteOf(c.palette);
    var bg = 'linear-gradient(135deg,' + p[1] + ',' + p[0] + ')';
    var inner = iconOnly ? (COMM_ICON[c.iconKey] || COMM_ICON.all) : '<span>' + esc(c.name.slice(0, 1)) + '</span>';
    return '<span class="comm-avatar ' + (extraClass || '') + '" style="background:' + bg + '">' + inner + '</span>';
  }
  function postCountOf(cid) {
    return allPosts().filter(function (p) { return cid === 'c_all' || p.communityId === cid; }).length;
  }
  function commStatsText(c) {
    return c.memberCount + ' 成员 · ' + postCountOf(c.id) + ' 帖';
  }
  function stripAsk(title) {
    return String(title || '').replace(/^提问[：:]\s*/, '');
  }
  function sortedAnswers(post) {
    return commentsOf(post).slice().sort(function (a, b) { return (b.likes || 0) - (a.likes || 0); });
  }
  function toast(msg) {
    elToast.hidden = false;
    elToast.textContent = msg;
    clearTimeout(toastTimer);
    toastTimer = setTimeout(function () { elToast.hidden = true; }, 1900);
  }
  function sortByHot(a, b) { return b.hotScore - a.hotScore; }
  function sortByNew(a, b) { return b.createdAt - a.createdAt; }
  function sortByReply(a, b) { return lastReplyMinutes(a) - lastReplyMinutes(b); }

  /* ---------------------------------------------------------------------
   * 发现页数据筛选
   * ------------------------------------------------------------------- */
  function discoverPosts() {
    var list = allPosts().filter(function (p) { return p.kind !== 'BOUNTY'; });
    switch (state.discoverTab) {
      case 'RECOMMEND':
        return list.sort(function (a, b) { return b.hotScore - a.hotScore + (ageMinutesOf(b) - ageMinutesOf(a)) * 0.0001; });
      case 'HOT':
        return list.sort(sortByHot);
      case 'GOSSIP':
        return list.filter(function (p) { return p.communityId === 'c_gossip'; }).sort(sortByHot);
      case 'RESOURCE':
        return list.filter(function (p) { return p.kind === 'RESOURCE'; }).sort(sortByHot);
      case 'WOOL':
        return list.filter(function (p) {
          return p.communityId === 'c_wool' || (p.tags || []).indexOf('羊毛') !== -1;
        }).sort(sortByHot);
      default:
        return list;
    }
  }
  function zhihuQuestions(cid) {
    return allPosts().filter(function (p) {
      return p.kind === 'QUESTION' && (!cid || cid === 'c_all' || p.communityId === cid);
    }).sort(sortByHot);
  }

  /* ---------------------------------------------------------------------
   * 通用 UI 片段
   * ------------------------------------------------------------------- */
  function gridHtml(posts, emptyHtml) {
    if (!posts.length) return emptyHtml || '<div class="empty-state"><b>这里还没有内容</b>换个标签看看，或稍后再来逛逛。</div>';
    var html = '<div class="grid">';
    posts.forEach(function (p) { html += postCardHtml(p); });
    return html + '</div>';
  }
  function postCardHtml(post) {
    var a = authorOf(post);
    var liked = !!state.liked[post.id];
    var badges = '';
    if (post.kind === 'RESOURCE') {
      badges += '<span class="cover-badge">' + (post.price > 0 ? '¥' + post.price : '免费') + '</span>';
    } else if (post.video) {
      badges += '<span class="cover-duration">' + esc(post.video.duration || '02:30') + '</span>';
    } else if (post.kind === 'QUESTION') {
      badges += '<span class="cover-badge">提问</span>';
    }
    var cover = GT.coverHtml(post.palette, post.title, 'cover', badges);
    return '<article class="post-card" data-action="open-detail" data-id="' + esc(post.id) + '">' +
      cover +
      '<h3 class="post-card-title">' + esc(post.title) + '</h3>' +
      '<div class="card-meta">' +
        '<span class="avatar-mini" style="background:' + a.color + '">' + esc(a.name.slice(0, 1)) + '</span>' +
        '<span class="author-mini">' + esc(a.name) + '</span>' +
        '<span class="card-views">' + IC.headset + formatCount(viewsOf(post)) + '</span>' +
        '<button class="card-like' + (liked ? ' liked' : '') + '" data-action="toggle-like" data-id="' + esc(post.id) + '" aria-label="点赞">' +
          (liked ? IC.heartFill : IC.heart) + '<span>' + formatCount(likesOf(post)) + '</span>' +
        '</button>' +
      '</div>' +
    '</article>';
  }

  /* ---------------------------------------------------------------------
   * 顶部栏 / 底部栏
   * ------------------------------------------------------------------- */
  function topHtml() {
    if (state.view === 'market') {
      return '<div class="topbar"><span class="topbar-title">大集</span></div><div class="hairline"></div>';
    }
    if (state.view === 'messages') {
      return '<div class="topbar"><span class="topbar-title">消息</span></div><div class="hairline"></div>';
    }
    if (state.view === 'profile' || state.view === 'settings') return '';
    if (state.view !== 'home') return '';
    var tabs = [['FOLLOW', '关注'], ['DISCOVER', '发现'], ['COMMUNITY', '社区']];
    var html = '<div class="topbar"><nav class="top-tabs">';
    tabs.forEach(function (t) {
      html += '<button class="top-tab' + (state.homeTab === t[0] ? ' active' : '') + '" data-action="tab-home" data-tab="' + t[0] + '">' + t[1] + '</button>';
    });
    html += '</nav><button class="icon-btn search-btn" data-action="open-search" aria-label="搜索">' + IC.search + '</button></div>';
    html += '<div class="hairline"></div>';
    if (state.homeTab === 'DISCOVER') {
      html += '<div class="subbar' + (state.subbarHidden ? ' collapsed' : '') + '" id="subbar">';
      DISCOVER_TABS.forEach(function (t) {
        html += '<button class="sub-tab' + (state.discoverTab === t[0] ? ' active' : '') + '" data-action="tab-discover" data-tab="' + t[0] + '">' + t[1] + '</button>';
      });
      html += '</div>';
    }
    return html;
  }

  function bottomHidden() {
    if (state.view === 'publish' || state.view === 'settings') return true;
    return false;
  }
  function bottomHtml() {
    var communityMode = state.view === 'home' && state.homeTab === 'COMMUNITY';
    var unread = state.messages.filter(function (m) { return m.unread; }).length;
    var html = '';
    if (!communityMode) {
      html += '<button class="bottom-text-item' + (state.view === 'home' ? ' active' : '') + '" data-action="nav-view" data-view="home">首页</button>';
    }
    html += '<button class="bottom-text-item' + (state.view === 'market' ? ' active' : '') + '" data-action="nav-view" data-view="market">大集</button>';
    if (!communityMode) {
      html += '<button class="bottom-plus" data-action="open-sheet" aria-label="发布">' + IC.plus + '</button>';
    }
    html += '<button class="bottom-text-item' + (state.view === 'messages' ? ' active' : '') + '" data-action="nav-view" data-view="messages">消息' +
      (unread > 0 ? '<span class="bottom-badge">' + unread + '</span>' : '') + '</button>';
    html += '<button class="bottom-text-item' + (state.view === 'profile' ? ' active' : '') + '" data-action="nav-view" data-view="profile">我</button>';
    return html;
  }

  /* ---------------------------------------------------------------------
   * 页面：首页
   * ------------------------------------------------------------------- */
  function pageKey() {
    if (state.view !== 'home') return state.view;
    if (state.homeTab === 'COMMUNITY') {
      return 'home:COMMUNITY:' + (state.channelCommunityId || 'follow') + ':' + state.commTab;
    }
    if (state.homeTab === 'DISCOVER') return 'home:DISCOVER:' + state.discoverTab;
    return 'home:FOLLOW';
  }

  function homeHtml() {
    if (state.homeTab === 'FOLLOW') return followPlaceholderHtml();
    if (state.homeTab === 'COMMUNITY') {
      if (state.channelCommunityId) {
        var c = communityOf(state.channelCommunityId);
        return '<div class="community-home">' + communityHomeInner(c, false) + '</div>';
      }
      return communityFollowHtml();
    }
    if (state.discoverTab === 'ZHIHU') return zhihuFeedHtml();
    return gridHtml(discoverPosts());
  }

  function followPlaceholderHtml() {
    return '<div class="empty-state"><b>关注页 · 内测中</b>' +
      '网页版演示数据里，关注关系只保存在当前页面。<br>可以去「社区」关注感兴趣的社区，或在帖子详情里关注创作者。' +
      '<div style="margin-top:16px"><button class="btn btn-orange" data-action="tab-home" data-tab="DISCOVER">去发现页逛逛</button></div></div>';
  }

  /* ---------------------------------------------------------------------
   * 社区频道：关注社区
   * ------------------------------------------------------------------- */
  function communityFollowHtml() {
    var joinedList = COMMUNITIES.filter(function (c) { return state.joined[c.id]; });
    var others = COMMUNITIES.filter(function (c) { return !state.joined[c.id]; });
    var html = '<div class="community-follow">';
    html += '<h3 class="section-title">关注社区</h3>';
    if (!joinedList.length) {
      html += '<div class="empty-state" style="padding:24px 0">还没有关注任何社区，点击下方社区卡片即可关注。</div>';
    } else {
      html += '<div class="comm-grid">';
      joinedList.forEach(function (c) { html += commCardHtml(c); });
      html += '</div>';
    }
    if (others.length) {
      html += '<h3 class="section-title" style="margin-top:18px">推荐社区</h3><div class="comm-grid">';
      others.forEach(function (c) { html += commCardHtml(c); });
      html += '</div>';
    }
    html += '<div class="divider"></div>';
    html += '<div style="padding-top:12px"><div class="chip-row">';
    HOT_RANGES.forEach(function (r, i) {
      html += '<button class="chip' + (state.hotRange === i ? ' active' : '') + '" data-action="set-hot-range" data-range="' + i + '">' + r[0] + '</button>';
    });
    html += '</div></div>';
    html += '<h3 class="section-title red">社区热帖</h3>';
    html += '<div class="hot-feed">' + hotPostsHtml(null, state.hotRange) + '</div>';
    html += '</div>';
    return html;
  }

  function commCardHtml(c) {
    return '<div class="comm-card" data-action="open-channel-community" data-id="' + c.id + '">' +
      '<div class="comm-card-top">' + commAvatarHtml(c) +
        '<div style="min-width:0"><div class="comm-name">' + esc(c.name) + '</div><div class="comm-stats">' + commStatsText(c) + '</div></div>' +
      '</div>' +
      '<p class="comm-desc">' + esc(c.description) + '</p>' +
    '</div>';
  }

  function hotPostsHtml(cid, rangeIndex) {
    var limit = HOT_RANGES[rangeIndex][1];
    var list = allPosts().filter(function (p) {
      if (p.kind === 'BOUNTY') return false;
      if (cid && p.communityId !== cid) return false;
      return ageMinutesOf(p) <= limit || p.id === state.detailPostId;
    });
    // 新发布的用户帖在演示数据里 age 很小，自然落在范围内
    if (!list.length) return '<div class="empty-state" style="padding:28px 0">该时间范围内暂时没有热帖，换个时间范围看看。</div>';
    list.sort(sortByHot);
    list = list.slice(0, 12);
    var html = '';
    list.forEach(function (p, i) {
      var comm = communityOf(p.communityId);
      html += '<div class="hot-post-row" data-action="open-detail" data-id="' + esc(p.id) + '">' +
        '<span class="num' + (i < 3 ? ' top' : '') + '">' + (i + 1) + '</span>' +
        '<div class="hot-post-body">' +
          '<div class="hot-post-title">' + esc(p.title) + '</div>' +
          '<div class="hot-post-meta"><span>' + esc(comm.name) + '</span><span>❤ ' + formatCount(likesOf(p)) + '</span><span>💬 ' + commentsOf(p).length + '</span><span>🎧 ' + formatCount(viewsOf(p)) + '</span></div>' +
        '</div>' +
      '</div>';
    });
    return html;
  }

  /* ---------------------------------------------------------------------
   * 社区主页
   * ------------------------------------------------------------------- */
  function commTabsFor(c) {
    if (c.id === 'c_all') return [];
    if (c.id === 'c_zhihu') return [[1, '帖子'], [3, '大集']];
    return [[0, '精华'], [1, '帖子'], [2, '热门'], [3, '大集']];
  }
  function communityHomeInner(c, isOverlay) {
    var tabs = commTabsFor(c);
    if (tabs.length && !tabs.some(function (t) { return t[0] === state.commTab; })) state.commTab = 1;
    var html = '';
    html += '<div class="comm-head">' + commAvatarHtml(c, 'lg', true) +
      '<div class="comm-head-info"><div class="comm-name" style="font-size:16px">' + esc(c.name) + '</div>' +
      '<div class="comm-stats">' + commStatsText(c) + '</div></div>';
    if (c.id !== 'c_all') {
      var isZhihu = c.id === 'c_zhihu';
      var joined = !!state.joined[c.id];
      html += '<div class="comm-head-actions">' +
        '<button class="btn ' + (isZhihu ? 'btn-orange' : 'btn-outline' + (joined ? ' joined' : '')) + '" data-action="toggle-join" data-id="' + c.id + '">' +
          (isZhihu ? (joined ? '已关注' : '关注') : (joined ? '已关注' : '关注')) + '</button>' +
        '<button class="btn btn-red" data-action="comm-post" data-id="' + c.id + '">发帖</button>' +
      '</div>';
    }
    html += '</div>';
    html += '<p class="comm-desc-line">' + esc(c.description) + '</p>';
    if (c.id !== 'c_all') {
      html += '<div class="rounded-search">' + IC.search +
        '<input id="commSearchInput" type="search" placeholder="搜索本社区帖子" value="' + esc(state.commSearch) + '" /></div>';
      html += '<div class="comm-tabs">';
      tabs.forEach(function (t) {
        html += '<button class="comm-tab' + (state.commTab === t[0] ? ' active' : '') + '" data-action="set-comm-tab" data-tab="' + t[0] + '">' + t[1] + '</button>';
      });
      html += '</div>';
      if (state.commTab === 2) {
        html += '<div class="comm-hot-wrap"><div class="chip-row">';
        HOT_RANGES.forEach(function (r, i) {
          html += '<button class="chip' + (state.commHotRange === i ? ' active' : '') + '" data-action="set-comm-hot-range" data-range="' + i + '">' + r[0] + '</button>';
        });
        html += '</div></div>';
      }
      if (state.commTab === 1 && !isZhihu) {
        html += '<div class="pinned-row"><span class="pinned-tag">置顶</span><span class="pinned-text">社区公告 · ' + esc(c.description) + '</span></div>';
      }
    }
    html += '<div id="commListWrap">' + communityListHtml(c) + '</div>';
    if (c.id !== 'c_all') {
      html += '<button class="fab" data-action="comm-post" data-id="' + c.id + '" aria-label="发帖">' + IC.plus + '</button>';
    }
    return html;
  }

  function communityListHtml(c) {
    var q = state.commSearch.trim().toLowerCase();
    var list = allPosts().filter(function (p) {
      if (p.kind === 'BOUNTY') return false;
      if (c.id !== 'c_all' && p.communityId !== c.id) return false;
      return true;
    });
    var tab = c.id === 'c_all' ? 1 : state.commTab;
    if (tab === 3) {
      list = list.filter(function (p) { return p.kind === 'RESOURCE'; });
    } else if (c.id !== 'c_all' && c.id !== 'c_zhihu') {
      list = list.filter(function (p) { return p.kind !== 'QUESTION'; });
    }
    if (q) {
      list = list.filter(function (p) {
        return (p.title + ' ' + p.content + ' ' + (p.tags || []).join(' ')).toLowerCase().indexOf(q) !== -1;
      });
    }
    if (c.id === 'c_all') list.sort(sortByReply);
    else if (tab === 1) list.sort(sortByReply);
    else if (tab === 0) list.sort(sortByHot);
    else if (tab === 2) {
      var limit = HOT_RANGES[state.commHotRange][1];
      var fresh = list.filter(function (p) { return ageMinutesOf(p) <= limit; });
      list = (fresh.length ? fresh : list).sort(sortByHot);
    } else if (tab === 3) list.sort(sortByReply);

    if (!list.length) {
      if (q) return '<div class="empty-state"><b>没有找到相关帖子</b>换个关键词试试，或清空搜索框查看全部内容。</div>';
      return '<div class="empty-state"><b>这里还没有帖子</b>成为第一个发帖的人吧。</div>';
    }
    if (c.id === 'c_zhihu' && tab === 1) {
      return '<div class="zhihu-list" style="padding-top:0">' + list.map(zhihuCardHtml).join('') + '</div>';
    }
    var html = '<div class="forum-list">';
    list.forEach(function (p) { html += forumRowHtml(p, tab === 0); });
    return html + '</div>';
  }

  function forumRowHtml(post, showEssence) {
    var a = authorOf(post);
    return '<div class="forum-row" data-action="open-detail" data-id="' + esc(post.id) + '">' +
      '<div class="forum-author">' + avatarHtml(a, 'sm') + '<span class="name">' + esc(a.name) + '</span><span class="time">' + formatAge(ageMinutesOf(post)) + '</span></div>' +
      '<div class="forum-title-row">' + (showEssence ? '<span class="essence-tag">精华</span>' : '') + '<h3 class="forum-title">' + esc(post.title) + '</h3></div>' +
      '<p class="forum-excerpt">' + esc(post.content) + '</p>' +
      '<div class="forum-foot">' +
        '<span class="forum-stat">' + IC.heart + ' ' + formatCount(likesOf(post)) + '</span>' +
        '<span class="forum-stat">' + IC.comment + ' ' + commentsOf(post).length + '</span>' +
        '<span class="forum-stat">' + IC.headset + ' ' + formatCount(viewsOf(post)) + '</span>' +
        '<span class="forum-last">最后回复 ' + formatAge(lastReplyMinutes(post)) + '</span>' +
      '</div>' +
    '</div>';
  }

  /* ---------------------------------------------------------------------
   * 知乎
   * ------------------------------------------------------------------- */
  function zhihuCardHtml(post) {
    var answers = sortedAnswers(post);
    var ans = answers[0] || { authorName: '瓜条瓜友', authorId: '', color: '#958D82', text: '还没有回答，点击查看问题详情。', likes: 0 };
    var ansAuthor = AUTHORS[ans.authorId] || { name: ans.authorName || '瓜条瓜友', color: ans.color || '#958D82' };
    return '<div class="zhihu-card" data-action="open-detail" data-id="' + esc(post.id) + '">' +
      '<h3 class="zhihu-q-title">' + esc(stripAsk(post.title)) + '</h3>' +
      '<div class="zhihu-answer-author">' + avatarHtml(ansAuthor, 'sm') + '<span>' + esc(ansAuthor.name) + '</span>' + (ansAuthor.badge ? '<span class="badge-pill">' + esc(ansAuthor.badge) + '</span>' : '') + '</div>' +
      '<p class="zhihu-excerpt">' + esc(ans.text) + '</p>' +
      '<div class="zhihu-foot">' +
        '<span class="zhihu-vote">' + IC.thumbUp + ' ' + formatCount(post.likes || 0) + ' 人赞同了该回答</span>' +
        '<span>' + answers.length + ' 个回答</span>' +
        '<span>' + formatCount(viewsOf(post)) + ' 浏览</span>' +
      '</div>' +
    '</div>';
  }
  function zhihuFeedHtml() {
    var list = zhihuQuestions();
    if (!list.length) return '<div class="empty-state"><b>还没有问题</b>知乎社区的问题会显示在这里。</div>';
    return '<div class="zhihu-list">' + list.map(zhihuCardHtml).join('') + '</div>';
  }

  /* ---------------------------------------------------------------------
   * 大集 / 消息 / 我的
   * ------------------------------------------------------------------- */
  function marketHtml() {
    var html = '<div class="market-page">';
    html += '<div class="market-search">' + IC.search + '<input type="search" placeholder="搜索大集好物" aria-label="搜索大集好物" /></div>';
    html += '<div class="chip-row market-cats">';
    MARKET_CATS.forEach(function (cat) {
      html += '<button class="chip' + (state.marketCat === cat ? ' active' : '') + '" data-action="set-market-cat" data-cat="' + cat + '">' + cat + '</button>';
    });
    html += '</div>';
    html += '<div class="service-grid">';
    SERVICES.forEach(function (s) {
      html += '<button class="service-item" data-action="toast" data-msg="大集 · ' + s[1] + '（演示页面，暂未开放）"><span class="service-emoji">' + s[0] + '</span><span>' + s[1] + '</span></button>';
    });
    html += '</div>';
    html += '<div class="market-sub-title"><b>为你推荐</b><span>' + esc(state.marketCat) + ' · 演示商品</span></div>';
    html += '<div class="goods-waterfall">';
    GOODS.forEach(function (g) {
      html += '<div class="goods-card" data-action="toast" data-msg="大集商品为静态演示：' + esc(g.title) + '">' +
        '<div class="goods-cover" style="background:' + g.bg + '">' + g.emoji + '</div>' +
        '<div class="goods-title">' + esc(g.title) + '</div>' +
        '<div class="goods-quote"><span class="goods-price"><small>券后</small>¥' + g.price + '</span><span class="goods-promo">' + g.promo + '</span></div>' +
        '<div class="goods-extra">' + g.extra + '</div>' +
        '<div class="goods-sold">' + g.sold + '</div>' +
      '</div>';
    });
    html += '</div></div>';
    return html;
  }

  function messagesHtml() {
    var unread = state.messages.filter(function (m) { return m.unread; }).length;
    var html = '<div class="messages-page">';
    html += '<div class="messages-head"><b>消息</b>' +
      '<button class="mark-read-btn" data-action="mark-all-read"' + (unread ? '' : ' disabled') + '>' + (unread ? '全部已读' : '已全部读完') + '</button></div>';
    html += '<div style="font-size:12.5px;color:var(--ink-faint);margin-bottom:12px">' + (unread ? '未读 ' + unread + ' 条' : '暂时没有未读消息') + ' · 共 ' + state.messages.length + ' 条</div>';
    if (!state.messages.length) {
      html += '<div class="empty-state"><b>暂时没有消息</b>有人回复、点赞或系统通知时，会出现在这里。</div>';
    } else {
      state.messages.forEach(function (m) {
        html += '<div class="msg-card' + (m.unread ? ' unread' : '') + '">' +
          '<div class="msg-icon-wrap" style="background:' + m.bg + '">' + m.emoji + '</div>' +
          '<div class="msg-body"><div class="msg-title">' + esc(m.title) + '</div><div class="msg-text">' + esc(m.text) + '</div><div class="msg-time">' + esc(m.time) + '</div></div>' +
          (m.unread ? '<span class="msg-dot"></span>' : '') +
        '</div>';
      });
    }
    html += '</div>';
    return html;
  }

  /* ---- APK v2.1.5 版本更新检查 ---- */
  function compareVersionNames(a, b) {
    var pa = String(a || '').split('.');
    var pb = String(b || '').split('.');
    var len = Math.max(pa.length, pb.length);
    for (var i = 0; i < len; i++) {
      var x = parseInt(pa[i] || '0', 10) || 0;
      var y = parseInt(pb[i] || '0', 10) || 0;
      if (x !== y) return x - y;
    }
    return 0;
  }
  function isNewerVersion(info) {
    if (!info || !info.versionName) return false;
    var byName = compareVersionNames(info.versionName, APP_VERSION);
    if (byName !== 0) return byName > 0;
    return (info.versionCode || 0) > APP_VERSION_CODE;
  }
  function checkForUpdate(silent) {
    if (state.checkingUpdate) return;
    state.checkingUpdate = true;
    if (state.view === 'settings' || state.view === 'profile') render();
    setTimeout(function () {
      var info = LATEST_VERSION;
      state.checkingUpdate = false;
      state.latestAppVersion = info;
      var available = isNewerVersion(info);
      state.updateAvailable = available;
      if (available) {
        if (!silent) state.updateDialogVisible = true;
      } else if (!silent) {
        toast('当前已是最新版本 v' + APP_VERSION);
      }
      if (state.view === 'settings' || state.view === 'profile') render();
    }, 450);
  }
  function openUpdateDialog() {
    if (state.updateAvailable && state.latestAppVersion) {
      state.updateDialogVisible = true;
      render();
    } else {
      checkForUpdate(false);
    }
  }

  /* ---- 个人主页横向帖子卡片（与 APK ProfilePostRow 对齐） ---- */
  function profilePostRowHtml(post) {
    var liked = !!state.liked[post.id];
    var faved = !!state.favorites[post.id];
    var cover = GT.coverHtml(post.palette, post.title, 'cover');
    return '<article class="profile-post-row" data-action="open-detail" data-id="' + esc(post.id) + '">' +
      '<div class="profile-post-cover">' + cover + '</div>' +
      '<div class="profile-post-info">' +
        '<div class="profile-post-title">' + esc(post.title) + '</div>' +
        '<div class="profile-post-stats">' +
          '<span class="profile-post-stat">' + IC.headset + '<span>' + formatCount(viewsOf(post)) + '</span></span>' +
          '<span class="profile-post-stat' + (liked ? ' liked' : '') + '">' + (liked ? IC.heartFill : IC.heart) + '<span>' + formatCount(likesOf(post)) + '</span></span>' +
          '<span class="profile-post-stat">' + IC.comment + '<span>' + formatCount(commentsOf(post).length) + '</span></span>' +
          '<span class="profile-post-stat' + (faved ? ' faved' : '') + '">' + (faved ? IC.starFill : IC.star) + '<span>' + formatCount(favsOf(post)) + '</span></span>' +
        '</div>' +
      '</div>' +
    '</article>';
  }
  function profilePostListHtml(list) {
    var html = '<div class="profile-post-list">';
    list.forEach(function (p) { html += profilePostRowHtml(p); });
    return html + '</div>';
  }
  function profileEmptyHtml(title, subtitle, buttonText, action, goDiscover) {
    return '<div class="profile-empty">' +
      '<span class="profile-empty-icon">' + IC.image + '</span>' +
      '<div class="profile-empty-title">' + esc(title) + '</div>' +
      (subtitle ? '<div class="profile-empty-sub">' + esc(subtitle) + '</div>' : '') +
      '<button class="profile-empty-btn" data-action="' + action + '"' + (goDiscover ? ' data-discover="' + goDiscover + '"' : '') + '>' + esc(buttonText) + '</button>' +
    '</div>';
  }

  function profileHtml() {
    var me = AUTHORS.u_me;
    var mine = allPosts().filter(function (p) { return p.authorId === 'u_me'; });
    var received = mine.reduce(function (s, p) { return s + (p.likes || 0) + (p.favorites || 0); }, 0);
    var followedCount = Object.keys(state.following).filter(function (k) { return state.following[k]; }).length;
    var tabs = [['NOTES', '帖子', false], ['COMMENTS', '评论', true], ['FAVORITES', '收藏', false], ['LIKED', '点赞', true], ['HISTORY', '浏览记录', true]];
    var html = '<div class="profile-page">';
    // 顶部资料区（深灰渐变，与 APK 一致）
    html += '<div class="profile-header">' +
      '<div class="profile-header-row">' +
        '<button class="profile-avatar-upload" data-action="toast" data-msg="网页演示版暂不支持上传头像">' +
          IC.camera + '<span>上传头像</span>' +
        '</button>' +
        '<div class="profile-main-info">' +
          '<div class="profile-name-row"><span class="profile-name">' + esc(me.name) + '</span>' +
            '<button class="profile-edit-btn" data-action="toast" data-msg="网页演示版暂不支持编辑资料" aria-label="编辑资料">' + IC.edit + '</button></div>' +
          '<div class="profile-id-row"><span class="profile-id">瓜条号：' + esc(me.handle) + '</span>' +
            '<button class="profile-logout" data-action="logout">退出登录</button></div>' +
        '</div>' +
        '<button class="profile-settings-btn" data-action="open-settings">' + IC.gear + '<span>设置</span>' +
          (state.updateAvailable ? '<i class="red-dot"></i>' : '') +
        '</button>' +
      '</div>' +
      '<div class="profile-stats-row">' +
        '<span class="profile-stat-inline"><b>' + followedCount + '</b><span>关注</span></span>' +
        '<span class="profile-stat-inline"><b>' + me.followers + '</b><span>粉丝</span></span>' +
        '<span class="profile-stat-inline"><b>' + formatCount(received) + '</b><span>获赞与收藏</span></span>' +
      '</div>' +
    '</div>';
    // 白色内容区，顶部圆角
    html += '<div class="profile-content">' +
      '<div class="profile-tabs-row">';
    tabs.forEach(function (t) {
      var sel = state.profileTab === t[0];
      html += '<button class="profile-tab' + (sel ? ' active' : '') + '" data-action="set-profile-tab" data-tab="' + t[0] + '">' +
        '<span class="profile-tab-label">' + (t[2] ? IC.lock : '') + '<span>' + t[1] + '</span></span>' +
        '<span class="profile-tab-underline"></span>' +
      '</button>';
    });
    html += '<span class="profile-tab-grow"></span>' +
      '<button class="profile-search-btn" data-action="open-search" aria-label="搜索">' + IC.search + '</button>' +
    '</div>' +
    '<div class="profile-tab-divider"></div>' +
    '<div class="profile-tab-body">';
    if (state.profileTab === 'NOTES') {
      var list = mine.slice().sort(sortByNew);
      html += list.length ? profilePostListHtml(list) : profileEmptyHtml('来聊聊你的副业', '', '去发布', 'profile-go-publish');
    } else if (state.profileTab === 'COMMENTS') {
      var myComments = [];
      allPosts().forEach(function (p) {
        commentsOf(p).forEach(function (c) {
          if (c.authorId === 'u_me') myComments.push({ post: p, comment: c });
        });
      });
      if (myComments.length) {
        html += '<div class="profile-comment-list">';
        myComments.forEach(function (item) {
          html += '<div class="profile-comment-card" data-action="open-detail" data-id="' + esc(item.post.id) + '">' +
            '<div class="profile-comment-text">' + esc(item.comment.text) + '</div>' +
            '<div class="profile-comment-meta">评论于《' + esc(item.post.title) + '》</div>' +
          '</div>';
        });
        html += '</div>';
      } else {
        html += profileEmptyHtml('还没有发表过评论', '去看感兴趣的帖子，留下你的第一条评论', '去逛逛', 'profile-go-home', 'RECOMMEND');
      }
    } else if (state.profileTab === 'FAVORITES') {
      var favorites = allPosts().filter(function (p) { return !!state.favorites[p.id]; }).sort(sortByNew);
      html += favorites.length ? profilePostListHtml(favorites) : profileEmptyHtml('还没有收藏内容', '遇到喜欢的内容点个收藏，方便以后找到', '去逛逛', 'profile-go-home', 'RECOMMEND');
    } else if (state.profileTab === 'LIKED') {
      var liked = allPosts().filter(function (p) { return !!state.liked[p.id]; }).sort(sortByNew);
      html += liked.length ? profilePostListHtml(liked) : profileEmptyHtml('还没有赞过的内容', '给喜欢的帖子点个赞，就会出现在这里', '去逛逛', 'profile-go-home', 'RECOMMEND');
    } else {
      html += profileEmptyHtml('还没有浏览记录', '看过的帖子会出现在这里', '去逛逛', 'profile-go-home', 'RECOMMEND');
    }
    html += '</div></div></div>';
    return html;
  }

  /* ---- 设置页（与 APK v2.1.5 SettingsScreen 对齐） ---- */
  function settingsHtml() {
    var latest = state.latestAppVersion;
    var latestName = latest && latest.versionName ? latest.versionName : '';
    var sub = state.checkingUpdate
      ? '正在检查更新…'
      : (state.updateAvailable && latestName ? '发现新版本 v' + latestName : '当前版本 v' + APP_VERSION + '，点击检查更新');
    var html = '<div class="settings-page">' +
      '<div class="settings-topbar">' +
        '<button class="settings-back" data-action="close-settings" aria-label="返回">' + IC.back + '</button>' +
        '<span class="settings-title">设置</span>' +
      '</div>' +
      '<div class="settings-top-divider"></div>' +
      '<div class="settings-scroll"><div class="settings-inner">' +
        '<div class="settings-section-title">关于与更新</div>' +
        '<button class="settings-card settings-update-card" data-action="open-update-dialog">' +
          '<span class="settings-update-icon">' + IC.refresh + '</span>' +
          '<span class="settings-update-body">' +
            '<span class="settings-update-title">更新版本' + (state.updateAvailable ? '<i class="red-dot"></i>' : '') + '</span>' +
            '<span class="settings-update-sub' + (state.updateAvailable && latestName ? ' is-new' : '') + '">' + esc(sub) + '</span>' +
          '</span>' +
          (state.updateAvailable && latestName ? '<span class="settings-go-update">去更新</span>' : '') +
          '<span class="settings-chevron">' + IC.chevron + '</span>' +
        '</button>' +
        '<div class="settings-card settings-version-row">' +
          '<span class="settings-version-label">当前版本</span>' +
          '<span class="settings-version-value">v' + APP_VERSION + '（' + APP_VERSION_CODE + '）</span>' +
        '</div>' +
      '</div></div>' +
    '</div>';
    return html;
  }

  function updateDialogHtml() {
    if (!state.updateDialogVisible || !state.latestAppVersion) return '';
    var latest = state.latestAppVersion;
    return '<div class="modal-mask" data-action="update-later">' +
      '<div class="update-dialog" data-stop="1">' +
        '<div class="update-dialog-title">发现新版本 v' + esc(latest.versionName) + '</div>' +
        '<div class="update-dialog-body">' +
          '<div class="update-dialog-current">当前版本：v' + APP_VERSION + '</div>' +
          (latest.notes ? '<div class="update-dialog-notes">' + esc(latest.notes) + '</div>' : '') +
          '<div class="update-dialog-tip">点击「立即更新」将打开浏览器下载新版安装包。</div>' +
        '</div>' +
        '<div class="update-dialog-actions">' +
          '<button class="update-dialog-btn subtle" data-action="update-later">稍后再说</button>' +
          '<button class="update-dialog-btn primary" data-action="update-now">立即更新</button>' +
        '</div>' +
      '</div>' +
    '</div>';
  }

  /* ---------------------------------------------------------------------
   * 发布
   * ------------------------------------------------------------------- */
  function sheetHtml() {
    if (!state.sheetOpen) return '';
    var cid = state.publishCommunity;
    var isZhihu = cid === 'c_zhihu';
    return '<div class="sheet-mask" data-action="close-sheet"><div class="sheet" data-stop="1">' +
      '<div class="sheet-handle"></div>' +
      '<button class="sheet-option" data-action="sheet-pick" data-kind="ALBUM">' + IC.image + '<span>从相册选择</span></button>' +
      '<button class="sheet-option" data-action="sheet-pick" data-kind="CAMERA">' + IC.camera + '<span>相机（拍摄与直播）</span></button>' +
      '<button class="sheet-option" data-action="sheet-pick" data-kind="TEXT">' + IC.edit + '<span>写文字</span></button>' +
      '<button class="sheet-option cancel" data-action="close-sheet">取消</button>' +
    '</div></div>';
  }

  function composeHtml() {
    var comms = COMMUNITIES.filter(function (c) { return c.id !== 'c_all'; });
    var html = '<div class="compose-page">' +
      '<div class="overlay-topbar"><button class="icon-btn" data-action="compose-cancel">' + IC.close + '</button>' +
        '<span class="title">发布新内容</span>' +
        '<button class="publish-btn" data-action="compose-publish">发布</button></div>' +
      '<div class="compose-body">' +
        '<input id="composeTitle" class="compose-title-input" type="text" maxlength="40" placeholder="标题（必填）" />' +
        '<textarea id="composeContent" class="compose-textarea" placeholder="分享你的新鲜事、资源或经验..."></textarea>' +
        '<div class="compose-label">发布到社区</div><div class="compose-comm-chips">';
    comms.forEach(function (c) {
      html += '<button class="chip' + (state.composeCommunity === c.id ? ' active' : '') + '" data-action="set-compose-community" data-id="' + c.id + '">' + esc(c.name) + '</button>';
    });
    html += '</div>';
    if (state.composeCommunity === 'c_zhihu') {
      html += '<div class="compose-tip">知乎社区发帖需要站长邀请的权限，当前演示账号没有发帖权限，建议选择其他社区。</div>';
    }
    html += '<div class="compose-tip">网页版为静态演示：发布的内容只保存在当前页面，刷新后会恢复初始数据，不会上传到任何服务器。</div>';
    html += '</div></div>';
    return html;
  }

  /* ---------------------------------------------------------------------
   * 帖子详情
   * ------------------------------------------------------------------- */
  function detailOverlayHtml(post) {
    if (post.kind === 'QUESTION') return zhihuDetailOverlayHtml(post);
    var a = authorOf(post);
    var comm = communityOf(post.communityId);
    var liked = !!state.liked[post.id];
    var faved = !!state.favorites[post.id];
    var comments = commentsOf(post);
    var followed = !!state.following[a.id];
    var tags = (post.tags || []).map(function (t) { return '<span class="detail-tag">#' + esc(t) + '</span>'; }).join('');
    var html = '<div class="overlay"><div class="detail-page">';
    html += '<div class="detail-topbar">' +
      '<button class="icon-btn" data-action="close-detail" aria-label="返回">' + IC.back + '</button>' +
      '<div class="detail-author-bar">' + avatarHtml(a, 'md') + '<span class="name">' + esc(a.name) + '</span>' + (a.badge ? '<span class="badge-pill">' + esc(a.badge) + '</span>' : '') + '</div>' +
      '<button class="follow-btn' + (followed ? ' following' : '') + '" data-action="toggle-follow" data-id="' + esc(a.id) + '">' + (followed ? '已关注' : '关注') + '</button>' +
      '<button class="icon-btn" data-action="toast" data-msg="演示页面：更多操作暂未开放">' + IC.more + '</button>' +
    '</div>';
    html += '<div class="detail-scroll" id="detailScroll">';
    html += GT.coverHtml(post.palette, post.title, 'detail-cover', '');
    html += '<div class="detail-body">';
    html += '<h1 class="detail-title">' + esc(post.title) + '</h1>';
    html += '<p class="detail-content">' + esc(post.content) + '</p>';
    if (tags) html += '<div class="detail-tags">' + tags + '</div>';
    if (post.kind === 'RESOURCE') {
      html += '<div class="detail-resource-card"><div class="res-icon">' + IC.code + '</div>' +
        '<div><div class="res-title">' + esc(post.mediaLabel || '原创资源文件') + '</div>' +
        '<div class="res-sub">' + esc(post.category || '原创资源') + ' · ' + esc(post.version || 'v1.0') + ' · 已售 ' + formatCount((post.likes || 0) * 9 + 120) + '</div></div>' +
        '<div class="res-price">' + (post.price > 0 ? '¥' + post.price : '免费') + '</div></div>';
    }
    html += '<div class="related-searches"><div class="rs-title">猜你想搜</div><div class="rs-chips">' +
      '<button class="rs-chip" data-action="toast" data-msg="演示页面：搜索词推荐暂未开放">#' + esc(comm.name) + '</button>' +
      '<button class="rs-chip" data-action="toast" data-msg="演示页面：搜索词推荐暂未开放">#瓜条内测</button>' +
      '<button class="rs-chip" data-action="toast" data-msg="演示页面：搜索词推荐暂未开放">#平板日常</button>' +
      (post.tags && post.tags[0] ? '<button class="rs-chip" data-action="toast" data-msg="演示页面：搜索词推荐暂未开放">#' + esc(post.tags[0]) + '</button>' : '') +
    '</div></div>';
    html += '<div class="detail-community-card" data-action="open-comm-overlay" data-id="' + comm.id + '">' +
      commAvatarHtml(comm, '', true) +
      '<div><div class="dc-name">' + esc(comm.name) + '</div><div class="dc-sub">' + commStatsText(comm) + '</div></div>' +
      '<span class="dc-arrow">' + IC.arrowRight + '</span>' +
    '</div>';
    html += '<div class="detail-comments-head"><b>共 ' + comments.length + ' 条评论</b><span>' + formatCount(likesOf(post)) + ' 人觉得很赞</span></div>';
    if (!comments.length) {
      html += '<div class="empty-state" style="padding:26px 0"><b>还没有评论</b>来写下第一条内测评论吧。</div>';
    } else {
      comments.forEach(function (c, idx) {
        var cAuthor = AUTHORS[c.authorId] || { name: c.authorName || '瓜条瓜友', color: c.color || '#958D82', badge: '' };
        var likeKey = post.id + ':' + idx;
        var cl = (c.likes || 0) + (state.commentLikes[likeKey] ? 1 : 0);
        html += '<div class="comment-row">' + avatarHtml(cAuthor, 'sm') +
          '<div class="comment-main">' +
            '<div class="comment-name"><span>' + esc(cAuthor.name) + '</span>' + (c.authorId === post.authorId ? '<span class="c-author-tag">作者</span>' : '') +
              (cAuthor.badge ? '<span class="badge-pill">' + esc(cAuthor.badge) + '</span>' : '') +
              '<span class="c-time">' + (c.mine ? '刚刚' : formatAge(Math.max(1, Math.floor(ageMinutesOf(post) * 0.6)))) + '</span></div>' +
            '<div class="comment-text">' + esc(c.text) + '</div>' +
            '<div class="comment-foot"><button data-action="like-comment" data-id="' + esc(likeKey) + '">' + IC.heart + ' ' + cl + '</button>' +
              '<button data-action="focus-comment">' + IC.comment + ' 回复</button></div>' +
          '</div>' +
        '</div>';
      });
    }
    html += '</div></div>';
    html += '<div class="detail-actionbar">' +
      '<input id="commentInput" class="comment-input" type="text" maxlength="200" placeholder="说点什么..." />' +
      '<button class="detail-action-btn' + (liked ? ' liked' : '') + '" data-action="toggle-like" data-id="' + esc(post.id) + '">' + (liked ? IC.heartFill : IC.heart) + '<span>' + formatCount(likesOf(post)) + '</span></button>' +
      '<button class="detail-action-btn' + (faved ? ' faved' : '') + '" data-action="toggle-fav" data-id="' + esc(post.id) + '">' + (faved ? IC.starFill : IC.star) + '<span>收藏</span></button>' +
      '<button class="send-btn" data-action="send-comment" data-id="' + esc(post.id) + '">发送</button>' +
    '</div>';
    html += '</div></div>';
    return html;
  }

  function zhihuDetailOverlayHtml(post) {
    var answers = sortedAnswers(post);
    var qFollowed = !!state.following['q:' + post.id];
    var html = '<div class="overlay"><div class="detail-page">';
    html += '<div class="overlay-topbar"><button class="icon-btn" data-action="close-detail" aria-label="返回">' + IC.back + '</button>' +
      '<span class="title">问题详情</span><button class="icon-btn" data-action="toast" data-msg="演示页面：更多操作暂未开放">' + IC.more + '</button></div>';
    html += '<div class="detail-scroll" id="detailScroll"><div class="zhihu-detail">';
    html += '<h1 class="zhihu-detail-question">' + esc(stripAsk(post.title)) + '</h1>';
    html += '<div class="zhihu-detail-meta">' + answers.length + ' 个回答 · ' + formatCount((post.favorites || 0) * 128 + 260) + ' 人关注 · ' + formatCount(viewsOf(post) + 12000) + ' 浏览</div>';
    html += '<div class="zhihu-detail-desc">' + esc(post.content) + '</div>';
    html += '<div class="zhihu-detail-actions">' +
      '<button class="btn btn-outline' + (qFollowed ? ' joined' : '') + '" style="flex:1;padding:9px 0" data-action="zhihu-follow" data-id="' + esc(post.id) + '">' + (qFollowed ? '已关注问题' : '关注问题') + '</button>' +
      '<button class="btn btn-orange" style="flex:1;padding:9px 0" data-action="focus-zhihu-answer">写回答</button>' +
    '</div>';
    if (!answers.length) {
      html += '<div class="empty-state"><b>还没有回答</b>写下你的第一个回答吧。</div>';
    }
    answers.forEach(function (ans, idx) {
      var a = AUTHORS[ans.authorId] || { name: ans.authorName || '瓜条瓜友', color: ans.color || '#958D82', badge: '' };
      var vKey = post.id + ':' + idx;
      var voted = !!state.voted[vKey];
      var author = authorOf(post);
      var dateStr = formatDateTime(post.createdAt - (idx * 36 + 10) * 60000);
      html += '<div class="zhihu-answer-item">' +
        '<div class="zhihu-answer-head">' + avatarHtml(a, 'md') +
          '<div class="info"><div class="an">' + esc(a.name) + '</div><div class="ab">' + esc(a.badge || '瓜条答主') + ' · ' + esc(a.handle || '') + '</div></div>' +
          (a.name !== author.name ? '<button class="follow-btn' + (state.following[ans.authorId] ? ' following' : '') + '" data-action="toggle-follow" data-id="' + esc(ans.authorId) + '">' + (state.following[ans.authorId] ? '已关注' : '关注') + '</button>' : '') +
        '</div>' +
        '<p class="zhihu-answer-text">' + esc(ans.text) + '</p>' +
        '<div class="zhihu-answer-foot">' +
          '<button class="zhihu-vote-btn' + (voted ? ' voted' : '') + '" data-action="zhihu-vote" data-key="' + esc(vKey) + '">' + IC.thumbUp + ' ' + ((ans.likes || 0) + (voted ? 1 : 0)) + ' 人赞同了该回答</button>' +
          '<span>' + esc(dateStr) + ' · 瓜条</span>' +
        '</div>' +
      '</div>';
    });
    html += '<div style="font-size:12px;color:var(--ink-faint);text-align:center;padding:18px 0 4px">演示数据 · 仅展示内测问答与回答</div>';
    html += '</div></div>';
    html += '<div class="detail-actionbar">' +
      '<input id="zhihuAnswerInput" class="comment-input" type="text" maxlength="500" placeholder="写回答..." />' +
      '<button class="send-btn" data-action="zhihu-answer-submit" data-id="' + esc(post.id) + '">发布回答</button>' +
    '</div>';
    html += '</div></div>';
    return html;
  }

  function commOverlayHtml() {
    if (!state.openedCommunityId) return '';
    var c = communityOf(state.openedCommunityId);
    return '<div class="overlay fade"><div class="overlay-topbar">' +
      '<button class="icon-btn" data-action="close-comm-overlay" aria-label="返回">' + IC.back + '</button>' +
      '<span class="title">' + esc(c.name) + '</span>' + '<span style="width:38px"></span></div>' +
      '<div class="overlay-scroll" id="commOverlayScroll"><div class="community-home">' + communityHomeInner(c, true) + '</div></div></div>';
  }

  /* ---------------------------------------------------------------------
   * 搜索页
   * ------------------------------------------------------------------- */
  function searchResultsHtml() {
    var q = state.searchQuery.trim().toLowerCase();
    if (!q) {
      var sugg = ['平板', '模板', '羊毛', '手写笔记', '桌面布置', '效率', '胶片'];
      return '<div class="search-suggest"><b>搜索建议</b><div class="suggest-chips">' +
        sugg.map(function (s) { return '<button class="suggest-chip" data-action="suggest-search" data-q="' + s + '">' + s + '</button>'; }).join('') +
      '</div></div>';
    }
    var list = allPosts().filter(function (p) {
      if (p.kind === 'BOUNTY') return false;
      var comm = communityOf(p.communityId);
      var a = authorOf(p);
      var hay = (p.title + ' ' + p.content + ' ' + (p.tags || []).join(' ') + ' ' + comm.name + ' ' + a.name).toLowerCase();
      return hay.indexOf(q) !== -1;
    }).sort(sortByHot);
    if (!list.length) {
      return '<div class="search-empty">没有找到与“' + esc(state.searchQuery.trim()) + '”相关的内容<br>换个关键词试试吧</div>';
    }
    var html = '<div style="padding:10px 16px 0;font-size:12px;color:var(--ink-faint)">找到 ' + list.length + ' 条相关内容</div><div class="search-result-list">';
    list.forEach(function (p) {
      var comm = communityOf(p.communityId);
      var a = authorOf(p);
      html += '<div class="search-result-row" data-action="open-detail" data-id="' + esc(p.id) + '">' +
        '<div class="search-result-title">' + esc(p.title) + '</div>' +
        '<div class="search-result-meta"><span>' + esc(comm.name) + '</span><span>' + esc(a.name) + '</span><span>❤ ' + formatCount(likesOf(p)) + '</span><span>' + (p.kind === 'QUESTION' ? '问答' : p.kind === 'RESOURCE' ? '资源' : '帖子') + '</span></div>' +
      '</div>';
    });
    return html + '</div>';
  }
  function searchOverlayHtml() {
    if (!state.searchOpen) return '';
    return '<div class="overlay fade"><div class="search-bar-row">' +
      '<input id="searchInput" class="search-bar-input" type="search" placeholder="搜索帖子、话题、社区" value="' + esc(state.searchQuery) + '" />' +
      '<button class="search-cancel" data-action="close-search">取消</button></div>' +
      '<div class="overlay-scroll" id="searchResults">' + searchResultsHtml() + '</div></div>';
  }

  /* ---------------------------------------------------------------------
   * 渲染
   * ------------------------------------------------------------------- */
  function pageHtml() {
    switch (state.view) {
      case 'market': return marketHtml();
      case 'messages': return messagesHtml();
      case 'profile': return profileHtml();
      case 'settings': return settingsHtml();
      case 'publish': return composeHtml();
      default: return homeHtml();
    }
  }

  function overlayHtml() {
    var html = '';
    var detailHtml = '';
    if (state.detailPostId) {
      var p = getPost(state.detailPostId);
      if (p) detailHtml = detailOverlayHtml(p);
    }
    var commHtml = state.openedCommunityId ? commOverlayHtml() : '';
    if (state.openedCommunityId && state.commOverlayOnTop) html = detailHtml + commHtml;
    else html = commHtml + detailHtml;
    html += searchOverlayHtml();
    html += sheetHtml();
    html += updateDialogHtml();
    return html;
  }

  function showRefreshRing() {
    if (!elRefresh) return;
    clearTimeout(refreshTimer);
    clearTimeout(refreshHideTimer);
    elRefresh.classList.toggle('below-subbar', !!document.getElementById('subbar'));
    elRefresh.hidden = false;
    elRefresh.classList.remove('show');
    // 强制重排以重新播放动画
    void elRefresh.offsetWidth;
    elRefresh.classList.add('show');
    refreshTimer = setTimeout(function () {
      elRefresh.classList.remove('show');
      refreshHideTimer = setTimeout(function () { elRefresh.hidden = true; }, 180);
    }, 850);
  }

  function triggerRefresh() {
    showRefreshRing();
  }

  function openHomeFeed(refresh) {
    state.view = 'home';
    state.homeTab = 'DISCOVER';
    state.discoverTab = 'RECOMMEND';
    state.channelCommunityId = null;
    closeSubbar();
    render({ resetScroll: true });
    if (refresh !== false) triggerRefresh();
  }

  function render(opts) {
    opts = opts || {};
    var key = pageKey();
    elTop.innerHTML = topHtml();
    elContent.innerHTML = pageHtml();
    var targetScroll = opts.resetScroll ? 0 : (scrollPos[key] || 0);
    elContent.scrollTop = targetScroll;
    if (opts.resetScroll) scrollPos[key] = 0;
    elBottom.className = 'bottombar' + (bottomHidden() ? ' hidden' : '');
    elBottom.innerHTML = bottomHtml();
    elOverlays.innerHTML = overlayHtml();
    var ds = document.getElementById('detailScroll');
    if (ds) ds.scrollTop = opts.resetDetail ? 0 : detailScrollPos;
    if (opts.resetDetail) detailScrollPos = 0;
    var cos = document.getElementById('commOverlayScroll');
    if (cos) cos.scrollTop = opts.resetComm ? 0 : commOverlayPos;
    if (opts.resetComm) commOverlayPos = 0;
    lastY = elContent.scrollTop;
    if (opts.focus) {
      var f = document.querySelector(opts.focus);
      if (f) { try { f.focus(); if (f.setSelectionRange && f.value) f.setSelectionRange(f.value.length, f.value.length); } catch (err) {} }
    }
  }

  function closeSubbar() {
    state.subbarHidden = false;
    var sb = document.getElementById('subbar');
    if (sb) sb.classList.remove('collapsed');
  }

  /* ---------------------------------------------------------------------
   * 事件：点击
   * ------------------------------------------------------------------- */
  document.addEventListener('click', function (e) {
    if (Date.now() < suppressClickUntil) {
      suppressClickUntil = 0;
      e.preventDefault();
      e.stopPropagation();
      return;
    }
    var stopEl = e.target.closest('[data-stop]');
    var actEl = e.target.closest('[data-action]');
    if (!actEl) return;
    if (stopEl && actEl !== stopEl && !stopEl.contains(actEl)) return;
    var action = actEl.dataset.action;

    if (action === 'tab-home') {
      var tab = actEl.dataset.tab;
      if (state.view !== 'home') { state.view = 'home'; }
      if (tab === 'COMMUNITY' && state.homeTab === 'COMMUNITY') state.channelCommunityId = null;
      else if (state.homeTab !== tab) state.channelCommunityId = null;
      state.homeTab = tab;
      closeSubbar();
      render({ resetScroll: true });
      triggerRefresh();
      return;
    }
    if (action === 'tab-discover') {
      state.view = 'home';
      state.homeTab = 'DISCOVER';
      state.channelCommunityId = null;
      state.discoverTab = actEl.dataset.tab;
      closeSubbar();
      render({ resetScroll: true });
      triggerRefresh();
      return;
    }
    if (action === 'nav-view') {
      var v = actEl.dataset.view;
      if (v === 'home') {
        openHomeFeed(true);
        return;
      }
      state.view = v;
      closeSubbar();
      render({ resetScroll: true });
      if (v === 'profile') checkForUpdate(true);
      return;
    }
    if (action === 'open-search') {
      state.searchOpen = true;
      state.searchQuery = '';
      render({ focus: '#searchInput' });
      return;
    }
    if (action === 'close-search') {
      state.searchOpen = false;
      render();
      return;
    }
    if (action === 'suggest-search') {
      state.searchQuery = actEl.dataset.q;
      var si = document.getElementById('searchInput');
      if (si) { si.value = state.searchQuery; si.focus(); }
      var sr = document.getElementById('searchResults');
      if (sr) sr.innerHTML = searchResultsHtml();
      return;
    }
    if (action === 'set-hot-range') {
      state.hotRange = Number(actEl.dataset.range) || 0;
      render();
      return;
    }
    if (action === 'open-channel-community') {
      var cid = actEl.dataset.id;
      state.homeTab = 'COMMUNITY';
      state.channelCommunityId = cid;
      state.commTab = 1;
      state.commSearch = '';
      closeSubbar();
      render({ resetScroll: true });
      return;
    }
    if (action === 'set-comm-tab') {
      state.commTab = Number(actEl.dataset.tab);
      state.commHotRange = 0;
      render();
      return;
    }
    if (action === 'set-comm-hot-range') {
      state.commHotRange = Number(actEl.dataset.range) || 0;
      render();
      return;
    }
    if (action === 'toggle-join') {
      var jid = actEl.dataset.id;
      state.joined[jid] = !state.joined[jid];
      toast(state.joined[jid] ? '已关注「' + communityOf(jid).name + '」' : '已取消关注「' + communityOf(jid).name + '」');
      render();
      return;
    }
    if (action === 'comm-post') {
      var pcid = actEl.dataset.id;
      if (pcid === 'c_zhihu') { toast('您未获取发帖权限，请联系客服申请。'); return; }
      state.publishCommunity = pcid;
      state.sheetOpen = true;
      render();
      return;
    }
    if (action === 'open-detail') {
      var id = actEl.dataset.id;
      if (!id) return;
      state.detailPostId = id;
      state.searchOpen = false;
      state.commOverlayOnTop = false;
      detailScrollPos = 0;
      render({ resetDetail: true });
      return;
    }
    if (action === 'close-detail') {
      state.detailPostId = null;
      state.commOverlayOnTop = !!state.openedCommunityId;
      detailScrollPos = 0;
      render({ resetDetail: true });
      return;
    }
    if (action === 'open-comm-overlay') {
      var ocid = actEl.dataset.id;
      state.openedCommunityId = ocid;
      state.openedFromDetail = true;
      state.commOverlayOnTop = true;
      state.commTab = 1;
      state.commSearch = '';
      state.commHotRange = 0;
      commOverlayPos = 0;
      render({ resetComm: true });
      return;
    }
    if (action === 'close-comm-overlay') {
      state.openedCommunityId = null;
      state.openedFromDetail = false;
      state.commOverlayOnTop = false;
      commOverlayPos = 0;
      render({ resetComm: true });
      return;
    }
    if (action === 'toggle-like') {
      var lid = actEl.dataset.id;
      state.liked[lid] = !state.liked[lid];
      render();
      return;
    }
    if (action === 'toggle-fav') {
      var fid = actEl.dataset.id;
      state.favorites[fid] = !state.favorites[fid];
      toast(state.favorites[fid] ? '已收藏' : '已取消收藏');
      render();
      return;
    }
    if (action === 'toggle-follow') {
      var auid = actEl.dataset.id;
      state.following[auid] = !state.following[auid];
      var aname = (AUTHORS[auid] && AUTHORS[auid].name) || '该用户';
      toast(state.following[auid] ? '已关注 ' + aname : '已取消关注 ' + aname);
      render();
      return;
    }
    if (action === 'send-comment') {
      var pid = actEl.dataset.id;
      var input = document.getElementById('commentInput');
      var text = input ? input.value.trim() : '';
      if (!text) { toast('先写点评论内容吧'); if (input) input.focus(); return; }
      if (!state.commentsAdded[pid]) state.commentsAdded[pid] = [];
      var me = AUTHORS.u_me;
      state.commentsAdded[pid].push({ authorId: 'u_me', authorName: me.name, color: me.color, text: text, likes: 0, mine: true });
      toast('评论已发送（演示）');
      var post = getPost(pid);
      if (post) post.likes = post.likes || 0;
      render();
      var ds = document.getElementById('detailScroll');
      if (ds) { detailScrollPos = ds.scrollHeight; ds.scrollTop = ds.scrollHeight; }
      return;
    }
    if (action === 'focus-comment') {
      var ci = document.getElementById('commentInput');
      if (ci) ci.focus();
      return;
    }
    if (action === 'like-comment') {
      var key = actEl.dataset.id;
      state.commentLikes[key] = !state.commentLikes[key];
      render();
      return;
    }
    if (action === 'zhihu-vote') {
      var vk = actEl.dataset.key;
      state.voted[vk] = !state.voted[vk];
      render();
      return;
    }
    if (action === 'zhihu-follow') {
      var qid = actEl.dataset.id;
      state.following['q:' + qid] = !state.following['q:' + qid];
      toast(state.following['q:' + qid] ? '已关注该问题' : '已取消关注');
      render();
      return;
    }
    if (action === 'focus-zhihu-answer') {
      var zi = document.getElementById('zhihuAnswerInput');
      if (zi) zi.focus();
      return;
    }
    if (action === 'zhihu-answer-submit') {
      var zpid = actEl.dataset.id;
      var zin = document.getElementById('zhihuAnswerInput');
      var ztext = zin ? zin.value.trim() : '';
      if (!ztext) { toast('先写下你的回答吧'); if (zin) zin.focus(); return; }
      if (!state.commentsAdded[zpid]) state.commentsAdded[zpid] = [];
      var me2 = AUTHORS.u_me;
      state.commentsAdded[zpid].push({ authorId: 'u_me', authorName: me2.name, color: me2.color, text: ztext, likes: 1, mine: true });
      toast('回答已发布（演示）');
      render();
      var ds2 = document.getElementById('detailScroll');
      if (ds2) { detailScrollPos = ds2.scrollHeight; ds2.scrollTop = ds2.scrollHeight; }
      return;
    }
    if (action === 'open-sheet') {
      state.publishCommunity = 'c_resource';
      state.sheetOpen = true;
      render();
      return;
    }
    if (action === 'close-sheet') {
      state.sheetOpen = false;
      render();
      return;
    }
    if (action === 'sheet-pick') {
      state.sheetOpen = false;
      state.composeCommunity = state.publishCommunity === 'c_all' || state.publishCommunity === 'c_zhihu' ? 'c_resource' : state.publishCommunity;
      state.view = 'publish';
      render({ resetScroll: true });
      return;
    }
    if (action === 'compose-cancel') {
      state.view = 'home';
      render({ resetScroll: true });
      return;
    }
    if (action === 'set-compose-community') {
      state.composeCommunity = actEl.dataset.id;
      render();
      return;
    }
    if (action === 'compose-publish') {
      var titleEl = document.getElementById('composeTitle');
      var contentEl = document.getElementById('composeContent');
      var title = titleEl ? titleEl.value.trim() : '';
      var content = contentEl ? contentEl.value.trim() : '';
      if (!title) { toast('给帖子起个标题吧'); if (titleEl) titleEl.focus(); return; }
      if (!content) { toast('正文内容不能为空'); if (contentEl) contentEl.focus(); return; }
      if (state.composeCommunity === 'c_zhihu') {
        toast('您未获取发帖权限，请联系客服申请。');
        return;
      }
      var newPost = {
        id: 'u_' + Date.now(),
        kind: state.composeCommunity === 'c_wool' ? 'IMAGE_TEXT' : 'IMAGE_TEXT',
        communityId: state.composeCommunity,
        authorId: 'u_me',
        title: title,
        content: content,
        tags: ['瓜条内测'],
        palette: Math.floor(Math.random() * 8),
        likes: 0,
        favorites: 0,
        comments: [],
        hotScore: 99999,
        views: 0,
        isLocal: true,
        createdAt: Date.now()
      };
      state.userPosts.unshift(newPost);
      state.view = 'home';
      state.homeTab = 'DISCOVER';
      state.discoverTab = 'RECOMMEND';
      state.channelCommunityId = null;
      closeSubbar();
      toast('发布成功（演示数据仅保存在当前页面）');
      render({ resetScroll: true });
      return;
    }
    if (action === 'set-market-cat') {
      state.marketCat = actEl.dataset.cat;
      render();
      return;
    }
    if (action === 'set-profile-tab') {
      state.profileTab = actEl.dataset.tab;
      render();
      return;
    }
    if (action === 'open-settings') {
      state.view = 'settings';
      closeSubbar();
      render({ resetScroll: true });
      checkForUpdate(true);
      return;
    }
    if (action === 'close-settings') {
      state.view = 'profile';
      render({ resetScroll: true });
      return;
    }
    if (action === 'open-update-dialog') {
      openUpdateDialog();
      return;
    }
    if (action === 'update-later') {
      state.updateDialogVisible = false;
      render();
      return;
    }
    if (action === 'update-now') {
      var url = state.latestAppVersion && state.latestAppVersion.apkUrl;
      state.updateDialogVisible = false;
      render();
      if (url) window.open(url, '_blank');
      return;
    }
    if (action === 'logout') {
      toast('网页演示版已模拟退出登录');
      return;
    }
    if (action === 'profile-go-publish') {
      state.view = 'publish';
      state.composeCommunity = 'c_resource';
      render({ resetScroll: true });
      return;
    }
    if (action === 'profile-go-home') {
      openHomeFeed(true);
      return;
    }
    if (action === 'mark-all-read') {
      var hadUnread = state.messages.some(function (m) { return m.unread; });
      state.messages.forEach(function (m) { m.unread = false; });
      if (hadUnread) toast('已全部标为已读');
      render();
      return;
    }
    if (action === 'toast') {
      toast(actEl.dataset.msg || '演示页面：该功能暂未开放');
      return;
    }
  });

  /* ---------------------------------------------------------------------
   * 事件：输入
   * ------------------------------------------------------------------- */
  document.addEventListener('input', function (e) {
    if (e.target.id === 'searchInput') {
      state.searchQuery = e.target.value;
      var sr = document.getElementById('searchResults');
      if (sr) sr.innerHTML = searchResultsHtml();
      return;
    }
    if (e.target.id === 'commSearchInput') {
      state.commSearch = e.target.value;
      var cid = (state.openedCommunityId && state.commOverlayOnTop) ? state.openedCommunityId : state.channelCommunityId;
      var root = (state.openedCommunityId && state.commOverlayOnTop) ? document.getElementById('commOverlayScroll') : elContent;
      var wrap = root ? root.querySelector('#commListWrap') : null;
      if (cid && wrap) wrap.innerHTML = communityListHtml(communityOf(cid));
      return;
    }
  });

  /* 回车发送评论 / 回答 / 搜索 */
  document.addEventListener('keydown', function (e) {
    if (e.key !== 'Enter') return;
    if (e.target.id === 'commentInput') {
      e.preventDefault();
      var btn = document.querySelector('.detail-actionbar .send-btn[data-action="send-comment"]');
      if (btn) btn.click();
    } else if (e.target.id === 'zhihuAnswerInput') {
      e.preventDefault();
      var zbtn = document.querySelector('.detail-actionbar .send-btn[data-action="zhihu-answer-submit"]');
      if (zbtn) zbtn.click();
    } else if (e.target.id === 'searchInput') {
      e.preventDefault();
      e.target.blur();
    }
  });

  /* ---------------------------------------------------------------------
   * 滚动：二级标签上滑收起、回顶显示 + 滚动位置记忆
   * ------------------------------------------------------------------- */
  function onScroll(e) {
    var t = e.target;
    if (t === elContent) {
      var y = elContent.scrollTop;
      scrollPos[pageKey()] = y;
      var sb = document.getElementById('subbar');
      if (sb) {
        if (y > 40 && y > lastY + 2) {
          if (!sb.classList.contains('collapsed')) { sb.classList.add('collapsed'); state.subbarHidden = true; }
        } else if (y <= 8 || y < lastY - 6) {
          if (sb.classList.contains('collapsed')) { sb.classList.remove('collapsed'); state.subbarHidden = false; }
        }
      }
      lastY = y;
    } else if (t && t.id === 'detailScroll') {
      detailScrollPos = t.scrollTop;
    } else if (t && t.id === 'commOverlayScroll') {
      commOverlayPos = t.scrollTop;
    }
  }
  document.addEventListener('scroll', onScroll, true);

  /* ---------------------------------------------------------------------
   * 下拉刷新（仅首页发现/关注/社区列表）
   * ------------------------------------------------------------------- */
  var pullStartY = null;
  var pullStartX = 0;
  var pullArmed = false;
  function canPullRefresh() {
    return state.view === 'home' && (elContent.scrollTop || 0) <= 0;
  }
  function pullStart(y, x) {
    if (!canPullRefresh()) { pullStartY = null; return; }
    pullStartY = y;
    pullStartX = x;
    pullArmed = false;
  }
  function pullMove(y, x) {
    if (pullStartY == null) return;
    var dy = y - pullStartY;
    var dx = Math.abs(x - pullStartX);
    if (dy > 12 && dy > dx * 1.2 && canPullRefresh()) {
      if (dy > 70) pullArmed = true;
    }
  }
  function pullEnd() {
    if (pullStartY == null) return;
    var fire = pullArmed;
    pullStartY = null;
    pullArmed = false;
    if (fire) {
      suppressClickUntil = Date.now() + 350;
      triggerRefresh();
    }
  }
  elContent.addEventListener('touchstart', function (e) {
    if (!e.touches || e.touches.length !== 1) { pullStartY = null; return; }
    pullStart(e.touches[0].clientY, e.touches[0].clientX);
  }, { passive: true });
  elContent.addEventListener('touchmove', function (e) {
    if (!e.touches || e.touches.length !== 1) return;
    pullMove(e.touches[0].clientY, e.touches[0].clientX);
  }, { passive: true });
  elContent.addEventListener('touchend', pullEnd);
  elContent.addEventListener('touchcancel', pullEnd);
  elContent.addEventListener('mousedown', function (e) {
    if (e.button !== 0) return;
    if (e.target.closest('button, input, textarea, a, .detail-actionbar')) return;
    pullStart(e.clientY, e.clientX);
  });
  elContent.addEventListener('mousemove', function (e) {
    if (e.buttons !== 1) { if (pullStartY != null) pullEnd(); return; }
    pullMove(e.clientY, e.clientX);
  });
  elContent.addEventListener('mouseup', pullEnd);
  elContent.addEventListener('mouseleave', pullEnd);

  /* ---------------------------------------------------------------------
   * 启动
   * ------------------------------------------------------------------- */
  render();
  checkForUpdate(true);
  window.__GUATIAO__ = { state: state, render: render, openDetail: function (id) { state.detailPostId = id; render({ resetDetail: true }); }, triggerRefresh: triggerRefresh, checkForUpdate: checkForUpdate, openHomeFeed: openHomeFeed };
})();