package org.thoughtcrime.securesms.components.settings.app.subscription.donate

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.signal.core.ui.compose.theme.SignalTheme
import org.signal.donations.InAppPaymentType
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.databinding.DonationPillToggleBinding
import org.thoughtcrime.securesms.util.adapter.mapping.BindingFactory
import org.thoughtcrime.securesms.util.adapter.mapping.BindingViewHolder
import org.thoughtcrime.securesms.util.adapter.mapping.MappingAdapter
import org.thoughtcrime.securesms.util.adapter.mapping.MappingModel

object DonationPillToggle {

  fun register(mappingAdapter: MappingAdapter) {
    mappingAdapter.registerFactory(Model::class.java, BindingFactory(::ViewHolder, DonationPillToggleBinding::inflate))
  }

  class Model(
    val selected: InAppPaymentType,
    val onClick: () -> Unit
  ) : MappingModel<Model> {
    override fun areItemsTheSame(newItem: Model): Boolean = true

    override fun areContentsTheSame(newItem: Model): Boolean {
      return selected == newItem.selected
    }
  }

  private class ViewHolder(binding: DonationPillToggleBinding) : BindingViewHolder<Model, DonationPillToggleBinding>(binding) {
    private var selected by mutableStateOf(InAppPaymentType.ONE_TIME_DONATION)
    private var onClick: () -> Unit = {}

    init {
      binding.donationPillToggle.setContent {
        SignalTheme {
          val options = listOf(
            InAppPaymentType.ONE_TIME_DONATION to R.string.DonationPillToggle__one_time,
            InAppPaymentType.RECURRING_DONATION to R.string.DonationPillToggle__monthly
          )

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
          ) {
            SingleChoiceSegmentedButtonRow {
              options.forEachIndexed { index, (type, labelRes) ->
                SegmentedButton(
                  shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                  onClick = {
                    if (selected != type) {
                      onClick()
                    }
                  },
                  selected = selected == type
                ) {
                  Text(stringResource(labelRes))
                }
              }
            }
          }
        }
      }
    }

    override fun bind(model: Model) {
      selected = model.selected
      onClick = model.onClick
    }
  }
}
