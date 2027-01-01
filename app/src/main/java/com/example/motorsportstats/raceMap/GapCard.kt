package com.example.motorsportstats.raceMap

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.example.motorsportstats.R
import com.example.motorsportstats.data.f1.race.DriverGaps
import com.example.motorsportstats.data.f1.race.MapDriver
import com.example.motorsportstats.data.f1.race.PitBattle
import com.example.motorsportstats.data.f1.race.RaceFlag
import com.example.motorsportstats.data.f1.race.RaceMap
import com.example.motorsportstats.ui.theme.LPadding
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.MotorsportStatsTheme
import com.example.motorsportstats.ui.theme.SSpacing
import com.example.motorsportstats.ui.theme.beigeDark
import com.example.motorsportstats.ui.theme.flagRed
import com.example.motorsportstats.ui.theme.flagYellow
import com.example.motorsportstats.ui.theme.red400
import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.XXSLineWidth
import java.util.Locale
import kotlin.math.ceil

private const val MOST_SECONDS = 60
private const val SECOND_MARKS = 4
private const val LAPS_PER_MARK = 10
private const val NAMED_DRIVERS = 5
private const val LARGE_TEXT = 1.3f
private val CHART_TOP = 8.dp
private val LABEL_GAP = 6.dp

private val RaceFlag.shortLabel get() = when (this) {
    RaceFlag.SAFETY_CAR -> R.string.safety_car_short
    RaceFlag.VIRTUAL_SAFETY_CAR -> R.string.virtual_safety_car_short
    RaceFlag.RED -> R.string.red_flag_short
}

private val RaceMap.named get() = gaps.byDriver.keys.take(NAMED_DRIVERS)

/** They have the color of someone who is also named, so their line is dashed. */
private val RaceMap.secondCars get() = named.filterIndexed { index, driver -> named.take(index).any { it.color == driver.color } }

/** Moves apart the labels that would touch, from the top to the [bottom]. They come sorted. */
internal fun spread(places: List<Float>, height: Float, bottom: Float): List<Float> {
    val moved = places.toMutableList()
    for (i in 1..moved.lastIndex) moved[i] = maxOf(moved[i], moved[i - 1] + height)
    for (i in moved.indices.reversed()) moved[i] = minOf(moved[i], (moved.getOrNull(i + 1) ?: (bottom + height)) - height)
    return moved
}

/** The whole race at once: how far everyone was from the leader, and who won places in the pits. */
@Composable
fun GapCard(
    map: RaceMap,
    lap: () -> Double,
    highlighted: MapDriver?,
    onLap: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fontScale = LocalDensity.current.fontScale
    val battles = map.gaps.battles
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        BoxWithConstraints(modifier = Modifier.padding(horizontal = LPadding, vertical = MPadding)) {
            val texts = (80 * fontScale).dp
            val chartHeight = ((maxHeight - texts) * if (battles.isEmpty()) 1f else 0.65f).coerceAtLeast(220.dp)
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(SSpacing)) {
                Column {
                    Text(text = stringResource(R.string.gap_to_leader), style = MaterialTheme.typography.titleLarge)
                    HorizontalDivider(thickness = XSLineWidth, color = red400)
                }
                val help = listOfNotNull(stringResource(R.string.gap_help), stringResource(R.string.gap_dashed).takeIf { map.secondCars.isNotEmpty() })
                Text(text = help.joinToString(". "), style = MaterialTheme.typography.bodySmall)
                GapChart(map, lap, highlighted, onLap, Modifier.fillMaxWidth().height(chartHeight))
                if (highlighted != null && map.gaps.byDriver[highlighted]?.stops?.isNotEmpty() == true) {
                    Text(text = "○ ${stringResource(R.string.pit_stops_of, highlighted.name)}", style = MaterialTheme.typography.bodySmall)
                }
                if (battles.isNotEmpty()) {
                    Column {
                        Text(text = stringResource(R.string.places_won_in_pits), style = MaterialTheme.typography.titleMedium)
                        HorizontalDivider(thickness = XSLineWidth, color = red400)
                    }
                    battles.chunked(if (fontScale > LARGE_TEXT) 1 else 2).forEachIndexed { index, row ->
                        if (index > 0) HorizontalDivider(thickness = XXSLineWidth, color = MaterialTheme.colorScheme.secondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(MSpacing)) {
                            for (battle in row) BattleText(battle, Modifier.weight(1f))
                            if (row.size == 1 && fontScale <= LARGE_TEXT) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BattleText(battle: PitBattle, modifier: Modifier = Modifier) {
    val notes = listOfNotNull(
        stringResource(if (battle.isUndercut) R.string.undercut else R.string.overcut, battle.firstLap, battle.secondLap),
        stringResource(R.string.long_stop).takeIf { battle.isLongStop },
        stringResource(R.string.safety_car).takeIf { battle.isSafetyCar },
    )
    Column(modifier = modifier.semantics(mergeDescendants = true) {}) {
        Text(text = stringResource(R.string.passed, battle.winner.code, battle.loser.code), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        Text(text = notes.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
    }
}

/** A lap begins in its number, so its end is in the next one, like in the controls. */
@Composable
private fun GapChart(map: RaceMap, lap: () -> Double, highlighted: MapDriver?, onLap: (Int) -> Unit, modifier: Modifier = Modifier) {
    val gaps = map.gaps.byDriver
    val ink = MaterialTheme.colorScheme.onSurface
    val surface = MaterialTheme.colorScheme.surface
    val magenta = highlightColor
    val measurer = rememberTextMeasurer()
    val small = MaterialTheme.typography.labelSmall.copy(color = ink)
    val outText = stringResource(R.string.out_short)
    val named = (map.named + listOfNotNull(highlighted)).distinct().filter { gaps[it]?.seconds?.isNotEmpty() == true }
    val names = named.associateWith {
        val color = if (it == highlighted) magenta else ink
        measurer.measure(if (gaps.getValue(it).isOut) "${it.code} $outText" else it.code, small.copy(color = color, fontWeight = FontWeight.Bold))
    }
    val flags = RaceFlag.entries.associateWith { measurer.measure(stringResource(it.shortLabel), small) }
    val farthest = gaps.values.maxOfOrNull { it.seconds.values.maxOrNull() ?: 0.0 } ?: 0.0
    val top = (ceil(farthest / SECOND_MARKS).toInt() * SECOND_MARKS).coerceIn(SECOND_MARKS, MOST_SECONDS)
    val seconds = List(SECOND_MARKS + 1) { top / SECOND_MARKS * it }.associateWith { measurer.measure("$it", small) }
    val marks = ((map.firstLap..map.laps).filter { it % LAPS_PER_MARK == 0 && it - map.firstLap > 4 && map.laps - it > 4 } + map.firstLap + map.laps)
        .distinct().associateWith { measurer.measure("$it", small) }

    val secondCars = map.secondCars
    val gap = with(LocalDensity.current) { LABEL_GAP.toPx() }
    val left = seconds.values.maxOf { it.size.width } + gap
    val right = (names.values.maxOfOrNull { it.size.width } ?: 0) + gap
    fun x(at: Double, width: Float) = left + (width - left - right) * ((at - map.firstLap) / (map.laps + 1 - map.firstLap)).toFloat()

    val ends = named.map { driver ->
        val own = gaps.getValue(driver)
        if (own.isOut) "${driver.name} $outText" else "${driver.name} ${String.format(Locale.US, "%.1f", own.seconds.values.last())} s"
    }
    val description = "${stringResource(R.string.gap_to_leader)}. ${stringResource(R.string.after_lap, gaps.values.maxOfOrNull { it.seconds.keys.maxOrNull() ?: 0 } ?: 0, ends.joinToString())}"
    val currentOnLap by rememberUpdatedState(onLap)
    Box(
        modifier = modifier
            .clearAndSetSemantics { contentDescription = description }
            .pointerInput(map, left, right) {
                detectTapGestures { tap ->
                    val part = (tap.x - left) / (size.width - left - right)
                    currentOnLap((map.firstLap + part * (map.laps + 1 - map.firstLap)).toInt().coerceIn(map.firstLap, map.laps))
                }
            },
    ) {
        // In its own layer, so it is not drawn again when the line of the lap moves
        Canvas(modifier = Modifier.fillMaxSize().graphicsLayer()) {
            val chartTop = CHART_TOP.toPx()
            val bottom = size.height - marks.values.first().size.height - gap
            fun y(gap: Double) = chartTop + (bottom - chartTop) * (gap / top).toFloat()

            for ((value, text) in seconds) {
                val y = y(value.toDouble())
                drawLine(ink.copy(alpha = 0.15f), Offset(left, y), Offset(size.width - right, y))
                drawText(text, topLeft = Offset(left - gap - text.size.width, y - text.size.height / 2))
            }
            for ((value, text) in marks) {
                drawText(text, topLeft = Offset(x(value.toDouble(), size.width) - text.size.width / 2, bottom + gap))
            }
            val periods = map.flags.flatMap { (flag, ranges) -> ranges.map { flag to it } }.filter { it.second.last >= map.firstLap }.sortedBy { it.second.first }
            for ((flag, range) in periods) {
                val start = x(maxOf(range.first, map.firstLap).toDouble(), size.width)
                val color = if (flag == RaceFlag.RED) flagRed else flagYellow
                drawRect(color.copy(alpha = 0.3f), Offset(start, chartTop), Size(x(range.last + 1.0, size.width) - start, bottom - chartTop))
            }
            clipRect(left = left, top = 0f, right = size.width - right, bottom = bottom) {
                for (driver in gaps.keys.reversed().sortedBy { if (it == highlighted) 2 else if (it in named) 1 else 0 }) {
                    val color = if (driver == highlighted) magenta else if (driver in named) driver.color else beigeDark.copy(alpha = 0.6f)
                    val width = (if (driver == highlighted) 4 else if (driver in named) 2 else 1).dp.toPx()
                    drawGaps(gaps.getValue(driver), color, width, isDashed = driver in secondCars && driver != highlighted) { lap, gap ->
                        Offset(x(lap + 1.0, size.width), y(gap))
                    }
                }
                gaps[highlighted]?.let { own ->
                    for (stop in own.stops) own.seconds[stop]?.let {
                        val center = Offset(x(stop + 1.0, size.width), y(it))
                        drawCircle(surface, 5.dp.toPx(), center)
                        drawCircle(magenta, 5.dp.toPx(), center, style = Stroke(2.dp.toPx()))
                    }
                }
            }
            // They take turns in three lines, because some are very near
            periods.forEachIndexed { index, (flag, range) ->
                val text = flags.getValue(flag)
                val center = x((maxOf(range.first, map.firstLap) + range.last + 1) / 2.0, size.width)
                val place = (center - text.size.width / 2).coerceIn(left, size.width - right - text.size.width)
                drawText(text, topLeft = Offset(place, bottom - text.size.height * (index % 3 + 1)))
            }
            val sorted = named.sortedBy { gaps.getValue(it).seconds.values.last() }
            val height = names.values.maxOfOrNull { it.size.height }?.toFloat() ?: 0f
            val places = spread(sorted.map { minOf(y(gaps.getValue(it).seconds.values.last()), bottom) }, height, bottom)
            sorted.zip(places) { driver, place -> drawText(names.getValue(driver), topLeft = Offset(size.width - right + gap, place - height / 2)) }
        }
        Canvas(modifier = Modifier.fillMaxSize()) {
            val x = x(lap(), size.width)
            val dashes = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))
            drawLine(ink, Offset(x, 0f), Offset(x, size.height - marks.values.first().size.height - gap), 2.dp.toPx(), pathEffect = dashes)
        }
    }
}

/** A lap without data leaves a hole in the line. */
private fun DrawScope.drawGaps(gaps: DriverGaps, color: Color, width: Float, isDashed: Boolean, place: (lap: Int, gap: Double) -> Offset) {
    val path = Path()
    for ((lap, gap) in gaps.seconds) {
        val point = place(lap, gap)
        if (lap - 1 in gaps.seconds) path.lineTo(point.x, point.y) else path.moveTo(point.x, point.y)
    }
    drawPath(path, color, style = Stroke(width, join = StrokeJoin.Round, pathEffect = if (isDashed) PathEffect.dashPathEffect(floatArrayOf(width * 3, width * 2)) else null))
}

@Preview(widthDp = 400, heightDp = 600)
@Composable
fun GapCardPreview() {
    MotorsportStatsTheme { GapCard(previewRaceMap, lap = { 3.6 }, highlighted = previewRaceMap.drivers[2], onLap = {}) }
}

@Preview(widthDp = 400, heightDp = 300, fontScale = 1.5f)
@Composable
fun GapCardLargeTextPreview() {
    MotorsportStatsTheme { GapCard(previewRaceMap, lap = { 2.0 }, highlighted = null, onLap = {}) }
}
