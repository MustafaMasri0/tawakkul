package com.tawakkul.benchmarks

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PageTurnBenchmark {
    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun turnPages() = rule.measureRepeated(
        packageName = PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.Partial(),
        iterations = ITERATIONS,
        startupMode = StartupMode.WARM,
        setupBlock = {
            pressHome()
            startActivityAndWait()
        },
    ) {
        val width = device.displayWidth
        val y = device.displayHeight / 2
        repeat(TURNS) {
            device.swipe(width / SWIPE_EDGE, y, width - width / SWIPE_EDGE, y, SWIPE_STEPS)
            device.waitForIdle()
        }
    }

    @Test
    fun coldStartOntoThePage() = rule.measureRepeated(
        packageName = PACKAGE,
        metrics = listOf(StartupTimingMetric()),
        compilationMode = CompilationMode.Partial(),
        iterations = ITERATIONS,
        startupMode = StartupMode.COLD,
        setupBlock = { pressHome() },
    ) {
        startActivityAndWait()
    }

    private companion object {
        const val PACKAGE = "com.tawakkul.tawakkul"
        const val ITERATIONS = 5
        const val TURNS = 6
        const val SWIPE_EDGE = 6
        const val SWIPE_STEPS = 12
    }
}
