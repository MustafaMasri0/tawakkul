package com.tawakkul.benchmarks

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.ExperimentalMetricApi
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.TraceSectionMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalMetricApi::class)
@RunWith(AndroidJUnit4::class)
class SearchBenchmark {
    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun searchTheArabicTextAndTheTranslation() = rule.measureRepeated(
        packageName = PACKAGE,
        metrics = listOf(TraceSectionMetric(SECTION, TraceSectionMetric.Mode.Sum)),
        compilationMode = CompilationMode.Partial(),
        iterations = ITERATIONS,
        startupMode = StartupMode.WARM,
        setupBlock = {
            pressHome()
            startActivityAndWait()
            device.wait(Until.findObject(By.desc(SEARCH_BUTTON)), TIMEOUT_MILLIS)?.click()
            device.wait(Until.findObject(By.focused(true)), TIMEOUT_MILLIS)
        },
    ) {
        QUERIES.forEach { query ->
            device.findObject(By.focused(true)).text = query
            device.wait(Until.hasObject(By.textContains(PAGE_LABEL)), TIMEOUT_MILLIS)
            device.waitForIdle()
        }
    }

    private companion object {
        const val PACKAGE = "com.tawakkul.tawakkul"
        const val SECTION = "QuranSearch"
        const val SEARCH_BUTTON = "Search"
        const val PAGE_LABEL = "Page "
        const val ITERATIONS = 5
        const val TIMEOUT_MILLIS = 5_000L
        val QUERIES = listOf("الصلاة", "رحم", "الله", "mercy", "allah")
    }
}
