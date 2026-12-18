/* 小米平板横屏社区首页 · 网页版（纯静态、无外部依赖） */
(function () {
  'use strict';

  // -------------------------------------------------------------------------
  // 基础数据（来自 App 种子数据）
  // -------------------------------------------------------------------------

  var PALETTES = [
    ['#FF7A2F', '#FFB25C', '#FFE0B2'],
    ['#245F5B', '#5CA396', '#CDE6D6'],
    ['#4F52C9', '#8E86EA', '#E1D9FF'],
    ['#24262B', '#4B505B', '#E7A33E'],
    ['#A64B12', '#DD9955', '#F7E3C3'],
    ['#1D4FB8', '#5B9AF0', '#D7E8FD'],
    ['#B13A67', '#EE82AA', '#FBE0EB'],
    ['#1D6B45', '#63B07F', '#D8F0DF']
  ];

  var AUTHORS = {
    u_me:    { name: '橙子机友',   color: '#FF7A2F', badge: '内测体验官' },
    u_lin:   { name: '林檎同学',   color: '#70894B', badge: '内测创作者' },
    u_azhao: { name: '阿照不加糖', color: '#5B5FE0', badge: '内测创作者' },
    u_momo:  { name: '莫莫的效率桌', color: '#4A4F58', badge: '原创作者' },
    u_keke:  { name: '可可写代码', color: '#E07A2F', badge: '内测创作者' },
    u_gua:   { name: '瓜田观察员', color: '#2F6FD0', badge: '社群管理员' },
    u_xia:   { name: '夏木同学',   color: '#C93F86', badge: '内测机友' }
  };

  // 当前登录的测试账号（评论时使用）
  var ME = AUTHORS.u_me;

  var COMMUNITIES = {
    c_pad: '小米平板内测圈',
    c_photo: '影像创作社',
    c_efficiency: '效率研究所',
    c_gossip: '吃瓜情报局',
    c_code: '玩机开发组'
  };

  var KIND_LABEL = {
    IMAGE_TEXT: '图文',
    QUESTION: '提问',
    BOUNTY: '悬赏',
    RESOURCE: '资源'
  };

  function comment(authorId, text) {
    var a = AUTHORS[authorId];
    return { authorId: authorId, authorName: a.name, color: a.color, text: text };
  }

  // 按“推荐”流顺序（最新在前）排列
  var POSTS = [
    {
      id: 'p_1001', kind: 'IMAGE_TEXT', communityId: 'c_pad', authorId: 'u_lin',
      title: '小米平板横屏桌面这样排，效率真的会翻倍',
      content: '把平板当主力学习设备用了一个月，最后固定成这套横屏桌面：\n\n1. 左侧放日程和待办小组件，抬眼就能看到今天最重要的三件事；\n2. 中间留给浏览器和笔记，分屏比例 1:1 最适合边看边记；\n3. 右侧只放两个高频应用，减少在桌面来回找图标的时间。\n\n这套布局在 12.4 英寸平板上刚刚好，横屏旋转后图标也不会乱。大家有更顺手的排列方式吗？',
      tags: ['横屏效率', '桌面布局', '小米平板'],
      ageMinutes: 120, palette: 0, mediaLabel: '内测配图 · 横屏三栏桌面', likes: 86, favorites: 34,
      comments: [
        comment('u_momo', '这个三栏比例很舒服，左窄右宽在平板上看文档刚好。'),
        comment('u_lin', '壁纸用的是系统自带的低饱和系列，图标包叫「留白」，都是平板自带主题商店里的。'),
        comment('u_azhao', '横屏状态栏收纳做得好，学习一下。')
      ]
    },
    {
      id: 'p_2001', kind: 'BOUNTY', communityId: 'c_gossip', authorId: 'u_me',
      title: '求核实：某品牌平板新品发布会时间网传版本',
      content: '网上流传两个发布日期版本，我想确认官方渠道是否有明确信息。悬赏已冻结 30 瓜子，欢迎贴出可核实的公开来源，采纳后自动结算。',
      tags: ['悬赏核实', '平板新品'],
      ageMinutes: 180, palette: 2, reward: 30, bountyStatus: '征集投稿中', likes: 5, favorites: 2, comments: []
    },
    {
      id: 'p_1002', kind: 'IMAGE_TEXT', communityId: 'c_photo', authorId: 'u_azhao',
      title: '周末扫街：用平板直接修图的 3 个参数',
      content: '这组照片没有进电脑，全程在平板上完成。分享三个我最近常用的调整方向：\n\n• 高光压低 20 左右，保留天空层次；\n• 色温往暖调偏 5 到 8，阴影不要跟着发黄；\n• 饱和度整体减 10，再单独把橙色和青色提一点。\n\n平板屏幕够大，看曲线和局部细节比手机舒服很多。大家可以拿自己的照片试试，欢迎在评论区交作业。',
      tags: ['平板修图', '扫街', '调色思路'],
      ageMinutes: 300, palette: 1, mediaLabel: '内测配图 · 午后街角', likes: 52, favorites: 21,
      comments: [
        comment('u_lin', '第二张的暖调很克制，参数记下了。'),
        comment('u_xia', '原来平板修图也能这么细，蹲一个预设。')
      ]
    },
    {
      id: 'p_2002', kind: 'BOUNTY', communityId: 'c_gossip', authorId: 'u_gua',
      title: '征集：本周平板圈三个可靠新品动向',
      content: '只收官方公告或可查证的公开信息，拒绝无来源猜测。悬赏 25 瓜子已冻结，欢迎投稿补充来源与证据说明。',
      tags: ['悬赏征集', '新品动向'],
      ageMinutes: 360, palette: 7, reward: 25, bountyStatus: '征集投稿中', likes: 9, favorites: 3,
      comments: [comment('u_azhao', '蹲一个后续，有投稿了记得踢我。')]
    },
    {
      id: 'p_1003', kind: 'QUESTION', communityId: 'c_efficiency', authorId: 'u_momo',
      title: '提问：分屏记笔记时，手写延迟怎么降到最低？',
      content: '最近上网课经常一边看讲义一边手写，分屏之后总感觉笔迹比全屏慢半拍。\n\n目前用的是官方手写笔，笔记应用开了低延迟模式，系统也是最新内测版。想问问大家：类纸膜、刷新率设置、后台清理这几项里，哪一项对延迟影响最大？有没有实测过的朋友分享一下设置方案？',
      tags: ['手写笔记', '分屏', '求助'],
      ageMinutes: 480, palette: 6, mediaLabel: '内测配图 · 分屏手写', likes: 18, favorites: 6,
      comments: [
        comment('u_keke', '先检查笔记应用是否开启低延迟手写模式，再关掉后台省电限制。'),
        comment('u_lin', '类纸膜会提升手感但会增加一点视差，建议线下试一下。'),
        comment('u_momo', '收到，今晚按这两步排查一下。')
      ]
    },
    {
      id: 'p_1006', kind: 'QUESTION', communityId: 'c_pad', authorId: 'u_xia',
      title: '提问：预算 300 内，平板键盘选原装还是第三方？',
      content: '平时主要用来写课程论文和整理笔记，偶尔需要带回图书馆。\n\n原装键盘磁吸一体，但价格超预算；第三方蓝牙键盘选择多，又担心延迟和断连。想听听大家长期使用后的真实感受，尤其是打字手感和携带重量这两点。',
      tags: ['配件', '键盘', '选购'],
      ageMinutes: 600, palette: 6, mediaLabel: '内测配图 · 键盘选购', likes: 12, favorites: 4,
      comments: [
        comment('u_lin', '第三方键盘更轻，但原装磁吸和触控板体验更完整，预算够还是原装。'),
        comment('u_momo', '建议先去店里试打一段长文，键程和配列很影响长时间输入。')
      ]
    },
    {
      id: 'p_1004', kind: 'IMAGE_TEXT', communityId: 'c_pad', authorId: 'u_keke',
      title: '平板实测短片：三窗口同时开文档、浏览器和画板',
      content: '录了一段两分钟的测试短片，看看平板同时打开文档、浏览器和画板时的表现。\n\n测试场景：左侧浏览器查资料，中间文档记要点，右侧画板随手画结构图。全程没有插电，亮度固定 60%，后台只保留这三个应用。整体切换很跟手，画板在放大到 200% 时也很少掉帧。\n\n内测版视频为播放入口占位，不含真实媒体文件。',
      tags: ['视频实测', '多任务', '生产力'],
      ageMinutes: 1440, palette: 3, mediaLabel: '内测视频封面 · 三窗口实测',
      video: { title: '三窗口实测：文档 / 浏览器 / 画板', duration: '02:18' },
      likes: 124, favorites: 67,
      comments: [
        comment('u_momo', '三窗口同时开真的不卡吗？想看你出详细测试。'),
        comment('u_keke', '测试机是 8GB 版本，后台只留了这三个应用，整体很稳。')
      ]
    },
    {
      id: 'p_1005', kind: 'IMAGE_TEXT', communityId: 'c_photo', authorId: 'u_azhao',
      title: '一镜到底：平板拍延时摄影的桌面布置',
      content: '把平板固定在窗边，用延时模式记录了一下午的云。分享我的桌面布置：\n\n平板横放并开启网格线，曝光锁定在天空高光；充电线从支架后方走线，避免画面里出现晃动；每 3 秒拍一张，最后在平板里直接合成。\n\n视频为内测占位内容，完整拍摄参数整理在评论区。',
      tags: ['延时摄影', '视频', '桌面布置'],
      ageMinutes: 2880, palette: 6, mediaLabel: '内测视频封面 · 窗外流云',
      video: { title: '一下午的云：平板延时记录', duration: '00:42' },
      likes: 77, favorites: 33,
      comments: [comment('u_lin', '延时那段云层流动很治愈，求拍摄间隔。')]
    },
    {
      id: 'p_2003', kind: 'BOUNTY', communityId: 'c_gossip', authorId: 'u_lin',
      title: '已采纳样例：平板手写笔延迟实测数据',
      content: '这是一个已结算的悬赏样本，用于展示采纳后的状态与投稿记录。冻结的 20 瓜子已结算给投稿人。',
      tags: ['悬赏样例', '已结算'],
      ageMinutes: 2881, palette: 7, reward: 20, bountyStatus: '已采纳结算', likes: 16, favorites: 5,
      comments: [comment('u_keke', '采纳速度很快，投稿人整理的数据很扎实。')]
    },
    {
      id: 'p_3004', kind: 'RESOURCE', communityId: 'c_code', authorId: 'u_keke',
      title: 'Compose 平板三栏布局拆解（内测源码包）',
      content: '从 BoxWithConstraints 到状态提升，一份可对照的横屏三栏布局拆解笔记。原创资源，支持预览，测试支付后立即交付，已购可评价。',
      tags: ['原创资源', 'Compose', '平板布局'],
      ageMinutes: 2882, palette: 6, price: 59, category: '技术资源包', version: 'v1.0', likes: 22, favorites: 17, comments: []
    },
    {
      id: 'p_1007', kind: 'IMAGE_TEXT', communityId: 'c_photo', authorId: 'u_azhao',
      title: '平板绘画延时：从线稿到成图的三小时',
      content: '把三小时的绘画过程压成了一分半的延时。线稿阶段用了两支护眼笔刷，铺色主要靠大色块，最后十分钟才加细节。\n\n内测版视频仅展示播放入口，不代表真实视频文件已上传。',
      tags: ['绘画', '延时', '视频'],
      ageMinutes: 4320, palette: 2, mediaLabel: '内测视频封面 · 线稿到成图',
      video: { title: '三小时绘画延时', duration: '01:36' },
      likes: 63, favorites: 28,
      comments: [comment('u_xia', '颜色过渡好柔和，想看笔刷设置。')]
    },
    {
      id: 'p_2004', kind: 'BOUNTY', communityId: 'c_gossip', authorId: 'u_momo',
      title: '已撤回样例：求一份某型号平板参数表',
      content: '这是一个已撤回的悬赏样本，冻结瓜子已原路退回发布者余额。',
      tags: ['悬赏样例', '已退回'],
      ageMinutes: 4321, palette: 6, reward: 15, bountyStatus: '已撤回退回', likes: 4, favorites: 1, comments: []
    },
    {
      id: 'p_3003', kind: 'RESOURCE', communityId: 'c_efficiency', authorId: 'u_xia',
      title: '期末复习手写笔记模板（免费测试版）',
      content: '康奈尔笔记、错题归因、背诵清单三套横屏手写模板。免费原创资源，领取后立即交付，已购可评价。',
      tags: ['原创资源', '学习笔记', '免费'],
      ageMinutes: 4322, palette: 6, price: 0, category: '学习笔记', version: 'v1.1', likes: 35, favorites: 42,
      comments: [comment('u_xia', '免费领取后可以在右侧直接评价，欢迎提建议。')]
    },
    {
      id: 'p_3001', kind: 'RESOURCE', communityId: 'c_efficiency', authorId: 'u_momo',
      title: '平板横屏效率模板包：日程 / 项目 / 复盘',
      content: '一套为 3:2 横屏平板设计的三栏工作台模板。原创资源，支持预览，测试支付后立即交付，已购可评价。',
      tags: ['原创资源', '效率模板', '横屏'],
      ageMinutes: 5760, palette: 0, price: 39, category: '效率模板', version: 'v1.4', likes: 45, favorites: 38, comments: []
    },
    {
      id: 'p_3002', kind: 'RESOURCE', communityId: 'c_photo', authorId: 'u_azhao',
      title: '胶片感调色预设 · 平板修图测试包',
      content: '12 组暖调胶片参数，为平板端修图软件整理的测试预设与思路说明。原创资源，支持预览，测试支付后立即交付，已购可评价。',
      tags: ['原创资源', '调色预设', '修图'],
      ageMinutes: 7200, palette: 3, price: 29, category: '设计素材', version: 'v2.0', likes: 28, favorites: 19, comments: []
    },
    {
      id: 'p_3005', kind: 'RESOURCE', communityId: 'c_efficiency', authorId: 'u_momo',
      title: '周计划手账模板 · 极简版',
      content: '一页纸周计划：左列重点、右侧七日时间轴、底部复盘。原创资源，支持预览与测试交付。',
      tags: ['原创资源', '周计划', '手账'],
      ageMinutes: 10080, palette: 0, price: 19, category: '效率模板', version: 'v1.0', likes: 41, favorites: 30, comments: []
    }
  ];

  // 为每个社区补充内测样本帖，保证社区内列表可以滚动浏览
  (function seedCommunityPosts() {
    var topics = [
      ['横屏办公的第一周：我的分屏摆放顺序', '把窗口按「资料—编辑器—输出」从左到右摆，眼睛走位最省力，分享一下我的尺寸比例。', ['分屏', '办公']],
      ['手写笔记延迟实测：三款应用对比', '同一段两百字，在三款应用里各抄一遍，延迟差异比想象中明显。', ['手写', '实测']],
      ['平板上的日程模板：一页看完一周', '左边放本周重点，右边一周七天时间轴，底部留复盘区。', ['模板', '日程']],
      ['夜间阅读的色温设置，眼睛舒服很多', '把色温往暖调推一点，亮度跟着环境光走，晚上连续看两小时基本不酸。', ['护眼', '设置']],
      ['外接键盘的快捷键，我常用的八个', '截图、切应用、分屏、搜索这几个几乎每天都在用，整理成一张速查表。', ['快捷键', '效率']],
      ['把平板当副屏用，桌面清爽了一个月', '主屏只放当前任务，参考资料全部挪到平板上，来回切窗口的次数少了一半。', ['副屏', '工作流']],
      ['周末整理相册：三个月素材一次清完', '按拍摄地点分组，先删重复，再挑九张做月度小结，比想象中快很多。', ['相册', '整理']],
      ['询问：有没有更顺手的截图标注方式', '现在的流程是截图、打开编辑器、手动画箭头，有点绕。大家平时都怎么标注的？', ['提问', '截图']],
      ['一套极简待办法：每天只留三件事', '每天只写三件必须完成的事，其余都放收集箱。坚持两周，完成率反而更高。', ['待办', '方法']],
      ['横屏看文档比竖屏舒服，说说排版细节', '双栏阅读时把行宽控制在四十字左右，眼神回扫的距离最短。', ['阅读', '排版']],
      ['常用模板做成一套，随取随用', '会议记录、周报、复盘三套模板，结构固定，填内容很快。', ['模板', '整理']],
      ['分享一个安静的专注时段设置', '关掉所有通知，只留计时器和白噪音，一次四十五分钟。', ['专注', '习惯']]
    ];
    var authorIds = ['u_lin', 'u_azhao', 'u_momo', 'u_xia', 'u_keke'];
    ['c_pad', 'c_photo', 'c_efficiency', 'c_gossip', 'c_code'].forEach(function (cid, ci) {
      for (var k = 0; k < 12; k++) {
        var t = topics[(ci * 3 + k) % topics.length];
        var kind = (k === 5 + ci % 3) ? 'QUESTION' : (k % 6 === 3 ? 'RESOURCE' : 'IMAGE_TEXT');
        var post = {
          id: 'p_x_' + cid + '_' + k,
          kind: kind,
          communityId: cid,
          authorId: authorIds[(ci + k) % authorIds.length],
          title: t[0],
          content: t[1],
          tags: t[2],
          ageMinutes: 1440 + (ci * 12 + k) * 120,
          palette: k % 8,
          mediaLabel: '内测配图',
          likes: 6 + k * 3 + ci,
          favorites: 2 + k,
          comments: []
        };
        if (kind === 'RESOURCE') {
          post.price = 0;
          post.category = '内测资源';
          post.version = 'v1.0';
        }
        POSTS.push(post);
      }
    });
  })();

  POSTS.forEach(function (p) {
    var a = AUTHORS[p.authorId];
    p.authorName = a.name;
    p.authorColor = a.color;
    p.authorBadge = a.badge;
    if (!p.comments) p.comments = [];
    p.hotScore = p.likes * 2 + p.favorites * 3 + p.comments.length * 6 +
      (p.video ? 18 : 0) + (p.kind === 'QUESTION' ? 5 : 0);
  });

  var HOME_TABS = [
    { id: 'FOLLOW', label: '关注' },
    { id: 'DISCOVER', label: '发现' },
    { id: 'COMMUNITY', label: '社区' },
    { id: 'QA', label: '问答' }
  ];

  var DISCOVER_TABS = [
    { id: 'RECOMMEND', label: '推荐' },
    { id: 'HOT', label: '热点' },
    { id: 'GOSSIP', label: '吃瓜' },
    { id: 'RESOURCE', label: '资源' }
  ];

  // -------------------------------------------------------------------------
  // 状态
  // -------------------------------------------------------------------------

  var state = {
    homeTab: 'DISCOVER',
    discoverTab: 'RECOMMEND',
    query: '',
    destination: 'HOME',
    selectedPostId: null,
    liked: {},
    subbarHidden: false,
    lastFocused: null,
    openedCommunity: null,
    commSearch: '',
    commQuery: '',
    leftCommQuery: '',
    leftGroupQuery: '',
    commTab: 'posts',
    carouselStart: 0,
    joinedGroups: {},
    following: {}
  };

  // -------------------------------------------------------------------------
  // DOM
  // -------------------------------------------------------------------------

  var $ = function (id) { return document.getElementById(id); };
  var topbars = $('topbars');
  var homeTabsEl = $('homeTabs');
  var subTabsEl = $('subTabs');
  var subbarEl = $('subbar');
  var searchInput = $('searchInput');
  var searchClear = $('searchClear');
  var contentEl = $('content');
  var feedEl = $('feed');
  var blankPageEl = $('blankPage');
  var bottomBar = $('bottomBar');
  var overlayEl = $('detailOverlay');
  var detailHeadTitle = $('detailHeadTitle');
  var detailBody = $('detailBody');
  var detailClose = $('detailClose');

  // -------------------------------------------------------------------------
  // 工具函数
  // -------------------------------------------------------------------------

  function esc(value) {
    return String(value == null ? '' : value)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function paletteOf(index) {
    var n = PALETTES.length;
    return PALETTES[((index % n) + n) % n];
  }

  function formatCount(n) {
    if (n >= 10000) return (n / 10000).toFixed(1).replace(/\.0$/, '') + '万';
    if (n >= 1000) return (n / 1000).toFixed(1).replace(/\.0$/, '') + 'k';
    return String(n);
  }

  function formatAge(minutes) {
    if (minutes < 60) return minutes + ' 分钟前';
    if (minutes < 1440) return Math.floor(minutes / 60) + ' 小时前';
    return Math.floor(minutes / 1440) + ' 天前';
  }

  function byNewest(a, b) { return a.ageMinutes - b.ageMinutes; }

  var HEART_PATH = 'M12 20.4c-.3 0-.6-.1-.8-.3C6.1 15.7 3 12.8 3 9.1 3 6.3 5.1 4.2 7.8 4.2c1.6 0 3.1.8 4.2 2 1.1-1.2 2.6-2 4.2-2 2.7 0 4.8 2.1 4.8 4.9 0 3.7-3.1 6.6-8.2 11-.2.2-.5.3-.8.3z';

  function heartIcon() {
    return '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="' + HEART_PATH + '" fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round"/></svg>';
  }

  function starIcon() {
    return '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="m12 3.6 2.6 5.4 5.9.8-4.3 4.1 1.1 5.9-5.3-2.9-5.3 2.9 1.1-5.9L3.5 9.8l5.9-.8z" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round"/></svg>';
  }

  function bubbleIcon() {
    return '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M20 12.4c0 3.7-3.6 6.7-8 6.7-.9 0-1.8-.1-2.6-.4L5 20l1.2-3.3C4.8 15.4 4 14 4 12.4 4 8.7 7.6 5.7 12 5.7s8 3 8 6.7z" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round"/></svg>';
  }

  function shareIcon() {
    return '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M14 4h6v6M20 4l-8.5 8.5" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/><path d="M18 15.5V19a1.5 1.5 0 0 1-1.5 1.5H5.5A1.5 1.5 0 0 1 4 19V7.5A1.5 1.5 0 0 1 5.5 6H9" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/></svg>';
  }

  function searchIcon() {
    return '<svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="10.8" cy="10.8" r="6" fill="none" stroke="currentColor" stroke-width="1.8"/><path d="M15.4 15.4 20 20" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/></svg>';
  }

  // -------------------------------------------------------------------------
  // 封面绘制：与 App 首页一致的渐变配色 + 场景插画
  // -------------------------------------------------------------------------

  function sceneFor(title, paletteIndex) {
    if (title.indexOf('烟花') !== -1) return 'FIREWORKS';
    if (title.indexOf('樱') !== -1) return 'SAKURA';
    if (/猫|狗|毛孩子|宠物/.test(title)) return 'PET';
    if (/咖啡|早餐|炸鸡|营养|食/.test(title)) return 'FOOD';
    if (/桌面|办公|自律|效率|居家|窗边|绿植|笔记/.test(title)) return 'DESK';
    if (/城市|日落/.test(title)) return 'CITY';
    if (/海|湖/.test(title)) return 'SEA';
    switch (paletteIndex % 5) {
      case 0: return 'LANDSCAPE';
      case 1: return 'SEA';
      case 2: return 'CITY';
      case 3: return 'PLANT';
      default: return 'LANDSCAPE';
    }
  }

  var coverUid = 0;

  function sceneSvg(scene, p, uid) {
    var topId = 'homeTopLight-' + uid;
    var shadeId = 'homeBottomShade-' + uid;
    var s = '';
    // 柔和日光
    s += '<circle cx="228" cy="88" r="30" fill="#ffffff" opacity="0.38"/>';
    switch (scene) {
      case 'DESK': s += svgDesk(); break;
      case 'CITY': s += svgCity(); break;
      case 'SEA': s += svgSea(p); break;
      case 'PLANT': s += svgPlant(); break;
      case 'FOOD': s += svgFood(); break;
      case 'PET': s += svgPet(); break;
      case 'FIREWORKS': s += svgFireworks(); break;
      case 'SAKURA': s += svgSakura(); break;
      default: s += svgLandscape(p); break;
    }
    // 顶部柔光 + 底部轻微压暗，更接近照片质感
    s += '<rect x="0" y="0" width="300" height="400" fill="url(#' + topId + ')"/>';
    s += '<rect x="0" y="0" width="300" height="400" fill="url(#' + shadeId + ')"/>';
    return '<svg viewBox="0 0 300 400" preserveAspectRatio="xMidYMid slice" aria-hidden="true">' +
      '<defs>' +
      '<linearGradient id="' + topId + '" x1="0" y1="0" x2="0" y2="1">' +
      '<stop offset="0" stop-color="#ffffff" stop-opacity="0.14"/>' +
      '<stop offset="0.28" stop-color="#ffffff" stop-opacity="0"/></linearGradient>' +
      '<linearGradient id="' + shadeId + '" x1="0" y1="0" x2="0" y2="1">' +
      '<stop offset="0.64" stop-color="#000000" stop-opacity="0"/>' +
      '<stop offset="1" stop-color="#000000" stop-opacity="0.12"/></linearGradient>' +
      '</defs>' + s + '</svg>';
  }

  function svgLandscape(p) {
    return '' +
      '<path d="M0 256 L48 160 L93 228 L150 120 L213 232 L300 168 L300 400 L0 400 Z" fill="' + p[0] + '" opacity="0.42"/>' +
      '<path d="M0 296 L66 224 L129 288 L198 208 L300 280 L300 400 L0 400 Z" fill="#263A35" opacity="0.48"/>' +
      '<rect x="0" y="316" width="300" height="84" fill="#ffffff" opacity="0.13"/>' +
      '<line x1="42" y1="340" x2="258" y2="340" stroke="#ffffff" stroke-opacity="0.22" stroke-width="2"/>' +
      '<line x1="42" y1="358" x2="258" y2="358" stroke="#ffffff" stroke-opacity="0.22" stroke-width="2"/>' +
      '<line x1="42" y1="376" x2="258" y2="376" stroke="#ffffff" stroke-opacity="0.22" stroke-width="2"/>';
  }

  function svgCity() {
    var buildings = [
      [12, 33], [51, 24], [81, 42], [129, 30], [165, 48], [219, 27], [252, 36]
    ];
    var out = '';
    buildings.forEach(function (b, index) {
      var x = b[0], w = b[1];
      var bh = 52 + (index % 3) * 32;
      var top = 280 - bh;
      out += '<rect x="' + x + '" y="' + top + '" width="' + w + '" height="' + (400 - top) + '" fill="#29323F" opacity="0.56"/>';
      for (var row = 0; row < 3; row++) {
        for (var col = 0; col < 2; col++) {
          out += '<rect x="' + (x + w * (0.18 + col * 0.42)).toFixed(1) + '" y="' + (top + 20 + row * 28).toFixed(1) +
            '" width="5.4" height="8.8" fill="#FFE2A6" opacity="0.65"/>';
        }
      }
    });
    out += '<rect x="0" y="320" width="300" height="80" fill="#ffffff" opacity="0.12"/>';
    out += '<line x1="30" y1="304" x2="270" y2="304" stroke="#FFD9A0" stroke-opacity="0.55" stroke-width="2"/>';
    return out;
  }

  function svgSea(p) {
    return '' +
      '<rect x="0" y="220" width="300" height="180" fill="' + p[2] + '" opacity="0.42"/>' +
      '<line x1="0" y1="220" x2="300" y2="220" stroke="#ffffff" stroke-opacity="0.5" stroke-width="2"/>' +
      '<circle cx="204" cy="160" r="36" fill="#FFF0C2" opacity="0.86"/>' +
      '<rect x="192" y="232" width="24" height="80" fill="#FFF0C2" opacity="0.22"/>' +
      '<line x1="36" y1="256" x2="216" y2="256" stroke="#ffffff" stroke-opacity="0.28" stroke-width="2"/>' +
      '<line x1="48" y1="284" x2="207" y2="284" stroke="#ffffff" stroke-opacity="0.28" stroke-width="2"/>' +
      '<line x1="60" y1="312" x2="198" y2="312" stroke="#ffffff" stroke-opacity="0.28" stroke-width="2"/>' +
      '<line x1="72" y1="340" x2="189" y2="340" stroke="#ffffff" stroke-opacity="0.28" stroke-width="2"/>';
  }

  function svgPlant() {
    return '' +
      '<rect x="30" y="48" width="102" height="160" fill="#ffffff" opacity="0.16"/>' +
      '<line x1="81" y1="48" x2="81" y2="208" stroke="#ffffff" stroke-opacity="0.4" stroke-width="3"/>' +
      '<line x1="30" y1="128" x2="132" y2="128" stroke="#ffffff" stroke-opacity="0.4" stroke-width="3"/>' +
      '<rect x="180" y="264" width="48" height="64" rx="6" fill="#C97B4A"/>' +
      '<ellipse cx="192" cy="204" rx="14" ry="52" fill="#4F9462" opacity="0.95"/>' +
      '<ellipse cx="219" cy="182" rx="15" ry="60" fill="#70B17F" opacity="0.95"/>' +
      '<ellipse cx="174" cy="226" rx="15" ry="44" fill="#3F7E52" opacity="0.9"/>';
  }

  function svgDesk() {
    return '' +
      '<rect x="0" y="272" width="300" height="128" fill="#B98B5E" opacity="0.5"/>' +
      '<rect x="87" y="160" width="102" height="100" rx="7" fill="#454B55" opacity="0.9"/>' +
      '<rect x="96" y="172" width="84" height="72" rx="3" fill="#DDE9F5" opacity="0.92"/>' +
      '<rect x="72" y="256" width="132" height="12" rx="4" fill="#343941"/>' +
      '<circle cx="234" cy="240" r="26" fill="#ffffff" opacity="0.9"/>' +
      '<circle cx="234" cy="240" r="16" fill="#8B5A3C"/>' +
      '<rect x="27" y="236" width="25" height="40" fill="#C97B4A"/>' +
      '<ellipse cx="36" cy="210" rx="12" ry="26" fill="#5E9E6A" opacity="0.9"/>' +
      '<ellipse cx="52" cy="212" rx="11" ry="26" fill="#7DB987" opacity="0.9"/>';
  }

  function svgFood() {
    return '' +
      '<rect x="0" y="248" width="300" height="152" fill="#A9774B" opacity="0.55"/>' +
      '<circle cx="150" cy="240" r="92" fill="#ffffff" opacity="0.92"/>' +
      '<circle cx="132" cy="224" r="48" fill="#F2C56B" opacity="0.95"/>' +
      '<circle cx="171" cy="252" r="34" fill="#D97931" opacity="0.92"/>' +
      '<circle cx="180" cy="208" r="20" fill="#7FAE62" opacity="0.9"/>' +
      '<circle cx="120" cy="264" r="16" fill="#FFF4D8" opacity="0.9"/>';
  }

  function svgPet() {
    return '' +
      '<rect x="0" y="280" width="300" height="120" fill="#8FAE7A" opacity="0.42"/>' +
      '<ellipse cx="144" cy="252" rx="48" ry="40" fill="#E8C79A"/>' +
      '<circle cx="192" cy="216" r="48" fill="#E8C79A"/>' +
      '<path d="M165 192 L162 144 L186 180 Z" fill="#D4AA76"/>' +
      '<circle cx="183" cy="208" r="5" fill="#3B2A1F"/>' +
      '<circle cx="204" cy="208" r="5" fill="#3B2A1F"/>' +
      '<circle cx="193.5" cy="228" r="7" fill="#3B2A1F"/>' +
      '<rect x="126" y="288" width="48" height="18" rx="6" fill="#F7F1E6" opacity="0.85"/>';
  }

  function svgFireworks() {
    var out = '<rect x="0" y="0" width="300" height="400" fill="#151C2C" opacity="0.58"/>';
    var cx = 156, cy = 144;
    for (var i = 0; i < 16; i++) {
      var angle = Math.PI * 2 * i / 16;
      var inner = 24;
      var outer = (i % 2 === 0) ? 112 : 80;
      var color = (i % 2 === 0) ? '#FFD36A' : '#FF9EC4';
      out += '<line x1="' + (cx + Math.cos(angle) * inner).toFixed(1) + '" y1="' + (cy + Math.sin(angle) * inner).toFixed(1) +
        '" x2="' + (cx + Math.cos(angle) * outer).toFixed(1) + '" y2="' + (cy + Math.sin(angle) * outer).toFixed(1) +
        '" stroke="' + color + '" stroke-opacity="0.85" stroke-width="3"/>';
      out += '<circle cx="' + (cx + Math.cos(angle) * (outer + 12)).toFixed(1) + '" cy="' + (cy + Math.sin(angle) * (outer + 12)).toFixed(1) +
        '" r="3" fill="' + color + '" opacity="0.9"/>';
    }
    out += '<circle cx="156" cy="144" r="9" fill="#ffffff" opacity="0.92"/>';
    var widths = [0.08, 0.1, 0.07, 0.12, 0.09, 0.11, 0.08];
    var x = 0.02;
    widths.forEach(function (bw, index) {
      var bh = 28 + (index % 3) * 14;
      out += '<rect x="' + (300 * x).toFixed(1) + '" y="' + (328 - bh) + '" width="' + (300 * bw).toFixed(1) +
        '" height="' + (400 - (328 - bh)) + '" fill="#0C1220" opacity="0.72"/>';
      x += bw + 0.025;
    });
    return out;
  }

  function svgSakura() {
    var out = '<rect x="0" y="0" width="300" height="400" fill="#FFD7E5" opacity="0.32"/>';
    out += '<path d="M24 304 L108 156 L150 208 L198 144 L285 304 Z" fill="#6A708B" opacity="0.48"/>';
    out += '<path d="M90 204 L108 156 L129 184 L150 208 L132 196 L117 212 L105 192 Z" fill="#ffffff" opacity="0.55"/>';
    for (var i = 0; i < 20; i++) {
      var x = 300 * ((i * 37 + 11) % 100) / 100;
      var y = 400 * ((i * 53 + 7) % 72) / 100;
      var r = (i % 3 === 0) ? 7.2 : 4.8;
      out += '<circle cx="' + x.toFixed(1) + '" cy="' + y.toFixed(1) + '" r="' + r + '" fill="' +
        (i % 2 === 0 ? '#FFF4F8' : '#FFC2D8') + '" opacity="' + (i % 2 === 0 ? 0.85 : 0.8) + '"/>';
    }
    out += '<rect x="0" y="312" width="300" height="88" fill="#ffffff" opacity="0.1"/>';
    return out;
  }

  function coverGradientStyle(paletteIndex) {
    var p = paletteOf(paletteIndex);
    return 'background:linear-gradient(180deg,' + p[0] + ' 0%,' + p[1] + ' 52%,' + p[2] + ' 100%)';
  }

  function coverHtml(paletteIndex, title, className, innerHtml) {
    var p = paletteOf(paletteIndex);
    var scene = sceneFor(title, paletteIndex);
    return '<div class="' + (className || 'cover') + '" style="' + coverGradientStyle(paletteIndex) + '">' +
      sceneSvg(scene, p, ++coverUid) + (innerHtml || '') + '</div>';
  }

  // -------------------------------------------------------------------------
  // 社区频道：左侧关注（社区关注 + 小组关注），右侧社区主页 / 社区内页
  // -------------------------------------------------------------------------

  var COMMUNITY_META = {
    c_pad: { name: '小米平板内测圈', palette: 0, members: 1286, desc: '专注小米平板系统体验、配件与横屏应用讨论的内测社群。' },
    c_photo: { name: '影像创作社', palette: 1, members: 942, desc: '分享平板摄影、修图与短视频创作过程的内测创作社群。' },
    c_efficiency: { name: '效率研究所', palette: 2, members: 771, desc: '交流笔记、模板、分屏工作流与学习方法的效率社群。' },
    c_gossip: { name: '吃瓜情报局', palette: 3, members: 1503, desc: '吃瓜悬赏专属社群。发布悬赏需冻结瓜子，采纳投稿后自动结算。' },
    c_code: { name: '玩机开发组', palette: 5, members: 634, desc: '面向平板开发、脚本与玩机技巧的技术社群。' }
  };

  var COMMUNITY_ORDER = ['c_pad', 'c_photo', 'c_efficiency', 'c_gossip', 'c_code'];

  var GROUPS = [
    { id: 'g_pad_chat', name: '小米平板内测圈 · 交流', members: 428, communityId: 'c_pad' },
    { id: 'g_photo_skill', name: '影像创作社 · 后期', members: 236, communityId: 'c_photo' },
    { id: 'g_eff_template', name: '效率研究所 · 模板', members: 187, communityId: 'c_efficiency' },
    { id: 'g_code_script', name: '玩机开发组 · 脚本', members: 92, communityId: 'c_code' }
  ];

  var carouselTimer = null;

  function commAvatar(name, paletteIndex, cls) {
    var p = PALETTES[paletteIndex % PALETTES.length];
    return '<span class="' + cls + '" style="background:' + p[0] + '">' + esc(name.charAt(0)) + '</span>';
  }

  function communityPosts(id) {
    return POSTS.filter(function (p) { return p.communityId === id; });
  }

  function commRowHtml(id) {
    var m = COMMUNITY_META[id];
    return '<button class="comm-row" type="button" data-community-open="' + id + '">' +
      commAvatar(m.name, m.palette, 'comm-avatar') +
      '<span class="comm-row-text">' +
        '<span class="comm-row-name">' + esc(m.name) + '</span>' +
        '<span class="comm-row-sub">' + m.members + ' 位成员</span>' +
      '</span>' +
      '</button>';
  }

  function groupRowHtml(g) {
    var joined = !!state.joinedGroups[g.id];
    return '<button class="comm-row group-row" type="button" data-group-open="' + g.id + '">' +
      commAvatar(g.name, g.name.length, 'comm-avatar sm') +
      '<span class="comm-row-text">' +
        '<span class="comm-row-name">' + esc(g.name) + '</span>' +
        '<span class="comm-row-sub">' + g.members + ' 人' + (joined ? ' · 已加入' : '') + '</span>' +
      '</span>' +
      '</button>';
  }

  function commLeftHtml() {
    var q1 = state.leftCommQuery.trim().toLowerCase();
    var q2 = state.leftGroupQuery.trim().toLowerCase();
    var rows = COMMUNITY_ORDER.filter(function (id) {
      return !q1 || COMMUNITY_META[id].name.toLowerCase().indexOf(q1) !== -1;
    }).map(commRowHtml).join('');
    var groups = GROUPS.filter(function (g) {
      return !q2 || g.name.toLowerCase().indexOf(q2) !== -1;
    }).map(groupRowHtml).join('');
    return '<aside class="comm-left">' +
      '<div class="comm-search-wrap"><input class="comm-search" id="leftCommSearch" type="text" placeholder="搜索社区" value="' + esc(state.leftCommQuery) + '" autocomplete="off" /></div>' +
      '<div class="comm-list" id="leftCommList">' + rows + '</div>' +
      '<div class="comm-hr"></div>' +
      '<div class="comm-search-wrap"><input class="comm-search" id="leftGroupSearch" type="text" placeholder="搜索小组" value="' + esc(state.leftGroupQuery) + '" autocomplete="off" /></div>' +
      '<div class="comm-list" id="leftGroupList">' + groups + '</div>' +
      '</aside>';
  }

  function recGridHtml() {
    var q = state.commSearch.trim().toLowerCase();
    var list = COMMUNITY_ORDER.filter(function (id) {
      return !q || COMMUNITY_META[id].name.toLowerCase().indexOf(q) !== -1 ||
        COMMUNITY_META[id].desc.toLowerCase().indexOf(q) !== -1;
    });
    var start = list.length ? state.carouselStart % list.length : 0;
    var cards = [];
    var count = Math.min(4, list.length);
    for (var i = 0; i < count; i++) {
      cards.push(list[(start + i) % list.length]);
    }
    return cards.map(function (id) {
      var m = COMMUNITY_META[id];
      return '<button class="cc-card" type="button" data-community-open="' + id + '">' +
        commAvatar(m.name, m.palette, 'cc-card-avatar') +
        '<span class="cc-card-body">' +
          '<span class="cc-card-name">' + esc(m.name) + '</span>' +
          '<span class="cc-card-meta">' + m.members + ' 位成员</span>' +
          '<span class="cc-card-desc">' + esc(m.desc) + '</span>' +
        '</span>' +
        '</button>';
    }).join('');
  }

  function hotListHtml() {
    return POSTS.slice().sort(function (a, b) {
      return (b.hotScore - a.hotScore) || (a.ageMinutes - b.ageMinutes);
    }).slice(0, 6).map(function (p) {
      var m = COMMUNITY_META[p.communityId];
      return '<button class="cc-hot-row" type="button" data-post-open="' + p.id + '">' +
        '<span class="cc-hot-name">' + esc(p.title) + '</span>' +
        '<span class="cc-hot-meta">' + esc(m ? m.name : '') + ' · 热度 ' + p.hotScore + '</span>' +
        '</button>';
    }).join('');
  }

  function communityHomeHtml() {
    return '<div class="cc-home">' +
      '<div class="cc-search-wrap"><input class="cc-search" id="ccSearch" type="text" placeholder="搜索社区" value="' + esc(state.commSearch) + '" autocomplete="off" /></div>' +
      '<div class="cc-grid" id="ccRecGrid">' + recGridHtml() + '</div>' +
      '<div class="cc-hot-title">热帖推荐</div>' +
      '<div class="cc-hot-list">' + hotListHtml() + '</div>' +
      '</div>';
  }

  function ciPostsHtml(id) {
    var q = state.commQuery.trim().toLowerCase();
    var list = communityPosts(id);
    if (state.commTab === 'essence') {
      list = list.slice().sort(function (a, b) {
        return (b.hotScore - a.hotScore) || (a.ageMinutes - b.ageMinutes);
      });
    } else if (state.commTab === 'market') {
      list = list.filter(function (p) { return p.kind === 'RESOURCE' || p.kind === 'BOUNTY'; });
    } else {
      list = list.slice().sort(byNewest);
    }
    if (q) {
      list = list.filter(function (p) {
        return (p.title + ' ' + p.content).toLowerCase().indexOf(q) !== -1;
      });
    }
    if (!list.length) {
      return '<div class="ci-empty">这里还没有内容。</div>';
    }
    return list.map(function (p) {
      return '<button class="ci-row" type="button" data-post-open="' + p.id + '">' +
        '<span class="ci-row-title">' + esc(p.title) + '</span>' +
        '<span class="ci-row-text">' + esc(p.content.replace(/\s+/g, ' ').slice(0, 60)) + '</span>' +
        '<span class="ci-row-meta">' +
          '<span class="ci-mini-avatar" style="background:' + p.authorColor + '">' + esc(p.authorName.charAt(0)) + '</span>' +
          esc(p.authorName) + '<span class="ci-dot">·</span>' + formatAge(p.ageMinutes) +
          '<span class="ci-dot">·</span>' + p.comments.length + ' 回复' +
          '<span class="ci-dot">·</span>赞 ' + p.likes +
        '</span>' +
        '</button>';
    }).join('');
  }

  function ciGroupsHtml() {
    return '<div class="ci-groups">' + GROUPS.map(function (g) {
      var joined = !!state.joinedGroups[g.id];
      return '<div class="ci-group">' +
        commAvatar(g.name, g.name.length, 'comm-avatar sm') +
        '<span class="ci-group-text"><span class="ci-group-name">' + esc(g.name) + '</span>' +
        '<span class="ci-group-sub">' + g.members + ' 人 · 小组</span></span>' +
        '<button class="ci-group-btn' + (joined ? ' joined' : '') + '" type="button" data-group-join="' + g.id + '">' + (joined ? '已加入' : '加入') + '</button>' +
        '</div>';
    }).join('') + '</div>';
  }

  function communityInnerHtml(id) {
    var m = COMMUNITY_META[id];
    var posts = communityPosts(id);
    var joined = !!state.following[id];
    var tabs = [
      { id: 'essence', label: '精华' },
      { id: 'posts', label: '帖子' },
      { id: 'market', label: '集市' },
      { id: 'groups', label: '小组' }
    ].map(function (t) {
      return '<button class="ci-tab' + (state.commTab === t.id ? ' selected' : '') + '" type="button" data-comm-tab="' + t.id + '">' + t.label + '</button>';
    }).join('');
    var body = state.commTab === 'groups' ? ciGroupsHtml() : ciPostsHtml(id);
    return '<div class="ci-page">' +
      '<div class="ci-head">' +
        commAvatar(m.name, m.palette, 'ci-logo') +
        '<span class="ci-head-text">' +
          '<span class="ci-name">' + esc(m.name) + '</span>' +
          '<span class="ci-sub">' + m.members + ' 位成员 · ' + posts.length + ' 条内容</span>' +
        '</span>' +
        '<button class="ci-follow' + (joined ? ' joined' : '') + '" type="button" data-community-follow="' + id + '">' + (joined ? '已关注' : '关注') + '</button>' +
        '<button class="ci-post-btn" type="button" data-community-publish="' + id + '">发帖</button>' +
      '</div>' +
      '<div class="ci-desc-row">' +
        '<div class="ci-desc">' + esc(m.desc) + '</div>' +
        '<input class="ci-search" id="ciSearch" type="text" placeholder="搜索本社区帖子" value="' + esc(state.commQuery) + '" autocomplete="off" />' +
      '</div>' +
      '<div class="ci-tabs">' + tabs + '</div>' +
      '<div class="ci-body">' + body + '</div>' +
      '</div>';
  }

  function communityHtml() {
    var right = state.openedCommunity ? communityInnerHtml(state.openedCommunity) : communityHomeHtml();
    return '<div class="comm-layout">' + commLeftHtml() +
      '<section class="comm-right" id="commRight">' + right + '</section>' +
      '</div>';
  }

  function qaHtml() {
    return '<div class="qa-blank">' +
      '<svg class="qa-block-icon" viewBox="0 0 24 24" aria-hidden="true">' +
        '<circle cx="12" cy="12" r="9.2" fill="none" stroke="currentColor" stroke-width="1.6"/>' +
        '<path d="M5.6 5.6 18.4 18.4" fill="none" stroke="currentColor" stroke-width="1.6"/>' +
      '</svg>' +
      '<div class="qa-blank-text">暂未开放</div>' +
      '</div>';
  }

  function startCarousel() {
    stopCarousel();
    if (state.commSearch.trim() || state.openedCommunity) return;
    carouselTimer = window.setInterval(function () {
      if (state.homeTab !== 'COMMUNITY' || state.openedCommunity || state.commSearch.trim()) {
        stopCarousel();
        return;
      }
      state.carouselStart += 4;
      var grid = document.getElementById('ccRecGrid');
      if (grid) grid.innerHTML = recGridHtml();
    }, 9000);
  }

  function stopCarousel() {
    if (carouselTimer) {
      window.clearInterval(carouselTimer);
      carouselTimer = null;
    }
  }

  // -------------------------------------------------------------------------
  // 数据筛选
  // -------------------------------------------------------------------------

  function visiblePosts() {
    var q = state.query.trim().toLowerCase();
    if (q) {
      return POSTS.filter(function (p) {
        var haystack = [p.title, p.content, p.authorName, p.tags.join(' ')].join(' ').toLowerCase();
        return haystack.indexOf(q) !== -1;
      }).sort(byNewest);
    }

    if (state.homeTab === 'VIDEO') {
      return POSTS.filter(function (p) { return !!p.video; }).sort(byNewest);
    }

    if (state.homeTab === 'DISCOVER') {
      switch (state.discoverTab) {
        case 'HOT':
          return POSTS.slice().sort(function (a, b) {
            return (b.hotScore - a.hotScore) || (a.ageMinutes - b.ageMinutes);
          });
        case 'GOSSIP':
          return POSTS.filter(function (p) { return p.kind === 'BOUNTY'; }).sort(byNewest);
        case 'RESOURCE':
          return POSTS.filter(function (p) { return p.kind === 'RESOURCE'; }).sort(byNewest);
        default:
          return POSTS.slice().sort(byNewest);
      }
    }

    // 关注：当前关注流默认展示全部内测内容（最新在前）
    return POSTS.slice().sort(byNewest);
  }

  // -------------------------------------------------------------------------
  // 渲染：顶部 / 底部 / 列表
  // -------------------------------------------------------------------------

  function renderHomeTabs() {
    homeTabsEl.innerHTML = HOME_TABS.map(function (t) {
      var selected = state.homeTab === t.id;
      return '<button class="tab-btn' + (selected ? ' selected' : '') + '" type="button" role="tab" ' +
        'aria-selected="' + selected + '" data-home-tab="' + t.id + '">' + esc(t.label) + '</button>';
    }).join('');
  }

  function renderSubTabs() {
    subTabsEl.innerHTML = DISCOVER_TABS.map(function (t) {
      var selected = state.homeTab === 'DISCOVER' && state.discoverTab === t.id;
      return '<button class="tab-btn' + (selected ? ' selected' : '') + '" type="button" role="tab" ' +
        'aria-selected="' + selected + '" data-discover-tab="' + t.id + '">' + esc(t.label) + '</button>';
    }).join('');
  }

  function renderBottomBar() {
    var items = bottomBar.querySelectorAll('.bottom-item');
    Array.prototype.forEach.call(items, function (el) {
      var selected = el.getAttribute('data-dest') === state.destination;
      el.classList.toggle('selected', selected);
      if (selected) {
        el.setAttribute('aria-current', 'page');
      } else {
        el.removeAttribute('aria-current');
      }
    });
  }

  function emptyState(kind, query) {
    var icon, title, body;
    if (kind === 'search') {
      icon = '<circle cx="10.5" cy="10.5" r="6.2" fill="none" stroke="currentColor" stroke-width="1.8"/><path d="M15.2 15.2 20 20" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/>';
      title = '没有找到「' + esc(query) + '」';
      body = '换个关键词试试，支持搜索帖子标题、正文、标签、社群与原创资源。';
    } else if (kind === 'video') {
      icon = '<circle cx="12" cy="12" r="9" fill="none" stroke="currentColor" stroke-width="1.8"/><path d="M10 8.5v7l6-3.5z" fill="currentColor"/>';
      title = '还没有视频内容';
      body = '发布「图文」时附带一段测试视频占位，即可出现在视频频道。';
    } else {
      icon = '<circle cx="12" cy="12" r="9" fill="none" stroke="currentColor" stroke-width="1.8"/><path d="M15.5 9.2 7.8 12l7.7 2.8-1.5-2.8z" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round"/>';
      title = '还没有内容';
      body = '当前频道暂无内测内容，稍后再来看看。';
    }
    return '<div class="empty-state">' +
      '<svg class="empty-icon" viewBox="0 0 24 24" aria-hidden="true">' + icon + '</svg>' +
      '<div class="empty-title">' + title + '</div>' +
      '<div class="empty-body">' + body + '</div>' +
      '</div>';
  }

  function cardHtml(p) {
    var liked = !!state.liked[p.id];
    var likes = p.likes + (liked ? 1 : 0);
    var initial = p.authorName.charAt(0);
    return '<article class="card" data-id="' + p.id + '" tabindex="0" role="button" aria-label="' + esc(p.title) + '">' +
      coverHtml(p.palette, p.title, 'cover') +
      '<div class="card-title">' + esc(p.title) + '</div>' +
      '<div class="card-meta">' +
        '<span class="avatar" style="background:' + p.authorColor + '" aria-hidden="true">' + esc(initial) + '</span>' +
        '<span class="author">' + esc(p.authorName) + '</span>' +
        '<button class="like-btn' + (liked ? ' liked' : '') + '" type="button" data-like="' + p.id + '" ' +
          'aria-label="' + (liked ? '取消点赞' : '点赞') + '" aria-pressed="' + liked + '">' +
          heartIcon() + '<span>' + formatCount(likes) + '</span>' +
        '</button>' +
      '</div>' +
    '</article>';
  }

  function renderFeed() {
    feedEl.classList.remove('feed-community');
    feedEl.classList.remove('feed-full');
    contentEl.classList.remove('content-fixed');
    if (!state.query.trim() && state.homeTab === 'COMMUNITY') {
      stopCarousel();
      feedEl.classList.add('feed-community');
      contentEl.classList.add('content-fixed');
      feedEl.innerHTML = communityHtml();
      startCarousel();
      return;
    }
    stopCarousel();
    if (!state.query.trim() && state.homeTab === 'QA') {
      feedEl.classList.add('feed-full');
      feedEl.innerHTML = qaHtml();
      return;
    }
    var posts = visiblePosts();
    if (posts.length === 0) {
      var kind = state.query.trim() ? 'search' : 'empty';
      feedEl.innerHTML = emptyState(kind, state.query.trim());
      return;
    }
    feedEl.innerHTML = posts.map(cardHtml).join('');
  }

  function renderDestination() {
    var onHome = state.destination === 'HOME';
    topbars.hidden = !onHome;
    feedEl.hidden = !onHome;
    blankPageEl.hidden = onHome;
    if (onHome) {
      renderFeed();
    } else {
      stopCarousel();
      feedEl.innerHTML = '';
      blankPageEl.innerHTML = '';
    }
    renderBottomBar();
  }

  function resetScroll() {
    contentEl.scrollTop = 0;
    if (state.subbarHidden) {
      state.subbarHidden = false;
      subbarEl.classList.remove('hidden');
    }
  }

  function syncSearchUi() {
    if (searchInput.value !== state.query) searchInput.value = state.query;
    searchClear.hidden = state.query.length === 0;
  }

  function renderAll() {
    renderHomeTabs();
    renderSubTabs();
    syncSearchUi();
    subbarEl.hidden = state.homeTab !== 'DISCOVER';
    renderDestination();
  }

  // -------------------------------------------------------------------------
  // 点赞同步
  // -------------------------------------------------------------------------

  function findPost(id) {
    for (var i = 0; i < POSTS.length; i++) {
      if (POSTS[i].id === id) return POSTS[i];
    }
    return null;
  }

  function updateLikeUi(id) {
    var p = findPost(id);
    if (!p) return;
    var liked = !!state.liked[id];
    var likes = p.likes + (liked ? 1 : 0);

    var cardBtn = feedEl.querySelector('[data-like="' + id + '"]');
    if (cardBtn) {
      cardBtn.classList.toggle('liked', liked);
      cardBtn.setAttribute('aria-pressed', String(liked));
      cardBtn.setAttribute('aria-label', liked ? '取消点赞' : '点赞');
      var countEl = cardBtn.querySelector('span');
      if (countEl) countEl.textContent = formatCount(likes);
    }

    var detailBtn = detailBody.querySelector('[data-detail-like="' + id + '"]');
    if (detailBtn) {
      detailBtn.classList.toggle('liked', liked);
      detailBtn.setAttribute('aria-pressed', String(liked));
      var detailCount = detailBtn.querySelector('span');
      if (detailCount) detailCount.textContent = formatCount(likes);
    }
  }

  function toggleLike(id) {
    if (state.liked[id]) {
      delete state.liked[id];
    } else {
      state.liked[id] = true;
    }
    updateLikeUi(id);
  }

  // -------------------------------------------------------------------------
  // 详情弹层
  // -------------------------------------------------------------------------

  function renderDetail(p) {
    var liked = !!state.liked[p.id];
    var likes = p.likes + (liked ? 1 : 0);
    var community = COMMUNITIES[p.communityId] || '';
    detailHeadTitle.textContent = community || '帖子详情';

    // 左栏：大图
    var cover = coverHtml(
      p.palette,
      p.title,
      'd-media d-media-lg',
      p.mediaLabel ? '<div class="d-media-label">' + esc(p.mediaLabel) + '</div>' : ''
    );

    var right = '';

    // 作者行 + 关注
    right += '<div class="x-author">' +
      '<span class="avatar lg" style="background:' + p.authorColor + '" aria-hidden="true">' + esc(p.authorName.charAt(0)) + '</span>' +
      '<div class="x-author-name">' + esc(p.authorName) +
        '<span class="x-badge">' + esc(p.authorBadge) + '</span>' +
      '</div>' +
      '<button class="x-follow" type="button">关注</button>' +
      '</div>';

    // 标题
    right += '<h2 class="x-title" id="detailTitle">' + esc(p.title) + '</h2>';

    // 正文
    right += '<div class="x-text">' + esc(p.content) + '</div>';

    // 话题标签（行内）
    if (p.tags && p.tags.length) {
      right += '<div class="x-tags">' + p.tags.map(function (t) {
        return '<span class="x-tag">#' + esc(t) + '</span>';
      }).join('') + '</div>';
    }

    // 猜你想搜
    if (p.tags && p.tags.length) {
      right += '<div class="x-guess">' +
        '<span class="x-guess-icon">' + searchIcon() + '</span>' +
        '<span class="x-guess-label">猜你想搜</span>' +
        '<span class="x-guess-key">' + esc(p.tags[0]) + '</span>' +
        '</div>';
    }

    // 社区 + 发布时间
    right += '<div class="x-meta">' +
      '<span class="x-community"><span class="x-community-dot" aria-hidden="true"></span>' + esc(community) + '</span>' +
      '<span class="x-dot">·</span><span>编辑于 ' + formatAge(p.ageMinutes) + '</span>' +
      '<span class="x-dot">·</span><span>内测样本</span>' +
      '</div>';

    // 悬赏 / 资源附加信息
    if (p.kind === 'BOUNTY' || p.kind === 'RESOURCE') {
      right += '<div class="d-info-grid">';
      if (p.kind === 'BOUNTY') {
        right += '<div class="d-info-cell"><div class="d-info-label">悬赏金额</div><div class="d-info-value">' + p.reward + ' 瓜子</div></div>' +
          '<div class="d-info-cell"><div class="d-info-label">悬赏状态</div><div class="d-info-value">' + esc(p.bountyStatus) + '</div></div>' +
          '<div class="d-info-cell"><div class="d-info-label">发布社群</div><div class="d-info-value">' + esc(community) + '</div></div>';
      } else {
        var priceText = p.price === 0 ? '免费领取' : '¥' + p.price + ' · 测试支付';
        right += '<div class="d-info-cell"><div class="d-info-label">资源价格</div><div class="d-info-value">' + priceText + '</div></div>' +
          '<div class="d-info-cell"><div class="d-info-label">资源分类</div><div class="d-info-value">' + esc(p.category) + '</div></div>' +
          '<div class="d-info-cell"><div class="d-info-label">当前版本</div><div class="d-info-value">' + esc(p.version) + '</div></div>';
      }
      right += '</div>';
    }

    if (p.video) {
      right += '<div class="d-video">' +
        '<span class="d-video-play"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M8 5v14l11-7z" fill="currentColor"/></svg></span>' +
        '<div><div class="d-video-title">' + esc(p.video.title) + '</div>' +
        '<div class="d-video-sub">测试视频占位 · ' + esc(p.video.duration) + '</div></div>' +
        '</div>';
    }

    right += '<div class="x-divider"></div>';

    // 评论列表
    right += '<div class="x-comments-title">共 ' + p.comments.length + ' 条评论</div>';
    if (p.comments.length === 0) {
      right += '<div class="x-no-comments">还没有评论，来说两句吧。</div>';
    } else {
      right += '<div class="x-comments">' + p.comments.map(function (c, idx) {
        return commentHtml(c, idx);
      }).join('') + '</div>';
    }

    // 底部操作栏：输入框 + 点赞 / 收藏 / 评论 / 分享
    right += '<div class="x-actionbar">' +
      '<div class="x-input-wrap">' +
        '<input id="dCommentInput" class="x-input" type="text" maxlength="120" placeholder="说点什么…" autocomplete="off" aria-label="输入评论" data-post-id="' + p.id + '" />' +
        '<button class="x-send" type="button" hidden data-comment-send="' + p.id + '">发送</button>' +
      '</div>' +
      '<button class="x-act' + (liked ? ' liked' : '') + '" type="button" data-detail-like="' + p.id + '" aria-pressed="' + liked + '" aria-label="点赞">' +
        heartIcon() + '<span>' + formatCount(likes) + '</span>' +
      '</button>' +
      '<button class="x-act" type="button" aria-label="收藏">' + starIcon() + '<span>' + formatCount(p.favorites) + '</span></button>' +
      '<button class="x-act" type="button" aria-label="评论">' + bubbleIcon() + '<span>' + p.comments.length + '</span></button>' +
      '<button class="x-act" type="button" aria-label="分享">' + shareIcon() + '</button>' +
      '</div>';

    detailBody.innerHTML = '<div class="d-split">' +
      '<div class="d-left">' + cover + '</div>' +
      '<div class="d-right">' + right + '</div>' +
      '</div>';
  }

  function commentHtml(c, idx) {
    var time = c.time || formatAge(70 * (idx + 1));
    var place = c.location || ['山东', '北京', '广东', '浙江', '江苏', '四川'][idx % 6];
    var likeCount = typeof c.likes === 'number' ? c.likes : (idx * 7 + 2);
    var replyCount = c.replies ? c.replies.length : 0;

    var out = '<div class="x-comment">' +
      '<span class="avatar" style="background:' + c.color + ';width:34px;height:34px;font-size:13px" aria-hidden="true">' + esc(c.authorName.charAt(0)) + '</span>' +
      '<div class="x-comment-body">' +
        '<div class="x-comment-name">' + esc(c.authorName) + '</div>' +
        '<div class="x-comment-text">' + esc(c.text) + '</div>' +
        '<div class="x-comment-meta">' +
          '<span>' + time + '</span><span>' + place + '</span>' +
          '<span class="x-c-reply">回复</span>' +
          '<span class="x-c-act">' + heartIcon() + likeCount + '</span>' +
          (replyCount ? '<span class="x-c-act">' + bubbleIcon() + replyCount + '</span>' : '') +
        '</div>';

    if (c.replies && c.replies.length) {
      out += '<div class="x-replies">' + c.replies.map(function (r) {
        return '<div class="x-reply">' +
          '<span class="avatar" style="background:' + r.color + ';width:24px;height:24px;font-size:11px" aria-hidden="true">' + esc(r.authorName.charAt(0)) + '</span>' +
          '<div class="x-reply-body">' +
            '<div class="x-comment-name">' + esc(r.authorName) + '</div>' +
            '<div class="x-comment-text">' + esc(r.text) + '</div>' +
          '</div>' +
        '</div>';
      }).join('') + '</div>';
    }

    out += '</div></div>';
    return out;
  }

  function submitComment(id) {
    var p = findPost(id);
    if (!p) return;
    var input = detailBody.querySelector('#dCommentInput');
    if (!input) return;
    var text = (input.value || '').trim();
    if (!text) { input.focus(); return; }
    p.comments.push({ authorName: ME.name, color: ME.color, text: text });
    var keepScroll = detailBody.scrollTop;
    renderDetail(p);
    detailBody.scrollTop = keepScroll;
    var input2 = detailBody.querySelector('#dCommentInput');
    if (input2) input2.focus();
  }

  function openDetail(id) {
    var p = findPost(id);
    if (!p) return;
    state.selectedPostId = id;
    state.lastFocused = document.activeElement;
    renderDetail(p);
    overlayEl.hidden = false;
    detailBody.scrollTop = 0;
    contentEl.style.overflow = 'hidden';
    detailClose.focus();
  }

  function closeDetail() {
    if (overlayEl.hidden) return;
    overlayEl.hidden = true;
    state.selectedPostId = null;
    contentEl.style.overflow = '';
    if (state.lastFocused && typeof state.lastFocused.focus === 'function') {
      try { state.lastFocused.focus(); } catch (err) { /* ignore */ }
    }
    state.lastFocused = null;
  }

  // -------------------------------------------------------------------------
  // 事件绑定
  // -------------------------------------------------------------------------

  homeTabsEl.addEventListener('click', function (e) {
    var btn = e.target.closest('[data-home-tab]');
    if (!btn) return;
    state.destination = 'HOME';
    state.homeTab = btn.getAttribute('data-home-tab');
    state.query = '';
    state.openedCommunity = null;
    state.commSearch = '';
    state.commQuery = '';
    state.commTab = 'posts';
    syncSearchUi();
    resetScroll();
    renderAll();
  });

  subTabsEl.addEventListener('click', function (e) {
    var btn = e.target.closest('[data-discover-tab]');
    if (!btn) return;
    state.destination = 'HOME';
    state.homeTab = 'DISCOVER';
    state.discoverTab = btn.getAttribute('data-discover-tab');
    state.query = '';
    syncSearchUi();
    resetScroll();
    renderAll();
  });

  searchInput.addEventListener('input', function () {
    state.query = searchInput.value.slice(0, 40);
    if (searchInput.value !== state.query) searchInput.value = state.query;
    searchClear.hidden = state.query.length === 0;
    state.destination = 'HOME';
    resetScroll();
    topbars.hidden = false;
    blankPageEl.hidden = true;
    feedEl.hidden = false;
    renderFeed();
    renderBottomBar();
  });

  searchClear.addEventListener('click', function () {
    state.query = '';
    syncSearchUi();
    resetScroll();
    renderFeed();
    searchInput.focus();
  });

  bottomBar.addEventListener('click', function (e) {
    var btn = e.target.closest('[data-dest]');
    if (!btn) return;
    var dest = btn.getAttribute('data-dest');
    if (dest === state.destination) {
      state.query = '';
      syncSearchUi();
      resetScroll();
      if (dest === 'HOME') renderFeed();
      return;
    }
    state.destination = dest;
    state.query = '';
    syncSearchUi();
    resetScroll();
    renderDestination();
  });

  feedEl.addEventListener('click', function (e) {
    var openBtn = e.target.closest('[data-community-open]');
    if (openBtn) {
      state.openedCommunity = openBtn.getAttribute('data-community-open');
      state.commQuery = '';
      state.commTab = 'posts';
      stopCarousel();
      renderFeed();
      var right = document.getElementById('commRight');
      if (right) right.scrollTop = 0;
      return;
    }
    var tabBtn = e.target.closest('[data-comm-tab]');
    if (tabBtn) {
      state.commTab = tabBtn.getAttribute('data-comm-tab');
      renderFeed();
      return;
    }
    var followBtn = e.target.closest('[data-community-follow]');
    if (followBtn) {
      var cid = followBtn.getAttribute('data-community-follow');
      state.following[cid] = !state.following[cid];
      renderFeed();
      return;
    }
    var joinBtn = e.target.closest('[data-group-join]');
    if (joinBtn) {
      var gid = joinBtn.getAttribute('data-group-join');
      state.joinedGroups[gid] = !state.joinedGroups[gid];
      renderFeed();
      return;
    }
    var pubBtn = e.target.closest('[data-community-publish]');
    if (pubBtn) {
      state.destination = 'PUBLISH';
      renderDestination();
      return;
    }
    var groupRow = e.target.closest('[data-group-open]');
    if (groupRow) {
      var g = GROUPS.filter(function (item) {
        return item.id === groupRow.getAttribute('data-group-open');
      })[0];
      if (g) {
        state.commTab = 'groups';
        state.commQuery = '';
        state.openedCommunity = g.communityId;
        stopCarousel();
        renderFeed();
      }
      return;
    }
    var postBtn = e.target.closest('[data-post-open]');
    if (postBtn) {
      openDetail(postBtn.getAttribute('data-post-open'));
      return;
    }
    var likeBtn = e.target.closest('[data-like]');
    if (likeBtn) {
      e.stopPropagation();
      toggleLike(likeBtn.getAttribute('data-like'));
      return;
    }
    var card = e.target.closest('.card');
    if (card) openDetail(card.getAttribute('data-id'));
  });

  feedEl.addEventListener('input', function (e) {
    var el = e.target;
    if (el.id === 'leftCommSearch') {
      state.leftCommQuery = el.value;
      var list = document.getElementById('leftCommList');
      var q = el.value.trim().toLowerCase();
      if (list) {
        list.innerHTML = COMMUNITY_ORDER.filter(function (id) {
          return !q || COMMUNITY_META[id].name.toLowerCase().indexOf(q) !== -1;
        }).map(commRowHtml).join('');
      }
      return;
    }
    if (el.id === 'leftGroupSearch') {
      state.leftGroupQuery = el.value;
      var glist = document.getElementById('leftGroupList');
      var gq = el.value.trim().toLowerCase();
      if (glist) {
        glist.innerHTML = GROUPS.filter(function (g) {
          return !gq || g.name.toLowerCase().indexOf(gq) !== -1;
        }).map(groupRowHtml).join('');
      }
      return;
    }
    if (el.id === 'ccSearch') {
      state.commSearch = el.value;
      var grid = document.getElementById('ccRecGrid');
      if (grid) grid.innerHTML = recGridHtml();
      if (el.value.trim()) stopCarousel();
      else startCarousel();
      return;
    }
    if (el.id === 'ciSearch') {
      state.commQuery = el.value;
      var body = document.querySelector('.ci-body');
      if (body && state.openedCommunity) body.innerHTML = ciPostsHtml(state.openedCommunity);
    }
  });

  feedEl.addEventListener('keydown', function (e) {
    if (e.key !== 'Enter' && e.key !== ' ') return;
    var card = e.target.closest('.card');
    if (!card || e.target.closest('[data-like]')) return;
    e.preventDefault();
    openDetail(card.getAttribute('data-id'));
  });

  detailBody.addEventListener('click', function (e) {
    var likeBtn = e.target.closest('[data-detail-like]');
    if (likeBtn) {
      toggleLike(likeBtn.getAttribute('data-detail-like'));
      return;
    }
    var sendBtn = e.target.closest('[data-comment-send]');
    if (sendBtn) submitComment(sendBtn.getAttribute('data-comment-send'));
  });

  detailBody.addEventListener('keydown', function (e) {
    if (e.key !== 'Enter') return;
    var input = e.target.closest('#dCommentInput');
    if (!input) return;
    e.preventDefault();
    submitComment(input.getAttribute('data-post-id') || state.selectedPostId);
  });

  detailBody.addEventListener('input', function (e) {
    var input = e.target.closest('#dCommentInput');
    if (!input) return;
    var bar = input.closest('.x-input-wrap');
    var send = bar && bar.querySelector('[data-comment-send]');
    if (send) send.hidden = !input.value.trim();
  });

  detailClose.addEventListener('click', closeDetail);

  overlayEl.addEventListener('click', function (e) {
    if (e.target === overlayEl) closeDetail();
  });

  document.addEventListener('keydown', function (e) {
    if (e.key === 'Escape') closeDetail();
  });

  // 列表上滑隐藏二级标签，回到顶部重新显示
  var scrollTicking = false;
  contentEl.addEventListener('scroll', function () {
    if (scrollTicking) return;
    scrollTicking = true;
    window.requestAnimationFrame(function () {
      scrollTicking = false;
      var shouldHide = contentEl.scrollTop > 16;
      if (shouldHide !== state.subbarHidden) {
        state.subbarHidden = shouldHide;
        subbarEl.classList.toggle('hidden', shouldHide);
      }
    });
  }, { passive: true });

  // -------------------------------------------------------------------------
  // 启动
  // -------------------------------------------------------------------------

  renderAll();

  // 支持 #p=帖子ID 直接打开详情（方便分享与联调）
  var hashMatch = /^#p=(.+)$/.exec(window.location.hash || '');
  if (hashMatch) {
    var deepLinkPost = findPost(decodeURIComponent(hashMatch[1]));
    if (deepLinkPost) openDetail(deepLinkPost.id);
  }
})();

