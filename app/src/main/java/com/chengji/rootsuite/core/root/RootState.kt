package com.chengji.rootsuite.core.root

/**
 * ROOT 形态判定。
 *
 * 判定依据全部来自只读探测，不写入、不修改任何系统状态。
 */
enum class RootKind(val label: String) {
    NONE("未获取"),
    KERNELSU("KernelSU"),
    KSU_NEXT("KernelSU Next"),
    MAGISK("Magisk"),
    APATCH("APatch"),
    UNKNOWN("未知 Root"),
}

enum class BootLock(val label: String) {
    LOCKED("已锁定"),
    UNLOCKED("已解锁"),
    UNKNOWN("未知"),
}

data class RootStatus(
    val kind: RootKind = RootKind.NONE,
    val bootLock: BootLock = BootLock.UNKNOWN,
    val verifiedBoot: String = "",
    val selinux: String = "",
    val androidVersion: String = "",
    val sdkInt: Int = 0,
    val kernelVersion: String = "",
    val abi: String = "",
    val suPath: String = "",
    val managerPackage: String = "",
    val isDetected: Boolean = false,
) {
    /** 越狱 / 非持久 ROOT：su 能拿到，但 bootloader 未解锁。 */
    val isTemporary: Boolean
        get() = isDetected && bootLock != BootLock.UNLOCKED

    val riskLabel: String
        get() = when {
            !isDetected -> "无特权"
            isTemporary -> "临时 ROOT · 越狱态"
            else -> "永久 ROOT"
        }
}
