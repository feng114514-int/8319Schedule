package com.example.a8319schedule.ui.theme

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppThemeSettings(
    val accent: Int = 0xFFE54728.toInt(),
    val background: AppBackground = AppBackground.WARM,
    val backgroundImagePath: String? = null,
    val transparentCourseCards: Boolean = false,
    val courseCardAlpha: Float = 0.65f,
    val waterRefraction: Boolean = false,
    val waterIntensity: Float = 1f
)

/**
 * 界面设置（主题色 / 底色）持久化。
 * 通过 StateFlow 让整个 Compose 树在修改后立即重组。
 */
object AppThemeManager {

    private const val PREFS = "app_theme_settings"
    private const val KEY_ACCENT = "accent"
    private const val KEY_BACKGROUND = "background"
    private const val KEY_BACKGROUND_IMAGE = "background_image"
    private const val KEY_TRANSPARENT_CARDS = "transparent_course_cards"
    private const val KEY_CARD_ALPHA = "course_card_alpha"
    private const val KEY_WATER_REFRACTION = "water_refraction"
    private const val KEY_WATER_INTENSITY = "water_intensity"

    private val _settings = MutableStateFlow(AppThemeSettings())
    val settings: StateFlow<AppThemeSettings> = _settings.asStateFlow()

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val prefs = context.applicationContext
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val accent = prefs.getInt(KEY_ACCENT, 0xFFE54728.toInt())
            val background = runCatching {
                AppBackground.valueOf(
                    prefs.getString(KEY_BACKGROUND, null) ?: AppBackground.WARM.name
                )
            }.getOrDefault(AppBackground.WARM)
            val imagePath = prefs.getString(KEY_BACKGROUND_IMAGE, null)
            _settings.value = AppThemeSettings(
                accent = accent,
                background = background,
                backgroundImagePath = imagePath,
                transparentCourseCards = prefs.getBoolean(KEY_TRANSPARENT_CARDS, false),
                courseCardAlpha = prefs.getFloat(KEY_CARD_ALPHA, 0.65f),
                waterRefraction = prefs.getBoolean(KEY_WATER_REFRACTION, false),
                waterIntensity = prefs.getFloat(KEY_WATER_INTENSITY, 1f)
            )
            initialized = true
        }
    }

    fun setAccent(context: Context, accent: Int) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putInt(KEY_ACCENT, accent).apply()
        _settings.value = _settings.value.copy(accent = accent)
    }

    fun setBackground(context: Context, background: AppBackground) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_BACKGROUND, background.name).apply()
        _settings.value = _settings.value.copy(background = background)
    }

    fun setBackgroundImage(context: Context, path: String?) {
        val old = _settings.value.backgroundImagePath
        if (!old.isNullOrBlank() && old != path) {
            runCatching { java.io.File(old).delete() }
        }
        val editor = context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
        if (path.isNullOrBlank()) {
            editor.remove(KEY_BACKGROUND_IMAGE)
        } else {
            editor.putString(KEY_BACKGROUND_IMAGE, path)
        }
        editor.apply()
        _settings.value = _settings.value.copy(backgroundImagePath = path)
    }

    fun setTransparentCourseCards(context: Context, enabled: Boolean) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_TRANSPARENT_CARDS, enabled).apply()
        _settings.value = _settings.value.copy(transparentCourseCards = enabled)
    }

    fun setCourseCardAlpha(context: Context, alpha: Float) {
        val value = alpha.coerceIn(0.15f, 1f)
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putFloat(KEY_CARD_ALPHA, value).apply()
        _settings.value = _settings.value.copy(courseCardAlpha = value)
    }

    fun setWaterRefraction(context: Context, enabled: Boolean) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_WATER_REFRACTION, enabled).apply()
        _settings.value = _settings.value.copy(waterRefraction = enabled)
    }

    fun setWaterIntensity(context: Context, value: Float) {
        val v = value.coerceIn(0.4f, 2f)
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putFloat(KEY_WATER_INTENSITY, v).apply()
        _settings.value = _settings.value.copy(waterIntensity = v)
    }

    fun reset(context: Context) {
        setAccent(context, 0xFFE54728.toInt())
        setBackground(context, AppBackground.WARM)
        setBackgroundImage(context, null)
        setTransparentCourseCards(context, false)
        setCourseCardAlpha(context, 0.65f)
        setWaterRefraction(context, false)
        setWaterIntensity(context, 1f)
    }
}
