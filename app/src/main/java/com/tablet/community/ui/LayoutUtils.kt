package com.tablet.community.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration

/** 当前是否竖屏（屏幕高度 >= 宽度）。用于在竖屏下切换到单列/上下堆叠的布局。 */
@Composable
@ReadOnlyComposable
fun isPortraitScreen(): Boolean {
    val config = LocalConfiguration.current
    return config.screenHeightDp >= config.screenWidthDp
}
