package com.chengji.rootsuite.ui.subscreens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.chengji.rootsuite.ui.theme.LocalGlass

/**
 * 启动更新公告。每次进入应用都弹，格式参考 LV 内核公告：
 * 图标 + 品牌行 + 标题 + ONLINE 角标 / 正文 / 底部签 + 「我知道了」。
 */
@Composable
fun UpdateNoticeDialog(onDismiss: () -> Unit) {
    val pal = LocalGlass.current.palette
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = pal.surfaceHi.copy(alpha = 0.98f),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(vertical = 24.dp),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                // 头部：图标 + 品牌 + 标题 + ONLINE
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = pal.accent.copy(alpha = 0.14f),
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("极", fontSize = 24.sp, fontWeight = FontWeight.Black, color = pal.accent)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("CHENGJI · LIVE UPDATE", fontSize = 9.5.sp, fontWeight = FontWeight.Bold,
                            color = pal.accent, letterSpacing = 1.2.sp)
                        Spacer(Modifier.height(3.dp))
                        Text("在线公告", fontSize = 21.sp, fontWeight = FontWeight.Black, color = pal.textPrimary)
                    }
                    Text("ONLINE", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = pal.success)
                }

                Spacer(Modifier.height(18.dp))

                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text("最新动态", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = pal.accent)
                    Spacer(Modifier.height(8.dp))
                    NoticeLine("v1.0.0 · 版本号不变，内部构建号 +1，纪律性修补轮")
                    NoticeLine("重点修复：伪终端模式因系统无 script 命令而全部报 127 的问题")
                    NoticeLine("伪终端自动探测 busybox 的 script，探测不到自动降级为管道模式并提示")
                    NoticeLine("退出码改为哨兵回传，不再出现「命令成功却显示 127」")
                    NoticeLine("功能页重排：左上功能名 / 中上模式与启停 / 中部终端 / 底部清屏")
                    NoticeLine("终端页新增清屏按钮，模式不可用时置灰")
                    NoticeLine("个性化新增自定义背景图与遮罩浓度")
                    NoticeLine("更新日志卡片收起时显示「新增 X · 修复 Y · 优化 Z」")
                    NoticeLine("首次启动弹出完整免责协议，仅一次")
                }

                Spacer(Modifier.height(18.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("在线同步 · CHENGJI SUPPORT", fontSize = 9.5.sp, color = pal.textSecondary)
                    Spacer(Modifier.weight(1f))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = pal.accent,
                        onClick = onDismiss,
                    ) {
                        Text("我知道了", modifier = Modifier.padding(horizontal = 22.dp, vertical = 11.dp),
                            fontSize = 13.sp, fontWeight = FontWeight.Bold, color = pal.background)
                    }
                }
            }
        }
    }
}

@Composable
private fun NoticeLine(text: String) {
    val pal = LocalGlass.current.palette
    Row(modifier = Modifier.padding(vertical = 3.dp)) {
        Text("·", fontSize = 12.sp, color = pal.accent)
        Spacer(Modifier.width(7.dp))
        Text(text, fontSize = 11.5.sp, color = pal.textSecondary, lineHeight = 17.sp)
    }
}

/**
 * 免责协议。首次启动弹一次，同意后写 DataStore，之后不再弹。
 * 内容写足，覆盖 ROOT 工具真正会踩到的坑。
 */
@Composable
fun DisclaimerDialog(onAccept: () -> Unit) {
    val pal = LocalGlass.current.palette
    Dialog(
        onDismissRequest = { },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = pal.surfaceHi.copy(alpha = 0.99f),
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .padding(vertical = 24.dp),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = pal.warning.copy(alpha = 0.16f),
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("!", fontSize = 20.sp, fontWeight = FontWeight.Black, color = pal.warning)
                        }
                    }
                    Spacer(Modifier.width(11.dp))
                    Column {
                        Text("免责协议与使用须知", fontSize = 18.sp, fontWeight = FontWeight.Black, color = pal.textPrimary)
                        Text("首次使用请完整阅读 · 仅弹出一次", fontSize = 10.sp, color = pal.textSecondary)
                    }
                }

                Spacer(Modifier.height(15.dp))

                Column(
                    modifier = Modifier
                        .heightIn(max = 440.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(11.dp),
                ) {
                    SectionTitle("一、应用性质")
                    Body("本应用是本地 ROOT 环境的管理与观测工具，界面、命令与日志全部在设备本地运行，不上传任何数据，不含联网服务端。")
                    Body("本应用不提供提权能力。所有功能能否执行，完全取决于设备当前是否已获得 ROOT，以及授予的是临时还是持久 ROOT。")

                    SectionTitle("二、能力边界")
                    Body("不伪造设备标识，不修改 IMEI / 序列号 / Android ID / MAC 等任何硬件或系统标识。")
                    Body("不清除、不篡改任何游戏或第三方应用下发的标记、缓存、风控文件。")
                    Body("不隐藏 SU、不绕过 Root 检测、不提供任何对抗安全检测的能力。")
                    Body("默认不写分区、不改 boot / vbmeta / dtbo、不关闭验证启动（verity / vbmeta）。")
                    Body("SELinux 模式切换仅在本次开机内有效，重启自动还原，不提供永久 permissive。")

                    SectionTitle("三、风险告知")
                    Body("本机为临时 ROOT + Bootloader 锁定环境时，改动类操作失败可能导致无法开机，且无法通过 fastboot 刷机恢复，通常只能清空数据甚至返厂。")
                    Body("修改系统设置、模块或 SELinux 状态后，可能导致部分应用（尤其是银行、支付、政务、企业办公类）拒绝运行、闪退或判定环境异常。")
                    Body("系统完整性被判定为异常后，可能出现 OTA 升级失败、保修失效、账号被风控限制等后果。")
                    Body("功能列表中标注「需谨慎」或「高风险」的条目，会在执行前二次确认；请务必看懂命令含义再点确认。")

                    SectionTitle("四、数据与隐私")
                    Body("应用不收集、不上传、不分享任何个人信息或设备数据。")
                    Body("个性化设置（主题、背景图等）仅保存在本机应用私有目录，卸载即清除。")
                    Body("自定义背景图片通过系统文件选择器读取，仅用于界面显示，不复制、不外传。")

                    SectionTitle("五、责任划分")
                    Body("使用者应自行确认每条命令的作用与后果。因误操作、误判或对命令理解不足导致的一切损失，由使用者自行承担。")
                    Body("因使用本应用导致的数据丢失、系统损坏、设备变砖、保修失效、账号封禁或第三方索赔，开发者与澄极工作室不承担任何责任。")
                    Body("在法律允许的最大范围内，本应用按「现状」提供，不附带任何明示或暗示的担保。")

                    SectionTitle("六、使用前提")
                    Body("继续使用即表示：你已完整阅读并理解上述全部条款，已知悉临时 ROOT 加锁定 Bootloader 环境的不可恢复风险，并自愿承担相应后果。")
                    Body("若不同意上述任一内容，请立即退出并卸载本应用。")
                }

                Spacer(Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(50),
                    color = pal.accent,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onAccept,
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.height(48.dp)) {
                        Text("我已阅读并同意", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = pal.background)
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    val pal = LocalGlass.current.palette
    Text(text, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = pal.accent)
}

@Composable
private fun Body(text: String) {
    val pal = LocalGlass.current.palette
    Text(text, fontSize = 11.5.sp, color = pal.textSecondary, lineHeight = 18.sp)
}
