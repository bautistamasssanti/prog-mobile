package com.example.motorsportstats.seasonAnalysis

import kotlin.math.floor
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.example.motorsportstats.raceAnalysis.secondColor
import com.example.motorsportstats.raceMap.highlightColor
import com.example.motorsportstats.raceMap.spread
import com.example.motorsportstats.ui.theme.MotorsportStatsTheme
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.ceil
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

private const val ROUNDS_PER_MARK = 5
private val LONGEST_NAME = 88.dp

/** The ones with a [name] are thicker. A round without value leaves a hole. */
internal class ChartLine(val values: Map<Int, Double>, val color: Color, val name: String? = null)

/** 1, 2 or 5 followed by zeros (or a decimal), so there are five marks at most. */
internal fun markStep(most: Double): Double {
    if (most <= 0) return 1.0
    val scale = 10.0.pow(ceil(log10(most / 5)) - 1)
    return listOf(1.0, 2.0, 5.0, 10.0).map { it * scale }.first { most / it <= 5.0001 }
}

/**
 * One value of each line in each round. What passes [most] is drawn on the edge.
 * The finger chooses a round, and touching it again leaves it.
 * The scale goes from [least], and [edgeMark] writes the values that do not fit in it. The lines are cut before each round in [cuts].
 */
@Composable
internal fun SeasonChart(
    rounds: List<Int>,
    lines: List<ChartLine>,
    most: Double,
    mark: (Double) -> String,
    description: String,
    modifier: Modifier = Modifier,
    isZeroOnTop: Boolean = false,
    least: Double = 0.0,
    edgeMark: ((Double) -> String)? = null,
    cuts: Set<Int> = emptySet(),
    label: (Int) -> String = { "$it" },
    roundsPerMark: Int = ROUNDS_PER_MARK,
    chosen: Int? = null,
    onChoose: (Int?) -> Unit = {},
) {
    val ink = MaterialTheme.colorScheme.onSurface
    val measurer = rememberTextMeasurer()
    val small = MaterialTheme.typography.labelSmall.copy(color = ink)
    val longestName = with(LocalDensity.current) { LONGEST_NAME.roundToPx() }
    val step = markStep(most - least)
    val bottom = floor(least / step) * step
    val top = maxOf(most, bottom + step)
    val heights = List(((top - bottom) / step + 0.0001).toInt() + 1) { bottom + it * step }.associateWith { measurer.measure(mark(it), small) }
    val last = rounds.lastIndex
    val marks = rounds.filterIndexed { index, round -> index == 0 || index == last || round % roundsPerMark == 0 && index > roundsPerMark / 2 && last - index > roundsPerMark / 2 }
        .associateWith { measurer.measure(label(it), small) }
    val named = lines.filter { it.name != null && it.values.isNotEmpty() }
    val names = named.associateWith {
        measurer.measure(it.name!!, small.copy(fontWeight = FontWeight.Bold), TextOverflow.Ellipsis, maxLines = 1, constraints = Constraints(maxWidth = longestName))
    }

    val gap = with(LocalDensity.current) { 6.dp.toPx() }
    val left = heights.values.maxOf { it.size.width } + gap
    val rightMargin = (names.values.maxOfOrNull { it.size.width } ?: 0) + gap
    val currentChosen by rememberUpdatedState(chosen)
    val currentOnChoose by rememberUpdatedState(onChoose)
    val touch = Modifier.pointerInput(rounds, left, rightMargin) {
        fun roundAt(x: Float) = rounds[((x - left) / (size.width - rightMargin - left) * last).roundToInt().coerceIn(0, last)]
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val before = currentChosen
            currentOnChoose(roundAt(down.position.x))
            val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
            if (drag != null) {
                currentOnChoose(roundAt(drag.position.x))
                horizontalDrag(drag.id) {
                    it.consume()
                    currentOnChoose(roundAt(it.position.x))
                }
            } else if (currentEvent.changes.any { it.pressed }) {
                currentOnChoose(before) // it was to scroll the screen
            } else if (before == roundAt(down.position.x)) {
                currentOnChoose(null)
            }
        }
    }

    Canvas(modifier = modifier.then(touch).clearAndSetSemantics {
        contentDescription = description
        if (last > 0) {
            progressBarRangeInfo = ProgressBarRangeInfo(rounds.indexOf(chosen).coerceAtLeast(0).toFloat(), 0f..last.toFloat(), last - 1)
            setProgress { onChoose(rounds[it.roundToInt().coerceIn(0, last)]); true }
        }
    }) {
        val textHeight = marks.values.first().size.height.toFloat()
        val right = size.width - rightMargin
        val high = textHeight * if (edgeMark == null) 0.5f else 1.5f // with room over it for the values that do not fit
        val low = size.height - textHeight - gap
        fun x(index: Int) = left + (right - left) * index / last.coerceAtLeast(1)
        fun y(value: Double): Float {
            val part = ((value.coerceIn(bottom, top) - bottom) / (top - bottom)).toFloat()
            return if (isZeroOnTop) high + (low - high) * part else low - (low - high) * part
        }

        for ((value, text) in heights) {
            drawLine(ink.copy(alpha = 0.15f), Offset(left, y(value)), Offset(right, y(value)))
            drawText(text, topLeft = Offset(left - gap - text.size.width, y(value) - text.size.height / 2))
        }
        for ((round, text) in marks) drawText(text, topLeft = Offset((x(rounds.indexOf(round)) - text.size.width / 2).coerceAtMost(size.width - text.size.width), low + gap))
        for (round in cuts) {
            val between = x(rounds.indexOf(round)) - (right - left) / last.coerceAtLeast(1) / 2
            drawLine(ink.copy(alpha = 0.5f), Offset(between, high), Offset(between, low), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(gap, gap)))
        }

        val chosenX = rounds.indexOf(chosen).takeIf { it >= 0 }?.let { x(it) }
        if (chosenX != null) drawLine(ink, Offset(chosenX, high), Offset(chosenX, low), 1.dp.toPx())

        for (line in lines) {
            val width = (if (line.name == null) 1 else 3).dp.toPx()
            val path = Path()
            rounds.forEachIndexed { index, round ->
                val value = line.values[round] ?: return@forEachIndexed
                val point = Offset(x(index), y(value))
                val isJoined = index > 0 && rounds[index - 1] in line.values && round !in cuts
                if (isJoined) path.lineTo(point.x, point.y) else path.moveTo(point.x, point.y)
                val isAlone = !isJoined && rounds.getOrNull(index + 1).let { it !in line.values || it in cuts }
                if (isAlone) drawCircle(line.color, width, point)
                if (edgeMark != null && value > top) {
                    val text = measurer.measure("${edgeMark(value)} ↑", small)
                    drawText(text, topLeft = Offset((point.x - text.size.width / 2).coerceIn(left, size.width - text.size.width), 0f))
                }
            }
            drawPath(path, line.color, style = Stroke(width, join = StrokeJoin.Round))
        }
        if (chosenX != null) for (line in named) line.values[chosen]?.let {
            drawCircle(ink, 6.dp.toPx(), Offset(chosenX, y(it)))
            drawCircle(line.color, 4.dp.toPx(), Offset(chosenX, y(it)))
        }
        val sorted = named.sortedBy { y(it.values.getValue(it.values.keys.max())) }
        if (sorted.isEmpty()) return@Canvas
        val height = names.values.maxOf { it.size.height }.toFloat()
        val places = spread(sorted.map { y(it.values.getValue(it.values.keys.max())) }, height, low)
        sorted.zip(places) { line, place -> drawText(names.getValue(line), topLeft = Offset(right + gap, place - height / 2)) }
    }
}

@Preview(widthDp = 360, heightDp = 200)
@Composable
fun SeasonChartPreview() {
    MotorsportStatsTheme {
        Surface {
            SeasonChart(
                rounds = (1..12).toList(),
                lines = listOf(
                    ChartLine((1..12).associateWith { it * 20.0 }, highlightColor, "McLaren"),
                    ChartLine((1..12).filter { it != 6 }.associateWith { it * 18.0 }, secondColor, "Red Bull"),
                ),
                most = 240.0,
                mark = { pointsText(it) },
                description = "",
                chosen = 9,
            )
        }
    }
}
