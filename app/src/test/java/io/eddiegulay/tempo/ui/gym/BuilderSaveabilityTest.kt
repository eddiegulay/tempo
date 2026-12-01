package io.eddiegulay.tempo.ui.gym

import io.eddiegulay.tempo.gym.DEFAULT_TIME_CAP_SECONDS
import io.eddiegulay.tempo.gym.Engine
import io.eddiegulay.tempo.gym.Measure
import io.eddiegulay.tempo.gym.RoutineDraft
import io.eddiegulay.tempo.gym.StationDraft
import io.eddiegulay.tempo.gym.ascendingRoundsBound
import io.eddiegulay.tempo.gym.canSave
import io.eddiegulay.tempo.gym.migrateDraft
import io.eddiegulay.tempo.gym.storableDraft
import io.eddiegulay.tempo.gym.timeCapOptions
import io.eddiegulay.tempo.i18n.StringsEn
import io.eddiegulay.tempo.i18n.StringsJa
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * "Every engine the builder offers can be saved." The store cannot run on the JVM, so its two
 * `routine_version` CHECKs that the builder used to trip are restated here (Schema.kt:113–114), and
 * `canSave` must agree with them: 保存 enabled means the write will be accepted.
 */
class BuilderSaveabilityTest {

    private fun satisfiesVersionChecks(d: RoutineDraft): Boolean =
        (d.rounds != null || d.timeCapSeconds != null) &&
            ((d.engine == Engine.FIXED_SETS) == (d.progressionProgramId != null))

    private val pace: (String) -> Double? = { 4.0 }

    private fun authored(program: String? = null) = RoutineDraft(
        routineId = null,
        name = "mine",
        engine = Engine.INTERVAL_CIRCUIT,
        stations = listOf(StationDraft("burpee", Measure.REPS, 10, null)),
        rounds = 3,
        timeCapSeconds = null,
        intervalSeconds = null,
        restBetweenStations = 15,
        restBetweenRounds = 60,
        prepareSeconds = 5,
        progressionProgramId = program,
    )

    @Test
    fun `every engine offered on a new routine saves`() {
        val draft = authored()
        for (engine in engineChoicesFor(draft)) {
            val migrated = migrateDraft(draft, engine, StringsJa).draft
            assertTrue("$engine should be saveable", canSave(migrated))
            assertTrue("$engine breaks a CHECK", satisfiesVersionChecks(storableDraft(migrated, pace)))
        }
    }

    @Test
    fun `段階 is not offered on a routine with no program`() {
        assertFalse(Engine.FIXED_SETS in engineChoicesFor(authored()))
        val forced = migrateDraft(authored(), Engine.FIXED_SETS, StringsJa).draft
        assertFalse("保存 must not be enabled on a write the store refuses", canSave(forced))
    }

    @Test
    fun `a copy of a built-in 段階 routine keeps its program and saves, on every engine`() {
        val draft = authored(program = "p_recon_ron")
        assertTrue(Engine.FIXED_SETS in engineChoicesFor(draft))
        for (engine in engineChoicesFor(draft)) {
            val migrated = migrateDraft(draft, engine, StringsJa).draft
            assertTrue("$engine should be saveable", canSave(migrated))
            val stored = storableDraft(migrated, pace)
            assertTrue("$engine breaks a CHECK", satisfiesVersionChecks(stored))
        }
        // Leaving 段階 drops the program from what is written, or the equality CHECK fails.
        assertNull(storableDraft(migrateDraft(draft, Engine.AMRAP, StringsJa).draft, pace).progressionProgramId)
    }

    @Test
    fun `毎分増's bound is the last minute that fits its window, never below one`() {
        val one = authored().copy(engine = Engine.EMOM_ASCENDING, rounds = null, intervalSeconds = 60)
        assertEquals(15, ascendingRoundsBound(one, pace)) // デス・バイ's own derivation, §Q18
        val many = one.copy(stations = List(20) { StationDraft("burpee", Measure.REPS, 1, null) })
        assertEquals(1, ascendingRoundsBound(many, pace))
        // A stored bound follows the stations: twenty of them no longer fit fifteen minutes.
        assertEquals(1, storableDraft(one.copy(rounds = 15, stations = many.stations), pace).rounds)
        assertEquals(15, storableDraft(one.copy(rounds = 15), pace).rounds)
    }

    @Test
    fun `the time cap wheel spans five to sixty minutes and holds the default`() {
        for (strings in listOf(StringsJa, StringsEn)) {
            val values = timeCapOptions(strings).map { it.value }
            assertEquals(5 * 60, values.first())
            assertEquals(60 * 60, values.last())
            assertTrue(DEFAULT_TIME_CAP_SECONDS in values)
        }
    }
}
