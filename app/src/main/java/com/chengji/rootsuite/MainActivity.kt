package com.chengji.rootsuite

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.chengji.rootsuite.core.prefs.Personalization
import com.chengji.rootsuite.ui.nav.RootSuiteNav
import com.chengji.rootsuite.ui.screens.SplashScreen
import com.chengji.rootsuite.ui.subscreens.DisclaimerDialog
import com.chengji.rootsuite.ui.subscreens.UpdateNoticeDialog
import com.chengji.rootsuite.ui.theme.RootSuiteTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val prefs = RootSuiteApp.instance.prefs
            val personalization by prefs.personalization.collectAsState(initial = Personalization())

            RootSuiteTheme(personalization = personalization) {
                StartupGate()
            }
        }
    }
}

/**
 * 启动闸门。顺序：
 *   1. 免责协议未同意 → 先弹协议，必须点同意（不可返回 / 点外部关闭）
 *   2. 公告每次启动都弹，点我知道了关掉
 *   3. 两者都过 → 进主界面
 */
@Composable
private fun StartupGate() {
    val prefs = RootSuiteApp.instance.prefs
    val scope = rememberCoroutineScope()
    val accepted by prefs.disclaimerAccepted.collectAsState(initial = null)
    var showNotice by remember { mutableStateOf(true) }
    // 开屏动画只走一次；配置变更（旋转、深色切换）不重放
    var splashDone by rememberSaveable { mutableStateOf(false) }

    if (!splashDone) {
        SplashScreen(onDone = { splashDone = true })
        return
    }

    when (accepted) {
        null -> Unit
        false -> DisclaimerDialog(onAccept = {
            scope.launch { prefs.setDisclaimerAccepted(true) }
        })
        else -> {
            RootSuiteNav()
            if (showNotice) UpdateNoticeDialog(onDismiss = { showNotice = false })
        }
    }
}
