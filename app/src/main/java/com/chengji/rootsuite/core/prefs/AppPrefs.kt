package com.chengji.rootsuite.core.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "rootsuite_prefs")

/** 全局个性化配置。所有页面共享同一实例，修改即时生效。 */
data class Personalization(
    val themeId: String = "deep_sea",
    val glassStrength: Float = 0.72f,
    val blurRadius: Float = 28f,
    val cornerRadius: Float = 26f,
    val cardOpacity: Float = 0.55f,
    val fontScale: Float = 1.0f,
    val motionEnabled: Boolean = true,
    /** 背景类型：gradient / image */
    val bgType: String = "gradient",
    /** 自定义背景图片路径（bgType=image 时生效） */
    val bgImagePath: String = "",
    /** 背景遮罩浓度 0~1，越大越压暗，保证前景可读 */
    val bgDim: Float = 0.45f,
    /** 终端上次选择的执行模式（PTY/PIPESO/PIPE），切页不丢 */
    val execMode: String = "PTY",
    /** 终端上次选择的模式，供功能页沿用 */
    val featureMode: String = "PTY",
    /** 页面切换动画时长（毫秒） */
    val navDuration: Int = 220,
    /** 页面切换动画类型：fade / slide / scale / depth / none */
    val navAnim: String = "slide",
    /** 终端输出字号（sp），默认调小了，原来 12sp 偏大 */
    val termFontSize: Float = 10.5f,
    /** 终端行距（sp） */
    val termLineHeight: Float = 15f,
    /** 终端是否显示时间戳 */
    val termShowTime: Boolean = false,

    /** 模块下载目录。空表示用默认的 Download/YXRoot。 */
    val downloadDir: String = "",
)

class PrefsRepository(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("p_theme")
        val GLASS = floatPreferencesKey("p_glass")
        val BLUR = floatPreferencesKey("p_blur")
        val CORNER = floatPreferencesKey("p_corner")
        val CARD_OPACITY = floatPreferencesKey("p_card_opacity")
        val FONT_SCALE = floatPreferencesKey("p_font_scale")
        val MOTION = booleanPreferencesKey("p_motion")
        val BG_TYPE = stringPreferencesKey("p_bg_type")
        val BG_IMAGE = stringPreferencesKey("p_bg_image")
        val BG_DIM = floatPreferencesKey("p_bg_dim")
        val EXEC_MODE = stringPreferencesKey("p_exec_mode")
        val FEATURE_MODE = stringPreferencesKey("p_feature_mode")
        val NAV_DURATION = intPreferencesKey("p_nav_duration")
        val NAV_ANIM = stringPreferencesKey("p_nav_anim")
        val TERM_FONT = floatPreferencesKey("p_term_font")
        val TERM_LINE = floatPreferencesKey("p_term_line")
        val TERM_TIME = booleanPreferencesKey("p_term_time")
        val DL_DIR = stringPreferencesKey("p_download_dir")
        val CONFIRM_DESTRUCTIVE = booleanPreferencesKey("p_confirm_destructive")
        val LOG_LINES = intPreferencesKey("p_log_lines")
        val DISCLAIMER_ACCEPTED = booleanPreferencesKey("p_disclaimer_accepted")
    }

    val personalization: Flow<Personalization> = context.dataStore.data.map { p -> p.toPersonalization() }

    val confirmDestructive: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.CONFIRM_DESTRUCTIVE] ?: true }

    val logLines: Flow<Int> = context.dataStore.data.map { it[Keys.LOG_LINES] ?: 400 }

    /** 免责协议是否已同意（只弹一次用）。 */
    val disclaimerAccepted: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.DISCLAIMER_ACCEPTED] ?: false }

    private fun Preferences.toPersonalization() = Personalization(
        themeId = this[Keys.THEME] ?: "deep_sea",
        glassStrength = this[Keys.GLASS] ?: 0.72f,
        blurRadius = this[Keys.BLUR] ?: 28f,
        cornerRadius = this[Keys.CORNER] ?: 26f,
        cardOpacity = this[Keys.CARD_OPACITY] ?: 0.55f,
        fontScale = this[Keys.FONT_SCALE] ?: 1.0f,
        motionEnabled = this[Keys.MOTION] ?: true,
        bgType = this[Keys.BG_TYPE] ?: "gradient",
        bgImagePath = this[Keys.BG_IMAGE] ?: "",
        bgDim = this[Keys.BG_DIM] ?: 0.45f,
        execMode = this[Keys.EXEC_MODE] ?: "PTY",
        featureMode = this[Keys.FEATURE_MODE] ?: "PTY",
        navDuration = this[Keys.NAV_DURATION] ?: 220,
        navAnim = this[Keys.NAV_ANIM] ?: "slide",
        termFontSize = this[Keys.TERM_FONT] ?: 10.5f,
        termLineHeight = this[Keys.TERM_LINE] ?: 15f,
        termShowTime = this[Keys.TERM_TIME] ?: false,
        downloadDir = this[Keys.DL_DIR] ?: "",
    )

    suspend fun updatePersonalization(block: (Personalization) -> Personalization) {
        context.dataStore.edit { p ->
            val next = block(p.toPersonalization())
            p[Keys.THEME] = next.themeId
            p[Keys.GLASS] = next.glassStrength
            p[Keys.BLUR] = next.blurRadius
            p[Keys.CORNER] = next.cornerRadius
            p[Keys.CARD_OPACITY] = next.cardOpacity
            p[Keys.FONT_SCALE] = next.fontScale
            p[Keys.MOTION] = next.motionEnabled
            p[Keys.BG_TYPE] = next.bgType
            p[Keys.BG_IMAGE] = next.bgImagePath
            p[Keys.BG_DIM] = next.bgDim
            p[Keys.EXEC_MODE] = next.execMode
            p[Keys.FEATURE_MODE] = next.featureMode
            p[Keys.NAV_DURATION] = next.navDuration
            p[Keys.NAV_ANIM] = next.navAnim
            p[Keys.TERM_FONT] = next.termFontSize
            p[Keys.TERM_LINE] = next.termLineHeight
            p[Keys.TERM_TIME] = next.termShowTime
            p[Keys.DL_DIR] = next.downloadDir
        }
    }

    /** 只写模式，不走整块 Personalization 更新，避免频繁写盘。 */
    suspend fun setExecMode(mode: String) {
        context.dataStore.edit { it[Keys.EXEC_MODE] = mode }
    }

    suspend fun setFeatureMode(mode: String) {
        context.dataStore.edit { it[Keys.FEATURE_MODE] = mode }
    }

    suspend fun setNavDuration(v: Int) {
        context.dataStore.edit { it[Keys.NAV_DURATION] = v }
    }

    suspend fun setConfirmDestructive(v: Boolean) {
        context.dataStore.edit { it[Keys.CONFIRM_DESTRUCTIVE] = v }
    }

    suspend fun setLogLines(v: Int) {
        context.dataStore.edit { it[Keys.LOG_LINES] = v }
    }

    suspend fun setDisclaimerAccepted(v: Boolean) {
        context.dataStore.edit { it[Keys.DISCLAIMER_ACCEPTED] = v }
    }
}
