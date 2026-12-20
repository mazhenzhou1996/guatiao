package com.tablet.community.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tablet.community.CommunityViewModel

private val LoginRed = Color(0xFFE23A2E)

/** 联网版登录 / 邀请码注册页。 */
@Composable
fun LoginScreen(vm: CommunityViewModel) {
    var isRegister by remember { mutableStateOf(false) }
    var inviteCode by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFAF8F5))
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 34.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "瓜条", color = LoginRed, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "真人在线社区 · 邀请码注册",
                color = Color(0xFF8A8580),
                fontSize = 14.sp
            )
            Spacer(Modifier.height(28.dp))

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFFF1EDE8))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                listOf("登录" to false, "注册" to true).forEach { (label, registerTab) ->
                    val selected = isRegister == registerTab
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) Color.White else Color.Transparent)
                            .clickable(enabled = !vm.authBusy) {
                                isRegister = registerTab
                                vm.clearAuthError()
                            }
                            .padding(horizontal = 30.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (selected) Color(0xFF1D1B18) else Color(0xFF8A8580),
                            fontSize = 15.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))

            if (isRegister) {
                AuthField(value = inviteCode, label = "邀请码", onValue = { inviteCode = it })
                Spacer(Modifier.height(14.dp))
                AuthField(value = username, label = "账号（2-20 位，字母/数字/中文/下划线）", onValue = { username = it })
                Spacer(Modifier.height(14.dp))
                AuthField(value = displayName, label = "昵称（可选）", onValue = { displayName = it })
                Spacer(Modifier.height(14.dp))
                AuthField(value = password, label = "密码（至少 8 位）", password = true, onValue = { password = it })
            } else {
                AuthField(value = username, label = "账号", onValue = { username = it })
                Spacer(Modifier.height(14.dp))
                AuthField(value = password, label = "密码", password = true, onValue = { password = it })
            }

            vm.authError?.let { error ->
                Spacer(Modifier.height(14.dp))
                Text(text = error, color = LoginRed, fontSize = 13.5.sp)
            }

            Spacer(Modifier.height(26.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (vm.authBusy) Color(0xFFF2A49E) else LoginRed)
                    .clickable(enabled = !vm.authBusy) {
                        if (isRegister) {
                            vm.register(inviteCode, username, password, displayName)
                        } else {
                            vm.login(username, password)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when {
                        vm.authBusy -> "请稍候…"
                        isRegister -> "邀请码注册"
                        else -> "登录"
                    },
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = "邀请码由站长发放，请勿在公网随意传播",
                color = Color(0xFFA8A29C),
                fontSize = 12.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "注册或登录即代表同意《用户协议》与《隐私政策》",
                color = Color(0xFFA8A29C),
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun AuthField(
    value: String,
    label: String,
    password: Boolean = false,
    onValue: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.length <= 60) onValue(it) },
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(text = label, color = Color(0xFFA8A29C), fontSize = 15.sp) },
        singleLine = true,
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (password) KeyboardType.Password else KeyboardType.Text
        ),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = LoginRed,
            unfocusedBorderColor = Color(0xFFE3DED7),
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            cursorColor = LoginRed
        )
    )
}