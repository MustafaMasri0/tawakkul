package com.tawakkul.core.testing

import com.tawakkul.core.audio.Connection
import com.tawakkul.core.audio.NetworkMonitor
import kotlinx.coroutines.flow.MutableStateFlow

class FakeNetworkMonitor(connection: Connection = Connection.Unlimited) : NetworkMonitor {
    override val connection = MutableStateFlow(connection)
}
