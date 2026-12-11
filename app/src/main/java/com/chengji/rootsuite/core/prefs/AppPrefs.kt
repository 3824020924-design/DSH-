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
        val CONFIRM_DESTRUCTIVE = booleanPreferencesKey("p_confirm_destructive")
        val LOG_LINES = intPreferencesKey("p_log_lines")
    }

    val personalization: Flow<Personalization> = context.dataStore.data.map { p ->
        Personalization(
            themeId = p[Keys.THEME] ?: "deep_sea",
            glassStrength = p[Keys.GLASS] ?: 0.72f,
            blurRadius = p[Keys.BLUR] ?: 28f,
            cornerRadius = p[Keys.CORNER] ?: 26f,
            cardOpacity = p[Keys.CARD_OPACITY] ?: 0.55f,
            fontScale = p[Keys.FONT_SCALE] ?: 1.0f,
            motionEnabled = p[Keys.MOTION] ?: true,
        )
    }

    val confirmDestructive: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.CONFIRM_DESTRUCTIVE] ?: true }

    val logLines: Flow<Int> = context.dataStore.data.map { it[Keys.LOG_LINES] ?: 400 }

    suspend fun updatePersonalization(block: (Personalization) -> Personalization) {
        context.dataStore.edit { p ->
            val cur = Personalization(
                themeId = p[Keys.THEME] ?: "deep_sea",
                glassStrength = p[Keys.GLASS] ?: 0.72f,
                blurRadius = p[Keys.BLUR] ?: 28f,
                cornerRadius = p[Keys.CORNER] ?: 26f,
                cardOpacity = p[Keys.CARD_OPACITY] ?: 0.55f,
                fontScale = p[Keys.FONT_SCALE] ?: 1.0f,
                motionEnabled = p[Keys.MOTION] ?: true,
            )
            val next = block(cur)
            p[Keys.THEME] = next.themeId
            p[Keys.GLASS] = next.glassStrength
            p[Keys.BLUR] = next.blurRadius
            p[Keys.CORNER] = next.cornerRadius
            p[Keys.CARD_OPACITY] = next.cardOpacity
            p[Keys.FONT_SCALE] = next.fontScale
            p[Keys.MOTION] = next.motionEnabled
        }
    }

    suspend fun setConfirmDestructive(v: Boolean) {
        context.dataStore.edit { it[Keys.CONFIRM_DESTRUCTIVE] = v }
    }

    suspend fun setLogLines(v: Int) {
        context.dataStore.edit { it[Keys.LOG_LINES] = v }
    }
}
