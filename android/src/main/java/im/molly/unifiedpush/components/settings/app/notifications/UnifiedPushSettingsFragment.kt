package im.molly.unifiedpush.components.settings.app.notifications

import androidx.compose.runtime.Composable
import org.signal.core.ui.compose.ComposeFragment

class UnifiedPushSettingsFragment : ComposeFragment() {
  @Composable
  override fun FragmentContent() {
    UnifiedPushSettingsEntry(onNavigateBack = { requireActivity().onBackPressedDispatcher.onBackPressed() })
  }
}
