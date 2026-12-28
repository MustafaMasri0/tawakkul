package com.tawakkul.core.model

import java.time.Duration
import java.time.Instant

data class ExpectedAlert(val kind: String, val prayer: Prayer, val at: Instant) {
    fun isLike(other: ExpectedAlert) = kind == other.kind && prayer == other.prayer
}

data class AlertArrivals(val expected: Set<ExpectedAlert> = emptySet(), val missed: Set<ExpectedAlert> = emptySet()) {
    val lastMissed: ExpectedAlert? get() = missed.maxByOrNull { it.at }

    fun settledAt(now: Instant, phoneStartedAt: Instant): AlertArrivals {
        val overdue = expected.filterTo(mutableSetOf()) { it.at + Patience <= now }
        return overdue.filter { it.at > phoneStartedAt }
            .fold(copy(expected = expected - overdue), AlertArrivals::lost)
    }

    fun expecting(next: Collection<ExpectedAlert>, now: Instant) = AlertArrivals(
        expected = expected.filterTo(mutableSetOf()) { it.at <= now } + next,
        missed = missed.filterTo(mutableSetOf()) { alert -> next.any(alert::isLike) },
    )

    fun arrived(alert: ExpectedAlert) = AlertArrivals(
        expected = expected.filterNotTo(mutableSetOf()) { it.isLike(alert) && it.at <= alert.at },
        missed = missed.filterNotTo(mutableSetOf(), alert::isLike),
    )

    fun lost(alert: ExpectedAlert): AlertArrivals = arrived(alert).run { copy(missed = missed + alert) }

    private companion object {
        val Patience: Duration = Duration.ofMinutes(10)
    }
}
