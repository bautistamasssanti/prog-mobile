package com.example.motorsportstats.seasonAnalysis

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.example.motorsportstats.R
import com.example.motorsportstats.components.commons.RetryButton
import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.qualifying.QualifyingResult
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.data.f1.season.DriverSeason
import com.example.motorsportstats.data.f1.standings.DriverStanding
import com.example.motorsportstats.functions.getDriverSeasons
import com.example.motorsportstats.functions.getDuel
import com.example.motorsportstats.functions.median
import com.example.motorsportstats.raceAnalysis.AnalysisCard
import com.example.motorsportstats.raceAnalysis.ColorKey
import com.example.motorsportstats.raceAnalysis.decimals
import com.example.motorsportstats.raceAnalysis.otherColor
import com.example.motorsportstats.ui.theme.MSpacing
import java.util.Locale
import kotlin.math.abs

private const val MOST_TEAMMATES = 3

@Composable
internal fun DriverHighlightsCard(shown: List<DriverSeason>) {
    val colors = comparedColors
    AnalysisCard(stringResource(R.string.highlights), stringResource(R.string.highlights_help)) {
        Row(horizontalArrangement = Arrangement.spacedBy(MSpacing)) {
            Spacer(Modifier.weight(1.4f))
            shown.forEachIndexed { index, driver ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    ColorKey(colors[index])
                    Text(
                        text = driver.name,
                        style = MaterialTheme.typography.titleSmall,
                        textAlign = TextAlign.Center,
                        maxLines = if (' ' in driver.name) 2 else 1, // so a large text does not cut a surname in two
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(text = driver.teams.joinToString(), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                }
            }
        }
        HighlightRow(R.string.race_wins, shown) { it.wins }
        HighlightRow(R.string.podiums, shown) { it.podiums }
        HighlightRow(R.string.first_place_starts, shown) { it.firstPlaceStarts }
        HighlightRow(R.string.races_in_points, shown) { it.racesInPoints }
        HighlightRow(R.string.retired, shown, isLeastBest = true) { it.retirements }
    }
}

@Composable
internal fun HeadToHeadCard(first: DriverSeason, second: DriverSeason, hasQualifying: Boolean) {
    AnalysisCard(stringResource(R.string.head_to_head), stringResource(R.string.head_to_head_help)) {
        DuelRows(first, second, comparedColors, hasQualifying)
    }
}

/** Without the other one on screen if the head to head already says the same. */
private fun DriverSeason.teammatesBesides(other: DriverSeason?) =
    teammates.filter { it.id != other?.id || getDuel(this, other, it.rounds) != getDuel(this, other) }.take(MOST_TEAMMATES)

@Composable
internal fun TeammatesCard(all: List<DriverSeason>, shown: List<DriverSeason>, hasQualifying: Boolean) {
    val colors = comparedColors
    val teammates = remember(shown) { shown.map { driver -> driver.teammatesBesides(shown.find { it != driver }) } }
    if (shown.indices.all { teammates[it].isEmpty() && shown[it].teammates.isNotEmpty() }) return
    AnalysisCard(stringResource(R.string.against_teammate), stringResource(R.string.against_teammate_help)) {
        shown.forEachIndexed { index, driver ->
            for (teammate in teammates[index]) {
                val other = all.first { it.id == teammate.id }
                Text(text = stringResource(R.string.duel_of, driver.name, other.name), style = MaterialTheme.typography.titleMedium)
                DuelRows(driver, other, listOf(colors[index], otherColor), hasQualifying, teammate.rounds)
            }
            if (driver.teammates.isEmpty()) Text(text = stringResource(R.string.no_teammate, driver.name), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun DuelRows(first: DriverSeason, second: DriverSeason, colors: List<Color>, hasQualifying: Boolean, rounds: Set<Int>? = null) {
    val duel = remember(first, second, rounds) { getDuel(first, second, rounds) }
    val names = listOf(first.name, second.name)
    DuelBar(R.string.duel_races, R.string.never_finished_both, names, duel.races, colors)
    if (!hasQualifying) return
    DuelBar(R.string.duel_qualifyings, R.string.never_qualified_both, names, duel.qualifyings, colors)
    val pace = duel.pace ?: return
    val difference = gapText(abs(pace))
    Text(
        text = if (difference == gapText(0.0)) stringResource(R.string.same_pace) else stringResource(R.string.usually_faster, names[if (pace > 0) 0 else 1], difference),
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun DuelBar(@StringRes title: Int, @StringRes never: Int, names: List<String>, won: Pair<Int, Int>, colors: List<Color>) {
    Column {
        Text(text = stringResource(title), style = MaterialTheme.typography.titleSmall)
        if (won.first + won.second == 0) Text(text = stringResource(never), style = MaterialTheme.typography.bodyMedium)
        else SplitBar(won.toList().mapIndexed { index, races -> Part(races.toDouble(), "${names[index]} $races", colors[index]) })
    }
}

@Composable
internal fun ResultsCard(shown: List<DriverSeason>) {
    val colors = comparedColors
    AnalysisCard(stringResource(R.string.results), stringResource(R.string.results_help)) {
        val texts = shown.map { driver ->
            val places = driver.finishes.values
            if (places.isEmpty()) stringResource(R.string.never_classified)
            else stringResource(R.string.best_and_usual, places.min(), pointsText(median(places.map { it.toDouble() })))
        }
        val spoken = shown.mapIndexed { index, driver -> stringResource(R.string.results_of, driver.name, texts[index], driver.outs) }
        EntryLine(shown[0], colors[0], texts[0], spoken[0])
        ResultsChart(shown, spoken.joinToString(), chartSize())
        if (shown.size > 1) EntryLine(shown[1], colors[1], texts[1], spoken[1])
    }
}

/** They come from another API, after the rest. */
sealed interface SeasonStarts {
    data object None : SeasonStarts // that API begins in 2023
    data object Loading : SeasonStarts
    data object Failed : SeasonStarts
    class Ready(val places: Map<String, List<Int>>) : SeasonStarts // the ones won in each start, by driver
}

@Composable
internal fun PlacesGainedCard(shown: List<DriverSeason>, starts: SeasonStarts, onRetry: () -> Unit) {
    val colors = comparedColors
    AnalysisCard(stringResource(R.string.places_gained_title)) {
        if (starts != SeasonStarts.None) {
            SectionTitle(R.string.at_the_start, R.string.at_the_start_help)
            when (starts) {
                is SeasonStarts.Ready -> shown.forEachIndexed { index, driver -> StartsOf(driver, starts.places[driver.id].orEmpty(), colors[index]) }
                SeasonStarts.Failed -> {
                    Text(text = stringResource(R.string.no_starts), style = MaterialTheme.typography.bodyMedium)
                    RetryButton(onClick = onRetry)
                }
                else -> Text(text = stringResource(R.string.loading_starts), style = MaterialTheme.typography.bodyMedium)
            }
        }
        SectionTitle(R.string.to_the_finish, R.string.to_the_finish_help)
        shown.forEachIndexed { index, driver -> AverageLine(driver, driver.gridToFinish, colors[index]) }
    }
}

@Composable
private fun SectionTitle(@StringRes title: Int, @StringRes help: Int) = Column {
    Text(text = stringResource(title), style = MaterialTheme.typography.titleMedium)
    Text(text = stringResource(help), style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun StartsOf(driver: DriverSeason, places: List<Int>, color: Color) {
    AverageLine(driver, places.takeIf { it.isNotEmpty() }?.average(), color)
    if (places.isEmpty()) return
    SplitBar(
        listOf(
            Triple(R.string.places_won, places.count { it > 0 }, color),
            Triple(R.string.places_kept, places.count { it == 0 }, shade(color, 1)),
            Triple(R.string.places_lost_times, places.count { it < 0 }, otherColor.copy(alpha = 0.5f)),
        ).map { (text, times, shade) -> Part(times.toDouble(), stringResource(text, times), shade) }
    )
    Text(text = pluralStringResource(R.plurals.starts_counted, places.size, places.size), style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun AverageLine(driver: DriverSeason, average: Double?, color: Color) {
    val text = when {
        average == null -> "–"
        abs(average) < 0.005 -> decimals(0.0, 2)
        else -> decimals(average, 2, sign = true)
    }
    EntryLine(driver, color, text, spoken = "${driver.name}, $text")
}

private val previewTeamOf = mapOf(
    "Norris" to "McLaren", "Piastri" to "McLaren", "Verstappen" to "Red Bull", "Pérez" to "Red Bull", "Lawson" to "Red Bull", "Leclerc" to "Ferrari",
)

private fun previewDriver(name: String) = Driver(driverId = name.lowercase(), familyName = name)
private fun previewTeamFor(name: String) = previewTeamOf.getValue(name).let { Constructor(constructorId = it, name = it) }

/** In the order of the finish and of the grid, which is the one of the qualifying too. */
private fun previewRace(finished: List<String>, out: List<String>, grid: List<String>) = (finished + out).mapIndexed { index, name ->
    Result(
        number = name, position = "${index + 1}", positionText = if (name in out) "R" else "${index + 1}",
        points = if (name in out) "0" else "${listOf(25, 18, 15, 12, 10)[index]}",
        Driver = previewDriver(name), Constructor = previewTeamFor(name), grid = "${grid.indexOf(name) + 1}", laps = "", status = "", Time = null, FastestLap = null,
    )
}

private val previewGrids = listOf(
    listOf("Verstappen", "Norris", "Piastri", "Leclerc", "Pérez"), listOf("Norris", "Verstappen", "Leclerc", "Piastri", "Pérez"),
    listOf("Norris", "Verstappen", "Leclerc", "Piastri", "Pérez"), listOf("Verstappen", "Norris", "Piastri", "Leclerc", "Pérez"),
    listOf("Norris", "Verstappen", "Piastri", "Leclerc", "Lawson"), listOf("Norris", "Piastri", "Verstappen", "Leclerc", "Lawson"),
)

private val previewFinishes = listOf(
    listOf("Verstappen", "Norris", "Leclerc", "Piastri", "Pérez"), listOf("Verstappen", "Leclerc", "Norris", "Pérez", "Piastri"),
    listOf("Norris", "Verstappen", "Piastri", "Leclerc"), listOf("Norris", "Piastri", "Leclerc", "Verstappen"),
    listOf("Piastri", "Norris", "Verstappen", "Leclerc", "Lawson"), listOf("Norris", "Leclerc", "Verstappen", "Lawson"),
)

internal val previewResults = previewFinishes.withIndex()
    .associate { (index, finished) -> index + 1 to previewRace(finished, previewGrids[index] - finished.toSet(), previewGrids[index]) }

val previewDrivers = getDriverSeasons(
    results = previewResults,
    sprints = emptyMap(),
    qualifying = previewGrids.withIndex().associate { (index, grid) ->
        index + 1 to grid.mapIndexed { place, name ->
            QualifyingResult(
                position = "${place + 1}", Driver = previewDriver(name), Constructor = previewTeamFor(name),
                Q1 = String.format(Locale.US, "1:%06.3f", 20 + place * 0.08),
            )
        }
    },
    standings = listOf("Norris" to "126", "Verstappen" to "105", "Leclerc" to "90", "Piastri" to "80", "Pérez" to "22", "Lawson" to "22")
        .mapIndexed { index, (name, points) -> DriverStanding("${index + 1}", "${index + 1}", points, "0", previewDriver(name), listOf(previewTeamFor(name))) },
)

@Preview(widthDp = 400)
@Composable
fun DriverHighlightsCardPreview() = CardPreview { DriverHighlightsCard(previewDrivers.drivers.take(2)) }

@Preview(widthDp = 400)
@Composable
fun HeadToHeadCardPreview() = CardPreview { HeadToHeadCard(previewDrivers.drivers[0], previewDrivers.drivers[1], hasQualifying = true) }

@Preview(widthDp = 400)
@Composable
fun TeammatesCardPreview() = CardPreview { TeammatesCard(previewDrivers.drivers, previewDrivers.drivers.subList(1, 3), hasQualifying = true) }

val previewStarts = SeasonStarts.Ready(mapOf("norris" to listOf(-1, 0, -1, 0, 1), "verstappen" to listOf(0, 1, 0, 1, 2)))

@Preview(widthDp = 400)
@Composable
fun PlacesGainedCardPreview() = CardPreview { PlacesGainedCard(previewDrivers.drivers.take(2), previewStarts) {} }

@Preview(widthDp = 400)
@Composable
fun PlacesGainedFailedPreview() = CardPreview { PlacesGainedCard(previewDrivers.drivers.take(2), SeasonStarts.Failed) {} }

@Preview(widthDp = 400)
@Composable
fun ResultsCardPreview() = CardPreview { ResultsCard(previewDrivers.drivers.take(2)) }
