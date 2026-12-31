package com.example.motorsportstats.raceMap

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.example.motorsportstats.R
import com.example.motorsportstats.data.f1.race.Car
import com.example.motorsportstats.data.f1.race.Circuit
import com.example.motorsportstats.data.f1.race.DriverGaps
import com.example.motorsportstats.data.f1.race.Line
import com.example.motorsportstats.data.f1.race.MapDriver
import com.example.motorsportstats.data.f1.race.Overtake
import com.example.motorsportstats.data.f1.race.PitBattle
import com.example.motorsportstats.data.f1.race.PositionRow
import com.example.motorsportstats.data.f1.race.RaceFlag
import com.example.motorsportstats.data.f1.race.RaceGaps
import com.example.motorsportstats.data.f1.race.RaceMap
import com.example.motorsportstats.data.f1.race.Stint
import com.example.motorsportstats.data.f1.race.Tyre
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MRadius
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.MotorsportStatsTheme
import com.example.motorsportstats.ui.theme.SPadding
import com.example.motorsportstats.ui.theme.grey400
import com.example.motorsportstats.ui.theme.tyreIntermediate
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

// White letters are easy to read on it, in both themes
internal val overtakeGreen = Color(0xFF2F6B41)

/** Magenta, because no team, flag or overtake uses it. */
internal val highlightColor @Composable get() = if (isSystemInDarkTheme()) Color(0xFFFF5CD0) else Color(0xFFC2007B)

private val MAP_MARGIN = 20.dp // half of the biggest car, and its name
private val TOUCH_RADIUS = 32.dp
private val CAR_RADIUS = 12.dp // with the highlight

internal val MapDriver.color get() = teamColor?.let { Color(it) } ?: grey400

/** The cars on the track. [lap] is read only to draw, so nothing else is done again on each frame. */
@Composable
fun CircuitCard(
    map: RaceMap,
    circuit: Circuit,
    lap: () -> Double,
    leaders: List<PositionRow>,
    lapNumber: Int,
    overtakes: List<Overtake>,
    hasLapped: Boolean,
    showNotice: Boolean,
    highlighted: MapDriver?,
    onHighlight: (MapDriver) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fontScale = LocalDensity.current.fontScale
    val description = "${stringResource(R.string.lap_number, lapNumber)}. ${leaders.joinToString { "${it.position} ${it.driver.name}" }}"
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(MPadding)) {
            Row(modifier = Modifier.clearAndSetSemantics {}) {
                for (row in leaders) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(MSpacing, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(text = "${row.position}", style = MaterialTheme.typography.bodyMedium)
                        TeamBar(row.driver.color)
                        Text(text = row.driver.code, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
            Cars(
                map = map,
                circuit = circuit,
                lap = lap,
                named = (if (showNotice) overtakes else emptyList()).flatMap { listOf(it.driver, it.passed) } + leaders.take(1).map { it.driver } + listOfNotNull(highlighted),
                passing = overtakes.map { it.driver },
                passed = overtakes.map { it.passed },
                highlighted = highlighted,
                onHighlight = onHighlight,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clearAndSetSemantics { contentDescription = description },
            )
            // It always has its place, so it never covers the circuit
            Box(modifier = Modifier.fillMaxWidth().height((36 * fontScale).dp)) {
                val overtake = if (showNotice) overtakes.lastOrNull() else null
                if (overtake != null) OvertakeNotice(overtake)
                else if (hasLapped) Text(text = stringResource(R.string.darker_lapped), style = MaterialTheme.typography.bodySmall, modifier = Modifier.align(Alignment.CenterStart))
            }
        }
    }
}

@Composable
internal fun TeamBar(color: Color) {
    Spacer(
        Modifier
            .width(SPadding)
            .height((18 * LocalDensity.current.fontScale).dp)
            .background(color)
    )
}

@Composable
private fun OvertakeNotice(overtake: Overtake) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MSpacing),
        modifier = Modifier
            .fillMaxSize()
            .background(overtakeGreen, RoundedCornerShape(MRadius))
            .padding(horizontal = MPadding),
    ) {
        Text(text = "▲", color = Color.White, modifier = Modifier.clearAndSetSemantics {})
        Text(
            text = stringResource(R.string.overtake, overtake.driver.name, overtake.passed.name),
            color = Color.White,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(text = "P${overtake.position}", color = Color.White, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun Cars(
    map: RaceMap,
    circuit: Circuit,
    lap: () -> Double,
    named: List<MapDriver>,
    passing: List<MapDriver>,
    passed: List<MapDriver>,
    highlighted: MapDriver?,
    onHighlight: (MapDriver) -> Unit,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer(cacheSize = map.drivers.size)
    val ink = MaterialTheme.colorScheme.onSurface
    val card = MaterialTheme.colorScheme.surface
    val magenta = highlightColor
    val currentHighlighted by rememberUpdatedState(highlighted)
    val currentOnHighlight by rememberUpdatedState(onHighlight)
    val style = MaterialTheme.typography.labelLarge.copy(color = ink, shadow = Shadow(card, blurRadius = 8f)) // over the track and the cars
    Spacer(
        modifier.pointerInput(map, circuit) {
            detectTapGestures { tap ->
                val margin = MAP_MARGIN.toPx()
                val placed = circuit.placeIn(size.toSize(), margin) ?: return@detectTapGestures
                val distances = map.carsAt(lap()).associate { car ->
                    val (x, y) = placed.at(car.fraction)
                    car.driver to (tap - Offset(x.toFloat() + margin, y.toFloat() + margin)).getDistance()
                }
                // The highlighted one is above the others, so it is the one that was touched
                val touched = currentHighlighted?.takeIf { (distances[it] ?: Float.MAX_VALUE) <= CAR_RADIUS.toPx() }
                    ?: distances.filterValues { it <= TOUCH_RADIUS.toPx() }.minByOrNull { it.value }?.key
                touched?.let(currentOnHighlight)
            }
        }.drawWithCache {
            val margin = MAP_MARGIN.toPx()
            val placed = circuit.placeIn(size, margin)
            val track = Path().apply {
                placed?.points?.forEachIndexed { index, (x, y) ->
                    if (index == 0) moveTo(x.toFloat(), y.toFloat()) else lineTo(x.toFloat(), y.toFloat())
                }
                close()
            }
            val start = placed?.at(0.0)?.let { (x, y) -> Offset(x.toFloat(), y.toFloat()) }
            val next = placed?.at(0.01)?.let { (x, y) -> Offset(x.toFloat(), y.toFloat()) }
            onDrawBehind {
                if (placed == null || start == null || next == null) return@onDrawBehind
                translate(margin, margin) {
                    drawPath(track, ink.copy(alpha = 0.25f), style = Stroke(8.dp.toPx(), join = StrokeJoin.Round))
                    drawPath(track, ink.copy(alpha = 0.6f), style = Stroke(1.dp.toPx(), join = StrokeJoin.Round))
                    drawStart(start, next)
                    // The ones with a name go on top, and the lapped ones below
                    for (car in map.carsAt(lap()).asReversed().sortedBy { if (it.driver == highlighted) 3 else if (it.driver in named) 2 else if (it.isLapped) 0 else 1 }) {
                        val (x, y) = placed.at(car.fraction)
                        val center = Offset(x.toFloat(), y.toFloat())
                        drawCar(car, center, car.driver in passing, card, magenta.takeIf { car.driver == highlighted })
                        if (car.driver in named) drawName(measurer, car.driver.code, center, style, margin, onLeft = car.driver in passed, gap = (if (car.driver == highlighted) 14.dp else 10.dp).toPx())
                    }
                }
            }
        }
    )
}

private fun Circuit.placeIn(size: Size, margin: Float): Circuit? =
    if (size.minDimension <= margin * 2) null else fitIn((size.width - margin * 2).toDouble(), (size.height - margin * 2).toDouble())

/** A checkered line across the track, where the lap begins. */
private fun DrawScope.drawStart(start: Offset, next: Offset) {
    val square = 4.dp.toPx()
    val angle = atan2(next.y - start.y, next.x - start.x) * 180 / PI.toFloat()
    rotate(angle, start) {
        for (column in 0..1) for (row in -3..2) {
            drawRect(
                color = if ((column + row) % 2 == 0) Color.White else Color.Black,
                topLeft = start + Offset((column - 1) * square, row * square),
                size = Size(square, square),
            )
        }
    }
}

private fun DrawScope.drawCar(car: Car, center: Offset, isPassing: Boolean, card: Color, highlight: Color?) {
    if (isPassing) drawCircle(tyreIntermediate, (if (highlight == null) 12.dp else 15.dp).toPx(), center, style = Stroke(3.dp.toPx()))
    if (highlight != null) drawCircle(highlight, CAR_RADIUS.toPx(), center)
    drawCircle(Color.Black, 7.dp.toPx(), center) // the light theme needs it around the white
    drawCircle(if (car.isLapped) grey400 else Color.White, 6.dp.toPx(), center)
    drawCircle(if (car.isLapped) lerp(car.driver.color, Color.Black, 0.35f) else car.driver.color, 5.dp.toPx(), center)
    if (car.inPits) drawCircle(card, 3.dp.toPx(), center)
}

private fun DrawScope.drawName(measurer: TextMeasurer, name: String, car: Offset, style: TextStyle, margin: Float, onLeft: Boolean, gap: Float) {
    val text = measurer.measure(name, style, softWrap = false, maxLines = 1)
    val left = car.x - gap - text.size.width
    val right = car.x + gap
    // The two cars of an overtake are together, so each name goes to its side. If it does not fit, to the other
    val x = if (onLeft && left > -margin || right + text.size.width > size.width - margin) left else right
    drawText(text, topLeft = Offset(x, car.y - gap - text.size.height / 2))
}

private fun previewDriver(code: String, name: String, color: Long, tyre: Tyre, seconds: Double, laps: Int = 5, vararg stops: ClosedFloatingPointRange<Double>) =
    MapDriver(code, name, color, laps, listOf(Stint(tyre, 1..5)), stops.toList(), Line(doubleArrayOf(0.0, seconds * laps), doubleArrayOf(0.0, laps.toDouble())))

/** Five laps of 100 seconds. Hamilton passes Verstappen in the half of the third one. */
val previewRaceMap = run {
    val russell = previewDriver("RUS", "Russell", 0xFF27F4D2, Tyre.HARD, 100.0)
    val verstappen = previewDriver("VER", "Verstappen", 0xFF3671C6, Tyre.MEDIUM, 104.0, 5, 400.0..425.0)
    val hamilton = previewDriver("HAM", "Hamilton", 0xFFE80020, Tyre.SOFT, 103.0)
    val norris = previewDriver("NOR", "Norris", 0xFFFF8000, Tyre.INTERMEDIATE, 110.0, 3)
    val turns = List(60) { it / 60.0 }
    RaceMap(
        firstLap = 1,
        laps = 5,
        drivers = listOf(russell, hamilton, verstappen, norris),
        circuit = Circuit(
            turns.toDoubleArray(),
            turns.map { 200 + 200 * cos(it * 2 * PI) }.toDoubleArray(),
            turns.map { 100 + 60 * sin(it * 2 * PI) + 40 * sin(it * 6 * PI) }.toDoubleArray(),
        ),
        overtakes = listOf(Overtake(3.5, hamilton, verstappen, 2)),
        timeAt = Line(doubleArrayOf(1.0, 6.0), doubleArrayOf(0.0, 500.0)),
        orders = listOf(0.0 to listOf(russell, verstappen, hamilton, norris), 250.0 to listOf(russell, hamilton, verstappen, norris)),
        flags = mapOf(RaceFlag.SAFETY_CAR to listOf(4..4)),
        gaps = RaceGaps(
            byDriver = mapOf(
                russell to DriverGaps((1..5).associateWith { 0.0 }, listOf(2), isOut = false),
                hamilton to DriverGaps((1..5).associateWith { it * 3.0 }, listOf(3), isOut = false),
                verstappen to DriverGaps((1..5).associateWith { if (it < 4) it * 2.0 else it * 4.0 }, listOf(4), isOut = false),
                norris to DriverGaps((1..3).associateWith { it * 10.0 }, emptyList(), isOut = true),
            ),
            battles = listOf(PitBattle(hamilton, verstappen, 3, 4, isUndercut = true, isLongStop = true, isSafetyCar = true)),
        ),
    )
}

@Preview(widthDp = 400, heightDp = 600)
@Composable
fun CircuitCardPreview() {
    MotorsportStatsTheme {
        CircuitCard(
            map = previewRaceMap,
            circuit = previewRaceMap.circuit!!,
            lap = { 3.6 },
            leaders = previewRaceMap.frameAt(3.6).rows.take(3),
            lapNumber = 3,
            overtakes = previewRaceMap.overtakes,
            hasLapped = false,
            showNotice = true,
            highlighted = previewRaceMap.drivers[1],
            onHighlight = {},
        )
    }
}

/** Bottas is lapped in the middle of the fourth lap. */
val previewLappedRaceMap = RaceMap(
    firstLap = 1,
    laps = 5,
    drivers = previewRaceMap.drivers + previewDriver("BOT", "Bottas", 0xFF52E252, Tyre.HARD, 140.0, 4),
    circuit = previewRaceMap.circuit,
    overtakes = emptyList(),
    timeAt = Line(doubleArrayOf(1.0, 6.0), doubleArrayOf(0.0, 500.0)),
    orders = emptyList(),
    flags = emptyMap(),
)

@Preview(widthDp = 400, heightDp = 600)
@Composable
fun CircuitCardLappedPreview() {
    val map = previewLappedRaceMap
    MotorsportStatsTheme {
        CircuitCard(
            map = map,
            circuit = map.circuit!!,
            lap = { 5.4 },
            leaders = map.frameAt(5.4).rows.take(3),
            lapNumber = 5,
            overtakes = emptyList(),
            hasLapped = true,
            showNotice = true,
            highlighted = null,
            onHighlight = {},
        )
    }
}
