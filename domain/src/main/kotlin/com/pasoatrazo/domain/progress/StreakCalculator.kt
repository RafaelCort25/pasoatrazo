package com.pasoatrazo.domain.progress

import com.pasoatrazo.domain.model.StreakState
import kotlin.math.max

/**
 * Local-day helpers.
 *
 * `java.time` is avoided on purpose: minSdk is 24 and the domain module must stay free of Android
 * and desugaring concerns, so days are plain arithmetic over epoch millis plus the device offset.
 */
object EpochDays {
    const val MILLIS_PER_DAY = 86_400_000L

    fun fromLocalMillis(epochMillis: Long, zoneOffsetMillis: Int): Long =
        Math.floorDiv(epochMillis + zoneOffsetMillis, MILLIS_PER_DAY)
}

/**
 * Streaks are computed from the last day that was practised, never from a timer, so the value
 * survives being offline, changing time zones or the app being closed for weeks.
 */
object StreakCalculator {

    fun record(state: StreakState, todayEpochDay: Long): StreakState = when {
        state.lastPracticeEpochDay == null ->
            state.copy(currentStreak = 1, longestStreak = max(1, state.longestStreak), lastPracticeEpochDay = todayEpochDay)

        state.lastPracticeEpochDay == todayEpochDay -> state

        state.lastPracticeEpochDay == todayEpochDay - 1 -> {
            val current = state.currentStreak + 1
            state.copy(
                currentStreak = current,
                longestStreak = max(current, state.longestStreak),
                lastPracticeEpochDay = todayEpochDay,
            )
        }

        // A gap of two or more days restarts the streak but keeps the historical best.
        else -> state.copy(currentStreak = 1, lastPracticeEpochDay = todayEpochDay)
    }

    /** True when the streak is still alive today: practised today or yesterday. */
    fun isActive(state: StreakState, todayEpochDay: Long): Boolean {
        val last = state.lastPracticeEpochDay ?: return false
        return last == todayEpochDay || last == todayEpochDay - 1
    }

    /** Value to display: a stale streak shows as 0 even though the stored best is kept. */
    fun displayStreak(state: StreakState, todayEpochDay: Long): Int =
        if (isActive(state, todayEpochDay)) state.currentStreak else 0
}
