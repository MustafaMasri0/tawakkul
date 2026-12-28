package com.tawakkul.core.model

import java.time.Duration
import java.time.Instant

data class ExpectedAlert(val kind: String, val prayer: Prayer, val at: Instant)

data class AlertArrivals(val expected: Set<ExpectedAlert> = emptySet(), val missed: ExpectedAlert? = null) {
    fun settledAt(now: Instant, phoneStartedAt: Instant): AlertArrivals {
        val overdue = expected.filterTo(mutableSetOf()) { it.at + Patience <= now }
        val lost = overdue.filter { it.at > phoneStartedAt }.maxByOrNull { it.at }
        return AlertArrivals(expected - overdue, lost ?: missed)
    }

    fun expecting(next: Collection<ExpectedAlert>, now: Instant): AlertArrivals =
        copy(expected = expected.filterTo(mutableSetOf()) { it.at <= now } + next)

    fun arrived(alert: ExpectedAlert): AlertArrivals = AlertArrivals(expected - alert)

    fun lost(alert: ExpectedAlert): AlertArrivals = AlertArrivals(expected - alert, missed = alert)

    private companion object {
        val Patience: Duration = Duration.ofMinutes(10)
    }
}
