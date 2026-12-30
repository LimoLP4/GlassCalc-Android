package com.limonatalp4.glasscalcproject.ui.util

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.limonatalp4.glasscalcproject.R
import com.limonatalp4.glasscalcproject.data.model.AppIconOption
import com.limonatalp4.glasscalcproject.widget.createLocalizedWidgetContext

enum class ShortcutDestination(
    val action: String,
    val shortcutId: String
) {
    UNIT_CONVERTER(
        action = "com.limonatalp4.glasscalcproject.action.OPEN_CONVERTER",
        shortcutId = "shortcut_unit_converter"
    ),
    GRAPH(
        action = "com.limonatalp4.glasscalcproject.action.OPEN_GRAPH",
        shortcutId = "shortcut_graph"
    ),
    CURRENCY_CONVERTER(
        action = "com.limonatalp4.glasscalcproject.action.OPEN_CURRENCY",
        shortcutId = "shortcut_currency_converter"
    )
}

object AppShortcutManager {

    const val EXTRA_SHORTCUT_DESTINATION = "extra_shortcut_destination"

    fun updateDynamicShortcuts(
        context: Context,
        activeIcon: AppIconOption? = null,
        languageTag: String? = null
    ) {
        val appContext = context.applicationContext ?: context
        val stringContext = if (!languageTag.isNullOrBlank()) {
            createLocalizedWidgetContext(appContext, languageTag)
        } else {
            appContext
        }
        val launcherComponent = resolveActiveLauncherComponent(appContext, activeIcon)

        val converterIntent = buildShortcutIntent(launcherComponent, ShortcutDestination.UNIT_CONVERTER)
        val graphIntent = buildShortcutIntent(launcherComponent, ShortcutDestination.GRAPH)
        val currencyIntent = buildShortcutIntent(launcherComponent, ShortcutDestination.CURRENCY_CONVERTER)

        val shortcuts = listOf(
            ShortcutInfoCompat.Builder(appContext, ShortcutDestination.UNIT_CONVERTER.shortcutId)
                .setShortLabel(stringContext.getString(R.string.shortcut_converter_short))
                .setLongLabel(stringContext.getString(R.string.shortcut_converter_long))
                .setIcon(IconCompat.createWithResource(appContext, R.drawable.ic_shortcut_converter))
                .setActivity(launcherComponent)
                .setIntent(converterIntent)
                .setRank(0)
                .build(),
            ShortcutInfoCompat.Builder(appContext, ShortcutDestination.GRAPH.shortcutId)
                .setShortLabel(stringContext.getString(R.string.shortcut_graph_short))
                .setLongLabel(stringContext.getString(R.string.shortcut_graph_long))
                .setIcon(IconCompat.createWithResource(appContext, R.drawable.ic_shortcut_graph))
                .setActivity(launcherComponent)
                .setIntent(graphIntent)
                .setRank(1)
                .build(),
            ShortcutInfoCompat.Builder(appContext, ShortcutDestination.CURRENCY_CONVERTER.shortcutId)
                .setShortLabel(stringContext.getString(R.string.shortcut_currency_short))
                .setLongLabel(stringContext.getString(R.string.shortcut_currency_long))
                .setIcon(IconCompat.createWithResource(appContext, R.drawable.ic_shortcut_currency))
                .setActivity(launcherComponent)
                .setIntent(currencyIntent)
                .setRank(2)
                .build()
        )

        try {
            ShortcutManagerCompat.setDynamicShortcuts(appContext, shortcuts)
        } catch (_: Throwable) {
        }
    }

    fun parseShortcutDestination(intent: Intent?): ShortcutDestination? {
        if (intent == null) return null
        val action = intent.action?.trim()
        if (!action.isNullOrEmpty()) {
            ShortcutDestination.entries.firstOrNull { it.action == action }?.let { return it }
        }
        val extraId = runCatching { intent.getStringExtra(EXTRA_SHORTCUT_DESTINATION)?.trim() }.getOrNull()
        if (!extraId.isNullOrEmpty()) {
            ShortcutDestination.entries.firstOrNull { it.shortcutId == extraId }?.let { return it }
        }
        return null
    }

    fun clearShortcutExtras(intent: Intent?) {
        if (intent == null) return
        val action = intent.action?.trim()
        if (ShortcutDestination.entries.any { it.action == action }) {
            intent.action = Intent.ACTION_MAIN
        }
        try {
            intent.removeExtra(EXTRA_SHORTCUT_DESTINATION)
        } catch (_: Throwable) {
        }
    }

    private fun buildShortcutIntent(
        launcherComponent: ComponentName,
        destination: ShortcutDestination
    ): Intent {
        return Intent(destination.action).apply {
            component = launcherComponent
            putExtra(EXTRA_SHORTCUT_DESTINATION, destination.shortcutId)
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
    }

    internal fun resolveActiveLauncherComponent(
        context: Context,
        explicitIcon: AppIconOption? = null
    ): ComponentName {
        val pm = context.packageManager
        fun isComponentEnabled(option: AppIconOption): Boolean {
            return runCatching {
                val state = pm.getComponentEnabledSetting(ComponentName(context, option.aliasClassName))
                state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                    (option == AppIconOption.CLASSIC && state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            }.getOrDefault(false)
        }
        if (explicitIcon != null && isComponentEnabled(explicitIcon)) {
            return ComponentName(context, explicitIcon.aliasClassName)
        }
        val enabledOption = AppIconOption.entries.firstOrNull { isComponentEnabled(it) }
            ?: explicitIcon
            ?: AppIconOption.CLASSIC
        return ComponentName(context, enabledOption.aliasClassName)
    }
}
