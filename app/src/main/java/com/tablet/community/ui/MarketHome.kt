package com.tablet.community.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.LocalMall
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Store
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tablet.community.CommunityViewModel

private val MarketRed = Color(0xFFFF2442)

private data class MarketGoods(
    val emoji: String,
    val title: String,
    val quote: String,
    val promo: String,
    val extra: String,
    val price: String,
    val sold: String,
    val c1: Color,
    val c2: Color,
    val coverHeight: Int,
    val live: Boolean = false
)

private val marketCategories = listOf(
    "推荐", "穿搭", "运动", "食饮", "生鲜", "潮玩", "家居", "文玩", "数码", "美护", "亲子", "宠物"
)

private val marketServices: List<Pair<String, ImageVector>> = listOf(
    "直播广场" to Icons.Rounded.LiveTv,
    "买手橱窗" to Icons.Rounded.Storefront,
    "美妙商店" to Icons.Rounded.Store,
    "好货市场" to Icons.Rounded.LocalMall,
    "办公零食" to Icons.Rounded.Fastfood,
    "我的订单" to Icons.Rounded.ReceiptLong,
    "购物车" to Icons.Rounded.ShoppingCart,
    "优惠券" to Icons.Rounded.ConfirmationNumber,
    "客服消息" to Icons.Rounded.ChatBubble,
    "商品足迹" to Icons.Rounded.History
)

private val marketGoods = listOf(
    MarketGoods(
        emoji = "🌶️",
        title = "麻辣王子 · 湖南地道辣条面筋",
        quote = "“太牛逼了，肯定是正品，买来尝尝鲜，过瘾！”",
        promo = "限时立减2元",
        extra = "5000+人加购 退货包运费",
        price = "5.8",
        sold = "已售9.8万+袋",
        c1 = Color(0xFFFFE3E0), c2 = Color(0xFFF7B9B2), coverHeight = 190
    ),
    MarketGoods(
        emoji = "🧤",
        title = "韩女两用拼色触屏保暖手套",
        quote = "“被一个博主种草的！特别韩，两种戴法。”",
        promo = "限时立减20.12",
        extra = "24小时销量飙升 退货包运费",
        price = "6.68",
        sold = "已售5556",
        c1 = Color(0xFFEDE7E0), c2 = Color(0xFFC9BFB4), coverHeight = 165
    ),
    MarketGoods(
        emoji = "✈️",
        title = "去哪儿旅行 · 机票次卡",
        quote = "“说走就走的旅行，机票次卡太划算了。”",
        promo = "直播专享价",
        extra = "未用可退 随时预约",
        price = "299",
        sold = "已售2.3万+",
        c1 = Color(0xFFFFE08A), c2 = Color(0xFFF7B733), coverHeight = 175, live = true
    ),
    MarketGoods(
        emoji = "🥛",
        title = "青海纯牛奶整箱装 250ml×24盒",
        quote = "“奶香很浓，孩子每天早餐都要喝一盒。”",
        promo = "百亿补贴",
        extra = "破损包赔 次日达",
        price = "39.9",
        sold = "已售10万+箱",
        c1 = Color(0xFFE4F1FB), c2 = Color(0xFFB4D8F2), coverHeight = 155
    ),
    MarketGoods(
        emoji = "🎧",
        title = "主动降噪蓝牙耳机 长续航版",
        quote = "“通勤戴着很安静，续航是真的顶。”",
        promo = "限时立减30元",
        extra = "1.2万人加购 7天无理由",
        price = "89",
        sold = "已售1.6万+",
        c1 = Color(0xFFE6EAF8), c2 = Color(0xFFBAC5EC), coverHeight = 150
    ),
    MarketGoods(
        emoji = "🕯️",
        title = "木质调香薰蜡烛 · 雪松与白茶",
        quote = "“点上之后整个房间都很松弛。”",
        promo = "第二件半价",
        extra = "礼物包装 顺丰发货",
        price = "29.9",
        sold = "已售6820",
        c1 = Color(0xFFF6E9D8), c2 = Color(0xFFE4C9A8), coverHeight = 170
    ),
    MarketGoods(
        emoji = "👟",
        title = "复古德训鞋 软底透气小白鞋",
        quote = "“显腿细又百搭，走一天也不累脚。”",
        promo = "限时立减15元",
        extra = "运费险 春节不打烊",
        price = "69",
        sold = "已售3.4万+双",
        c1 = Color(0xFFEFF3E4), c2 = Color(0xFFCEDDB0), coverHeight = 160
    ),
    MarketGoods(
        emoji = "🍊",
        title = "现摘赣南脐橙 5斤装 果园直发",
        quote = "“汁水足，酸甜刚刚好，到手没有一个坏的。”",
        promo = "产地直发",
        extra = "坏果包赔 现摘现发",
        price = "19.9",
        sold = "已售7.2万+",
        c1 = Color(0xFFFFEDD1), c2 = Color(0xFFFFC26E), coverHeight = 152
    ),
    MarketGoods(
        emoji = "🧸",
        title = "治愈系毛绒抱枕 办公室午睡枕",
        quote = "“软乎乎的一只，放工位上超可爱。”",
        promo = "买一送一",
        extra = "机洗不掉毛",
        price = "24.8",
        sold = "已售9210",
        c1 = Color(0xFFFDECEF), c2 = Color(0xFFF6C2CC), coverHeight = 168
    ),
    MarketGoods(
        emoji = "☕",
        title = "挂耳咖啡深烘拼配 10包礼盒",
        quote = "“油脂很丰富，办公室续命必备。”",
        promo = "新客立减8元",
        extra = "当日烘焙 氮气锁鲜",
        price = "32",
        sold = "已售1.1万+",
        c1 = Color(0xFFF1E8DF), c2 = Color(0xFFD2B9A0), coverHeight = 150
    )
)

/** 商店（仿小红书市集）：搜索栏 + 分类 + 服务入口 + 双列瀑布流商品卡片。 */
@Composable
fun MarketHomeScreen(vm: CommunityViewModel) {
    var category by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // 顶部搜索栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .height(40.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xFFF5F5F5))
                .padding(start = 16.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "搜索商店好物",
                color = Color(0xFF9A9A9A),
                fontSize = 14.sp,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Rounded.CameraAlt,
                contentDescription = "拍照搜索",
                tint = Color(0xFF666666),
                modifier = Modifier.size(20.dp)
            )
            Box(
                modifier = Modifier
                    .padding(horizontal = 10.dp)
                    .width(0.6.dp)
                    .height(16.dp)
                    .background(Color(0xFFD9D9D9))
            )
            Text(
                text = "搜索",
                color = MarketRed,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }

        // 分类标签
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            marketCategories.forEachIndexed { index, label ->
                val selected = category == index
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { category = index }
                ) {
                    Text(
                        text = label,
                        color = if (selected) Ink else Color(0xFF555555),
                        fontSize = if (selected) 16.sp else 15.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                    )
                    Spacer(Modifier.height(5.dp))
                    Box(
                        modifier = Modifier
                            .width(if (selected) 16.dp else 0.dp)
                            .height(2.dp)
                            .background(if (selected) MarketRed else Color.Transparent, RoundedCornerShape(1.dp))
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // 两行 × 五列服务入口
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            marketServices.chunked(5).forEachIndexed { rowIndex, rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    rowItems.forEachIndexed { colIndex, (name, icon) ->
                        val tint = when {
                            rowIndex == 0 && colIndex == 0 -> MarketRed
                            else -> listOf(
                                Color(0xFF3B82F6), Color(0xFFF59E0B), Color(0xFF10B981), Color(0xFF8B5CF6),
                                Color(0xFFEC4899), Color(0xFFF97316), Color(0xFFEF4444), Color(0xFF06B6D4), Color(0xFF6366F1)
                            )[((rowIndex * 5 + colIndex) * 3) % 9]
                        }
                        val bg = when {
                            rowIndex == 0 && colIndex == 0 -> Color(0xFFFFEFEF)
                            else -> tint.copy(alpha = 0.12f)
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { }
                        ) {
                            if (rowIndex == 0 && colIndex == 0) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .border(1.5.dp, MarketRed, CircleShape)
                                        .background(bg, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "直播",
                                        color = MarketRed,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(bg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = name,
                                        tint = tint,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = name,
                                color = Color(0xFF333333),
                                fontSize = 11.5.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .background(Color(0xFFF3F3F3))
        )

        // 双列瀑布流商品
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(2),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color(0xFFF7F7F7)),
            contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalItemSpacing = 8.dp
        ) {
            items(marketGoods, key = { it.title }) { goods ->
                MarketGoodsCard(goods)
            }
        }
    }
}

@Composable
private fun MarketGoodsCard(goods: MarketGoods) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White)
            .clickable { }
    ) {
        // 商品封面（渐变底 + 大号商品图案）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(goods.coverHeight.dp)
                .background(Brush.verticalGradient(listOf(goods.c1, goods.c2))),
            contentAlignment = Alignment.Center
        ) {
            Text(text = goods.emoji, fontSize = 64.sp)
            if (goods.live) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xCC1A1A1A))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF34D399))
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(text = "直播中", color = Color.White, fontSize = 10.sp)
                }
            }
        }
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(15.dp)
                        .clip(CircleShape)
                        .background(goods.c2)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = goods.quote,
                    color = Color(0xFF666666),
                    fontSize = 10.5.sp,
                    fontStyle = FontStyle.Italic,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(5.dp))
            Text(
                text = goods.title,
                color = Ink,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(5.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = goods.promo,
                    color = MarketRed,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = goods.extra,
                    color = Color(0xFF9A9A9A),
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "券后",
                    color = Ink,
                    fontSize = 10.5.sp,
                    modifier = Modifier.padding(bottom = 1.5.dp)
                )
                Text(
                    text = "¥",
                    color = MarketRed,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 1.5.dp)
                )
                Text(
                    text = goods.price,
                    color = MarketRed,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = goods.sold,
                    color = Color(0xFF9A9A9A),
                    fontSize = 10.sp,
                    maxLines = 1,
                    modifier = Modifier.padding(bottom = 1.5.dp)
                )
            }
        }
    }
}