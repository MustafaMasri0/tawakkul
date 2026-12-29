package com.tawakkul

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.tawakkul.core.alarms.health.AlertHealth
import com.tawakkul.core.alarms.notify.EXTRA_OFFERED_ADHKAR
import com.tawakkul.core.alarms.notify.EXTRA_OPEN_PRAYER_TIMES
import com.tawakkul.core.alarms.notify.EXTRA_OPEN_READER
import com.tawakkul.core.audio.RecitationFollow
import com.tawakkul.core.audio.RecitationService
import com.tawakkul.core.data.AdhkarSettingsRepository
import com.tawakkul.core.data.IqamaUpdates
import com.tawakkul.core.data.PlaceRepository
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.feature.player.MobileDataQuestion
import com.tawakkul.feature.player.OfflineSnackbar
import com.tawakkul.navigation.Opening
import com.tawakkul.navigation.TawakkulNavDisplay
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    @Inject
    lateinit var follow: RecitationFollow

    @Inject
    lateinit var places: PlaceRepository

    @Inject
    lateinit var iqamaUpdates: IqamaUpdates

    @Inject
    lateinit var adhkarSettings: AdhkarSettingsRepository

    @Inject
    lateinit var alertHealth: AlertHealth

    private val notificationTaps = Channel<Opening>(Channel.CONFLATED)
    private val openings = notificationTaps.receiveAsFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) open(intent)
        setContent {
            TawakkulTheme {
                Box {
                    TawakkulNavDisplay(openings)
                    OfflineSnackbar(Modifier.align(Alignment.BottomCenter))
                }
                MobileDataQuestion()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch { places.followThePhone() }
        lifecycleScope.launch(Dispatchers.Default) { iqamaUpdates.keepFresh() }
    }

    override fun onResume() {
        super.onResume()
        alertHealth.lookAgain()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        open(intent)
    }

    private fun open(intent: Intent) {
        val opensRecitation = intent.getBooleanExtra(RecitationService.EXTRA_OPEN_RECITATION, false)
        if (opensRecitation) follow.start()
        intent.getStringArrayExtra(EXTRA_OFFERED_ADHKAR)?.let(::offerAgain)
        if (opensRecitation || intent.getBooleanExtra(EXTRA_OPEN_READER, false)) {
            notificationTaps.trySend(Opening.Reader)
        } else if (intent.getBooleanExtra(EXTRA_OPEN_PRAYER_TIMES, false)) {
            notificationTaps.trySend(Opening.PrayerTimes)
        }
    }

    private fun offerAgain(sets: Array<String>) {
        lifecycleScope.launch {
            adhkarSettings.update { it.copy(closed = it.closed.filterKeys { set -> set.name !in sets }) }
        }
    }
}
