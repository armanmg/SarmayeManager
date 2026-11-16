package ir.sarmaye.manager

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import ir.sarmaye.manager.data.datastore.AppSettings
import ir.sarmaye.manager.data.datastore.SettingsDataStore
import ir.sarmaye.manager.notifications.NotificationHelper
import ir.sarmaye.manager.ui.navigation.SarmayeAppScaffold
import ir.sarmaye.manager.ui.screens.pin.PinScreen
import ir.sarmaye.manager.ui.screens.pin.PinViewModel
import ir.sarmaye.manager.ui.theme.SarmayeTheme
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settingsDataStore: SettingsDataStore

    private val pinViewModel: PinViewModel by viewModels()

    private var deepLinkInvestmentId by mutableStateOf<Long?>(null)
    private var lastBackgroundTimestamp: Long = 0L
    private var autoLockEnabled: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)

        setContent {
            val settings by settingsDataStore.settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettings())
            autoLockEnabled = settings.autoLockEnabled
            val pinState by pinViewModel.uiState.collectAsStateWithLifecycle()

            SarmayeTheme(themeMode = settings.themeMode) {
                if (!pinState.isUnlocked) {
                    PinScreen(
                        uiState = pinState,
                        onDigitClick = pinViewModel::onDigitClick,
                        onBackspace = pinViewModel::onBackspace
                    )
                } else {
                    SarmayeAppScaffold(
                        deepLinkInvestmentId = deepLinkInvestmentId,
                        onDeepLinkHandled = { deepLinkInvestmentId = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    override fun onStop() {
        super.onStop()
        lastBackgroundTimestamp = System.currentTimeMillis()
    }

    override fun onStart() {
        super.onStart()
        if (autoLockEnabled && lastBackgroundTimestamp > 0L) {
            val elapsed = System.currentTimeMillis() - lastBackgroundTimestamp
            if (elapsed >= 60_000L && pinViewModel.uiState.value.isUnlocked) {
                pinViewModel.lock()
            }
        }
    }

    private fun handleIntent(intent: Intent?) {
        val invId = intent?.getLongExtra(NotificationHelper.EXTRA_INVESTMENT_ID, -1L) ?: -1L
        if (invId > 0L) {
            deepLinkInvestmentId = invId
        }
    }
}
