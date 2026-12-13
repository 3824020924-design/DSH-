package com.chengji.rootsuite.ui.nav

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chengji.rootsuite.ui.screens.HomeScreen
import com.chengji.rootsuite.ui.screens.PermRootScreen
import com.chengji.rootsuite.ui.screens.RepoScreen
import com.chengji.rootsuite.ui.screens.SettingsScreen
import com.chengji.rootsuite.ui.screens.TempRootScreen
import com.chengji.rootsuite.ui.screens.TerminalScreen
import com.chengji.rootsuite.ui.theme.LocalGlass

enum class Tab(val label: String, val icon: ImageVector) {
    HOME("主页", Icons.Rounded.Home),
    TEMP("临时", Icons.Rounded.Bolt),
    PERM("永久", Icons.Rounded.Lock),
    REPO("仓库", Icons.Rounded.Widgets),
    TERMINAL("终端", Icons.Rounded.Terminal),
    SETTINGS("设置", Icons.Rounded.Settings),
}

@Composable
fun RootSuiteNav() {
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }

    val tokens = LocalGlass.current
    val duration = tokens.navDuration
    val motion = tokens.motion

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                val d = tokens.navDuration
                val forward = targetState.ordinal > initialState.ordinal
                val shift = if (forward) 1 else -1
                when {
                    tokens.navAnim == "none" || d <= 0 ->
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))

                    tokens.navAnim == "fade" ->
                        fadeIn(tween(d)) togetherWith fadeOut(tween(d))

                    tokens.navAnim == "scale" ->
                        (fadeIn(tween(d)) + scaleIn(tween(d), initialScale = 0.90f)) togetherWith
                            (fadeOut(tween(d)) + scaleOut(tween(d), targetScale = 1.06f))

                    tokens.navAnim == "depth" ->
                        (fadeIn(tween(d)) + scaleIn(tween(d), initialScale = 1.08f)) togetherWith
                            (fadeOut(tween(d)) + scaleOut(tween(d), targetScale = 0.92f))

                    else -> // slide
                        (slideInHorizontally(tween(d)) { full -> full / 9 * shift } +
                            fadeIn(tween(d))) togetherWith
                            (slideOutHorizontally(tween(d)) { full -> -full / 9 * shift } +
                                fadeOut(tween(d)))
                }
            },
            label = "tab_content",
        ) { current ->
            when (current) {
                Tab.HOME -> HomeScreen(onOpenTab = { tab = it })
                Tab.TEMP -> TempRootScreen()
                Tab.PERM -> PermRootScreen()
                Tab.REPO -> RepoScreen()
                Tab.TERMINAL -> TerminalScreen()
                Tab.SETTINGS -> SettingsScreen()
            }
        }

        LiquidNavBar(
            tabs = Tab.entries.toList(),
            selected = tab,
            onSelect = { tab = it },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun BottomBar(
    selected: Tab,
    onSelect: (Tab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalGlass.current
    val pal = tokens.palette

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(tokens.corner))
            .background(pal.glassTint.copy(alpha = 0.78f * tokens.glassStrength))
            .padding(horizontal = 6.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tab.entries.forEach { t ->
                val active = t == selected
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(tokens.corner * 0.6f))
                        .clickable { onSelect(t) }
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = t.icon,
                        contentDescription = t.label,
                        modifier = Modifier.size(21.dp),
                        tint = if (active) pal.accent else pal.textSecondary,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = t.label,
                        fontSize = 10.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (active) pal.accent else pal.textSecondary,
                    )
                }
            }
        }
    }
}