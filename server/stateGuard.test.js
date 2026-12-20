import test from "node:test";
import assert from "node:assert/strict";
import { guardedTransition } from "./stateGuard.js";

const NOW = Date.UTC(2026, 11, 20, 4, 0, 0); // Asia/Shanghai 2026-12-20 12:00
const account = { id: "u_me1", username: "me1", display_name: "我" };

function baseShared() {
  return {
    schemaVersion: 4,
    communities: [{ id: "c_gossip", name: "吃瓜", slogan: "", description: "", memberCount: 10, palette: 0, iconKey: "tablet", tags: [], isTestData: true }],
    users: [
      { id: "u_me1", name: "我", handle: "@me1", bio: "瓜条社区用户", badge: "社区成员", followers: 1, following: 0, palette: 2, isTestData: false },
      { id: "u_other", name: "别人", handle: "@other", bio: "", badge: "", followers: 5, following: 1, palette: 1, isTestData: true },
    ],
    posts: [{
      id: "p_1", kind: "IMAGE_TEXT", communityId: "c_gossip", authorId: "u_other", authorName: "别人",
      title: "别人的帖子标题", content: "别人的帖子正文内容足够长", tags: [], createdAt: NOW - 1000,
      media: [], video: null, likes: 3, likedByMe: false, favorites: 2, favoritedByMe: false,
      comments: [{ id: "c_1", authorId: "u_other", authorName: "别人", content: "原评论", createdAt: NOW - 500, likes: 1, likedByMe: false, replyToAuthor: null, parentId: null, isTestData: true }],
      refId: null, isSeed: false, isTestData: true,
    }],
    bounties: [],
    resources: [],
    purchases: [],
    reviews: [],
    wallet: { balance: 0, frozen: 0, lastRewardDate: null, streak: 0 },
    ledger: [],
    messages: [],
    followedUserIds: [],
    joinedCommunityIds: [],
    nextSeq: 4000,
    isTestData: true,
  };
}

function baseOverlay() {
  return {
    likedPosts: [], favPosts: [], likedComments: [], followedUserIds: [], joinedCommunityIds: ["c_gossip"],
    wallet: { balance: 100, frozen: 0, lastRewardDate: "2026-12-19", streak: 2 },
    ledger: [], messages: [],
  };
}

function proposedFrom(shared, overlay) {
  const state = structuredClone(shared);
  state.wallet = structuredClone(overlay.wallet);
  state.ledger = structuredClone(overlay.ledger);
  state.messages = structuredClone(overlay.messages);
  state.followedUserIds = [...overlay.followedUserIds];
  state.joinedCommunityIds = [...overlay.joinedCommunityIds];
  return state;
}

function run(proposed, shared = baseShared(), overlay = baseOverlay()) {
  return guardedTransition({ oldShared: shared, oldOverlay: overlay, proposedState: proposed, account, now: NOW });
}

test("篡改他人帖子核心字段会被忽略", () => {
  const shared = baseShared();
  const proposed = proposedFrom(shared, baseOverlay());
  proposed.posts[0].title = "被篡改的标题";
  proposed.posts[0].content = "被篡改的正文内容啊啊啊";
  proposed.posts[0].likes = 9999;
  proposed.posts[0].comments[0].content = "被篡改的评论";
  const { shared: out } = run(proposed, shared);
  assert.equal(out.posts[0].title, "别人的帖子标题");
  assert.equal(out.posts[0].likes, 3);
  assert.equal(out.posts[0].comments[0].content, "原评论");
});

test("删除全站帖子不能生效", () => {
  const shared = baseShared();
  const proposed = proposedFrom(shared, baseOverlay());
  proposed.posts = [];
  proposed.users = [];
  proposed.communities = [];
  const { shared: out } = run(proposed, shared);
  assert.equal(out.posts.length, 1);
  assert.equal(out.users.length, 2);
  assert.equal(out.communities.length, 1);
});

test("伪造作者新帖被拒绝", () => {
  const shared = baseShared();
  const proposed = proposedFrom(shared, baseOverlay());
  proposed.posts.unshift({
    id: "p_new", kind: "IMAGE_TEXT", communityId: "c_gossip", authorId: "u_other", authorName: "别人",
    title: "伪造的新帖子", content: "伪造的新帖子正文足够长", tags: [], createdAt: NOW,
    media: [], video: null, likes: 0, likedByMe: false, favorites: 0, favoritedByMe: false,
    comments: [], refId: null, isSeed: false, isTestData: true,
  });
  assert.throws(() => run(proposed, shared), (e) => e.status === 403);
});

test("本人发帖和评论合法，createdAt 由服务端覆盖", () => {
  const shared = baseShared();
  const proposed = proposedFrom(shared, baseOverlay());
  proposed.posts.unshift({
    id: "p_new", kind: "IMAGE_TEXT", communityId: "c_gossip", authorId: "u_me1", authorName: "我",
    title: "我的新帖子", content: "我的新帖子正文足够长", tags: ["测试"], createdAt: 1,
    media: [{ palette: 1, label: "封面", testPlaceholder: true }], video: null,
    likes: 0, likedByMe: false, favorites: 0, favoritedByMe: false,
    comments: [], refId: null, isSeed: false, isTestData: true,
  });
  proposed.posts[1].comments.push({
    id: "c_new", authorId: "u_me1", authorName: "我", content: "我的评论", createdAt: 1,
    likes: 0, likedByMe: false, replyToAuthor: null, parentId: null, isTestData: true,
  });
  const { shared: out } = run(proposed, shared);
  assert.equal(out.posts[0].id, "p_new");
  assert.equal(out.posts[0].createdAt, NOW);
  assert.equal(out.posts[1].comments.at(-1).content, "我的评论");
  assert.equal(out.posts[1].comments.at(-1).createdAt, NOW);
});

test("改钱包余额但没有对应 ledger 被拒绝", () => {
  const shared = baseShared();
  const proposed = proposedFrom(shared, baseOverlay());
  proposed.wallet.balance = 100000;
  assert.throws(() => run(proposed, shared), (e) => e.status === 403);
});

test("点赞计数按 overlay 增量调整，篡改计数无效", () => {
  const shared = baseShared();
  const proposed = proposedFrom(shared, baseOverlay());
  proposed.posts[0].likedByMe = true;
  proposed.posts[0].favoritedByMe = true;
  proposed.posts[0].likes = 9999;
  proposed.posts[0].favorites = 9999;
  proposed.posts[0].comments[0].likedByMe = true;
  proposed.posts[0].comments[0].likes = 9999;
  const { shared: out, overlay } = run(proposed, shared);
  assert.equal(out.posts[0].likes, 4);
  assert.equal(out.posts[0].favorites, 3);
  assert.equal(out.posts[0].comments[0].likes, 2);
  assert.deepEqual(overlay.likedPosts, ["p_1"]);
});

test("重置为种子状态不能覆盖既有共享数据", () => {
  const shared = baseShared();
  const proposed = proposedFrom(shared, baseOverlay());
  // 模拟客户端“恢复内测初始数据”：只剩种子帖、钱包回到种子值。
  proposed.posts = [{
    id: "p_seed", kind: "IMAGE_TEXT", communityId: "c_gossip", authorId: "u_other", authorName: "别人",
    title: "种子帖子标题", content: "种子帖子正文内容足够长", tags: [], createdAt: NOW,
    media: [], video: null, likes: 0, likedByMe: false, favorites: 0, favoritedByMe: false,
    comments: [], refId: null, isSeed: true, isTestData: true,
  }];
  proposed.wallet = { balance: 311, frozen: 30, lastRewardDate: "2026-12-19", streak: 3 };
  assert.throws(() => run(proposed, shared), (e) => e.status === 403);
});

test("每日奖励与充值账本合法时钱包可增加", () => {
  const shared = baseShared();
  const proposed = proposedFrom(shared, baseOverlay());
  proposed.wallet = { balance: 180, frozen: 0, lastRewardDate: "2026-12-20", streak: 3 };
  proposed.ledger = [
    { id: "l_2", type: "RECHARGE", title: "测试充值", note: "", amount: 60, frozenDelta: 0, balanceAfter: 180, frozenAfter: 0, createdAt: NOW, relatedId: null, orderNo: "TEST-RCH-1", testMode: true },
    { id: "l_1", type: "ACTIVITY_REWARD", title: "每日活跃奖励", note: "", amount: 20, frozenDelta: 0, balanceAfter: 120, frozenAfter: 0, createdAt: NOW, relatedId: null, orderNo: null, testMode: true },
  ];
  const { overlay } = run(proposed, shared);
  assert.equal(overlay.wallet.balance, 180);
  assert.equal(overlay.wallet.streak, 3);
});

test("初始播种限制钱包上限且帖子必须为种子", () => {
  const shared = baseShared();
  const proposed = proposedFrom(shared, baseOverlay());
  proposed.posts[0].isSeed = true;
  proposed.wallet.balance = 311;
  proposed.wallet.frozen = 30;
  const { shared: out, overlay } = guardedTransition({
    oldShared: null, oldOverlay: null, proposedState: proposed, account, now: NOW,
  });
  assert.equal(out.posts.length, 1);
  assert.equal(overlay.wallet.balance, 311);

  const bad = structuredClone(proposed);
  bad.wallet.balance = 100000;
  assert.throws(() => guardedTransition({
    oldShared: null, oldOverlay: null, proposedState: bad, account, now: NOW,
  }), (e) => e.status === 400);
});

test("本人发布悬赏冻结、他人投稿、本人采纳的合法流程", () => {
  const shared = baseShared();
  const overlay = baseOverlay();
  const proposed = proposedFrom(shared, overlay);
  proposed.posts.unshift({
    id: "p_bounty", kind: "BOUNTY", communityId: "c_gossip", authorId: "u_me1", authorName: "我",
    title: "悬赏标题测试", content: "悬赏正文内容足够长啊", tags: [], createdAt: NOW,
    media: [], video: null, likes: 0, likedByMe: false, favorites: 0, favoritedByMe: false,
    comments: [], refId: "b_1", isSeed: false, isTestData: true,
  });
  proposed.bounties.unshift({
    id: "b_1", postId: "p_bounty", publisherId: "u_me1", publisherName: "我", communityId: "c_gossip",
    title: "悬赏标题测试", description: "悬赏正文内容足够长啊", reward: 30, status: "OPEN",
    createdAt: NOW, adoptedSubmissionId: null, withdrawnAt: null, submissions: [], isSeed: false,
  });
  proposed.wallet = { ...overlay.wallet, balance: 70, frozen: 30 };
  proposed.ledger = [{ id: "l_freeze", type: "BOUNTY_FREEZE", title: "冻结", note: "", amount: -30, frozenDelta: 30, balanceAfter: 70, frozenAfter: 30, createdAt: NOW, relatedId: "b_1", orderNo: null, testMode: true }];
  const step1 = run(proposed, shared, overlay);
  assert.equal(step1.overlay.wallet.frozen, 30);

  // 他人投稿（以别人账号上传）
  const otherAccount = { id: "u_other", username: "other", display_name: "别人" };
  const otherOverlay = { ...baseOverlay(), wallet: { balance: 0, frozen: 0, lastRewardDate: null, streak: 0 }, joinedCommunityIds: [] };
  const proposed2 = proposedFrom(step1.shared, otherOverlay);
  proposed2.bounties[0].submissions.push({
    id: "s_1", bountyId: "b_1", authorId: "u_other", authorName: "别人",
    content: "投稿内容至少十个字啊啊", evidence: "来源说明", createdAt: NOW, updatedAt: NOW,
    status: "SUBMITTED", isSeed: false,
  });
  const step2 = guardedTransition({ oldShared: step1.shared, oldOverlay: otherOverlay, proposedState: proposed2, account: otherAccount, now: NOW });
  assert.equal(step2.shared.bounties[0].submissions.length, 1);

  // 本人采纳
  const proposed3 = proposedFrom(step2.shared, step1.overlay);
  proposed3.bounties[0].status = "ADOPTED";
  proposed3.bounties[0].adoptedSubmissionId = "s_1";
  proposed3.bounties[0].submissions[0].status = "ADOPTED";
  proposed3.wallet = { ...step1.overlay.wallet, balance: 70, frozen: 0 };
  proposed3.ledger = [
    { id: "l_adopt", type: "BOUNTY_ADOPT", title: "采纳", note: "", amount: 0, frozenDelta: -30, balanceAfter: 70, frozenAfter: 0, createdAt: NOW, relatedId: "b_1", orderNo: null, testMode: true },
    ...step1.overlay.ledger,
  ];
  const step3 = run(proposed3, step2.shared, step1.overlay);
  assert.equal(step3.shared.bounties[0].status, "ADOPTED");
  assert.equal(step3.shared.bounties[0].submissions[0].status, "ADOPTED");
  assert.equal(step3.overlay.wallet.frozen, 0);
});

test("购买他人资源并评价时销量与评分由服务端计算", () => {
  const shared = baseShared();
  shared.resources = [{
    id: "r_1", postId: "p_1", authorId: "u_other", authorName: "别人", communityId: "c_gossip",
    title: "资源标题", category: "效率模板", price: 40, summary: "摘要", description: "描述",
    previewHighlights: ["要点"], deliveryNote: "", deliveryContent: "交付内容", version: "v1.0",
    fileSize: "测试占位", palette: 0, coverLabel: "效率模板", salesCount: 2, ratingSum: 9, ratingCount: 2,
    createdAt: NOW - 1000, isSeed: true,
  }];
  const overlay = baseOverlay();
  const proposed = proposedFrom(shared, overlay);
  proposed.purchases.unshift({
    id: "pur_1", resourceId: "r_1", buyerId: "u_me1", orderNo: "TEST-ORD-1", pricePaid: 40,
    purchasedAt: NOW, deliveryToken: "TEST-DL-1", testMode: true,
  });
  proposed.reviews.unshift({
    id: "rev_1", resourceId: "r_1", userId: "u_me1", userName: "我", rating: 5,
    content: "评价内容很好", createdAt: NOW, isSeed: false,
  });
  proposed.resources[0].salesCount = 9999;
  proposed.resources[0].ratingSum = 9999;
  proposed.wallet = { ...overlay.wallet, balance: 60 };
  proposed.ledger = [{ id: "l_buy", type: "RESOURCE_BUY", title: "购买", note: "", amount: -40, frozenDelta: 0, balanceAfter: 60, frozenAfter: 0, createdAt: NOW, relatedId: "r_1", orderNo: "TEST-ORD-1", testMode: true }];
  const { shared: out, overlay: outOverlay } = run(proposed, shared, overlay);
  assert.equal(out.resources[0].salesCount, 3);
  assert.equal(out.resources[0].ratingSum, 14);
  assert.equal(out.resources[0].ratingCount, 3);
  assert.equal(outOverlay.wallet.balance, 60);
});

test("发帖+自赞+收藏+自评论合并成一次同步合法，虚报计数被忽略", () => {
  const shared = baseShared();
  const proposed = proposedFrom(shared, baseOverlay());
  // 模拟 700ms 合并窗口：发帖后立刻自赞、收藏、评论并给自己评论点赞，
  // 且客户端计数被虚报，服务端必须按 0/1 重新计算。
  proposed.posts.unshift({
    id: "p_new", kind: "IMAGE_TEXT", communityId: "c_gossip", authorId: "u_me1", authorName: "我",
    title: "我的新帖子", content: "我的新帖子正文足够长", tags: [], createdAt: 1,
    media: [], video: null, likes: 9999, likedByMe: true, favorites: 8888, favoritedByMe: true,
    comments: [
      { id: "c_self", authorId: "u_me1", authorName: "我", content: "自己沙发", createdAt: 1,
        likes: 7777, likedByMe: true, replyToAuthor: null, parentId: null, isTestData: true },
      { id: "c_self2", authorId: "u_me1", authorName: "我", content: "再补一句", createdAt: 1,
        likes: 6666, likedByMe: false, replyToAuthor: null, parentId: null, isTestData: true },
    ],
    refId: null, isSeed: false, isTestData: true,
  });
  // 既有帖子上的新评论当次被本人点赞，同样合并放行。
  proposed.posts[1].comments.push({
    id: "c_new_on_old", authorId: "u_me1", authorName: "我", content: "评论别人的帖子", createdAt: 1,
    likes: 5555, likedByMe: true, replyToAuthor: null, parentId: null, isTestData: true,
  });
  const { shared: out, overlay } = run(proposed, shared);
  const post = out.posts.find((p) => p.id === "p_new");
  assert.equal(post.likes, 1);
  assert.equal(post.favorites, 1);
  assert.equal(post.likedByMe, false);
  assert.equal(post.favoritedByMe, false);
  assert.equal(post.comments.length, 2);
  assert.equal(post.comments[0].likes, 1);
  assert.equal(post.comments[0].likedByMe, false);
  assert.equal(post.comments[0].createdAt, NOW);
  assert.equal(post.comments[1].likes, 0);
  const oldPost = out.posts.find((p) => p.id === "p_1");
  const newComment = oldPost.comments.find((c) => c.id === "c_new_on_old");
  assert.equal(newComment.likes, 1);
  assert.equal(newComment.likedByMe, false);
  assert.equal(newComment.createdAt, NOW);
  assert.ok(overlay.likedPosts.includes("p_new"));
  assert.ok(overlay.favPosts.includes("p_new"));
  assert.ok(overlay.likedComments.includes("c_self"));
  assert.ok(overlay.likedComments.includes("c_new_on_old"));
  assert.ok(!overlay.likedComments.includes("c_self2"));
});

test("新帖自带伪造他人评论被拒绝", () => {
  const shared = baseShared();
  const makeProposed = (comment) => {
    const proposed = proposedFrom(shared, baseOverlay());
    proposed.posts.unshift({
      id: "p_new", kind: "IMAGE_TEXT", communityId: "c_gossip", authorId: "u_me1", authorName: "我",
      title: "我的新帖子", content: "我的新帖子正文足够长", tags: [], createdAt: NOW,
      media: [], video: null, likes: 0, likedByMe: false, favorites: 0, favoritedByMe: false,
      comments: [comment], refId: null, isSeed: false, isTestData: true,
    });
    return proposed;
  };
  // 作者 id 伪造为别人
  assert.throws(() => run(makeProposed({
    id: "c_forged", authorId: "u_other", authorName: "别人", content: "伪造的评论", createdAt: NOW,
    likes: 0, likedByMe: false, replyToAuthor: null, parentId: null, isTestData: true,
  }), shared), (e) => e.status === 403);
  // 作者 id 是自己但昵称冒充别人
  assert.throws(() => run(makeProposed({
    id: "c_forged2", authorId: "u_me1", authorName: "别人", content: "冒名的评论", createdAt: NOW,
    likes: 0, likedByMe: false, replyToAuthor: null, parentId: null, isTestData: true,
  }), shared), (e) => e.status === 403);
});

test("新帖自带评论超过 20 条被拒绝", () => {
  const shared = baseShared();
  const proposed = proposedFrom(shared, baseOverlay());
  proposed.posts.unshift({
    id: "p_new", kind: "IMAGE_TEXT", communityId: "c_gossip", authorId: "u_me1", authorName: "我",
    title: "我的新帖子", content: "我的新帖子正文足够长", tags: [], createdAt: NOW,
    media: [], video: null, likes: 0, likedByMe: false, favorites: 0, favoritedByMe: false,
    comments: Array.from({ length: 21 }, (_, i) => ({
      id: `c_spam_${i}`, authorId: "u_me1", authorName: "我", content: `刷屏评论${i}`, createdAt: NOW,
      likes: 0, likedByMe: false, replyToAuthor: null, parentId: null, isTestData: true,
    })),
    refId: null, isSeed: false, isTestData: true,
  });
  assert.throws(() => run(proposed, shared), (e) => e.status === 400);
});
