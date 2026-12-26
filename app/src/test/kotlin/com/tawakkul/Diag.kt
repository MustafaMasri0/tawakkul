package com.tawakkul

import android.os.Looper
import android.os.SystemClock
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.media3.common.Player
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowLooper

object Diag {
    fun dump(compose: ComposeTestRule, player: Player?, waitingFor: String) {
        val out = StringBuilder("DIAG52 BEGIN waitingFor=$waitingFor uptime=${SystemClock.uptimeMillis()}\n")
        runCatching {
            out.append(
                "DIAG52 player state=${player?.playbackState} pwr=${player?.playWhenReady} " +
                    "idx=${player?.currentMediaItemIndex} count=${player?.mediaItemCount} " +
                    "pos=${player?.currentPosition} buffered=${player?.bufferedPosition} " +
                    "supp=${player?.playbackSuppressionReason} loading=${player?.isLoading} err=${player?.playerError}\n",
            )
        }.onFailure { out.append("DIAG52 player failed $it\n") }
        runCatching {
            compose.onAllNodes(isRoot()).fetchSemanticsNodes(atLeastOneRootRequired = false).forEach { root ->
                fun walk(node: androidx.compose.ui.semantics.SemanticsNode, depth: Int) {
                    val cd = node.config.getOrNull(SemanticsProperties.ContentDescription)
                    val text = node.config.getOrNull(SemanticsProperties.Text)
                    if (cd != null || text != null) out.append("DIAG52 node ${"  ".repeat(depth)}cd=$cd text=$text\n")
                    node.children.forEach { walk(it, depth + 1) }
                }
                walk(root, 0)
            }
        }.onFailure { out.append("DIAG52 nodes failed $it\n") }
        runCatching {
            ShadowLooper.getAllLoopers().forEach { looper ->
                val shadow = shadowOf(looper)
                val next = runCatching { shadow.nextScheduledTaskTime }.getOrNull()
                val idle = runCatching { looper.queue.isIdle }.getOrNull()
                out.append(
                    "DIAG52 looper ${looper.thread.name} main=${looper == Looper.getMainLooper()} " +
                        "next=$next idle=$idle alive=${looper.thread.isAlive} state=${looper.thread.state}\n",
                )
            }
        }.onFailure { out.append("DIAG52 loopers failed $it\n") }
        Thread.getAllStackTraces().forEach { (thread, stack) ->
            out.append("DIAG52 thread ${thread.name} ${thread.state}\n")
            stack.take(14).forEach { out.append("DIAG52     at $it\n") }
        }
        out.append("DIAG52 END\n")
        System.out.println(out)
        System.err.println(out)
    }
}
