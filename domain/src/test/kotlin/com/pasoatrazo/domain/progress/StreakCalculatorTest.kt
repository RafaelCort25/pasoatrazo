package com.pasoatrazo.domain.progress

import com.google.common.truth.Truth.assertThat
import com.pasoatrazo.domain.model.StreakState
import org.junit.Test

class StreakCalculatorTest {

    @Test
    fun `first practice starts a one day streak`() {
        val result = StreakCalculator.record(StreakState(), todayEpochDay = 100L)

        assertThat(result.currentStreak).isEqualTo(1)
        assertThat(result.longestStreak).isEqualTo(1)
        assertThat(result.lastPracticeEpochDay).isEqualTo(100L)
    }

    @Test
    fun `practising twice in one day does not inflate the streak`() {
        val first = StreakCalculator.record(StreakState(), todayEpochDay = 100L)
        val second = StreakCalculator.record(first, todayEpochDay = 100L)

        assertThat(second.currentStreak).isEqualTo(1)
        assertThat(second).isEqualTo(first)
    }

    @Test
    fun `consecutive days increase the streak`() {
        var state = StreakCalculator.record(StreakState(), todayEpochDay = 100L)
        state = StreakCalculator.record(state, todayEpochDay = 101L)
        state = StreakCalculator.record(state, todayEpochDay = 102L)

        assertThat(state.currentStreak).isEqualTo(3)
        assertThat(state.longestStreak).isEqualTo(3)
    }

    @Test
    fun `a gap restarts the streak but keeps the best`() {
        var state = StreakCalculator.record(StreakState(), todayEpochDay = 100L)
        state = StreakCalculator.record(state, todayEpochDay = 101L)
        state = StreakCalculator.record(state, todayEpochDay = 105L)

        assertThat(state.currentStreak).isEqualTo(1)
        assertThat(state.longestStreak).isEqualTo(2)
    }

    @Test
    fun `streak stays active the day after practice and expires later`() {
        val state = StreakState(currentStreak = 4, longestStreak = 4, lastPracticeEpochDay = 200L)

        assertThat(StreakCalculator.isActive(state, todayEpochDay = 200L)).isTrue()
        assertThat(StreakCalculator.isActive(state, todayEpochDay = 201L)).isTrue()
        assertThat(StreakCalculator.isActive(state, todayEpochDay = 202L)).isFalse()
    }

    @Test
    fun `display streak hides an expired streak without losing the record`() {
        val state = StreakState(currentStreak = 9, longestStreak = 12, lastPracticeEpochDay = 300L)

        assertThat(StreakCalculator.displayStreak(state, todayEpochDay = 300L)).isEqualTo(9)
        assertThat(StreakCalculator.displayStreak(state, todayEpochDay = 310L)).isEqualTo(0)
        assertThat(state.longestStreak).isEqualTo(12)
    }

    @Test
    fun `epoch day uses the local offset`() {
        val noonUtc = 86_400_000L * 10 + 43_200_000L

        // Noon UTC is still day 10 at -12h, and already day 11 at +14h.
        assertThat(EpochDays.fromLocalMillis(noonUtc, zoneOffsetMillis = 0)).isEqualTo(10L)
        assertThat(EpochDays.fromLocalMillis(noonUtc, zoneOffsetMillis = -12 * 3_600_000)).isEqualTo(10L)
        assertThat(EpochDays.fromLocalMillis(noonUtc, zoneOffsetMillis = 14 * 3_600_000)).isEqualTo(11L)
    }
}
