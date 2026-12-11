package com.chengji.rootsuite.ui.nav

/** 页面切换动画类型。id 存进 DataStore，label 给界面显示。 */
enum class NavAnim(val id: String, val label: String) {
    NONE("none", "无动画"),
    FADE("fade", "淡入"),
    SLIDE("slide", "滑动"),
    SCALE("scale", "缩放"),
    DEPTH("depth", "景深"),
}

/** 过渡时长档位。数值单位毫秒，label 用口语词。 */
enum class NavSpeed(val ms: Int, val label: String, val hint: String) {
    INSTANT(0, "瞬切", "0ms"),
    FAST(120, "极快", "120ms"),
    BRISK(180, "轻快", "180ms"),
    NORMAL(240, "标准", "240ms"),
    SOFT(320, "柔和", "320ms"),
    SLOW(420, "缓慢", "420ms"),
    GLACIAL(600, "悠缓", "600ms"),
}
