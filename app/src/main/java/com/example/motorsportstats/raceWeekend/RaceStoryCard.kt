package com.example.motorsportstats.raceWeekend

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.motorsportstats.R
import com.example.motorsportstats.components.commons.CircularLoader
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.race.DriverStory
import com.example.motorsportstats.data.f1.race.RaceFlag
import com.example.motorsportstats.data.f1.race.RaceStory
import com.example.motorsportstats.data.f1.race.RaceWeather
import com.example.motorsportstats.data.f1.race.Stint
import com.example.motorsportstats.data.f1.race.Tyre
import com.example.motorsportstats.data.f1.race.TyreChange
import com.example.motorsportstats.ui.theme.LPadding
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MRadius
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.MotorsportStatsTheme
import com.example.motorsportstats.ui.theme.SPadding
import com.example.motorsportstats.ui.theme.SRadius
import com.example.motorsportstats.ui.theme.SSpacing
import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.XSPadding
import com.example.motorsportstats.ui.theme.XSSpacing
import com.example.motorsportstats.ui.theme.XXSLineWidth
import com.example.motorsportstats.ui.theme.charcoal
import com.example.motorsportstats.ui.theme.flagRed
import com.example.motorsportstats.ui.theme.flagYellow
import com.example.motorsportstats.ui.theme.grey400
import com.example.motorsportstats.ui.theme.rainBlue
import com.example.motorsportstats.ui.theme.red400
import com.example.motorsportstats.ui.theme.seaShell
import com.example.motorsportstats.ui.theme.tyreHard
import com.example.motorsportstats.ui.theme.tyreIntermediate
import com.example.motorsportstats.ui.theme.tyreMedium
import com.example.motorsportstats.ui.theme.tyreSoft
import com.example.motorsportstats.ui.theme.tyreWet
import java.util.Locale
import kotlin.math.roundToInt

private const val LAPS_PER_MARK = 10
private const val MIN_SHARE_FOR_LETTER = 0.05f // of the race, below it the letter does not fit
private const val MIN_SHARE_FOR_DNF = 0.12f

internal val Tyre.label @StringRes get() = when (this) {
    Tyre.SOFT -> R.string.tyre_soft
    Tyre.MEDIUM -> R.string.tyre_medium
    Tyre.HARD -> R.string.tyre_hard
    Tyre.INTERMEDIATE -> R.string.tyre_intermediate
    Tyre.WET -> R.string.tyre_wet
    Tyre.UNKNOWN -> R.string.tyre_unknown
}

private val Tyre.letter get() = if (this == Tyre.UNKNOWN) "?" else name.take(1)

private val Tyre.color get() = when (this) {
    Tyre.SOFT -> tyreSoft
    Tyre.MEDIUM -> tyreMedium
    Tyre.HARD -> tyreHard
    Tyre.INTERMEDIATE -> tyreIntermediate
    Tyre.WET -> tyreWet
    Tyre.UNKNOWN -> grey400
}

/** Everything shares the same lap axis, so it is easy to see who reacted to the rain or to a safety car. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RaceStoryCard(story: RaceStory?, onOpenMap: () -> Unit = {}, onOpenAnalysis: () -> Unit = {}) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SPadding),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(LPadding),
            verticalArrangement = Arrangement.spacedBy(MSpacing),
        ) {
            Column {
                Text(text = stringResource(R.string.race_story), style = MaterialTheme.typography.titleLarge)
                HorizontalDivider(thickness = XSLineWidth, color = red400)
            }
            if (story == null) {
                CircularLoader()
            } else {
                // Side by side, or one below the other if the text is too large
                FlowRow(horizontalArrangement = Arrangement.spacedBy(MSpacing)) {
                    Button(
                        onClick = onOpenMap,
                        colors = ButtonDefaults.buttonColors(contentColor = seaShell),
                        contentPadding = PaddingValues(horizontal = MPadding),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Text(text = stringResource(R.string.race_map), modifier = Modifier.padding(start = SSpacing), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenAnalysis,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                        contentPadding = PaddingValues(horizontal = MPadding),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = stringResource(R.string.race_analysis), maxLines = 1)
                    }
                }
                story.weather?.let { WeatherSummary(it, story.rain, story.laps) }
                Column(verticalArrangement = Arrangement.spacedBy(XSSpacing)) {
                    LapStrip(R.string.rain, story.rain, story.laps, rainBlue)
                    LapStrip(R.string.safety_car_short, story.flags[RaceFlag.SAFETY_CAR].orEmpty(), story.laps, flagYellow)
                    LapStrip(R.string.virtual_safety_car_short, story.flags[RaceFlag.VIRTUAL_SAFETY_CAR].orEmpty(), story.laps, flagYellow)
                    LapStrip(R.string.red_flag_short, story.flags[RaceFlag.RED].orEmpty(), story.laps, flagRed)
                    LapAxis(story.laps)
                    DriverStints(story)
                }
                TyreReferences(story.drivers.flatMap { driver -> driver.stints.map { it.tyre } }.distinct().sorted())
                Text(text = stringResource(R.string.openf1_credit), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun WeatherSummary(weather: RaceWeather, rain: List<IntRange>, laps: Int) {
    val rainLaps = rain.sumOf { it.count() }
    Row(horizontalArrangement = Arrangement.spacedBy(MSpacing)) {
        for ((label, value) in listOf(
            R.string.track to degrees(weather.track),
            R.string.air to degrees(weather.air),
            R.string.rain to if (rainLaps == 0) stringResource(R.string.no) else stringResource(R.string.rain_laps, rainLaps, laps),
        )) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) {}
            ) {
                Text(text = stringResource(label), style = MaterialTheme.typography.bodySmall)
                Text(text = value, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

private fun degrees(range: ClosedFloatingPointRange<Double>): String {
    val (min, max) = range.start.roundToInt() to range.endInclusive.roundToInt()
    return if (min == max) "$min °C" else "$min–$max °C"
}

/** A name on the left and the laps on the right: the base of every line of the card. */
@Composable
private fun LapRow(
    label: String,
    modifier: Modifier = Modifier,
    height: Int = 20,
    isTitle: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val fontScale = LocalDensity.current.fontScale // the sp of large sizes grow less, so they are not enough for the text
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height((height * fontScale).dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = if (isTitle) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.width((44 * fontScale).dp),
        )
        content()
    }
}

@Composable
private fun RowScope.Laps(amount: Int, content: @Composable () -> Unit = {}) {
    if (amount > 0) Box(modifier = Modifier.weight(amount.toFloat())) { content() }
}

/** In the light theme the border separates the white and the light colors from the card. */
@Composable
private fun Modifier.lapBar(color: Color): Modifier {
    val shape = RoundedCornerShape(SRadius)
    return background(color, shape)
        .then(if (isSystemInDarkTheme()) Modifier else Modifier.border(XXSLineWidth, charcoal, shape))
}

@Composable
private fun LapStrip(@StringRes label: Int, periods: List<IntRange>, laps: Int, color: Color) {
    if (periods.isEmpty()) return
    val name = stringResource(label)
    val spoken = stringResource(R.string.on_laps, name, periods.joinToString { if (it.first == it.last) "${it.first}" else "${it.first}–${it.last}" })
    LapRow(label = name, modifier = Modifier.clearAndSetSemantics { contentDescription = spoken }) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            HorizontalDivider(color = MaterialTheme.colorScheme.secondary)
            Row(modifier = Modifier.padding(vertical = SPadding)) {
                var lap = 1
                for (period in periods) {
                    Laps(period.first - lap)
                    Laps(period.count()) { Spacer(Modifier.fillMaxWidth().fillMaxHeight().lapBar(color)) }
                    lap = period.last + 1
                }
                Laps(laps - lap + 1)
            }
        }
    }
}

@Composable
private fun LapAxis(laps: Int) {
    LapRow(label = stringResource(R.string.lap), modifier = Modifier.clearAndSetSemantics {}) {
        for (mark in LAPS_PER_MARK..laps step LAPS_PER_MARK) {
            Laps(LAPS_PER_MARK) {
                Text(
                    text = "$mark",
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Laps(laps % LAPS_PER_MARK)
    }
}

@Composable
private fun DriverStints(story: RaceStory) {
    var opened by rememberSaveable { mutableStateOf("") }
    for (driver in story.drivers) {
        val id = driver.driver.driverId
        DriverStintsRow(
            story = driver,
            laps = story.laps,
            isOpen = opened == id,
            onClick = { opened = if (opened == id) "" else id },
        )
        if (opened == id) StopList(driver)
    }
}

@Composable
private fun DriverStintsRow(story: DriverStory, laps: Int, isOpen: Boolean, onClick: () -> Unit) {
    val fontScale = LocalDensity.current.fontScale
    val dnf = stringResource(R.string.DNF)
    val tyres = story.stints.map { "${stringResource(it.tyre.label)}, ${pluralStringResource(R.plurals.laps, it.laps.count(), it.laps.count())}" }
    val spoken = "${story.driver.familyName}: ${(tyres + listOfNotNull(dnf.takeIf { story.isRetired })).joinToString(". ")}"
    val state = stringResource(if (isOpen) R.string.stops_shown else R.string.stops_hidden)
    LapRow(
        label = story.driver.code.ifEmpty { story.driver.familyName.take(3).uppercase() },
        height = 28,
        isTitle = true,
        modifier = Modifier
            .clickable(onClickLabel = stringResource(R.string.show_stops), onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = spoken
                stateDescription = state
            },
    ) {
        for (stint in story.stints) {
            Laps(stint.laps.count()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .padding(vertical = SPadding)
                        .padding(end = XSPadding)
                        .lapBar(stint.tyre.color),
                ) {
                    if (stint.laps.count() >= laps * MIN_SHARE_FOR_LETTER * fontScale) TyreLetter(stint.tyre)
                }
            }
        }
        val missing = laps - story.laps
        Laps(missing) {
            // Without room it is still said when the driver is opened
            if (story.isRetired && missing >= laps * MIN_SHARE_FOR_DNF * fontScale) {
                Text(
                    text = dnf,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(start = SPadding),
                )
            }
        }
    }
}

@Composable
private fun TyreLetter(tyre: Tyre) {
    Text(
        text = tyre.letter,
        color = charcoal,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 12.sp,
        maxLines = 1,
        softWrap = false,
    )
}

private fun seconds(value: Double) = "%.1f".format(Locale.US, value)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StopList(story: DriverStory) {
    Column(
        verticalArrangement = Arrangement.spacedBy(SSpacing),
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(MRadius))
            .padding(MPadding),
    ) {
        for (stop in story.stops) {
            // With large text the time goes to the next line
            FlowRow(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {},
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(MSpacing)) {
                    Text(text = stringResource(R.string.lap_number, stop.lap), style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = "${stringResource(stop.from.label)} → ${stringResource(stop.to.label)}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Column(modifier = Modifier.padding(start = MPadding)) {
                    if (stop.underRedFlag) Text(text = stringResource(R.string.red_flag), style = MaterialTheme.typography.bodyMedium)
                    stop.stopSeconds?.let {
                        Text(text = stringResource(R.string.stop_seconds, seconds(it)), style = MaterialTheme.typography.bodyMedium)
                    }
                    stop.pitLaneSeconds?.let {
                        Text(text = stringResource(R.string.pit_lane_seconds, seconds(it)), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        if (story.stops.isEmpty()) Text(text = stringResource(R.string.no_stops), style = MaterialTheme.typography.bodyMedium)
        if (story.isRetired) {
            Text(
                text = stringResource(R.string.retired_after, pluralStringResource(R.plurals.laps, story.laps, story.laps)),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
internal fun TyreBadge(tyre: Tyre) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size((16 * LocalDensity.current.fontScale).dp)
            .lapBar(tyre.color),
    ) { TyreLetter(tyre) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TyreReferences(tyres: List<Tyre>) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(MSpacing),
        verticalArrangement = Arrangement.spacedBy(SSpacing),
    ) {
        for (tyre in tyres) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SSpacing),
                modifier = Modifier.clearAndSetSemantics {},
            ) {
                TyreBadge(tyre)
                Text(text = stringResource(tyre.label), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

val previewStory = RaceStory(
    laps = 52,
    drivers = listOf(
        DriverStory(
            driver = Driver(driverId = "max_verstappen", code = "VER", familyName = "Verstappen"),
            laps = 52,
            isRetired = false,
            stints = listOf(Stint(Tyre.MEDIUM, 1..26), Stint(Tyre.INTERMEDIATE, 27..38), Stint(Tyre.HARD, 39..52)),
            stops = listOf(TyreChange(26, Tyre.MEDIUM, Tyre.INTERMEDIATE, 2.4, 28.3), TyreChange(38, Tyre.INTERMEDIATE, Tyre.HARD, null, 29.0)),
        ),
        DriverStory(
            driver = Driver(driverId = "russell", code = "RUS", familyName = "Russell"),
            laps = 33,
            isRetired = true,
            stints = listOf(Stint(Tyre.MEDIUM, 1..31), Stint(Tyre.SOFT, 32..33)),
            stops = listOf(TyreChange(31, Tyre.MEDIUM, Tyre.SOFT, underRedFlag = true)),
        ),
        DriverStory(
            driver = Driver(driverId = "gasly", code = "GAS", familyName = "Gasly"),
            laps = 50,
            isRetired = true,
            stints = listOf(Stint(Tyre.WET, 1..50)),
            stops = emptyList(),
        ),
    ),
    flags = mapOf(RaceFlag.SAFETY_CAR to listOf(1..3, 28..30), RaceFlag.VIRTUAL_SAFETY_CAR to listOf(10..10), RaceFlag.RED to listOf(31..31)),
    rain = listOf(18..38, 44..45),
    weather = RaceWeather(track = 21.0..33.2, air = 14.4..14.4),
)

@Preview(showBackground = true)
@Composable
fun RaceStoryPreview() {
    MotorsportStatsTheme { RaceStoryCard(previewStory) }
}

@Preview(showBackground = true)
@Composable
fun RaceStoryDarkPreview() {
    MotorsportStatsTheme(darkTheme = true) { RaceStoryCard(previewStory) }
}

@Preview(showBackground = true, fontScale = 1.5f)
@Composable
fun RaceStoryLargeTextPreview() {
    MotorsportStatsTheme { RaceStoryCard(previewStory) }
}

@Preview(showBackground = true)
@Composable
fun StopListPreview() {
    MotorsportStatsTheme {
        Surface {
            Column(verticalArrangement = Arrangement.spacedBy(MSpacing), modifier = Modifier.padding(MPadding)) {
                previewStory.drivers.forEach { StopList(it) }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun RaceStoryLoadingPreview() {
    MotorsportStatsTheme { RaceStoryCard(null) }
}
