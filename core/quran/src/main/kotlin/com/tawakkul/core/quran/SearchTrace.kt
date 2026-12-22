package com.tawakkul.core.quran

import android.os.Build
import android.os.Trace
import java.util.concurrent.atomic.AtomicInteger

internal object SearchTrace {
    private const val SECTION = "QuranSearch"
    private val nextCookie = AtomicInteger()

    suspend fun <T> traced(block: suspend () -> T): T {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return block()
        val cookie = nextCookie.getAndIncrement()
        Trace.beginAsyncSection(SECTION, cookie)
        try {
            return block()
        } finally {
            Trace.endAsyncSection(SECTION, cookie)
        }
    }
}
