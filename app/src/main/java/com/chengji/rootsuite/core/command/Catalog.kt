package com.chengji.rootsuite.core.command

import com.chengji.rootsuite.core.shell.ExecMode
import com.chengji.rootsuite.core.shell.ExecUser

/** 风险等级。决定是否需要二次确认与徽标颜色。 */
enum class Risk(val label: String) {
    SAFE("安全"),
    READONLY("只读"),
    CAUTION("需谨慎"),
    DANGEROUS("高风险"),
}

/**
 * 功能定义。每条命令都明确、可逆、只读优先。
 * 不做：伪造设备标识、清除风控痕迹、让 SU 不可见、写分区、关验证启动。
 */
data class FeatureDef(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: String,
    val risk: Risk,
    val commands: List<String>,
    val mode: ExecMode = ExecMode.PTY,
    val user: ExecUser = ExecUser.ROOT,
    val confirmText: String? = null,
)

object Catalog {

    // ---------- SE 模式 ----------
    val seStatus = FeatureDef(
        id = "se_status",
        title = "SE 当前状态",
        subtitle = "Enforcing / Permissive",
        icon = "lock",
        risk = Risk.READONLY,
        commands = listOf("getenforce"),
    )

    val seEnforcing = FeatureDef(
        id = "se_enforcing",
        title = "切回强制模式",
        subtitle = "setenforce 1 · 运行时生效，重启还原",
        icon = "lock",
        risk = Risk.CAUTION,
        commands = listOf("setenforce 1", "getenforce"),
        confirmText = "将 SELinux 切回 Enforcing。仅运行时生效，重启后还原。确认执行？",
    )

    val sePermissive = FeatureDef(
        id = "se_permissive",
        title = "切到宽容模式",
        subtitle = "setenforce 0 · 仅本次运行有效",
        icon = "lock_open",
        risk = Risk.DANGEROUS,
        commands = listOf("setenforce 0", "getenforce"),
        confirmText = "将 SELinux 切到 Permissive，系统安全检查大幅放松，部分应用可能拒绝运行。仅本次开机有效，重启自动还原。确认执行？",
    )

    // ---------- 通用基础功能 ----------
    val deviceInfo = FeatureDef(
        id = "device_info",
        title = "设备信息",
        subtitle = "型号 / 版本 / 内核 / ABI",
        icon = "info",
        risk = Risk.READONLY,
        commands = listOf(
            "getprop ro.product.model",
            "getprop ro.build.version.release",
            "getprop ro.build.version.sdk",
            "uname -a",
        ),
    )

    val kernelInfo = FeatureDef(
        id = "kernel_info",
        title = "内核详查",
        subtitle = "内核版本 / 编译时间 / 架构",
        icon = "memory",
        risk = Risk.READONLY,
        commands = listOf(
            "cat /proc/version",
            "uname -r",
            "uname -m",
        ),
    )

    val mountInfo = FeatureDef(
        id = "mount_info",
        title = "挂载状态",
        subtitle = "查看各分区读写权限",
        icon = "storage",
        risk = Risk.READONLY,
        commands = listOf("mount | grep -E '/(system|vendor|data)' | head -20"),
    )

    val processList = FeatureDef(
        id = "process_list",
        title = "进程概览",
        subtitle = "列出 su / ksu 相关进程",
        icon = "list",
        risk = Risk.READONLY,
        commands = listOf("ps -A -o PID,PPID,USER,NAME 2>/dev/null | grep -iE 'su|ksu|magisk|apatch' | grep -v grep"),
    )

    val suCheck = FeatureDef(
        id = "su_check",
        title = "SU 通道自检",
        subtitle = "验证 su 是否可用及身份",
        icon = "shield",
        risk = Risk.READONLY,
        commands = listOf("id", "which su", "getenforce"),
    )

    val storageCheck = FeatureDef(
        id = "storage_check",
        title = "存储占用",
        subtitle = "各分区剩余空间",
        icon = "disk",
        risk = Risk.READONLY,
        commands = listOf("df -h /data /storage/emulated/0"),
    )

    val moduleList = FeatureDef(
        id = "module_list",
        title = "模块清单",
        subtitle = "只读列出已装模块（不启用/禁用）",
        icon = "extension",
        risk = Risk.READONLY,
        commands = listOf("ls -1 /data/adb/modules 2>/dev/null || echo 无模块目录"),
    )

    // ---------- 临时 ROOT 功能 ----------
    val tempShellEcho = FeatureDef(
        id = "temp_shell_echo",
        title = "临时 Shell 验证",
        subtitle = "验证 root shell 能正常执行",
        icon = "terminal",
        risk = Risk.READONLY,
        commands = listOf("whoami", "id -u", "id -g"),
    )

    val tempFileScan = FeatureDef(
        id = "temp_file_scan",
        title = "目录扫描",
        subtitle = "/data/local/tmp 只读清单",
        icon = "folder",
        risk = Risk.READONLY,
        commands = listOf("ls -la /data/local/tmp 2>/dev/null | head -50"),
    )

    val tempNetCheck = FeatureDef(
        id = "temp_net_check",
        title = "网络自检",
        subtitle = "接口 / 路由 / 连通性",
        icon = "wifi",
        risk = Risk.READONLY,
        commands = listOf("ip -brief addr 2>/dev/null", "ip route 2>/dev/null | head -10"),
    )

    val tempPropDump = FeatureDef(
        id = "temp_prop_dump",
        title = "关键属性导出",
        subtitle = "ro.* 关键项只读导出",
        icon = "data",
        risk = Risk.READONLY,
        commands = listOf("getprop | grep -E 'ro.build.flavor|ro.boot.flash.locked|ro.boot.verifiedbootstate'"),
    )

    // ---------- 永久 ROOT 功能 ----------
    val permKsuStatus = FeatureDef(
        id = "perm_ksu_status",
        title = "KernelSU 状态",
        subtitle = "KSU 版本与守护进程",
        icon = "security",
        risk = Risk.READONLY,
        commands = listOf(
            "cat /data/adb/ksu/version 2>/dev/null || echo 未读到版本文件",
            "ps -A | grep ksud | grep -v grep",
        ),
    )

    val permModuleDetail = FeatureDef(
        id = "perm_module_detail",
        title = "模块详情",
        subtitle = "逐个模块启用状态（只读）",
        icon = "extension",
        risk = Risk.READONLY,
        commands = listOf("ls -1 /data/adb/modules 2>/dev/null | while read m; do echo \"[\$m]\"; test -f /data/adb/modules/\$m/disable && echo \"  disabled\" || echo \"  enabled\"; done"),
    )

    val permMountDetail = FeatureDef(
        id = "perm_mount_detail",
        title = "Overlay 检查",
        subtitle = "检查模块是否改写系统路径",
        icon = "layers",
        risk = Risk.READONLY,
        commands = listOf("mount | grep -iE 'overlay|tmpfs' | head -20"),
    )

    val permZygiskDetail = FeatureDef(
        id = "perm_zygisk_detail",
        title = "注入层检查",
        subtitle = "Zygisk / LSPosed 进程只读检测",
        icon = "extension",
        risk = Risk.READONLY,
        commands = listOf("ps -A -o PID,PPID,NAME 2>/dev/null | grep -iE 'zygisk|lspd' | grep -v grep"),
    )

    val permDangerousCheck = FeatureDef(
        id = "perm_danger_check",
        title = "风险自检",
        subtitle = "检查是否存在不推荐的配置",
        icon = "warning",
        risk = Risk.READONLY,
        commands = listOf(
            "getenforce",
            "getprop ro.boot.flash.locked",
            "getprop ro.boot.verifiedbootstate",
        ),
    )

    val all: List<FeatureDef> = listOf(
        seStatus, seEnforcing, sePermissive,
        deviceInfo, kernelInfo, mountInfo, processList, suCheck, storageCheck, moduleList,
        tempShellEcho, tempFileScan, tempNetCheck, tempPropDump,
        permKsuStatus, permModuleDetail, permMountDetail, permZygiskDetail, permDangerousCheck,
    )

    fun byId(id: String): FeatureDef? = all.firstOrNull { it.id == id }
}
