package io.eddiegulay.tempo.ui.gym

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.eddiegulay.tempo.gym.LifetimeSummary
import io.eddiegulay.tempo.gym.Streak
import io.eddiegulay.tempo.gym.WeekPoint
import io.eddiegulay.tempo.i18n.LocalStrings
import io.eddiegulay.tempo.ui.glass.cardFill
import io.eddiegulay.tempo.ui.theme.Gothic
import io.eddiegulay.tempo.ui.theme.LocalTempoColors
import io.eddiegulay.tempo.ui.theme.Mincho
import io.eddiegulay.tempo.ui.theme.TempoShapes
import io.eddiegulay.tempo.ui.theme.pressable
import io.eddiegulay.tempo.ui.theme.track

/** How many weeks the bars cover. Eight is two months: long enough to see a habit, short enough to move. */
const val STATS_WEEKS = 8

/**
 * The figures the card draws, already decided. Null fields are **omitted**, never drawn as zero —
 * this page's `Loadable` doctrine: 〇回 over a store that could not be read is a claim about a life.
 */
data class TrainingStats(
    val streakDays: Int,
    val weeks: List<WeekPoint>,
    val lifetime: LifetimeSummary?,
) {
    val thisWeek: WeekPoint? get() = weeks.lastOrNull()
}

/**
 * 鍛錬's top card: what the training has added up to, so opening the page is a small reward before
 * it is a menu. Streak, this week's sessions and time, eight weeks of bars with this week in the
 * accent, and the lifetime line. Tapping it opens 記録.
 */
@Composable
fun TrainingStatsCard(stats: TrainingStats, onOpen: () -> Unit) {
    val c = LocalTempoColors.current
    val s = LocalStrings.current
    val week = stats.thisWeek

    val streakValue = if (stats.streakDays > 0) s.fmt.days(stats.streakDays) else s.gymHome.statsStreakStart
    val weekSessions = week?.let { s.fmt.times(it.sessions) }
    val weekTime = week?.let { s.fmt.duration(it.activeMinutes * 60) }
    val lifetimeLine = stats.lifetime?.let {
        s.gymRecords.tileLifetime + s.fmt.separator + s.fmt.times(it.sessions) + s.fmt.separator +
            s.fmt.durationFromMs(it.totalActiveMs)
    }
    val description = listOfNotNull(
        s.gymHome.statsStreak + " " + streakValue,
        weekSessions?.let { s.gymHome.statsThisWeek + " " + it },
        weekTime?.let { s.gymHome.statsWeekTime + " " + it },
        lifetimeLine,
        s.gymHome.statsOpenRecords,
    ).joinToString(s.fmt.listSeparator)

    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .cardFill(c, TempoShapes.Card)
            .pressable(TempoShapes.Card, onClick = onOpen)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
            }
            // The page's card inset, so the figures line up with the よく使う heading and the titles below.
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // The streak gets a line of its own: it is the figure the card exists for, and three tiles in
        // a row leave ~83dp each on a 360dp phone — too narrow for 一時間三十分 at this size.
        StatTile(
            caption = s.gymHome.statsStreak,
            value = streakValue,
            accent = stats.streakDays > 0,
            valueSize = 28,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (weekSessions != null) {
                StatTile(s.gymHome.statsThisWeek, weekSessions, accent = false, modifier = Modifier.weight(1f))
            }
            if (weekTime != null) {
                StatTile(s.gymHome.statsWeekTime, weekTime, accent = false, modifier = Modifier.weight(1f))
            }
        }

        if (stats.weeks.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                WeekBars(stats.weeks)
                Text(
                    text = s.gymHome.statsWeeksCaption,
                    style = TextStyle(fontFamily = Mincho, fontSize = 11.sp, letterSpacing = track(3), color = c.inkFaint),
                )
            }
        }

        if (lifetimeLine != null) {
            Text(
                text = lifetimeLine,
                style = TextStyle(fontFamily = Mincho, fontSize = 12.sp, letterSpacing = track(2), color = c.inkSoft),
            )
        }
    }
}

@Composable
private fun StatTile(
    caption: String,
    value: String,
    accent: Boolean,
    modifier: Modifier = Modifier,
    valueSize: Int = 20,
) {
    val c = LocalTempoColors.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = caption,
            maxLines = 1,
            style = TextStyle(fontFamily = Mincho, fontSize = 11.sp, letterSpacing = track(3), color = c.inkFaint),
        )
        Text(
            text = value,
            maxLines = 1,
            style = TextStyle(
                fontFamily = Mincho,
                fontSize = valueSize.sp,
                letterSpacing = 1.sp,
                color = if (accent) c.accent else c.ink,
            ),
        )
    }
}

/**
 * Sessions per week as ink bars on one baseline, scaled to the busiest week. This week takes the
 * accent; a week with no sessions is a faint hairline rather than nothing, so a gap reads as a gap.
 */
@Composable
private fun WeekBars(weeks: List<WeekPoint>) {
    val c = LocalTempoColors.current
    val peak = weeks.maxOf { it.sessions }.coerceAtLeast(1)
    Row(
        Modifier.fillMaxWidth().height(36.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        weeks.forEachIndexed { i, w ->
            val current = i == weeks.lastIndex
            val fraction = if (w.sessions == 0) 0f else (w.sessions.toFloat() / peak).coerceIn(0.12f, 1f)
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.BottomCenter) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .then(if (w.sessions == 0) Modifier.height(2.dp) else Modifier.fillMaxHeight(fraction))
                        .background(
                            when {
                                current -> c.accent
                                w.sessions == 0 -> c.hair
                                else -> c.inkSoft.copy(alpha = 0.55f)
                            },
                            BAR_SHAPE,
                        ),
                )
            }
        }
    }
}

/** A bar is ink on a baseline, not a control: square at the foot, softened at the top only. */
private val BAR_SHAPE = RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)

/**
 * The card's figures, or null when there is nothing honest to draw yet: before the first session
 * (a stats card of zeros is the opposite of a reward), or while streak or weeks are unread.
 */
fun trainingStatsOrNull(
    everTrained: Boolean,
    streak: Streak?,
    weeks: List<WeekPoint>?,
    lifetime: LifetimeSummary?,
): TrainingStats? {
    if (!everTrained || streak == null || weeks == null) return null
    return TrainingStats(streakDays = streak.days, weeks = weeks.takeLast(STATS_WEEKS), lifetime = lifetime)
}
