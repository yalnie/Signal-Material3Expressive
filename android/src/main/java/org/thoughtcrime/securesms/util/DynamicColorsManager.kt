package org.thoughtcrime.securesms.util

import android.app.Activity
import android.app.Application
import android.os.Build
import android.os.Bundle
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

object DynamicColorsManager {

  private val _dynamicColorsEnabled = MutableStateFlow(false)
  val dynamicColorsEnabled: StateFlow<Boolean> = _dynamicColorsEnabled.asStateFlow()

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
      return scheme.primary.toArgb()
    }

    return if (isDark) 0xFFD0BCFF.toInt() else 0xFF6750A4.toInt()
  }

  @JvmStatic
  fun setDynamicColorsEnabled(enabled: Boolean) {
    SignalStore.settings.isDynamicColorsEnabled = enabled
    _dynamicColorsEnabled.value = enabled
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

      override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
      override fun onActivityStarted(activity: Activity) = Unit
      override fun onActivityResumed(activity: Activity) = Unit
      override fun onActivityPaused(activity: Activity) = Unit
      override fun onActivityStopped(activity: Activity) = Unit
      override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
      override fun onActivityDestroyed(activity: Activity) = Unit
    })
  }

  private fun applySignalColorResources(activity: Activity) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
      return
    }

    val isDark = DynamicTheme.isDarkTheme(activity)
    val scheme = if (isDark) dynamicDarkColorScheme(activity) else dynamicLightColorScheme(activity)
    val overrides = colorResourceOverrides(scheme, isDark)

    SignalColorResourcesLoader.addResourcesLoaderToContext(activity, overrides)
  }

  private fun colorResourceOverrides(scheme: ColorScheme, isDark: Boolean): Map<Int, Int> {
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
