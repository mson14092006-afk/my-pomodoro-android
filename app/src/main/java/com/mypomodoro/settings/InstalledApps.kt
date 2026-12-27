package com.mypomodoro.settings

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import java.text.Collator

internal data class InstalledApp(val packageName: String, val label: String, val icon: Drawable?)

internal fun installedReminderApps(context: Context): List<InstalledApp> {
    val manager = context.packageManager
    val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val collator = Collator.getInstance()
    return manager.queryIntentActivities(launcher, PackageManager.ResolveInfoFlags.of(0))
        .asSequence()
        .filter { it.activityInfo.packageName != context.packageName }
        .distinctBy { it.activityInfo.packageName }
        .map {
            val id = it.activityInfo.packageName
            InstalledApp(id, it.loadLabel(manager).toString().ifBlank { id },
                runCatching { it.loadIcon(manager) }.getOrNull())
        }
        .sortedWith { a, b -> collator.compare(a.label, b.label) }
        .toList()
}

internal fun reminderAppLabel(context: Context, packageName: String): String {
    val manager = context.packageManager
    return runCatching {
        manager.getApplicationLabel(manager.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))).toString()
    }.getOrDefault(packageName)
}
