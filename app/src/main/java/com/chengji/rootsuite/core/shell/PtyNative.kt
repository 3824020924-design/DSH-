package com.chengji.rootsuite.core.shell

/** PTY 原生桥。加载失败时 available 为 false，调用方自动降级。 */
object PtyNative {

    val available: Boolean = try {
        System.loadLibrary("ptyhelper")
        true
    } catch (t: Throwable) {
        false
    }

    /** 打开伪终端。成功返回主端 fd，从设备路径写入 outNameBuf；失败返回 -1。 */
    external fun openPty(outNameBuf: ByteArray): Int

    external fun setWindowSize(fd: Int, cols: Int, rows: Int): Int

    external fun setRawMode(fd: Int): Int

    external fun closeFd(fd: Int): Int
}
