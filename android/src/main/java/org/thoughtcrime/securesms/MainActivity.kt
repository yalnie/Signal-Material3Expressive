package org.thoughtcrime.securesms

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import org.signal.expressive.SignalExpressiveApp

/**
 * Signal Android shell. Hosts the shared Kotlin Multiplatform Compose UI from `:common`
 * (same structure as the nwc-app / Bifrost Android entry points).
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SignalExpressiveApp()
        }
    }
}
