/**
 * 服务端状态守卫：客户端仍上传全量 AppState，但服务端绝不直接信任它。
 *
 * 原则：
 * - 以数据库中的 oldShared / oldOverlay 为准合并；
 * - 既有共享实体不可由普通用户删除或改核心字段（删除/篡改会被忽略，保留旧值）；
 * - 只接受当前账号有权新增的帖子、评论、投稿、购买、评价和账本变化；
 * - 计数器（点赞、收藏、成员数、关注数、销量、评分）由服务端按增量计算；
 * - 钱包变化必须能被新增 ledger 逐笔解释。
 */

const SCHEMA_VERSION = 4;
const MAX_NEXT_SEQ = 10_000_000;
const MAX_WALLET = 100_000;
const RECHARGE_AMOUNTS = new Set([60, 300, 680, 1280]);
const POST_KINDS = new Set(["IMAGE_TEXT", "QUESTION", "BOUNTY", "RESOURCE"]);
const RESOURCE_CATEGORIES = new Set(["效率模板", "学习笔记", "设计素材", "开发源码", "其他原创"]);
const MESSAGE_TYPES = new Set(["SYSTEM", "INTERACTION", "BOUNTY", "RESOURCE", "WALLET"]);
const TARGET_TYPES = new Set(["POST", "RESOURCE", "BOUNTY"]);
const BOUNTY_STATUSES = new Set(["OPEN", "ADOPTED", "WITHDRAWN"]);
const SUBMISSION_STATUSES = new Set(["SUBMITTED", "ADOPTED", "RETURNED", "NOT_SELECTED"]);

export class GuardError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

function fail(status, message) {
  throw new GuardError(status, message);
}

function clone(value) {
  return value == null ? value : structuredClone(value);
}

function isRecord(value) {
  return value !== null && typeof value === "object" && !Array.isArray(value);
}

function asArray(value, name, max = 10000) {
  if (!Array.isArray(value)) fail(400, `${name} 必须是数组`);
  if (value.length > max) fail(400, `${name} 数量超过上限`);
  return value;
}

function validId(value, name = "id") {
  if (typeof value !== "string" || value.length < 1 || value.length > 80 || !/^[A-Za-z0-9_.:-]+$/.test(value)) {
    fail(400, `${name} 不合法`);
  }
  return value;
}

function text(value, name, min, max, { trim = true } = {}) {
  if (typeof value !== "string") fail(400, `${name} 必须是字符串`);
  const out = trim ? value.trim() : value;
  if (out.length < min || out.length > max) fail(400, `${name} 长度需为 ${min}-${max}`);
  return out;
}

function optionalText(value, name, max) {
  if (value == null) return null;
  return text(value, name, 0, max);
}

function intIn(value, name, min, max) {
  if (!Number.isInteger(value) || value < min || value > max) {
    fail(400, `${name} 必须是 ${min}-${max} 的整数`);
  }
  return value;
}

function mapById(list, name) {
  const map = new Map();
  for (const item of list) {
    if (!isRecord(item)) fail(400, `${name} 中存在非法记录`);
    const id = validId(item.id, `${name}.id`);
    if (map.has(id)) fail(400, `${name} 中存在重复 id: ${id}`);
    map.set(id, item);
  }
  return map;
}

function idSet(value, name, max = 10000) {
  const list = asArray(value, name, max);
  const set = new Set();
  for (const id of list) {
    validId(id, name);
    if (set.has(id)) fail(400, `${name} 中存在重复 id`);
    set.add(id);
  }
  return set;
}

function accountInfo(account) {
  if (!isRecord(account) || !account.id) fail(403, "账号无效");
  const id = validId(String(account.id), "account.id");
  const username = text(String(account.username || ""), "account.username", 1, 40);
  const displayName = text(String(account.display_name || account.displayName || username), "account.displayName", 1, 40);
  return { id, username, displayName, handle: `@${username}` };
}

export function defaultOverlay() {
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

function normalizeOverlay(oldOverlay) {
  const base = defaultOverlay();
  const o = isRecord(oldOverlay) ? oldOverlay : {};
  const wallet = isRecord(o.wallet) ? o.wallet : {};
  return {
    likedPosts: Array.isArray(o.likedPosts) ? [...o.likedPosts] : base.likedPosts,
    favPosts: Array.isArray(o.favPosts) ? [...o.favPosts] : base.favPosts,
    likedComments: Array.isArray(o.likedComments) ? [...o.likedComments] : base.likedComments,
    followedUserIds: Array.isArray(o.followedUserIds) ? [...o.followedUserIds] : base.followedUserIds,
    joinedCommunityIds: Array.isArray(o.joinedCommunityIds) ? [...o.joinedCommunityIds] : base.joinedCommunityIds,
    wallet: {
      balance: Number.isInteger(wallet.balance) ? wallet.balance : 0,
      frozen: Number.isInteger(wallet.frozen) ? wallet.frozen : 0,
      lastRewardDate: typeof wallet.lastRewardDate === "string" ? wallet.lastRewardDate : null,
      streak: Number.isInteger(wallet.streak) ? wallet.streak : 0,
    },
    ledger: Array.isArray(o.ledger) ? clone(o.ledger) : [],
    messages: Array.isArray(o.messages) ? clone(o.messages) : [],
  };
}

function shanghaiDate(now) {
  const parts = new Intl.DateTimeFormat("en-CA", {
    timeZone: "Asia/Shanghai",
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
  }).formatToParts(new Date(now));
  const get = (type) => parts.find((p) => p.type === type).value;
  return `${get("year")}-${get("month")}-${get("day")}`;
}

function previousDate(dateText) {
  const [y, m, d] = dateText.split("-").map(Number);
  const date = new Date(Date.UTC(y, m - 1, d) - 24 * 3600 * 1000);
  return date.toISOString().slice(0, 10);
}

function sanitizeTags(value) {
  const list = asArray(value ?? [], "tags", 4);
  const tags = list.map((tag) => text(tag, "tag", 1, 12).replace(/^#/, ""));
  if (tags.some((tag) => tag.length < 1)) fail(400, "tag 不合法");
  if (new Set(tags).size !== tags.length) fail(400, "tags 不能重复");
  return tags;
}

function sanitizeMedia(value, kind) {
  if (kind !== "IMAGE_TEXT") return [];
  return asArray(value ?? [], "media", 8).map((item) => {
    if (!isRecord(item)) fail(400, "media 不合法");
    return {
      palette: intIn(item.palette ?? 0, "media.palette", 0, 7),
      label: text(item.label ?? "本机测试配图", "media.label", 0, 120),
      testPlaceholder: true,
    };
  });
}

function sanitizeVideo(value, kind) {
  if (kind !== "IMAGE_TEXT" || value == null) return null;
  if (!isRecord(value)) fail(400, "video 不合法");
  const duration = text(value.duration ?? "02:18", "video.duration", 5, 5);
  if (!/^\d{2}:\d{2}$/.test(duration)) fail(400, "video.duration 不合法");
  return {
    title: text(value.title ?? "", "video.title", 0, 40),
    duration,
    testClipId: text(value.testClipId ?? "local-test-video", "video.testClipId", 1, 80),
    isTestPlaceholder: true,
  };
}

function validateProposedShape(proposed) {
  if (!isRecord(proposed)) fail(400, "state 不合法");
  if (proposed.schemaVersion !== SCHEMA_VERSION) fail(400, `schemaVersion 必须为 ${SCHEMA_VERSION}`);
  for (const key of ["communities", "users", "posts", "bounties", "resources", "purchases", "reviews", "ledger", "messages"]) {
    asArray(proposed[key], key, key === "posts" ? 5000 : 10000);
  }
  if (!isRecord(proposed.wallet)) fail(400, "wallet 不合法");
}

function seedInitialState(proposed, account, now) {
  const caps = { communities: 20, users: 50, posts: 100, bounties: 50, resources: 50, purchases: 100, reviews: 100, ledger: 100, messages: 100 };
  for (const [key, cap] of Object.entries(caps)) {
    if (proposed[key].length > cap) fail(400, `初始状态 ${key} 超过上限 ${cap}`);
  }
  const communities = mapById(proposed.communities, "communities");
  const users = mapById(proposed.users, "users");
  const posts = mapById(proposed.posts, "posts");
  const bounties = mapById(proposed.bounties, "bounties");
  const resources = mapById(proposed.resources, "resources");
  mapById(proposed.purchases, "purchases");
  mapById(proposed.reviews, "reviews");
  mapById(proposed.ledger, "ledger");
  mapById(proposed.messages, "messages");

  const joined = idSet(proposed.joinedCommunityIds, "joinedCommunityIds", 20);
  const followed = idSet(proposed.followedUserIds, "followedUserIds", 50);
  for (const id of joined) if (!communities.has(id)) fail(400, "joinedCommunityIds 引用了不存在的社区");
  for (const id of followed) if (!users.has(id)) fail(400, "followedUserIds 引用了不存在的用户");

  const shared = clone(proposed);
  shared.schemaVersion = SCHEMA_VERSION;
  shared.isTestData = true;
  shared.nextSeq = Math.min(MAX_NEXT_SEQ, Math.max(4000, intIn(proposed.nextSeq ?? 4000, "nextSeq", 0, MAX_NEXT_SEQ)));

  for (const community of shared.communities) {
    text(community.name, "community.name", 1, 40);
    text(community.slogan ?? "", "community.slogan", 0, 100);
    text(community.description ?? "", "community.description", 0, 500);
    intIn(community.memberCount ?? 0, "community.memberCount", 0, 1_000_000);
    intIn(community.palette ?? 0, "community.palette", 0, 7);
    asArray(community.tags ?? [], "community.tags", 10).forEach((tag) => text(tag, "community.tag", 0, 30));
    community.isTestData = true;
  }

  // 兼容旧版客户端种子数据：部分种子评论引用了未出现在用户列表里的作者。
  // 首次播种时自动补齐为测试用户，避免登录初始化被旧种子数据卡住。
  for (const post of shared.posts) {
    for (const comment of asArray(post.comments ?? [], "comments", 50)) {
      if (!isRecord(comment)) continue;
      const authorId = comment.authorId;
      if (typeof authorId !== "string" || !/^[A-Za-z0-9_.:-]{1,80}$/.test(authorId)) continue;
      if (authorId === account.id || users.has(authorId)) continue;
      const authorName = typeof comment.authorName === "string" && comment.authorName.trim()
        ? comment.authorName.trim().slice(0, 40) : "内测社区用户";
      const placeholder = {
        id: authorId,
        name: authorName,
        handle: `@seed_${authorId.replace(/[^A-Za-z0-9_]/g, "_")}`.slice(0, 50),
        bio: "内测社区用户",
        badge: "内测机友",
        followers: 0,
        following: 0,
        palette: shared.users.length % 8,
        isTestData: true,
      };
      shared.users.push(placeholder);
      users.set(authorId, placeholder);
    }
  }

  let hasAccountProfile = false;
  for (const user of shared.users) {
    text(user.name, "user.name", 1, 40);
    text(user.handle, "user.handle", 1, 50);
    text(user.bio ?? "", "user.bio", 0, 300);
    text(user.badge ?? "", "user.badge", 0, 40);
    intIn(user.followers ?? 0, "user.followers", 0, 10_000_000);
    intIn(user.following ?? 0, "user.following", 0, 10_000_000);
    intIn(user.palette ?? 0, "user.palette", 0, 7);
    if (user.id === account.id) {
      hasAccountProfile = true;
      user.name = account.displayName;
      user.handle = account.handle;
      user.bio = "瓜条社区用户";
      user.badge = "社区成员";
      user.followers = 0;
      user.following = followed.size;
      user.isTestData = false;
    } else {
      user.isTestData = true;
    }
  }
  if (!hasAccountProfile) {
    shared.users.push({
      id: account.id, name: account.displayName, handle: account.handle,
      bio: "瓜条社区用户", badge: "社区成员", followers: 0,
      following: followed.size, palette: 2, isTestData: false,
    });
  }

  const likedPosts = [];
  const favPosts = [];
  const likedComments = [];
  const commentIds = new Set();
  for (const post of shared.posts) {
    if (post.isSeed !== true) fail(403, "初始播种的帖子必须全部为种子数据");
    if (!POST_KINDS.has(post.kind)) fail(400, "post.kind 不合法");
    if (!communities.has(post.communityId)) fail(400, "种子帖子引用了不存在的社区");
    if (!users.has(post.authorId) && post.authorId !== account.id) fail(400, "种子帖子作者不存在");
    text(post.authorName, "post.authorName", 1, 40);
    text(post.title, "post.title", 1, 100);
    text(post.content, "post.content", 1, 5000);
    sanitizeTags(post.tags ?? []);
    intIn(post.likes ?? 0, "post.likes", 0, 10_000_000);
    intIn(post.favorites ?? 0, "post.favorites", 0, 10_000_000);
    sanitizeMedia(post.media ?? [], post.kind);
    sanitizeVideo(post.video ?? null, post.kind);
    if (post.likedByMe) likedPosts.push(post.id);
    if (post.favoritedByMe) favPosts.push(post.id);
    post.likedByMe = false;
    post.favoritedByMe = false;
    post.isTestData = true;
    for (const comment of asArray(post.comments ?? [], "comments", 50)) {
      validId(comment.id, "comment.id");
      if (commentIds.has(comment.id)) fail(400, "评论 id 重复");
      commentIds.add(comment.id);
      if (!users.has(comment.authorId) && comment.authorId !== account.id) fail(400, "种子评论作者不存在");
      text(comment.authorName, "comment.authorName", 1, 40);
      text(comment.content, "comment.content", 1, 1000);
      intIn(comment.likes ?? 0, "comment.likes", 0, 10_000_000);
      if (comment.likedByMe) likedComments.push(comment.id);
      comment.likedByMe = false;
      comment.isTestData = true;
    }
  }

  for (const bounty of shared.bounties) {
    if (bounty.isSeed !== true) fail(403, "初始播种的悬赏必须全部为种子数据");
    if (!posts.has(bounty.postId)) fail(400, "种子悬赏引用了不存在的帖子");
    if (!users.has(bounty.publisherId) && bounty.publisherId !== account.id) fail(400, "种子悬赏发布者不存在");
    if (!BOUNTY_STATUSES.has(bounty.status)) fail(400, "bounty.status 不合法");
    intIn(bounty.reward, "bounty.reward", 0, 10000);
    text(bounty.title, "bounty.title", 1, 100);
    text(bounty.description, "bounty.description", 1, 5000);
    for (const submission of asArray(bounty.submissions ?? [], "submissions", 50)) {
      validId(submission.id, "submission.id");
      if (!SUBMISSION_STATUSES.has(submission.status)) fail(400, "submission.status 不合法");
      text(submission.content, "submission.content", 1, 2000);
      text(submission.evidence ?? "", "submission.evidence", 0, 1000);
      submission.isSeed = true;
    }
  }

  for (const resource of shared.resources) {
    if (resource.isSeed !== true) fail(403, "初始播种的资源必须全部为种子数据");
    if (!posts.has(resource.postId)) fail(400, "种子资源引用了不存在的帖子");
    if (!users.has(resource.authorId) && resource.authorId !== account.id) fail(400, "种子资源作者不存在");
    intIn(resource.price, "resource.price", 0, 999);
    intIn(resource.salesCount ?? 0, "resource.salesCount", 0, 1_000_000);
    intIn(resource.ratingSum ?? 0, "resource.ratingSum", 0, 5_000_000);
    intIn(resource.ratingCount ?? 0, "resource.ratingCount", 0, 1_000_000);
    text(resource.title, "resource.title", 1, 100);
    text(resource.summary ?? "", "resource.summary", 0, 500);
    text(resource.description ?? "", "resource.description", 0, 5000);
    text(resource.deliveryContent ?? "", "resource.deliveryContent", 0, 5000);
  }

  for (const purchase of shared.purchases) {
    if (!resources.has(purchase.resourceId)) fail(400, "种子购买记录引用了不存在的资源");
    if (!users.has(purchase.buyerId) && purchase.buyerId !== account.id) fail(400, "种子购买者不存在");
    intIn(purchase.pricePaid, "purchase.pricePaid", 0, 999);
    text(purchase.orderNo ?? "", "purchase.orderNo", 0, 80);
    purchase.testMode = true;
  }
  for (const review of shared.reviews) {
    if (!resources.has(review.resourceId)) fail(400, "种子评价引用了不存在的资源");
    if (!users.has(review.userId) && review.userId !== account.id) fail(400, "种子评价用户不存在");
    intIn(review.rating, "review.rating", 1, 5);
    text(review.content, "review.content", 1, 1000);
    review.isSeed = true;
  }

  const wallet = proposed.wallet;
  const overlay = {
    likedPosts,
    favPosts,
    likedComments,
    followedUserIds: [...followed],
    joinedCommunityIds: [...joined],
    wallet: {
      balance: intIn(wallet.balance, "wallet.balance", 0, 1000),
      frozen: intIn(wallet.frozen, "wallet.frozen", 0, 100),
      lastRewardDate: wallet.lastRewardDate == null ? null : text(wallet.lastRewardDate, "wallet.lastRewardDate", 10, 10),
      streak: intIn(wallet.streak ?? 0, "wallet.streak", 0, 365),
    },
    ledger: clone(proposed.ledger),
    messages: clone(proposed.messages),
  };
  for (const entry of overlay.ledger) {
    text(entry.title ?? "", "ledger.title", 0, 80);
    text(entry.note ?? "", "ledger.note", 0, 500);
    intIn(entry.amount, "ledger.amount", -10000, 10000);
    intIn(entry.frozenDelta ?? 0, "ledger.frozenDelta", -10000, 10000);
    entry.testMode = true;
  }
  for (const message of overlay.messages) {
    if (!MESSAGE_TYPES.has(message.type)) fail(400, "message.type 不合法");
    text(message.title, "message.title", 1, 80);
    text(message.body, "message.body", 0, 500);
    message.read = Boolean(message.read);
    message.isTestData = true;
  }

  shared.followedUserIds = [];
  shared.joinedCommunityIds = [];
  shared.wallet = defaultOverlay().wallet;
  shared.ledger = [];
  shared.messages = [];
  void now;
  return { shared, overlay };
}

export function guardedTransition({ oldShared, oldOverlay, proposedState: proposedStateRaw, account: rawAccount, now = Date.now() }) {
  const account = accountInfo(rawAccount);
  const tombstones = new Set([
    ...(oldShared && Array.isArray(oldShared.deletedPostIds) ? oldShared.deletedPostIds : []),
    ...(proposedStateRaw && Array.isArray(proposedStateRaw.deletedPostIds)
      ? proposedStateRaw.deletedPostIds.filter((id) => typeof id === "string" && id.length > 0)
      : []),
  ]);
  // 评论删除墓碑：只允许删除当前账号自己的评论；删除父评论时连带删除其子回复。
  const oldCommentAuthors = new Map();
  const oldCommentParents = new Map();
  if (oldShared && Array.isArray(oldShared.posts)) {
    for (const post of oldShared.posts) {
      for (const comment of post?.comments ?? []) {
        if (!comment || typeof comment.id !== "string") continue;
        oldCommentAuthors.set(comment.id, comment.authorId);
        oldCommentParents.set(comment.id, comment.parentId ?? null);
      }
    }
  }
  const commentTombstones = new Set(
    oldShared && Array.isArray(oldShared.deletedCommentIds)
      ? oldShared.deletedCommentIds.filter((id) => typeof id === "string" && id.length > 0)
      : []
  );
  if (proposedStateRaw && Array.isArray(proposedStateRaw.deletedCommentIds)) {
    for (const id of proposedStateRaw.deletedCommentIds) {
      if (typeof id !== "string" || id.length === 0 || commentTombstones.has(id)) continue;
      if (!oldCommentAuthors.has(id)) continue;
      if (oldCommentAuthors.get(id) === account.id) commentTombstones.add(id);
    }
  }
  if (commentTombstones.size) {
    let expanded = true;
    while (expanded) {
      expanded = false;
      for (const [id, parentId] of oldCommentParents.entries()) {
        if (!commentTombstones.has(id) && parentId && commentTombstones.has(parentId)) {
          commentTombstones.add(id);
          expanded = true;
        }
      }
    }
  }
  // 已删除的测试帖/演示帖/评论及关联内容不再接受旧客户端回传，直接忽略。
  const proposedState = (tombstones.size || commentTombstones.size) ? {
    ...proposedStateRaw,
    posts: Array.isArray(proposedStateRaw?.posts)
      ? proposedStateRaw.posts
          .filter((p) => p && !tombstones.has(p.id))
          .map((p) => commentTombstones.size && Array.isArray(p.comments)
            ? { ...p, comments: p.comments.filter((c) => c && !commentTombstones.has(c.id)) }
            : p)
      : proposedStateRaw?.posts,
    bounties: Array.isArray(proposedStateRaw?.bounties)
      ? proposedStateRaw.bounties.filter((b) => b && !tombstones.has(b.id)) : proposedStateRaw?.bounties,
    resources: Array.isArray(proposedStateRaw?.resources)
      ? proposedStateRaw.resources.filter((r) => r && !tombstones.has(r.id)) : proposedStateRaw?.resources,
    purchases: Array.isArray(proposedStateRaw?.purchases)
      ? proposedStateRaw.purchases.filter((p) => p && !tombstones.has(p.resourceId)) : proposedStateRaw?.purchases,
    reviews: Array.isArray(proposedStateRaw?.reviews)
      ? proposedStateRaw.reviews.filter((r) => r && !tombstones.has(r.resourceId)) : proposedStateRaw?.reviews,
  } : proposedStateRaw;
  validateProposedShape(proposedState);
  if (!Number.isFinite(now)) fail(400, "now 不合法");
  if (oldShared == null) return seedInitialState(proposedState, account, now);
  if (!isRecord(oldShared)) fail(500, "服务端共享状态损坏");

  const proposed = proposedState;
  const old = clone(oldShared);
  const overlayOld = normalizeOverlay(oldOverlay);

  const oldCommunities = mapById(asArray(old.communities ?? [], "old.communities"), "old.communities");
  const oldUsers = mapById(asArray(old.users ?? [], "old.users"), "old.users");
  const oldPosts = mapById(asArray(old.posts ?? [], "old.posts"), "old.posts");
  const oldBounties = mapById(asArray(old.bounties ?? [], "old.bounties"), "old.bounties");
  const oldResources = mapById(asArray(old.resources ?? [], "old.resources"), "old.resources");
  const oldPurchases = mapById(asArray(old.purchases ?? [], "old.purchases"), "old.purchases");
  const oldReviews = mapById(asArray(old.reviews ?? [], "old.reviews"), "old.reviews");
  // 删除帖子时连带清理与已删帖子关联的悬赏 / 资源，以及资源的购买和评价。
  const deletedResourceIds = new Set(
    (old.resources ?? []).filter((r) => r && (tombstones.has(r.id) || tombstones.has(r.postId))).map((r) => r.id)
  );
  const deletedBountyIds = new Set(
    (old.bounties ?? []).filter((b) => b && (tombstones.has(b.id) || tombstones.has(b.postId))).map((b) => b.id)
  );

  const allOldIds = new Set([
    ...oldCommunities.keys(), ...oldUsers.keys(), ...oldPosts.keys(), ...oldBounties.keys(),
    ...oldResources.keys(), ...oldPurchases.keys(), ...oldReviews.keys(), ...tombstones,
  ]);
  for (const post of old.posts ?? []) for (const c of post.comments ?? []) allOldIds.add(c.id);
  for (const bounty of old.bounties ?? []) for (const sub of bounty.submissions ?? []) allOldIds.add(sub.id);
  for (const entry of overlayOld.ledger) allOldIds.add(entry.id);
  for (const message of overlayOld.messages) allOldIds.add(message.id);
  const assertFreshId = (id) => { if (allOldIds.has(id)) fail(400, `id 已被使用: ${id}`); };

  const proposedCommunities = mapById(proposed.communities, "communities");
  const proposedUsers = mapById(proposed.users, "users");
  const proposedPosts = mapById(proposed.posts, "posts");
  const proposedBounties = mapById(proposed.bounties, "bounties");
  const proposedResources = mapById(proposed.resources, "resources");
  const proposedPurchases = mapById(proposed.purchases, "purchases");
  const proposedReviews = mapById(proposed.reviews, "reviews");

  for (const id of proposedCommunities.keys()) {
    if (!oldCommunities.has(id)) fail(403, "普通用户不能新建社区");
  }
  for (const id of proposedUsers.keys()) {
    if (!oldUsers.has(id) && id !== account.id) fail(403, "不能新增假用户");
  }

  const joined = idSet(proposed.joinedCommunityIds, "joinedCommunityIds");
  const followed = idSet(proposed.followedUserIds, "followedUserIds");
  for (const id of joined) if (!oldCommunities.has(id)) fail(400, "joinedCommunityIds 引用了不存在的社区");
  for (const id of followed) {
    if (!oldUsers.has(id)) fail(400, "followedUserIds 引用了不存在的用户");
    if (id === account.id) fail(400, "不能关注自己");
  }
  const oldJoined = new Set(overlayOld.joinedCommunityIds.filter((id) => oldCommunities.has(id)));
  const oldFollowed = new Set(overlayOld.followedUserIds.filter((id) => oldUsers.has(id)));

  // 新帖先校验，悬赏/资源再与新帖对应。
  // 客户端有合并同步窗口：发帖后立刻自赞/收藏/自评论会合并成一次 PUT。
  // 允许这种合并，但计数一律由服务端按 likedByMe/favoritedByMe 计算（0/1），
  // 忽略客户端上报的 likes/favorites；自带评论仍须逐条校验作者为当前账号。
  const newPosts = new Map();
  let newCommentCount = 0;
  for (const post of proposed.posts) {
    if (oldPosts.has(post.id)) continue;
    if (tombstones.has(post.id)) continue;
    assertFreshId(post.id);
    if (post.authorId !== account.id) fail(403, "新帖作者必须是当前账号");
    if (text(post.authorName, "post.authorName", 1, 40) !== account.displayName) fail(403, "新帖作者名与账号不符");
    if (!POST_KINDS.has(post.kind)) fail(400, "post.kind 不合法");
    if (!oldCommunities.has(post.communityId)) fail(400, "新帖社区不存在");
    if (post.isSeed !== false) fail(403, "新帖不能标记为种子数据");
    const ownComments = asArray(post.comments ?? [], "comments", 20).map((comment) => {
      if (!isRecord(comment)) fail(400, "comment 不合法");
      validId(comment.id, "comment.id");
      assertFreshId(comment.id);
      if (proposedPosts.has(comment.id)) fail(400, "评论 id 与帖子 id 重复");
      if (comment.authorId !== account.id) fail(403, "新帖自带评论作者必须是当前账号");
      if (text(comment.authorName, "comment.authorName", 1, 40) !== account.displayName) {
        fail(403, "新帖自带评论作者名与账号不符");
      }
      return {
        id: comment.id,
        authorId: account.id,
        authorName: account.displayName,
        content: text(comment.content, "comment.content", 2, 300),
        createdAt: now,
        likes: comment.likedByMe ? 1 : 0,
        likedByMe: false,
        replyToAuthor: optionalText(comment.replyToAuthor, "comment.replyToAuthor", 40),
        parentId: comment.parentId == null ? null : validId(comment.parentId, "comment.parentId"),
        isTestData: true,
      };
    });
    if (new Set(ownComments.map((c) => c.id)).size !== ownComments.length) fail(400, "评论 id 重复");
    newCommentCount += ownComments.length;
    newPosts.set(post.id, {
      id: post.id,
      kind: post.kind,
      communityId: post.communityId,
      authorId: account.id,
      authorName: account.displayName,
      title: text(post.title, "post.title", 4, 60),
      content: text(post.content, "post.content", 10, 3000),
      tags: sanitizeTags(post.tags ?? []),
      createdAt: now,
      media: sanitizeMedia(post.media ?? [], post.kind),
      video: sanitizeVideo(post.video ?? null, post.kind),
      likes: post.likedByMe ? 1 : 0,
      views: 0,
      likedByMe: false,
      favorites: post.favoritedByMe ? 1 : 0,
      favoritedByMe: false,
      comments: ownComments,
      refId: post.refId == null ? null : validId(post.refId, "post.refId"),
      isSeed: false,
      isTestData: true,
    });
  }
  if (newPosts.size > 20) fail(400, "单次上传新帖过多");

  const allPostIds = new Set([...oldPosts.keys(), ...newPosts.keys(), ...tombstones]);
  const liked = new Set();
  const fav = new Set();
  const likedComments = new Set();
  const proposedCommentIds = new Set();
  for (const post of proposed.posts) {
    if (!allPostIds.has(post.id)) fail(400, "帖子引用不合法");
    if (post.likedByMe) liked.add(post.id);
    if (post.favoritedByMe) fav.add(post.id);
    for (const comment of asArray(post.comments ?? [], "comments", 1000)) {
      if (!isRecord(comment)) fail(400, "comment 不合法");
      validId(comment.id, "comment.id");
      if (proposedCommentIds.has(comment.id)) fail(400, "评论 id 重复");
      proposedCommentIds.add(comment.id);
      if (comment.likedByMe) likedComments.add(comment.id);
    }
  }
  // liked/fav 可包含新帖 id（发帖后立刻自赞/收藏被合并同步）：
  // 新帖计数已在上面按 0/1 计算，overlay 保留该 id，shared 中标记清零。
  const oldLiked = new Set(overlayOld.likedPosts.filter((id) => oldPosts.has(id)));
  const oldFav = new Set(overlayOld.favPosts.filter((id) => oldPosts.has(id)));
  const oldCommentIds = new Set();
  for (const post of old.posts) for (const comment of post.comments ?? []) {
    if (!commentTombstones.has(comment.id)) oldCommentIds.add(comment.id);
  }
  const oldLikedComments = new Set(overlayOld.likedComments.filter((id) => oldCommentIds.has(id)));
  // likedComments 可包含本次新增评论的 id（评论后立刻自赞被合并同步）：
  // 新增评论的 likes 在合并时按 0/1 计算；伪造评论会在下面逐条校验时被拒。

  // 既有帖子：核心字段保留旧值，只合并本人新评论与点赞/收藏增量。
  const mergedPosts = [];
  for (const oldPost of old.posts) {
    if (tombstones.has(oldPost.id)) continue;
    const post = clone(oldPost);
    const proposedPost = proposedPosts.get(oldPost.id);
    if (proposedPost && Number.isInteger(proposedPost.views)) {
      // 阅读数只增不减，接受客户端累计的点击阅读数。
      post.views = Math.max(Number.isInteger(oldPost.views) ? oldPost.views : 0, proposedPost.views);
    }
    const oldComments = mapById(asArray(oldPost.comments ?? [], "old.comments"), "old.comments");
    const comments = (oldPost.comments ?? []).filter((comment) => comment && !commentTombstones.has(comment.id)).map((comment) => {
      const kept = clone(comment);
      const delta = (likedComments.has(comment.id) ? 1 : 0) - (oldLikedComments.has(comment.id) ? 1 : 0);
      kept.likes = Math.max(0, (Number.isInteger(comment.likes) ? comment.likes : 0) + delta);
      kept.likedByMe = false;
      return kept;
    });
    if (proposedPost) {
      for (const comment of asArray(proposedPost.comments ?? [], "comments", 1000)) {
        if (oldComments.has(comment.id)) continue;
        assertFreshId(comment.id);
        if (comment.authorId !== account.id) fail(403, "新评论作者必须是当前账号");
        if (text(comment.authorName, "comment.authorName", 1, 40) !== account.displayName) fail(403, "新评论作者名与账号不符");
        comments.push({
          id: comment.id,
          authorId: account.id,
          authorName: account.displayName,
          content: text(comment.content, "comment.content", 2, 300),
          createdAt: now,
          // 评论后立刻自赞被合并同步时 likes=1；忽略客户端上报计数。
          likes: comment.likedByMe ? 1 : 0,
          likedByMe: false,
          replyToAuthor: optionalText(comment.replyToAuthor, "comment.replyToAuthor", 40),
          parentId: comment.parentId == null ? null : validId(comment.parentId, "comment.parentId"),
          isTestData: true,
        });
        newCommentCount += 1;
      }
    }
    post.comments = comments;
    post.likes = Math.max(0, (Number.isInteger(oldPost.likes) ? oldPost.likes : 0) + (liked.has(post.id) ? 1 : 0) - (oldLiked.has(post.id) ? 1 : 0));
    post.favorites = Math.max(0, (Number.isInteger(oldPost.favorites) ? oldPost.favorites : 0) + (fav.has(post.id) ? 1 : 0) - (oldFav.has(post.id) ? 1 : 0));
    post.likedByMe = false;
    post.favoritedByMe = false;
    mergedPosts.push(post);
  }
  if (newCommentCount > 50) fail(400, "单次上传新评论过多");
  // 客户端把新帖放在列表前面；保持其相对顺序，但既有帖子顺序以服务端为准。
  const mergedPostList = [...newPosts.values(), ...mergedPosts];

  const ledgerEvents = []; // {type, amount, frozenDelta, relatedId?, orderNo?}

  // 新悬赏 / 新资源必须与本人新帖一一对应。
  const newBounties = new Map();
  for (const bounty of proposed.bounties) {
    if (oldBounties.has(bounty.id)) continue;
    assertFreshId(bounty.id);
    const post = newPosts.get(bounty.postId);
    if (!post || post.kind !== "BOUNTY" || post.refId !== bounty.id) fail(403, "新悬赏必须与本人新悬赏帖对应");
    if (bounty.publisherId !== account.id) fail(403, "新悬赏发布者必须是当前账号");
    if (text(bounty.publisherName, "bounty.publisherName", 1, 40) !== account.displayName) fail(403, "新悬赏发布者名与账号不符");
    if (bounty.isSeed !== false || bounty.status !== "OPEN") fail(400, "新悬赏状态不合法");
    if (asArray(bounty.submissions ?? [], "submissions").length !== 0) fail(400, "新悬赏不能自带投稿");
    const reward = intIn(bounty.reward, "bounty.reward", 10, 10000);
    const created = {
      id: bounty.id,
      postId: post.id,
      publisherId: account.id,
      publisherName: account.displayName,
      communityId: post.communityId,
      title: post.title,
      description: post.content,
      reward,
      status: "OPEN",
      createdAt: now,
      adoptedSubmissionId: null,
      withdrawnAt: null,
      submissions: [],
      isSeed: false,
    };
    if (bounty.communityId !== post.communityId || bounty.title !== post.title || bounty.description !== post.content) {
      fail(400, "新悬赏内容必须与对应帖子一致");
    }
    newBounties.set(bounty.id, created);
    ledgerEvents.push({ type: "BOUNTY_FREEZE", amount: -reward, frozenDelta: reward, relatedId: bounty.id });
  }

  const newResources = new Map();
  for (const resource of proposed.resources) {
    if (oldResources.has(resource.id)) continue;
    assertFreshId(resource.id);
    const post = newPosts.get(resource.postId);
    if (!post || post.kind !== "RESOURCE" || post.refId !== resource.id) fail(403, "新资源必须与本人新资源帖对应");
    if (resource.authorId !== account.id) fail(403, "新资源作者必须是当前账号");
    if (text(resource.authorName, "resource.authorName", 1, 40) !== account.displayName) fail(403, "新资源作者名与账号不符");
    if (resource.isSeed !== false) fail(400, "新资源不能标记为种子数据");
    if (!RESOURCE_CATEGORIES.has(resource.category)) fail(400, "resource.category 不合法");
    if ((resource.salesCount ?? 0) !== 0 || (resource.ratingSum ?? 0) !== 0 || (resource.ratingCount ?? 0) !== 0) {
      fail(400, "新资源销量/评分必须为 0");
    }
    const highlights = asArray(resource.previewHighlights ?? [], "previewHighlights", 6)
      .map((item) => text(item, "previewHighlight", 1, 200));
    if (highlights.length < 1) fail(400, "新资源必须有预览要点");
    const created = {
      id: resource.id,
      postId: post.id,
      authorId: account.id,
      authorName: account.displayName,
      communityId: post.communityId,
      title: post.title,
      category: resource.category,
      price: intIn(resource.price, "resource.price", 0, 999),
      summary: text(resource.summary, "resource.summary", 1, 120),
      description: post.content,
      previewHighlights: highlights,
      deliveryNote: text(resource.deliveryNote ?? "完整交付内容 + 使用说明（测试占位交付）", "resource.deliveryNote", 0, 200),
      deliveryContent: text(resource.deliveryContent, "resource.deliveryContent", 4, 3000),
      version: text(resource.version ?? "v1.0", "resource.version", 1, 20),
      fileSize: text(resource.fileSize ?? "测试占位", "resource.fileSize", 0, 40),
      palette: intIn(resource.palette ?? 0, "resource.palette", 0, 7),
      coverLabel: text(resource.coverLabel ?? resource.category, "resource.coverLabel", 0, 40),
      salesCount: 0,
      ratingSum: 0,
      ratingCount: 0,
      createdAt: now,
      isSeed: false,
    };
    if (resource.communityId !== post.communityId || resource.title !== post.title || resource.description !== post.content) {
      fail(400, "新资源内容必须与对应帖子一致");
    }
    newResources.set(resource.id, created);
  }
  for (const post of newPosts.values()) {
    if (post.kind === "BOUNTY" && !newBounties.has(post.refId)) fail(400, "悬赏帖缺少对应悬赏");
    if (post.kind === "RESOURCE" && !newResources.has(post.refId)) fail(400, "资源帖缺少对应资源");
    if (post.kind !== "BOUNTY" && post.kind !== "RESOURCE" && post.refId != null) fail(400, "普通帖不能带 refId");
  }

  // 购买 / 评价：既有保留旧值，新增严格校验。
  const allResources = new Map([...oldResources, ...newResources]);
  const newPurchases = [];
  const purchaseKeys = new Set([...oldPurchases.values()].map((p) => `${p.buyerId}\n${p.resourceId}`));
  for (const purchase of proposed.purchases) {
    if (oldPurchases.has(purchase.id)) continue;
    assertFreshId(purchase.id);
    const resource = allResources.get(purchase.resourceId);
    if (!resource) fail(400, "购买的资源不存在");
    if (purchase.buyerId !== account.id) fail(403, "新购买记录买家必须是当前账号");
    if (resource.authorId === account.id) fail(403, "不能购买自己的资源");
    const key = `${account.id}\n${resource.id}`;
    if (purchaseKeys.has(key)) fail(400, "不能重复购买同一资源");
    purchaseKeys.add(key);
    if (purchase.pricePaid !== resource.price) fail(400, "购买价格与资源价格不符");
    const created = {
      id: purchase.id,
      resourceId: resource.id,
      buyerId: account.id,
      orderNo: text(purchase.orderNo, "purchase.orderNo", 1, 80),
      pricePaid: resource.price,
      purchasedAt: now,
      deliveryToken: text(purchase.deliveryToken ?? "", "purchase.deliveryToken", 0, 80),
      testMode: true,
    };
    newPurchases.push(created);
    ledgerEvents.push({ type: "RESOURCE_BUY", amount: -resource.price, frozenDelta: 0, relatedId: resource.id, orderNo: created.orderNo });
  }
  if (newPurchases.length > 20) fail(400, "单次上传新购买过多");

  const newReviews = [];
  const reviewKeys = new Set([...oldReviews.values()].map((r) => `${r.userId}\n${r.resourceId}`));
  for (const review of proposed.reviews) {
    if (oldReviews.has(review.id)) continue;
    assertFreshId(review.id);
    const resource = allResources.get(review.resourceId);
    if (!resource) fail(400, "评价的资源不存在");
    if (review.userId !== account.id) fail(403, "新评价用户必须是当前账号");
    if (text(review.userName, "review.userName", 1, 40) !== account.displayName) fail(403, "新评价用户名与账号不符");
    if (!purchaseKeys.has(`${account.id}\n${resource.id}`)) fail(403, "未购买不能评价");
    const key = `${account.id}\n${resource.id}`;
    if (reviewKeys.has(key)) fail(400, "不能重复评价同一资源");
    reviewKeys.add(key);
    newReviews.push({
      id: review.id,
      resourceId: resource.id,
      userId: account.id,
      userName: account.displayName,
      rating: intIn(review.rating, "review.rating", 1, 5),
      content: text(review.content, "review.content", 2, 500),
      createdAt: now,
      isSeed: false,
    });
  }
  if (newReviews.length > 20) fail(400, "单次上传新评价过多");

  const mergedResources = (old.resources ?? [])
    .filter((resource) => resource && !deletedResourceIds.has(resource.id))
    .map((resource) => {
    const kept = clone(resource);
    kept.salesCount = (Number.isInteger(resource.salesCount) ? resource.salesCount : 0)
      + newPurchases.filter((p) => p.resourceId === resource.id).length;
    const reviews = newReviews.filter((r) => r.resourceId === resource.id);
    kept.ratingSum = (Number.isInteger(resource.ratingSum) ? resource.ratingSum : 0)
      + reviews.reduce((sum, r) => sum + r.rating, 0);
    kept.ratingCount = (Number.isInteger(resource.ratingCount) ? resource.ratingCount : 0) + reviews.length;
    return kept;
  });
  const mergedResourceList = [...newResources.values(), ...mergedResources];

  // 既有悬赏：投稿新增与发布者状态转换。
  const mergedBounties = [];
  let newSubmissionCount = 0;
  for (const oldBounty of old.bounties ?? []) {
    if (deletedBountyIds.has(oldBounty.id)) continue;
    const bounty = clone(oldBounty);
    const proposedBounty = proposedBounties.get(oldBounty.id);
    const oldSubmissions = mapById(asArray(oldBounty.submissions ?? [], "old.submissions"), "old.submissions");
    const submissions = (oldBounty.submissions ?? []).map((s) => clone(s));
    const byId = new Map(submissions.map((s) => [s.id, s]));

    if (proposedBounty) {
      for (const submission of asArray(proposedBounty.submissions ?? [], "submissions", 1000)) {
        if (!isRecord(submission)) fail(400, "submission 不合法");
        validId(submission.id, "submission.id");
        if (oldSubmissions.has(submission.id)) continue;
        assertFreshId(submission.id);
        if (oldBounty.status !== "OPEN") fail(400, "悬赏已结束，不能投稿");
        if (oldBounty.publisherId === account.id) fail(403, "不能给自己的悬赏投稿");
        if (submission.authorId !== account.id) fail(403, "新投稿作者必须是当前账号");
        if (text(submission.authorName, "submission.authorName", 1, 40) !== account.displayName) fail(403, "新投稿作者名与账号不符");
        if (submission.status !== "SUBMITTED") fail(400, "新投稿状态必须是 SUBMITTED");
        if ([...byId.values()].some((s) => s.authorId === account.id && s.status === "SUBMITTED")) {
          fail(400, "已有一份待处理投稿");
        }
        const created = {
          id: submission.id,
          bountyId: oldBounty.id,
          authorId: account.id,
          authorName: account.displayName,
          content: text(submission.content, "submission.content", 10, 1000),
          evidence: text(submission.evidence, "submission.evidence", 2, 300),
          createdAt: now,
          updatedAt: now,
          status: "SUBMITTED",
          isSeed: false,
        };
        submissions.push(created);
        byId.set(created.id, created);
        newSubmissionCount += 1;
      }

      const proposedStatus = proposedBounty.status;
      if (proposedStatus !== oldBounty.status) {
        if (oldBounty.publisherId !== account.id) fail(403, "只有悬赏发布者可以改变悬赏状态");
        if (oldBounty.status !== "OPEN") fail(400, "悬赏状态转换不合法");
        if (proposedStatus === "ADOPTED") {
          const adoptedId = proposedBounty.adoptedSubmissionId;
          const adopted = byId.get(adoptedId);
          if (!adopted || !oldSubmissions.has(adoptedId) || oldSubmissions.get(adoptedId).status !== "SUBMITTED") {
            fail(400, "采纳的投稿不合法");
          }
          for (const submission of submissions) {
            if (submission.id === adoptedId) {
              submission.status = "ADOPTED";
              submission.updatedAt = now;
            } else if (submission.status === "SUBMITTED") {
              submission.status = "NOT_SELECTED";
              submission.updatedAt = now;
            }
          }
          bounty.status = "ADOPTED";
          bounty.adoptedSubmissionId = adoptedId;
          bounty.withdrawnAt = null;
          ledgerEvents.push({ type: "BOUNTY_ADOPT", amount: 0, frozenDelta: -oldBounty.reward, relatedId: oldBounty.id });
        } else if (proposedStatus === "WITHDRAWN") {
          for (const submission of submissions) {
            if (submission.status === "SUBMITTED") {
              submission.status = "NOT_SELECTED";
              submission.updatedAt = now;
            }
          }
          bounty.status = "WITHDRAWN";
          bounty.adoptedSubmissionId = null;
          bounty.withdrawnAt = now;
          ledgerEvents.push({ type: "BOUNTY_REFUND", amount: oldBounty.reward, frozenDelta: -oldBounty.reward, relatedId: oldBounty.id });
        } else {
          fail(400, "悬赏状态转换不合法");
        }
      } else if (oldBounty.publisherId === account.id && oldBounty.status === "OPEN") {
        // 退回投稿：状态不变，SUBMITTED -> RETURNED。
        for (const submission of asArray(proposedBounty.submissions ?? [], "submissions", 1000)) {
          const kept = byId.get(submission.id);
          if (kept && oldSubmissions.has(submission.id)
            && oldSubmissions.get(submission.id).status === "SUBMITTED"
            && submission.status === "RETURNED") {
            kept.status = "RETURNED";
            kept.updatedAt = now;
          }
        }
      }
    }
    bounty.submissions = submissions;
    mergedBounties.push(bounty);
  }
  if (newSubmissionCount > 20) fail(400, "单次上传新投稿过多");
  const mergedBountyList = [...newBounties.values(), ...mergedBounties];

  // 社区 / 用户计数器由 joined / followed 增量计算，核心字段保留旧值。
  const mergedCommunities = (old.communities ?? []).map((community) => {
    const kept = clone(community);
    const delta = (joined.has(community.id) ? 1 : 0) - (oldJoined.has(community.id) ? 1 : 0);
    kept.memberCount = Math.max(0, (Number.isInteger(community.memberCount) ? community.memberCount : 0) + delta);
    return kept;
  });

  const mergedUsers = (old.users ?? []).map((user) => {
    const kept = clone(user);
    const followerDelta = (followed.has(user.id) ? 1 : 0) - (oldFollowed.has(user.id) ? 1 : 0);
    kept.followers = Math.max(0, (Number.isInteger(user.followers) ? user.followers : 0) + followerDelta);
    if (user.id === account.id) {
      const followingDelta = followed.size - oldFollowed.size;
      kept.following = Math.max(0, (Number.isInteger(user.following) ? user.following : 0) + followingDelta);
    }
    return kept;
  });
  if (!oldUsers.has(account.id)) {
    const proposedSelf = proposedUsers.get(account.id);
    mergedUsers.push({
      id: account.id,
      name: account.displayName,
      handle: account.handle,
      bio: "瓜条社区用户",
      badge: "社区成员",
      followers: 0,
      following: followed.size,
      palette: proposedSelf ? intIn(proposedSelf.palette ?? 2, "user.palette", 0, 7) : 2,
      isTestData: false,
    });
  }

  // 钱包 / 账本：既有账本保留，新增账本必须逐笔对应真实事件。
  const oldLedger = mapById(overlayOld.ledger, "old.ledger");
  const proposedLedger = mapById(proposed.ledger, "ledger");
  const newLedger = [];
  for (const entry of proposed.ledger) {
    if (oldLedger.has(entry.id)) continue;
    assertFreshId(entry.id);
    newLedger.push({
      id: entry.id,
      type: text(entry.type, "ledger.type", 1, 40),
      title: text(entry.title ?? "", "ledger.title", 0, 80),
      note: text(entry.note ?? "", "ledger.note", 0, 500),
      amount: intIn(entry.amount, "ledger.amount", -MAX_WALLET, MAX_WALLET),
      frozenDelta: intIn(entry.frozenDelta ?? 0, "ledger.frozenDelta", -MAX_WALLET, MAX_WALLET),
      balanceAfter: intIn(entry.balanceAfter ?? 0, "ledger.balanceAfter", 0, MAX_WALLET),
      frozenAfter: intIn(entry.frozenAfter ?? 0, "ledger.frozenAfter", 0, MAX_WALLET),
      createdAt: now,
      relatedId: entry.relatedId == null ? null : validId(entry.relatedId, "ledger.relatedId"),
      orderNo: entry.orderNo == null ? null : text(entry.orderNo, "ledger.orderNo", 1, 80),
      testMode: true,
    });
  }
  if (newLedger.length > 50) fail(400, "单次上传新账本过多");
  void proposedLedger;

  const unusedLedger = [...newLedger];
  for (const event of ledgerEvents) {
    const index = unusedLedger.findIndex((entry) => entry.type === event.type
      && entry.amount === event.amount
      && entry.frozenDelta === event.frozenDelta
      && (event.relatedId == null || entry.relatedId === event.relatedId)
      && (event.orderNo == null || entry.orderNo === event.orderNo));
    if (index < 0) fail(400, `钱包变化缺少对应账本：${event.type}`);
    unusedLedger.splice(index, 1);
  }

  let activityReward = null;
  let rechargeCount = 0;
  for (const entry of unusedLedger) {
    if (entry.type === "ACTIVITY_REWARD") {
      if (activityReward) fail(400, "每日奖励只能领取一次");
      if (entry.amount !== 20 || entry.frozenDelta !== 0) fail(400, "每日奖励账本不合法");
      activityReward = entry;
    } else if (entry.type === "RECHARGE") {
      if (!RECHARGE_AMOUNTS.has(entry.amount) || entry.frozenDelta !== 0) fail(400, "充值账本不合法");
      rechargeCount += 1;
      if (rechargeCount > 10) fail(400, "单次上传充值过多");
    } else {
      fail(403, `不允许的账本类型：${entry.type}`);
    }
  }

  const proposedWallet = proposed.wallet;
  const newBalance = intIn(proposedWallet.balance, "wallet.balance", 0, MAX_WALLET);
  const newFrozen = intIn(proposedWallet.frozen, "wallet.frozen", 0, MAX_WALLET);
  const amountSum = newLedger.reduce((sum, entry) => sum + entry.amount, 0);
  const frozenSum = newLedger.reduce((sum, entry) => sum + entry.frozenDelta, 0);
  if (newBalance !== overlayOld.wallet.balance + amountSum
    || newFrozen !== overlayOld.wallet.frozen + frozenSum) {
    fail(403, "钱包余额变化与账本不一致");
  }

  const today = shanghaiDate(now);
  let wallet;
  if (activityReward) {
    if (overlayOld.wallet.lastRewardDate === today) fail(400, "今日活跃奖励已领取");
    if (proposedWallet.lastRewardDate !== today) fail(400, "每日奖励日期与服务端日期不一致");
    const streak = overlayOld.wallet.lastRewardDate === previousDate(today)
      ? overlayOld.wallet.streak + 1
      : 1;
    if (proposedWallet.streak !== streak) fail(400, "连续活跃天数不合法");
    wallet = { balance: newBalance, frozen: newFrozen, lastRewardDate: today, streak };
  } else {
    if ((proposedWallet.lastRewardDate ?? null) !== overlayOld.wallet.lastRewardDate
      || (proposedWallet.streak ?? 0) !== overlayOld.wallet.streak) {
      fail(403, "无每日奖励账本时不能修改奖励日期/连续天数");
    }
    wallet = {
      balance: newBalance,
      frozen: newFrozen,
      lastRewardDate: overlayOld.wallet.lastRewardDate,
      streak: overlayOld.wallet.streak,
    };
  }

  // 消息：既有只能标记已读，新增限长限量。
  const oldMessages = mapById(overlayOld.messages, "old.messages");
  const proposedMessages = mapById(proposed.messages, "messages");
  const messages = overlayOld.messages.map((message) => {
    const kept = clone(message);
    const proposedMessage = proposedMessages.get(message.id);
    if (proposedMessage && proposedMessage.read === true) kept.read = true;
    return kept;
  });
  const newMessages = [];
  for (const message of proposed.messages) {
    if (oldMessages.has(message.id)) continue;
    assertFreshId(message.id);
    if (!MESSAGE_TYPES.has(message.type)) fail(400, "message.type 不合法");
    if (message.targetType != null && !TARGET_TYPES.has(message.targetType)) fail(400, "message.targetType 不合法");
    newMessages.push({
      id: message.id,
      type: message.type,
      title: text(message.title, "message.title", 1, 80),
      body: text(message.body, "message.body", 0, 500),
      createdAt: now,
      read: Boolean(message.read),
      targetType: message.targetType ?? null,
      targetId: message.targetId == null ? null : validId(message.targetId, "message.targetId"),
      isTestData: true,
    });
  }
  if (newMessages.length > 20) fail(400, "单次上传新消息过多");
  messages.unshift(...newMessages);
  messages.sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0));

  const proposedNextSeq = intIn(proposed.nextSeq ?? 0, "nextSeq", 0, MAX_NEXT_SEQ);
  const oldNextSeq = Number.isInteger(old.nextSeq) ? old.nextSeq : 0;

  const shared = {
    ...old,
    schemaVersion: SCHEMA_VERSION,
    communities: mergedCommunities,
    users: mergedUsers,
    posts: mergedPostList,
    bounties: mergedBountyList,
    resources: mergedResourceList,
    purchases: [
      ...newPurchases,
      ...(old.purchases ?? []).filter((p) => p && !deletedResourceIds.has(p.resourceId)).map((p) => clone(p)),
    ],
    reviews: [
      ...newReviews,
      ...(old.reviews ?? []).filter((r) => r && !deletedResourceIds.has(r.resourceId)).map((r) => clone(r)),
    ],
    deletedPostIds: [...tombstones],
    deletedCommentIds: [...commentTombstones],
    wallet: defaultOverlay().wallet,
    ledger: [],
    messages: [],
    followedUserIds: [],
    joinedCommunityIds: [],
    nextSeq: Math.min(MAX_NEXT_SEQ, Math.max(oldNextSeq, proposedNextSeq)),
    isTestData: true,
  };

  const overlay = {
    likedPosts: [...liked],
    favPosts: [...fav],
    likedComments: [...likedComments],
    followedUserIds: [...followed],
    joinedCommunityIds: [...joined],
    wallet,
    ledger: [...newLedger, ...overlayOld.ledger.map((entry) => clone(entry))],
    messages,
  };

  return { shared, overlay };
}
