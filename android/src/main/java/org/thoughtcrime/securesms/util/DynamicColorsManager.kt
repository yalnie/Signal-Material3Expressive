package org.thoughtcrime.securesms.util

import android.app.Activity
import android.app.Application
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.google.android.material.color.DynamicColors
import com.google.android.material.color.DynamicColorsOptions
import com.google.android.material.color.SignalColorResourcesLoader
import org.signal.core.ui.R as CoreUiR
import org.thoughtcrime.securesms.dependencies.AppDependencies
import org.thoughtcrime.securesms.keyvalue.SignalStore
import java.util.Collections
import java.util.WeakHashMap

object DynamicColorsManager {

  private val _dynamicColorsEnabled = MutableStateFlow(false)
  val dynamicColorsEnabled: StateFlow<Boolean> = _dynamicColorsEnabled.asStateFlow()

  private val activities = Collections.newSetFromMap(WeakHashMap<Activity, Boolean>())
  private val startedActivities = Collections.newSetFromMap(WeakHashMap<Activity, Boolean>())
  private val pendingRecreate = Collections.newSetFromMap(WeakHashMap<Activity, Boolean>())
  private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

  @JvmStatic
  fun isSupported(): Boolean = DynamicColors.isDynamicColorAvailable()

  @JvmStatic
  fun autoChatColor(): Int {
    if (!AppDependencies.isInitialized) {
      return 0xFF6750A4.toInt()
    }

    val application = AppDependencies.application
    val isDark = DynamicTheme.isDarkTheme(application)

    if (isSupported() && SignalStore.settings.isDynamicColorsEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val scheme = if (isDark) dynamicDarkColorScheme(application) else dynamicLightColorScheme(application)
      return if (isDark) scheme.primaryContainer.toArgb() else scheme.primary.toArgb()
    }

    return if (isDark) 0xFF4F378B.toInt() else 0xFF6750A4.toInt()
  }

  @JvmStatic
  fun setDynamicColorsEnabled(enabled: Boolean) {
    val changed = SignalStore.settings.isDynamicColorsEnabled != enabled
    SignalStore.settings.isDynamicColorsEnabled = enabled
    _dynamicColorsEnabled.value = enabled
    SignalStore.settings.notifyDynamicColorsChanged()

    if (changed) {
      val snapshot = activities.toList()
      mainHandler.post {
        snapshot.forEach { activity ->
          if (activity.isFinishing || activity.isDestroyed) {
            return@forEach
          }
          if (startedActivities.contains(activity)) {
            activity.recreate()
          } else {
            pendingRecreate.add(activity)
          }
        }
      }
    }
  }

  @JvmStatic
  fun install(application: Application) {
    _dynamicColorsEnabled.value = SignalStore.settings.isDynamicColorsEnabled

    if (!isSupported()) {
      return
    }

    DynamicColors.applyToActivitiesIfAvailable(
      application,
      DynamicColorsOptions.Builder()
        .setPrecondition { _, _ -> SignalStore.settings.isDynamicColorsEnabled }
        .build()
    )

    application.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
      override fun onActivityPreCreated(activity: Activity, savedInstanceState: Bundle?) {
        if (SignalStore.settings.isDynamicColorsEnabled) {
          applySignalColorResources(activity)
        }
      }

      override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        activities.add(activity)
      }

      override fun onActivityStarted(activity: Activity) {
        startedActivities.add(activity)
        if (pendingRecreate.remove(activity)) {
          mainHandler.post {
            if (!activity.isFinishing && !activity.isDestroyed) {
              activity.recreate()
            }
          }
        }
      }

      override fun onActivityResumed(activity: Activity) = Unit
      override fun onActivityPaused(activity: Activity) = Unit

      override fun onActivityStopped(activity: Activity) {
        startedActivities.remove(activity)
      }

      override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

      override fun onActivityDestroyed(activity: Activity) {
        activities.remove(activity)
        startedActivities.remove(activity)
        pendingRecreate.remove(activity)
      }
    })
  }

  private fun applySignalColorResources(activity: Activity) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
      return
    }

    val isDark = DynamicTheme.isDarkTheme(activity)
    val lightScheme = dynamicLightColorScheme(activity)
    val darkScheme = dynamicDarkColorScheme(activity)
    val scheme = if (isDark) darkScheme else lightScheme
    val overrides = colorResourceOverrides(scheme, lightScheme, darkScheme, isDark)

    SignalColorResourcesLoader.addResourcesLoaderToContext(activity, overrides)
  }

  private fun colorResourceOverrides(scheme: ColorScheme, lightScheme: ColorScheme, darkScheme: ColorScheme, isDark: Boolean): Map<Int, Int> {
    val overrides = HashMap<Int, Int>()

    fun put(id: Int, color: Color) {
      overrides[id] = color.toArgb()
    }

    fun putAlpha(id: Int, color: Color, alpha: Int) {
      overrides[id] = color.copy(alpha = alpha / 255f).toArgb()
    }

    put(CoreUiR.color.signal_colorPrimary, scheme.primary)
    put(CoreUiR.color.signal_colorOnPrimary, scheme.onPrimary)
    put(CoreUiR.color.signal_colorPrimaryContainer, scheme.primaryContainer)
    put(CoreUiR.color.signal_colorOnPrimaryContainer, scheme.onPrimaryContainer)
    put(CoreUiR.color.signal_colorSecondary, scheme.secondary)
    put(CoreUiR.color.signal_colorOnSecondary, scheme.onSecondary)
    put(CoreUiR.color.signal_colorSecondaryContainer, scheme.secondaryContainer)
    put(CoreUiR.color.signal_colorOnSecondaryContainer, scheme.onSecondaryContainer)
    put(CoreUiR.color.signal_colorTertiary, scheme.tertiary)
    put(CoreUiR.color.signal_colorOnTertiary, scheme.onTertiary)
    put(CoreUiR.color.signal_colorTertiaryContainer, scheme.tertiaryContainer)
    put(CoreUiR.color.signal_colorOnTertiaryContainer, scheme.onTertiaryContainer)
    put(CoreUiR.color.signal_colorSurface, scheme.surface)
    put(CoreUiR.color.signal_colorOnSurface, scheme.onSurface)
    put(CoreUiR.color.signal_colorSurfaceVariant, scheme.surfaceVariant)
    put(CoreUiR.color.signal_colorOnSurfaceVariant, scheme.onSurfaceVariant)
    put(CoreUiR.color.signal_colorBackground, scheme.background)
    put(CoreUiR.color.signal_colorOnBackground, scheme.onBackground)
    put(CoreUiR.color.signal_colorError, scheme.error)
    put(CoreUiR.color.signal_colorOnError, scheme.onError)
    put(CoreUiR.color.signal_colorErrorContainer, scheme.errorContainer)
    put(CoreUiR.color.signal_colorOnErrorContainer, scheme.onErrorContainer)
    put(CoreUiR.color.signal_colorOutline, scheme.outline)
    put(CoreUiR.color.signal_colorOutlineVariant, scheme.outlineVariant)
    put(CoreUiR.color.signal_colorInverseSurface, scheme.inverseSurface)
    put(CoreUiR.color.signal_colorInverseOnSurface, scheme.inverseOnSurface)
    put(CoreUiR.color.signal_colorInversePrimary, scheme.inversePrimary)
    put(CoreUiR.color.signal_colorScrim, scheme.scrim)
    put(CoreUiR.color.signal_colorSurfaceDim, scheme.surfaceDim)
    put(CoreUiR.color.signal_colorSurfaceBright, scheme.surfaceBright)
    put(CoreUiR.color.signal_colorSurfaceContainerLowest, scheme.surfaceContainerLowest)
    put(CoreUiR.color.signal_colorSurfaceContainerLow, scheme.surfaceContainerLow)
    put(CoreUiR.color.signal_colorSurfaceContainer, scheme.surfaceContainer)
    put(CoreUiR.color.signal_colorSurfaceContainerHigh, scheme.surfaceContainerHigh)
    put(CoreUiR.color.signal_colorSurfaceContainerHighest, scheme.surfaceContainerHighest)
    put(CoreUiR.color.signal_colorPrimaryFixed, scheme.primaryFixed)
    put(CoreUiR.color.signal_colorPrimaryFixedDim, scheme.primaryFixedDim)
    put(CoreUiR.color.signal_colorOnPrimaryFixed, scheme.onPrimaryFixed)
    put(CoreUiR.color.signal_colorOnPrimaryFixedVariant, scheme.onPrimaryFixedVariant)
    put(CoreUiR.color.signal_colorSecondaryFixed, scheme.secondaryFixed)
    put(CoreUiR.color.signal_colorSecondaryFixedDim, scheme.secondaryFixedDim)
    put(CoreUiR.color.signal_colorOnSecondaryFixed, scheme.onSecondaryFixed)
    put(CoreUiR.color.signal_colorOnSecondaryFixedVariant, scheme.onSecondaryFixedVariant)
    put(CoreUiR.color.signal_colorTertiaryFixed, scheme.tertiaryFixed)
    put(CoreUiR.color.signal_colorTertiaryFixedDim, scheme.tertiaryFixedDim)
    put(CoreUiR.color.signal_colorOnTertiaryFixed, scheme.onTertiaryFixed)
    put(CoreUiR.color.signal_colorOnTertiaryFixedVariant, scheme.onTertiaryFixedVariant)
    put(CoreUiR.color.signal_colorOnSurfaceInverse, scheme.inverseOnSurface)
    put(CoreUiR.color.signal_colorErrorInverse, scheme.error)
    put(CoreUiR.color.signal_colorErrorContainerInverse, scheme.errorContainer)

    put(CoreUiR.color.signal_colorSurface1, scheme.surfaceContainerLow)
    put(CoreUiR.color.signal_colorSurface2, scheme.surfaceContainer)
    put(CoreUiR.color.signal_colorSurface3, scheme.surfaceContainerHigh)
    put(CoreUiR.color.signal_colorSurface4, scheme.surfaceContainerHighest)
    put(CoreUiR.color.signal_colorSurface5, if (isDark) scheme.surfaceBright else scheme.surfaceDim)
    put(CoreUiR.color.signal_colorSurfaceVariantFill, if (isDark) scheme.onSurface.copy(alpha = 0.2f) else scheme.surface.copy(alpha = 0.8f))
    put(CoreUiR.color.signal_colorOnSurfaceVariant1, scheme.outlineVariant)
    put(CoreUiR.color.signal_colorSurfaceVariant_16_no_alpha, scheme.surfaceVariant)
    put(CoreUiR.color.signal_colorSurfaceVariant_32_no_alpha, scheme.outlineVariant)

    put(CoreUiR.color.signal_light_colorPrimary, lightScheme.primary)
    put(CoreUiR.color.signal_light_colorOnPrimary, lightScheme.onPrimary)
    put(CoreUiR.color.signal_light_colorPrimaryContainer, lightScheme.primaryContainer)
    put(CoreUiR.color.signal_light_colorOnPrimaryContainer, lightScheme.onPrimaryContainer)
    put(CoreUiR.color.signal_light_colorSecondary, lightScheme.secondary)
    put(CoreUiR.color.signal_light_colorOnSecondary, lightScheme.onSecondary)
    put(CoreUiR.color.signal_light_colorSecondaryContainer, lightScheme.secondaryContainer)
    put(CoreUiR.color.signal_light_colorOnSecondaryContainer, lightScheme.onSecondaryContainer)
    put(CoreUiR.color.signal_light_colorTertiary, lightScheme.tertiary)
    put(CoreUiR.color.signal_light_colorOnTertiary, lightScheme.onTertiary)
    put(CoreUiR.color.signal_light_colorTertiaryContainer, lightScheme.tertiaryContainer)
    put(CoreUiR.color.signal_light_colorOnTertiaryContainer, lightScheme.onTertiaryContainer)
    put(CoreUiR.color.signal_light_colorSurface, lightScheme.surface)
    put(CoreUiR.color.signal_light_colorOnSurface, lightScheme.onSurface)
    put(CoreUiR.color.signal_light_colorSurfaceVariant, lightScheme.surfaceVariant)
    put(CoreUiR.color.signal_light_colorOnSurfaceVariant, lightScheme.onSurfaceVariant)
    put(CoreUiR.color.signal_light_colorBackground, lightScheme.background)
    put(CoreUiR.color.signal_light_colorOnBackground, lightScheme.onBackground)
    put(CoreUiR.color.signal_light_colorError, lightScheme.error)
    put(CoreUiR.color.signal_light_colorOnError, lightScheme.onError)
    put(CoreUiR.color.signal_light_colorErrorContainer, lightScheme.errorContainer)
    put(CoreUiR.color.signal_light_colorOnErrorContainer, lightScheme.onErrorContainer)
    put(CoreUiR.color.signal_light_colorOutline, lightScheme.outline)
    put(CoreUiR.color.signal_light_colorOutlineVariant, lightScheme.outlineVariant)
    put(CoreUiR.color.signal_light_colorInverseSurface, lightScheme.inverseSurface)
    put(CoreUiR.color.signal_light_colorInverseOnSurface, lightScheme.inverseOnSurface)
    put(CoreUiR.color.signal_light_colorInversePrimary, lightScheme.inversePrimary)
    put(CoreUiR.color.signal_light_colorScrim, lightScheme.scrim)
    put(CoreUiR.color.signal_light_colorSurfaceDim, lightScheme.surfaceDim)
    put(CoreUiR.color.signal_light_colorSurfaceBright, lightScheme.surfaceBright)
    put(CoreUiR.color.signal_light_colorSurfaceContainerLowest, lightScheme.surfaceContainerLowest)
    put(CoreUiR.color.signal_light_colorSurfaceContainerLow, lightScheme.surfaceContainerLow)
    put(CoreUiR.color.signal_light_colorSurfaceContainer, lightScheme.surfaceContainer)
    put(CoreUiR.color.signal_light_colorSurfaceContainerHigh, lightScheme.surfaceContainerHigh)
    put(CoreUiR.color.signal_light_colorSurfaceContainerHighest, lightScheme.surfaceContainerHighest)
    put(CoreUiR.color.signal_light_colorPrimaryFixed, lightScheme.primaryFixed)
    put(CoreUiR.color.signal_light_colorPrimaryFixedDim, lightScheme.primaryFixedDim)
    put(CoreUiR.color.signal_light_colorOnPrimaryFixed, lightScheme.onPrimaryFixed)
    put(CoreUiR.color.signal_light_colorOnPrimaryFixedVariant, lightScheme.onPrimaryFixedVariant)
    put(CoreUiR.color.signal_light_colorSecondaryFixed, lightScheme.secondaryFixed)
    put(CoreUiR.color.signal_light_colorSecondaryFixedDim, lightScheme.secondaryFixedDim)
    put(CoreUiR.color.signal_light_colorOnSecondaryFixed, lightScheme.onSecondaryFixed)
    put(CoreUiR.color.signal_light_colorOnSecondaryFixedVariant, lightScheme.onSecondaryFixedVariant)
    put(CoreUiR.color.signal_light_colorTertiaryFixed, lightScheme.tertiaryFixed)
    put(CoreUiR.color.signal_light_colorTertiaryFixedDim, lightScheme.tertiaryFixedDim)
    put(CoreUiR.color.signal_light_colorOnTertiaryFixed, lightScheme.onTertiaryFixed)
    put(CoreUiR.color.signal_light_colorOnTertiaryFixedVariant, lightScheme.onTertiaryFixedVariant)
    put(CoreUiR.color.signal_dark_colorPrimary, darkScheme.primary)
    put(CoreUiR.color.signal_dark_colorOnPrimary, darkScheme.onPrimary)
    put(CoreUiR.color.signal_dark_colorPrimaryContainer, darkScheme.primaryContainer)
    put(CoreUiR.color.signal_dark_colorOnPrimaryContainer, darkScheme.onPrimaryContainer)
    put(CoreUiR.color.signal_dark_colorSecondary, darkScheme.secondary)
    put(CoreUiR.color.signal_dark_colorOnSecondary, darkScheme.onSecondary)
    put(CoreUiR.color.signal_dark_colorSecondaryContainer, darkScheme.secondaryContainer)
    put(CoreUiR.color.signal_dark_colorOnSecondaryContainer, darkScheme.onSecondaryContainer)
    put(CoreUiR.color.signal_dark_colorTertiary, darkScheme.tertiary)
    put(CoreUiR.color.signal_dark_colorOnTertiary, darkScheme.onTertiary)
    put(CoreUiR.color.signal_dark_colorTertiaryContainer, darkScheme.tertiaryContainer)
    put(CoreUiR.color.signal_dark_colorOnTertiaryContainer, darkScheme.onTertiaryContainer)
    put(CoreUiR.color.signal_dark_colorSurface, darkScheme.surface)
    put(CoreUiR.color.signal_dark_colorOnSurface, darkScheme.onSurface)
    put(CoreUiR.color.signal_dark_colorSurfaceVariant, darkScheme.surfaceVariant)
    put(CoreUiR.color.signal_dark_colorOnSurfaceVariant, darkScheme.onSurfaceVariant)
    put(CoreUiR.color.signal_dark_colorBackground, darkScheme.background)
    put(CoreUiR.color.signal_dark_colorOnBackground, darkScheme.onBackground)
    put(CoreUiR.color.signal_dark_colorError, darkScheme.error)
    put(CoreUiR.color.signal_dark_colorOnError, darkScheme.onError)
    put(CoreUiR.color.signal_dark_colorErrorContainer, darkScheme.errorContainer)
    put(CoreUiR.color.signal_dark_colorOnErrorContainer, darkScheme.onErrorContainer)
    put(CoreUiR.color.signal_dark_colorOutline, darkScheme.outline)
    put(CoreUiR.color.signal_dark_colorOutlineVariant, darkScheme.outlineVariant)
    put(CoreUiR.color.signal_dark_colorInverseSurface, darkScheme.inverseSurface)
    put(CoreUiR.color.signal_dark_colorInverseOnSurface, darkScheme.inverseOnSurface)
    put(CoreUiR.color.signal_dark_colorInversePrimary, darkScheme.inversePrimary)
    put(CoreUiR.color.signal_dark_colorScrim, darkScheme.scrim)
    put(CoreUiR.color.signal_dark_colorSurfaceDim, darkScheme.surfaceDim)
    put(CoreUiR.color.signal_dark_colorSurfaceBright, darkScheme.surfaceBright)
    put(CoreUiR.color.signal_dark_colorSurfaceContainerLowest, darkScheme.surfaceContainerLowest)
    put(CoreUiR.color.signal_dark_colorSurfaceContainerLow, darkScheme.surfaceContainerLow)
    put(CoreUiR.color.signal_dark_colorSurfaceContainer, darkScheme.surfaceContainer)
    put(CoreUiR.color.signal_dark_colorSurfaceContainerHigh, darkScheme.surfaceContainerHigh)
    put(CoreUiR.color.signal_dark_colorSurfaceContainerHighest, darkScheme.surfaceContainerHighest)
    put(CoreUiR.color.signal_dark_colorPrimaryFixed, darkScheme.primaryFixed)
    put(CoreUiR.color.signal_dark_colorPrimaryFixedDim, darkScheme.primaryFixedDim)
    put(CoreUiR.color.signal_dark_colorOnPrimaryFixed, darkScheme.onPrimaryFixed)
    put(CoreUiR.color.signal_dark_colorOnPrimaryFixedVariant, darkScheme.onPrimaryFixedVariant)
    put(CoreUiR.color.signal_dark_colorSecondaryFixed, darkScheme.secondaryFixed)
    put(CoreUiR.color.signal_dark_colorSecondaryFixedDim, darkScheme.secondaryFixedDim)
    put(CoreUiR.color.signal_dark_colorOnSecondaryFixed, darkScheme.onSecondaryFixed)
    put(CoreUiR.color.signal_dark_colorOnSecondaryFixedVariant, darkScheme.onSecondaryFixedVariant)
    put(CoreUiR.color.signal_dark_colorTertiaryFixed, darkScheme.tertiaryFixed)
    put(CoreUiR.color.signal_dark_colorTertiaryFixedDim, darkScheme.tertiaryFixedDim)
    put(CoreUiR.color.signal_dark_colorOnTertiaryFixed, darkScheme.onTertiaryFixed)
    put(CoreUiR.color.signal_dark_colorOnTertiaryFixedVariant, darkScheme.onTertiaryFixedVariant)
    put(CoreUiR.color.signal_light_colorSurface1, lightScheme.surfaceContainerLow)
    put(CoreUiR.color.signal_light_colorSurface2, lightScheme.surfaceContainer)
    put(CoreUiR.color.signal_light_colorSurface3, lightScheme.surfaceContainerHigh)
    put(CoreUiR.color.signal_light_colorSurface4, lightScheme.surfaceContainerHighest)
    put(CoreUiR.color.signal_light_colorSurface5, lightScheme.surfaceDim)
    put(CoreUiR.color.signal_light_colorSurfaceVariantFill, lightScheme.surface.copy(alpha = 0.8f))
    put(CoreUiR.color.signal_light_colorOnSurfaceVariant1, lightScheme.outlineVariant)
    put(CoreUiR.color.signal_dark_colorSurface1, darkScheme.surfaceContainerLow)
    put(CoreUiR.color.signal_dark_colorSurface2, darkScheme.surfaceContainer)
    put(CoreUiR.color.signal_dark_colorSurface3, darkScheme.surfaceContainerHigh)
    put(CoreUiR.color.signal_dark_colorSurface4, darkScheme.surfaceContainerHighest)
    put(CoreUiR.color.signal_dark_colorSurface5, darkScheme.surfaceBright)
    put(CoreUiR.color.signal_dark_colorSurfaceVariantFill, darkScheme.onSurface.copy(alpha = 0.2f))
    put(CoreUiR.color.signal_dark_colorOnSurfaceVariant1, darkScheme.outlineVariant)

    putAlpha(CoreUiR.color.signal_colorSecondaryContainer_12, scheme.secondaryContainer, 0x1F)
    putAlpha(CoreUiR.color.signal_colorSurface_60, scheme.surface, 0x99)
    putAlpha(CoreUiR.color.signal_colorSurfaceVariant_38, scheme.surfaceVariant, 0x61)
    putAlpha(CoreUiR.color.signal_colorSurfaceVariant_64, scheme.surfaceVariant, 0xA3)
    putAlpha(CoreUiR.color.signal_colorOnSurface_8, scheme.onSurface, 0x14)
    putAlpha(CoreUiR.color.signal_colorOnSurface_12, scheme.onSurface, 0x1F)
    putAlpha(CoreUiR.color.signal_colorOnSurface_50, scheme.onSurface, 0x80)
    putAlpha(CoreUiR.color.signal_colorOnSurfaceVariant_60, scheme.onSurfaceVariant, 0x99)
    putAlpha(CoreUiR.color.signal_colorOnBackground_60, scheme.onBackground, 0x99)
    putAlpha(CoreUiR.color.signal_colorOutline_38, scheme.outline, 0x61)
    putAlpha(CoreUiR.color.signal_colorBackground_0, scheme.background, 0x00)

    put(CoreUiR.color.core_ultramarine, scheme.primary)
    put(CoreUiR.color.core_ultramarine_light, scheme.primary)
    put(CoreUiR.color.core_ultramarine_dark, scheme.primary)
    put(CoreUiR.color.core_ultramarine_icon, scheme.primary)
    putAlpha(CoreUiR.color.core_ultramarine_33, scheme.primary, 0x55)
    putAlpha(CoreUiR.color.core_ultramarine_50, scheme.primary, 0x80)
    put(CoreUiR.color.signal_accent_primary, scheme.primary)

    return overrides
  }
}
