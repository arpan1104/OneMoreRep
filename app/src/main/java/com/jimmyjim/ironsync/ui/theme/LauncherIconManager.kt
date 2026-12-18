package com.jimmyjim.ironsync.ui.theme

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import kotlin.math.sqrt

enum class LauncherIconVariant(
    val aliasClassName: String,
    val rgbHex: Int,
    val isDefault: Boolean = false
) {
    BRONZE("com.jimmyjim.ironsync.MainActivityBronze", 0xD9A184, isDefault = true),
    GOLD("com.jimmyjim.ironsync.MainActivityGold", 0xE8C15A),
    PLATINUM("com.jimmyjim.ironsync.MainActivityPlatinum", 0xD8DEE6),
    RED("com.jimmyjim.ironsync.MainActivityRed", 0xE04F3E),
    ORANGE("com.jimmyjim.ironsync.MainActivityOrange", 0xEB8236),
    YELLOW("com.jimmyjim.ironsync.MainActivityYellow", 0xE6CC4A),
    GREEN("com.jimmyjim.ironsync.MainActivityGreen", 0x72BE58),
    TEAL("com.jimmyjim.ironsync.MainActivityTeal", 0x3CBFA8),
    CYAN("com.jimmyjim.ironsync.MainActivityCyan", 0x42C2E6),
    BLUE("com.jimmyjim.ironsync.MainActivityBlue", 0x4E8EEB),
    PURPLE("com.jimmyjim.ironsync.MainActivityPurple", 0x986AE8),
    PINK("com.jimmyjim.ironsync.MainActivityPink", 0xE65E9E)
}

object LauncherIconManager {

    fun resolveVariant(preset: AccentThemePreset, customArgb: Long): LauncherIconVariant {
        return when (preset) {
            AccentThemePreset.BRONZE -> LauncherIconVariant.BRONZE
            AccentThemePreset.GOLD -> LauncherIconVariant.GOLD
            AccentThemePreset.PLATINUM -> LauncherIconVariant.PLATINUM
            AccentThemePreset.CUSTOM -> {
                val r = AndroidColor.red(customArgb.toInt())
                val g = AndroidColor.green(customArgb.toInt())
                val b = AndroidColor.blue(customArgb.toInt())
                LauncherIconVariant.entries.minBy { variant ->
                    val vr = (variant.rgbHex shr 16) and 0xFF
                    val vg = (variant.rgbHex shr 8) and 0xFF
                    val vb = variant.rgbHex and 0xFF
                    val dr = (r - vr).toDouble()
                    val dg = (g - vg).toDouble()
                    val db = (b - vb).toDouble()
                    // Weighted Euclidean RGB distance for close visual theme matching
                    sqrt(2.0 * dr * dr + 4.0 * dg * dg + 3.0 * db * db)
                }
            }
        }
    }

    fun applyThemeIcon(context: Context, preset: AccentThemePreset, customArgb: Long) {
        val target = resolveVariant(preset, customArgb)
        val pm = context.packageManager
        val pkg = context.packageName

        fun isAliasEnabled(variant: LauncherIconVariant): Boolean {
            val state = pm.getComponentEnabledSetting(ComponentName(pkg, variant.aliasClassName))
            return when (state) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED -> false
                else -> variant.isDefault
            }
        }

        val alreadyOnlyTargetEnabled = isAliasEnabled(target) &&
            LauncherIconVariant.entries.all { it == target || !isAliasEnabled(it) }
        if (alreadyOnlyTargetEnabled) return

        // Enable new alias first, then disable old aliases with DONT_KILL_APP
        pm.setComponentEnabledSetting(
            ComponentName(pkg, target.aliasClassName),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
        for (variant in LauncherIconVariant.entries) {
            if (variant != target && isAliasEnabled(variant)) {
                pm.setComponentEnabledSetting(
                    ComponentName(pkg, variant.aliasClassName),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
    }
}
