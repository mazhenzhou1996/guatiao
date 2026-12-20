package com.tablet.community.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tablet.community.BuildConfig
import com.tablet.community.CommunityViewModel

private val SettingsRed = Color(0xFFFF2442)
private val SettingsBg = Color(0xFFF7F5F2)

@Composable
fun SettingsScreen(vm: CommunityViewModel) {
    val context = LocalContext.current
    val latest = vm.latestAppVersion
    val latestVersionName = latest?.versionName?.takeIf { it.isNotBlank() }

    Column(modifier = Modifier.fillMaxSize().background(SettingsBg)) {
        // 顶栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(CardWhite)
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { vm.navigateTo(com.tablet.community.core.AppDestination.PROFILE) }
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBack,
                    contentDescription = "返回",
                    tint = Ink,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = "设置",
                color = Ink,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color(0xFFEDEAE4))
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) {
                Text(
                    text = "关于与更新",
                    color = InkSoft,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
                )

                // 更新版本入口：有新版本时在「更新版本」文字后面显示红点
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(CardWhite)
                        .border(1.dp, Color(0xFFEDEAE4), RoundedCornerShape(16.dp))
                        .clickable { vm.openUpdateDialog() }
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFFFEEF1)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = SettingsRed,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "更新版本",
                                color = Ink,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (vm.updateAvailable) {
                                Spacer(Modifier.width(7.dp))
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(SettingsRed)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = when {
                                vm.checkingUpdate -> "正在检查更新…"
                                vm.updateAvailable && latestVersionName != null -> "发现新版本 v$latestVersionName"
                                else -> "当前版本 v${BuildConfig.VERSION_NAME}，点击检查更新"
                            },
                            color = if (vm.updateAvailable && latestVersionName != null) SettingsRed else InkSoft,
                            fontSize = 12.5.sp
                        )
                    }
                    if (vm.updateAvailable && latestVersionName != null) {
                        Text(
                            text = "去更新",
                            color = SettingsRed,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.width(2.dp))
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = InkFaint,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(Modifier.height(14.dp))

                // 当前版本信息
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(CardWhite)
                        .border(1.dp, Color(0xFFEDEAE4), RoundedCornerShape(16.dp))
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "当前版本",
                        color = Ink,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}（${BuildConfig.VERSION_CODE}）",
                        color = InkSoft,
                        fontSize = 13.5.sp
                    )
                }
            }
        }
    }

    if (vm.updateDialogVisible && latest != null) {
        AlertDialog(
            onDismissRequest = { vm.dismissUpdateDialog() },
            containerColor = CardWhite,
            shape = RoundedCornerShape(18.dp),
            title = {
                Text(
                    text = "发现新版本 v${latest.versionName}",
                    color = Ink,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        text = "当前版本：v${BuildConfig.VERSION_NAME}",
                        color = InkSoft,
                        fontSize = 13.sp
                    )
                    if (latest.notes.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = latest.notes,
                            color = Ink,
                            fontSize = 14.sp,
                            lineHeight = 21.sp
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "点击「立即更新」将打开浏览器下载新版安装包。",
                        color = InkFaint,
                        fontSize = 12.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val url = latest.apkUrl
                    vm.dismissUpdateDialog()
                    if (url.isNotBlank()) {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }.onFailure {
                            Toast.makeText(context, "无法打开下载链接", Toast.LENGTH_SHORT).show()
                        }
                    }
                }) {
                    Text("立即更新", color = SettingsRed, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.dismissUpdateDialog() }) {
                    Text("稍后再说", color = InkSoft, fontSize = 14.sp)
                }
            }
        )
    }
}