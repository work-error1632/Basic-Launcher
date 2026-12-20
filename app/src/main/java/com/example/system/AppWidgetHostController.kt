package com.example.system

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.DisplayMetrics
import com.example.model.WidgetPlacement
import com.example.model.WidgetProviderGroup
import com.example.model.WidgetProviderOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.max

class AppWidgetHostController(private val context: Context) {

    val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(context)
    val appWidgetHost: AppWidgetHost = AppWidgetHost(context, HOST_ID)

    fun startListening() {
        try {
            appWidgetHost.startListening()
        } catch (_: Exception) {
            // System widget service may momentarily be unavailable
        }
    }

    fun stopListening() {
        try {
            appWidgetHost.stopListening()
        } catch (_: Exception) {
            // Ignore cleanup errors
        }
    }

    fun allocateWidgetId(): Int = appWidgetHost.allocateAppWidgetId()

    fun deleteWidgetId(appWidgetId: Int) {
        try {
            appWidgetHost.deleteAppWidgetId(appWidgetId)
        } catch (_: Exception) {
            // Ignore invalid ID deletion
        }
    }

    fun getProviderInfo(appWidgetId: Int): AppWidgetProviderInfo? {
        return try {
            appWidgetManager.getAppWidgetInfo(appWidgetId)
        } catch (_: Exception) {
            null
        }
    }

    fun findProviderInfo(packageName: String, className: String): AppWidgetProviderInfo? {
        return try {
            val target = ComponentName(packageName, className)
            appWidgetManager.installedProviders.firstOrNull { it.provider == target }
        } catch (_: Exception) {
            null
        }
    }

    fun bindWidgetIfAllowed(appWidgetId: Int, provider: AppWidgetProviderInfo): Boolean {
        return try {
            appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, provider.provider)
        } catch (_: Exception) {
            false
        }
    }

    fun buildBindIntent(appWidgetId: Int, provider: AppWidgetProviderInfo): Intent {
        return Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider.provider)
        }
    }

    fun startConfigureActivity(activity: Activity, appWidgetId: Int, requestCode: Int): Boolean {
        return try {
            appWidgetHost.startAppWidgetConfigureActivityForResult(
                activity,
                appWidgetId,
                0,
                requestCode,
                null
            )
            true
        } catch (_: Exception) {
            false
        }
    }

    fun createHostView(placement: WidgetPlacement): AppWidgetHostView? {
        val info = getProviderInfo(placement.appWidgetId) ?: return null
        return try {
            appWidgetHost.createView(context, placement.appWidgetId, info).apply {
                setAppWidget(placement.appWidgetId, info)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun updateWidgetSizeDp(appWidgetId: Int, widthDp: Int, heightDp: Int) {
        val w = max(60, widthDp)
        val h = max(48, heightDp)
        val options = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, w)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, h)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, w)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, h)
        }
        try {
            appWidgetManager.updateAppWidgetOptions(appWidgetId, options)
        } catch (_: Exception) {
            // Gracefully ignore if widget removed
        }
    }

    fun reconcilePlacements(placements: List<WidgetPlacement>): List<WidgetPlacement> {
        return placements.map { p ->
            val info = getProviderInfo(p.appWidgetId)
            val available = info != null &&
                info.provider.packageName == p.providerPackage &&
                info.provider.className == p.providerClass
            p.copy(isAvailable = available)
        }
    }

    suspend fun loadInstalledWidgetGroups(): List<WidgetProviderGroup> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
        val providers = try {
            appWidgetManager.installedProviders
        } catch (_: Exception) {
            emptyList()
        }

        val options = providers.mapNotNull { info ->
            try {
                val appInfo = pm.getApplicationInfo(info.provider.packageName, 0)
                val appLabel = pm.getApplicationLabel(appInfo).toString()
                val label = info.loadLabel(pm)?.trim().takeUnless { it.isNullOrEmpty() } ?: appLabel
                val preview = info.loadPreviewImage(context, DisplayMetrics.DENSITY_XHIGH)
                    ?: info.loadIcon(context, DisplayMetrics.DENSITY_XHIGH)
                val minWidthDp = info.minWidth / density
                val minHeightDp = info.minHeight / density
                val minCols = ceil((minWidthDp + 30f) / 70f).toInt().coerceIn(1, 4)
                val minRows = ceil((minHeightDp + 30f) / 70f).toInt().coerceIn(1, 4)
                WidgetProviderOption(
                    info = info,
                    label = label,
                    packageName = info.provider.packageName,
                    appLabel = appLabel,
                    previewDrawable = preview,
                    minCols = minCols,
                    minRows = minRows
                )
            } catch (_: Exception) {
                null
            }
        }

        options
            .groupBy { it.appLabel to it.packageName }
            .map { (key, list) ->
                WidgetProviderGroup(
                    appLabel = key.first,
                    packageName = key.second,
                    providers = list.sortedBy { it.label.lowercase() }
                )
            }
            .sortedBy { it.appLabel.lowercase() }
    }

    fun isWidgetConfigurable(info: AppWidgetProviderInfo): Boolean {
        return info.configure != null && !(
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                (info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL) != 0
        )
    }

    companion object {
        const val HOST_ID = 1024
        const val REQUEST_CONFIGURE_WIDGET = 4102
        const val REQUEST_RECONFIGURE_WIDGET = 4103
    }
}
