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
import com.tawakkul.core.audio.RecitationFollow
import com.tawakkul.core.audio.RecitationService
import com.tawakkul.core.data.IqamaUpdates
import com.tawakkul.core.data.PlaceRepository
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.feature.player.MobileDataQuestion
import com.tawakkul.feature.player.OfflineSnackbar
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

    private val recitationTaps = Channel<Unit>(Channel.CONFLATED)
    private val recitationRequests = recitationTaps.receiveAsFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) openRecitation(intent)
        setContent {
            TawakkulTheme {
                Box {
                    TawakkulNavDisplay(recitationRequests)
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openRecitation(intent)
    }

    private fun openRecitation(intent: Intent) {
        if (!intent.getBooleanExtra(RecitationService.EXTRA_OPEN_RECITATION, false)) return
        follow.start()
        recitationTaps.trySend(Unit)
    }
}
