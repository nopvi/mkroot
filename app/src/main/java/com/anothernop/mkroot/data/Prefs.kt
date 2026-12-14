package com.anothernop.mkroot.data

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.os.Build
import java.util.Locale

class Prefs(context: Context) {
    private val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences("mikaroot", Context.MODE_PRIVATE)


    val deviceArch: String
        get() = when (Build.SUPPORTED_ABIS.firstOrNull() ?: "") {
            "arm64-v8a" -> "aarch64"
            "armeabi-v7a", "armeabi" -> "arm"
            "x86_64" -> "x86_64"
            "x86" -> "i686"
            else -> "aarch64"
        }

    var installBaseDir: String
        get() = sp.getString("install_base", DEFAULT_INSTALL_DIR) ?: DEFAULT_INSTALL_DIR
        set(v) = sp.edit().putString("install_base", v.trim().trimEnd('/').ifEmpty { DEFAULT_INSTALL_DIR }).apply()

    var lastDistroId: String?
        get() = sp.getString("last_distro", null)
        set(v) = sp.edit().putString("last_distro", v).apply()

    var language: String
        get() = sp.getString("language", null)
            ?: if (Locale.getDefault().language == "en") "en" else "id"
        set(v) = sp.edit().putString("language", if (v == "en") "en" else "id").apply()


    var preferredShell: String
        get() = sp.getString("shell", "") ?: ""
        set(v) = sp.edit().putString("shell", v.trim()).apply()

    var bindSdcard: Boolean
        get() = sp.getBoolean("bind_sdcard", true)
        set(v) = sp.edit().putBoolean("bind_sdcard", v).apply()

    var bindMedia: Boolean
        get() = sp.getBoolean("bind_media", false)
        set(v) = sp.edit().putBoolean("bind_media", v).apply()

    var keepDownload: Boolean
        get() = sp.getBoolean("keep_download", true)
        set(v) = sp.edit().putBoolean("keep_download", v).apply()

    var followSystemTheme: Boolean
        get() = sp.getBoolean("night_mode_follow_sys", true)
        set(v) = sp.edit().putBoolean("night_mode_follow_sys", v).apply()

    var amoledTheme: Boolean
        get() = sp.getBoolean("amoled_theme", false)
        set(v) = sp.edit().putBoolean("amoled_theme", v).apply()

    var dynamicColor: Boolean
        get() = sp.getBoolean("use_system_color_theme", false)
        set(v) = sp.edit().putBoolean("use_system_color_theme", v).apply()


    var floatingBarAutoHide: Boolean
        get() = sp.getBoolean("floating_auto_hide", true)
        set(v) = sp.edit().putBoolean("floating_auto_hide", v).apply()

    var terminalFontSize: Float
        get() = sp.getFloat("terminal_font_size", 12f)
        set(v) = sp.edit().putFloat("terminal_font_size", v.coerceIn(9f, 22f)).apply()

    var wallpaperEnabled: Boolean
        get() = sp.getBoolean("wallpaper_enabled", false)
        set(v) = sp.edit().putBoolean("wallpaper_enabled", v).apply()


    var wallpaperDimPercent: Float
        get() = sp.getFloat("wallpaper_dim", 40f)
        set(v) = sp.edit().putFloat("wallpaper_dim", v.coerceIn(0f, 80f)).apply()


    var wallpaperOpacityPercent: Float
        get() = sp.getFloat("wallpaper_opacity", 100f)
        set(v) = sp.edit().putFloat("wallpaper_opacity", v.coerceIn(10f, 100f)).apply()


    var wallpaperSeedEnabled: Boolean
        get() = sp.getBoolean("wallpaper_seed_enabled", true)
        set(v) = sp.edit().putBoolean("wallpaper_seed_enabled", v).apply()


    var customColorName: String
        get() = sp.getString("custom_color", "indigo") ?: "indigo"
        set(v) = sp.edit().putString("custom_color", v).apply()


    var goodDnsServers: String
        get() = sp.getString("good_dns", "") ?: ""
        set(v) = sp.edit().putString("good_dns", v).apply()


    var wallpaperSeedArgb: Int
        get() = sp.getInt("wallpaper_seed_argb", 0)
        set(v) = sp.edit().putInt("wallpaper_seed_argb", v).apply()

    companion object {
        const val DEFAULT_INSTALL_DIR = "/data/local/mikaroot"

        fun wrap(context: Context, language: String): Context {
            val config = Configuration(context.resources.configuration)
            config.setLocale(Locale.forLanguageTag(if (language == "en") "en" else "id"))
            return context.createConfigurationContext(config)
        }

        fun localized(context: Context, prefs: Prefs): Context =
            wrap(context.applicationContext, prefs.language)
    }
}
