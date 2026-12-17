package com.tablet.community

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.tablet.community.ui.CommunityApp
import com.tablet.community.ui.TabletCommunityTheme

/**
 * 单 Activity 入口：横屏三栏社区客户端（内测版）。
 * 所有业务状态由 [CommunityViewModel] 持有并写入本机持久化存储。
 */
class MainActivity : ComponentActivity() {

    private val viewModel: CommunityViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            TabletCommunityTheme {
                CommunityApp(vm = viewModel)
            }
        }
    }
}
