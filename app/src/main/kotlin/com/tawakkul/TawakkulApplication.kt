package com.tawakkul

import android.app.Application
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class TawakkulApplication :
    Application(),
    Configuration.Provider {
    override val workManagerConfiguration = Configuration.Builder().build()
}
