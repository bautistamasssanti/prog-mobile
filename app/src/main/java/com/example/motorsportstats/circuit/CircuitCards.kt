package com.example.motorsportstats.circuit

import com.example.motorsportstats.ui.theme.XSSpacing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.motorsportstats.R
import com.example.motorsportstats.components.standings.PointsBadge
import com.example.motorsportstats.components.standings.f1.StandingsTabButton
import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.circuit.CircuitRace
import com.example.motorsportstats.data.f1.circuit.CircuitWin
import com.example.motorsportstats.data.f1.circuit.Lap
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.functions.CircuitStats
import com.example.motorsportstats.functions.CircuitVersion
import com.example.motorsportstats.functions.LapRecord
import com.example.motorsportstats.functions.TrackLayout
import com.example.motorsportstats.functions.WinnerGrids
import com.example.motorsportstats.functions.getCircuitVersions
import com.example.motorsportstats.functions.lapTimeText
import com.example.motorsportstats.functions.ordinal
import com.example.motorsportstats.functions.outOfScale
import com.example.motorsportstats.functions.yearsText
import com.example.motorsportstats.raceAnalysis.AnalysisCard
import com.example.motorsportstats.raceAnalysis.NumbersRow
import com.example.motorsportstats.raceAnalysis.decimals
import com.example.motorsportstats.raceAnalysis.otherColor
import com.example.motorsportstats.seasonAnalysis.ChartLine
import com.example.motorsportstats.seasonAnalysis.SeasonChart
import com.example.motorsportstats.seasonAnalysis.chartSize
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.SPadding
import com.example.motorsportstats.ui.theme.SRadius
import com.example.motorsportstats.ui.theme.XXSLineWidth
import com.example.motorsportstats.ui.theme.red400
import kotlin.math.abs
import kotlin.math.roundToInt

private const val WINNERS_SHOWN = 6
private const val RACES_SHOWN = 5
private const val MARKS = 6
private const val FEWEST_ROUNDS_PER_MARK = 5
private val TALLEST_BAR = 72.dp

internal fun kmText(km: Double) = decimals(km, 3)
private fun CircuitWin.winnerNames() = winners.joinToString(" / ") { it.Driver.run { "$givenName $familyName" } }

@Composable
private fun speedText(speed: Double) = stringResource(R.string.km_per_hour, decimals(speed, 1))

@Composable
private fun InfoRow(title: String, detail: String = "", onClick: (() -> Unit)? = null, end: @Composable () -> Unit) = Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(MSpacing),
    modifier = Modifier
        .fillMaxWidth()
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier.semantics(mergeDescendants = true) {})
        .heightIn(min = 48.dp)
        .padding(vertical = SPadding),
) {
    Column(modifier = Modifier.weight(1f)) {
        Text(text = title, style = MaterialTheme.typography.titleSmall)
        if (detail.isNotEmpty()) Text(text = detail, style = MaterialTheme.typography.bodySmall)
    }
    end()
}

/** Each item with a line between them. The ones after [most] wait for "See all". */
@Composable
private fun <T> Rows(items: List<T>, most: Int = items.size, row: @Composable (T) -> Unit) = Column {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    items.take(if (isOpen) items.size else most).forEachIndexed { index, item ->
        if (index > 0) HorizontalDivider(thickness = XXSLineWidth, color = MaterialTheme.colorScheme.secondary)
        row(item)
    }
    if (!isOpen && items.size > most) TextButton(onClick = { isOpen = true }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
        Text(text = stringResource(R.string.see_all, items.size), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
internal fun RecordsCard(version: CircuitVersion) = AnalysisCard(stringResource(R.string.lap_records)) {
    val since = stringResource(R.string.since)
    val race = stringResource(R.string.record_race) to version.stats.raceRecords
    val qualifying = stringResource(R.string.record_qualifying) to version.stats.qualifyingRecords
    Rows(
        listOf(race, qualifying).flatMap { (name, records) ->
            // The speed only matters to compare different lengths
            if (version.layout != null || records.size < 2) records.take(1).map { name to it }
            else listOf(R.string.record_by_time, R.string.record_by_speed).map { stringResource(it, name) }.zip(records)
        }
    ) { (name, record) ->
        InfoRow(name, "${record.lap.driver} · ${record.lap.team} · ${record.season}") {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(XSSpacing)) {
                PointsBadge(lapTimeText(record.lap.millis), style = MaterialTheme.typography.titleSmall)
                if (record.km > 0) Text(text = speedText(record.speed), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    if (version.records.isNotEmpty()) {
        Text(text = stringResource(R.string.each_layout_record), style = MaterialTheme.typography.titleMedium)
        Rows(version.records) { (layout, record) ->
            InfoRow("${layout.yearsText(since).replaceFirstChar { it.uppercase() }} · ${kmText(record.km)} km", "${record.lap.driver}, ${record.season} · ${speedText(record.speed)}") {
                Text(text = lapTimeText(record.lap.millis), style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

/** The time of each pole or, if the layouts change, its speed. */
@Composable
internal fun PolesCard(version: CircuitVersion) {
    val isSpeed = version.layout == null
    val poles = version.stats.poles
    var chosen by rememberSaveable { mutableIntStateOf(poles.lastIndex) }
    val edge = remember(poles) { if (isSpeed) emptySet() else poles.outOfScale() }
    fun value(pole: LapRecord) = if (isSpeed) pole.speed else pole.lap.millis / 1000.0
    val shown = poles.filterIndexed { index, _ -> index !in edge }.map(::value)
    val mark: (Double) -> String = { if (isSpeed) "${it.roundToInt()}" else lapTimeText((it * 1000).roundToInt().toLong()).dropLast(2) }

    val pole = poles[chosen.coerceAtMost(poles.lastIndex)]
    val before = poles.getOrNull(chosen - 1).takeIf { chosen !in version.firstPoles }
    val name = "${pole.season} · ${pole.lap.driver}"
    val amount = if (isSpeed) speedText(pole.speed) else lapTimeText(pole.lap.millis)
    val change = before?.let { changeText(pole, it, isSpeed) }.orEmpty()
    val title = stringResource(if (isSpeed) R.string.pole_speed_by_year else R.string.pole_by_year)
    AnalysisCard(title, stringResource(if (isSpeed) R.string.pole_speed_help else R.string.touch_the_chart)) {
        // Over the chart, where the hand does not cover it
        Column(modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
            InfoRow(name, listOf(pole.lap.team, change).filter { it.isNotEmpty() }.joinToString("\n")) {
                PointsBadge(amount, style = MaterialTheme.typography.titleSmall)
            }
        }
        SeasonChart(
            rounds = poles.indices.toList(),
            lines = listOf(ChartLine(poles.indices.associateWith { value(poles[it]) }, MaterialTheme.colorScheme.onSurface, name = "")),
            most = shown.max(),
            least = shown.min(),
            mark = mark,
            edgeMark = mark.takeIf { edge.isNotEmpty() },
            cuts = version.firstPoles,
            label = { "${poles[it].season}" },
            roundsPerMark = maxOf(FEWEST_ROUNDS_PER_MARK, (poles.size + MARKS - 1) / MARKS),
            description = "$title. $name, $amount",
            chosen = chosen,
            onChoose = { if (it != null) chosen = it },
            modifier = chartSize(),
        )
    }
}

@Composable
private fun changeText(pole: LapRecord, before: LapRecord, isSpeed: Boolean): String {
    val faster = if (isSpeed) pole.speed - before.speed else (before.lap.millis - pole.lap.millis) / 1000.0
    val amount = if (isSpeed) speedText(abs(faster)) else stringResource(R.string.seconds_short, decimals(abs(faster), 3))
    return when {
        faster == 0.0 -> stringResource(R.string.pole_same, before.season)
        else -> stringResource(if (faster > 0) R.string.pole_faster else R.string.pole_slower, amount, before.season)
    }
}

/** All that needs to know who won. */
@Composable
internal fun WinsCards(stats: CircuitStats, onOpen: (CircuitWin) -> Unit) {
    stats.grids?.let { GridsCard(it) }
    WinnersCard(stats)
    HighlightsCard(stats)
    AnalysisCard(stringResource(R.string.races_title)) {
        Rows(stats.wins, RACES_SHOWN) { win ->
            InfoRow("${win.season} · ${win.winnerNames()}", win.winners.first().Constructor.name, onClick = { onOpen(win) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
            }
        }
    }
}

@Composable
private fun GridsCard(grids: WinnerGrids) = AnalysisCard(stringResource(R.string.pole_to_win)) {
    fun percent(part: Int) = "${(100.0 * part / grids.races).roundToInt()}%"
    NumbersRow(
        listOf(
            percent(grids.fromPole) to stringResource(R.string.won_from_pole, grids.fromPole, grids.races),
            percent(grids.fromFirstThree) to stringResource(R.string.won_from_three),
            ordinal(grids.furthest) to stringResource(R.string.won_from_furthest, grids.furthestWin.winners.joinToString(" / ") { it.Driver.familyName }, grids.furthestWin.season),
        )
    )
    val last = stringResource(R.string.from_eleven)
    val labels = grids.places.indices.map { if (it == grids.places.lastIndex) last else "${it + 1}" }
    val title = stringResource(R.string.where_winners_started)
    val parts = labels.zip(grids.places).filter { it.second > 0 }.map { (label, wins) -> stringResource(R.string.winners_from, wins, label) }
    Text(text = title, style = MaterialTheme.typography.titleMedium)
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(SPadding),
        modifier = Modifier.clearAndSetSemantics { contentDescription = "$title: ${parts.joinToString()}" },
    ) {
        labels.zip(grids.places).forEachIndexed { index, (label, wins) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                if (wins > 0) Text(text = "$wins", style = MaterialTheme.typography.labelSmall)
                Spacer(
                    Modifier
                        .fillMaxWidth()
                        .height(TALLEST_BAR * (wins.toFloat() / grids.places.max()))
                        .background(if (index == 0) red400 else otherColor, RoundedCornerShape(topStart = SRadius, topEnd = SRadius))
                )
                Text(text = label, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun WinnersCard(stats: CircuitStats) = AnalysisCard(stringResource(R.string.winners)) {
    var isTeams by rememberSaveable { mutableStateOf(false) }
    Row {
        StandingsTabButton(!isTeams, { isTeams = false }, R.string.driver_standings, Modifier.weight(1f), MaterialTheme.typography.titleMedium)
        StandingsTabButton(isTeams, { isTeams = true }, R.string.teams, Modifier.weight(1f), MaterialTheme.typography.titleMedium)
    }
    Rows(if (isTeams) stats.teams else stats.drivers, WINNERS_SHOWN) { winner ->
        InfoRow(winner.name, winner.seasons.joinToString()) { PointsBadge("${winner.seasons.size}", Modifier.widthIn(min = 32.dp), MaterialTheme.typography.titleSmall) }
    }
}

@Composable
private fun HighlightsCard(stats: CircuitStats) {
    val facts = listOfNotNull(
        stats.closest?.let { Triple(R.string.closest_finish, "${it.winnerNames()}, ${it.season}", stringResource(R.string.seconds_short, decimals(it.gapMillis!! / 1000.0, 3))) },
        stats.streak?.let { Triple(R.string.longest_streak, "${it.name}, ${it.first}–${it.last}", stringResource(R.string.in_a_row, it.wins)) },
        stats.homeWins.takeIf { it > 0 }?.let { Triple(R.string.wins_at_home, "", stringResource(R.string.part_of, it, stats.wins.size)) },
        stats.titles.takeIf { it.isNotEmpty() }?.let { Triple(R.string.titles_decided, it.joinToString(), "${it.size}") },
    )
    if (facts.isNotEmpty()) AnalysisCard(stringResource(R.string.highlights)) {
        Rows(facts) { (title, detail, value) -> InfoRow(stringResource(title), detail) { Text(text = value, style = MaterialTheme.typography.titleSmall) } }
    }
}

private fun previewWin(season: Int, name: String, team: String, grid: Int, gap: Long?) = CircuitWin(
    season, 15,
    listOf(Result("", "1", "1", "", Driver(driverId = name, givenName = name.first() + ".", familyName = name, nationality = "Italian"), Constructor(constructorId = team, name = team), "$grid", "", "", null, null)),
    gap,
)

/** Two layouts, with some numbers of Monza. */
val previewCircuit = CircuitPage(
    name = "Autodromo Nazionale di Monza", url = "https://en.wikipedia.org/wiki/Monza_Circuit", start = 1,
    versions = getCircuitVersions(
        layouts = listOf(
            TrackLayout(listOf(listOf(1997, 1999)), false, "M 20 400 L 300 120 C 340 80 400 80 440 120 L 480 160 L 450 190 L 45 425 Z", turns = 10),
            TrackLayout(listOf(listOf(2000, 2026)), true, "M 20 400 L 300 120 C 340 80 400 80 440 120 L 480 160 L 450 190 L 400 140 C 380 125 350 125 330 140 L 45 425 Z", turns = 11),
        ),
        races = listOf(1997 to 83_990L, 1998 to 85_289L, 1999 to 82_432L, 2022 to 80_161L, 2023 to 80_294L, 2024 to 79_327L, 2025 to 78_792L, 2026 to 95_786L).map { (season, pole) ->
            CircuitRace(season, 15, if (season < 2000) 5.77 else 5.793, Lap(pole, "Verstappen", "Red Bull"), fastest = Lap(pole + 2_109, "Norris", "McLaren"), isDecider = season == 1999)
        },
        wins = listOf(
            previewWin(1997, "Coulthard", "McLaren", 6, 1_937), previewWin(1998, "Schumacher", "Ferrari", 1, 37_977), previewWin(1999, "Frentzen", "Jordan", 2, 3_272),
            previewWin(2022, "Verstappen", "Red Bull", 7, 2_446), previewWin(2023, "Verstappen", "Red Bull", 2, 6_064), previewWin(2024, "Leclerc", "Ferrari", 4, 2_664),
            previewWin(2025, "Verstappen", "Red Bull", 1, 19_207), previewWin(2026, "Antonelli", "Mercedes", 19, 3_857),
        ),
        country = "Italy",
    ),
)
