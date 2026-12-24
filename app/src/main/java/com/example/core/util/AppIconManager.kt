package com.example.core.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import java.util.Calendar

enum class AppIconOption(val title: String, val subtitle: String) {
    ORIGINAL(
        title = "Orijinal",
        subtitle = "Klasik İmaChat simgesi"
    ),
    SEASONAL(
        title = "Mevsimsel",
        subtitle = "Mevsime göre otomatik değişir"
    ),
    ALTERNATE(
        title = "Gece Modu",
        subtitle = "Koyu mor-indigo arka plan"
    ),
    NEW_YEAR(
        title = "Yılbaşı",
        subtitle = "20 Aralık – 5 Ocak"
    )
}

enum class AppIconSeason(val label: String) {
    SPRING("İlkbahar"),
    SUMMER("Yaz"),
    AUTUMN("Sonbahar"),
    WINTER("Kış")
}

object AppIconManager {
    const val ALIAS_DEFAULT = "com.example.LauncherDefault"
    const val ALIAS_SPRING = "com.example.LauncherSpring"
    const val ALIAS_SUMMER = "com.example.LauncherSummer"
    const val ALIAS_AUTUMN = "com.example.LauncherAutumn"
    const val ALIAS_WINTER = "com.example.LauncherWinter"
    const val ALIAS_ALTERNATE = "com.example.LauncherAlternate"
    const val ALIAS_NEW_YEAR = "com.example.LauncherNewYear"

    val ALL_ALIASES: List<String> = listOf(
        ALIAS_DEFAULT,
        ALIAS_SPRING,
        ALIAS_SUMMER,
        ALIAS_AUTUMN,
        ALIAS_WINTER,
        ALIAS_ALTERNATE,
        ALIAS_NEW_YEAR
    )

    fun resolveSeason(month1to12: Int): AppIconSeason = when (month1to12) {
        in 3..5 -> AppIconSeason.SPRING
        in 6..8 -> AppIconSeason.SUMMER
        in 9..11 -> AppIconSeason.AUTUMN
        else -> AppIconSeason.WINTER
    }

    fun currentSeason(nowMillis: Long = System.currentTimeMillis()): AppIconSeason {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return resolveSeason(cal.get(Calendar.MONTH) + 1)
    }

    fun isNewYearIconAvailable(month1to12: Int, dayOfMonth: Int): Boolean =
        (month1to12 == 12 && dayOfMonth in 20..31) ||
            (month1to12 == 1 && dayOfMonth in 1..5)

    fun isTodayNewYearIconAvailable(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return isNewYearIconAvailable(
            month1to12 = cal.get(Calendar.MONTH) + 1,
            dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun resolveEffectiveAlias(
        option: AppIconOption,
        month1to12: Int,
        dayOfMonth: Int
    ): String = when (option) {
        AppIconOption.ORIGINAL -> ALIAS_DEFAULT
        AppIconOption.SEASONAL -> when (resolveSeason(month1to12)) {
            AppIconSeason.SPRING -> ALIAS_SPRING
            AppIconSeason.SUMMER -> ALIAS_SUMMER
            AppIconSeason.AUTUMN -> ALIAS_AUTUMN
            AppIconSeason.WINTER -> ALIAS_WINTER
        }
        AppIconOption.ALTERNATE -> ALIAS_ALTERNATE
        AppIconOption.NEW_YEAR -> {
            if (isNewYearIconAvailable(month1to12, dayOfMonth)) {
                ALIAS_NEW_YEAR
            } else {
                ALIAS_DEFAULT
            }
        }
    }

    fun syncActiveIcon(
        context: Context,
        option: AppIconOption,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val targetAlias = resolveEffectiveAlias(
            option = option,
            month1to12 = cal.get(Calendar.MONTH) + 1,
            dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
        )
        val appContext = context.applicationContext
        val pm = appContext.packageManager
        val pkgName = appContext.packageName

        runCatching {
            val targetComponent = ComponentName(pkgName, targetAlias)
            val targetState = pm.getComponentEnabledSetting(targetComponent)
            if (targetState != PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                pm.setComponentEnabledSetting(
                    targetComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
            ALL_ALIASES.forEach { alias ->
                if (alias != targetAlias) {
                    val component = ComponentName(pkgName, alias)
                    val curState = pm.getComponentEnabledSetting(component)
                    if (curState != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                        pm.setComponentEnabledSetting(
                            component,
                            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                            PackageManager.DONT_KILL_APP
                        )
                    }
                }
            }
        }
        return targetAlias
    }
}
