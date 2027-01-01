package com.example.motorsportstats.seasonAnalysis

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.animateBounds
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.motorsportstats.R
import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.components.standings.f1.StandingsTabButton
import com.example.motorsportstats.data.f1.season.DriverSeason
import com.example.motorsportstats.data.f1.season.FastestLapPoint
import com.example.motorsportstats.data.f1.season.PointsSystem
import com.example.motorsportstats.data.f1.season.SystemYears
import com.example.motorsportstats.data.f1.season.pointsSystemOf
import com.example.motorsportstats.data.f1.season.pointsSystems
import com.example.motorsportstats.data.f1.standings.ConstructorStanding
import com.example.motorsportstats.functions.Out
import com.example.motorsportstats.functions.RoundLeader
import com.example.motorsportstats.functions.SeasonTitle
import com.example.motorsportstats.functions.TitleData
import com.example.motorsportstats.functions.getChampions
import com.example.motorsportstats.functions.getTeamSeasons
import com.example.motorsportstats.functions.getTitle
import com.example.motorsportstats.functions.without
import com.example.motorsportstats.raceAnalysis.AnalysisCard
import com.example.motorsportstats.raceAnalysis.ChoiceBox
import com.example.motorsportstats.raceAnalysis.barHeight
import com.example.motorsportstats.raceAnalysis.otherColor
import com.example.motorsportstats.raceMap.highlightColor
import com.example.motorsportstats.ui.theme.LPadding
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MRadius
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.SPadding
import com.example.motorsportstats.ui.theme.XXSLineWidth
import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.XSRadius
import com.example.motorsportstats.ui.theme.seaShell
import com.example.motorsportstats.ui.theme.red400
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.math.abs

private const val SHOWN_PLACES = 10
private const val FIRST_FASTEST_LAPS = 2004 // the API does not know who made them before

/** The system is kept by one of its years, so it is found again when the systems join. */
internal class TitleChoice(
    isTeams: MutableState<Boolean>, systemYear: MutableState<Int?>, everyRace: MutableState<Boolean>, out: MutableState<Out>,
) {
    var isTeams by isTeams
    var systemYear by systemYear
    var everyRace by everyRace
    var out by out
}

private val outSaver = listSaver<Out, List<String>>(
    save = { listOf(it.drivers.toList(), it.teams.toList()) },
    restore = { (drivers, teams) -> Out(drivers.toSet(), teams.toSet()) },
)

@Composable
internal fun rememberTitleChoice(): TitleChoice {
    val isTeams = rememberSaveable { mutableStateOf(false) }
    val systemYear = rememberSaveable { mutableStateOf<Int?>(null) }
    val everyRace = rememberSaveable { mutableStateOf(false) }
    val out = rememberSaveable(stateSaver = outSaver) { mutableStateOf(Out()) }
    return remember { TitleChoice(isTeams, systemYear, everyRace, out) }
}

/** "1, 3 to 5". An end in [now] is written with [since]. */
internal fun rangesText(numbers: List<Int>, to: String, now: Int? = null, since: String = ""): String {
    val ranges = numbers.fold(emptyList<IntRange>()) { all, number ->
        if (all.lastOrNull()?.last == number - 1) all.dropLast(1).plusElement(all.last().first..number) else all.plusElement(number..number)
    }
    return ranges.joinToString { if (it.last == now) "$since ${it.first}" else if (it.first == it.last) "${it.first}" else "${it.first}$to${it.last}" }
}

@Composable
internal fun TitleTab(wholeSeason: TitleData, choice: TitleChoice, chosen: ChosenRace) {
    val data = remember(wholeSeason, choice.out) { wholeSeason.without(choice.out) }
    val (isTeams, everyRace) = choice.isTeams to choice.everyRace
    val lastYear = maxOf(LocalDate.now().year, data.year)
    val systems = remember(isTeams, everyRace, lastYear) { pointsSystems(isTeams, everyRace, lastYear) }
    val own = systems.first { data.year in it.years }
    val system = systems.find { choice.systemYear in it.years }.takeIf { it != own }
    val title = remember(data, isTeams, system, everyRace) { getTitle(data, isTeams, system?.years?.first(), everyRace) }
    // It is a championship per system, too much for the thread that draws
    val champions by produceState(emptyList<Pair<String, Int>>(), data, isTeams, everyRace) {
        value = withContext(Dispatchers.Default) { getChampions(data, isTeams, everyRace, lastYear) }
    }

    TitleControls(wholeSeason, choice, systems - own, system, lastYear)
    if (data.drivers.isEmpty()) {
        AnalysisCard(stringResource(R.string.title_fight)) { Text(text = stringResource(R.string.nobody_races), style = MaterialTheme.typography.bodyMedium) }
        return
    }
    val isReal = system == null && !everyRace && data.real == null
    TitleFightCard(data, title, isReal)
    StandingsCard(data, title, system?.system, hasChanges = !isReal, champions, chosen, isTeams)
}

@Composable
private fun TitleControls(data: TitleData, choice: TitleChoice, systems: List<SystemYears>, system: SystemYears?, lastYear: Int) {
    Column(modifier = Modifier.padding(horizontal = MPadding), verticalArrangement = Arrangement.spacedBy(SPadding)) {
        Row {
            listOf(R.string.driver_standings, R.string.teams).forEachIndexed { index, text ->
                StandingsTabButton(
                    isActive = choice.isTeams == (index == 1),
                    onClick = { choice.isTeams = index == 1 },
                    text = text,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
        SystemSelector(systems, system, choice.everyRace, lastYear) { choice.systemYear = it?.years?.first() }
        OutSelector(data, choice.out) { choice.out = it }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(choice.everyRace, role = Role.Switch) { choice.everyRace = it }
                .heightIn(min = 48.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(R.string.count_every_race), style = MaterialTheme.typography.titleSmall)
                Text(text = stringResource(R.string.count_every_race_help), style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = choice.everyRace, onCheckedChange = null, colors = SwitchDefaults.colors(checkedTrackColor = red400, checkedThumbColor = Color.White))
        }
    }
}

@Composable
private fun SystemSelector(systems: List<SystemYears>, chosen: SystemYears?, everyRace: Boolean, lastYear: Int, onChoose: (SystemYears?) -> Unit) {
    @Composable fun yearsOf(system: SystemYears?) =
        if (system == null) stringResource(R.string.as_it_was) else rangesText(system.years, "–", lastYear, stringResource(R.string.since))
    val description = stringResource(R.string.change_system, yearsOf(chosen))
    ChoiceBox(
        options = listOf(null) + systems,
        chosen = chosen,
        onChoose = onChoose,
        option = { option ->
            Column(modifier = Modifier.padding(vertical = SPadding)) {
                Text(text = yearsOf(option), style = MaterialTheme.typography.titleSmall)
                if (option != null) Text(text = ruleText(option.system, everyRace), style = MaterialTheme.typography.bodySmall)
            }
        },
    ) { open ->
        OutlinedButton(
            onClick = open,
            shape = RoundedCornerShape(MRadius),
            contentPadding = PaddingValues(MPadding),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .semantics { contentDescription = description },
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = yearsOf(chosen), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = if (chosen == null) stringResource(R.string.as_it_was_help) else ruleText(chosen.system, everyRace),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun ruleText(system: PointsSystem, everyRace: Boolean) = listOfNotNull(
    system.scale.joinToString("-"),
    if (system.fastestLap != FastestLapPoint.NO) stringResource(R.string.and_fastest_lap) else null,
    if (system.isLastDouble) stringResource(R.string.last_race_double) else null,
    if (system.onlyBestCar) stringResource(R.string.only_best_car) else null,
    if (everyRace || system.counted.isEmpty()) null
    else stringResource(R.string.best_of, system.counted.map { "${it.best} of ${it.of}" }.joinToString(" + ")),
).joinToString()

@Composable
internal fun TitleFightCard(data: TitleData, title: SeasonTitle, isOfficial: Boolean) {
    val leaders = title.leaders
    AnalysisCard(stringResource(R.string.title_fight)) {
        val last = leaders.lastOrNull() ?: return@AnalysisCard
        val races = leaders.groupBy { it.leader }.mapValues { (_, own) -> own.map { it.round } }.toList().sortedByDescending { it.second.size }
        val changes = leaders.zipWithNext().count { (before, after) -> before.leader != after.leader }
        val since = leaders.takeLastWhile { it.leader == last.leader }.first().round
        val isFinished = last.round == data.rounds.last()
        Text(
            text = when {
                isFinished && changes > 0 && since == last.round -> stringResource(R.string.led_at_the_last, last.leader)
                changes > 0 -> stringResource(if (isFinished) R.string.led_to_the_end else R.string.leads_since, last.leader, since)
                else -> stringResource(if (isFinished) R.string.led_always else R.string.leads_always, last.leader)
            },
            style = MaterialTheme.typography.titleMedium,
        )
        if (changes > 0) Text(
            text = pluralStringResource(R.plurals.leader_changes, changes, races.size, changes),
            style = MaterialTheme.typography.bodyMedium,
        )
        if (isOfficial && isFinished) title.standings.first().name.takeIf { it != last.leader }?.let {
            Text(text = stringResource(R.string.official_champion, it), style = MaterialTheme.typography.bodyMedium)
        }
        for ((name, led) in races) LeaderRow(name, led, leaders.map { it.round })
    }
}

/** The finger on the chart moves the table under it. */
@Composable
private fun LeadChart(leaders: List<RoundLeader>, chosen: ChosenRace) {
    Text(text = stringResource(R.string.lead_over_second), style = MaterialTheme.typography.titleMedium)
    ChosenRaceText(chosen) { round -> leadText(leaders.find { it.round == round }) }
    SeasonChart(
        rounds = leaders.map { it.round },
        lines = listOf(ChartLine(leaders.associate { it.round to it.lead }, highlightColor, name = "")),
        most = leaders.maxOf { it.lead },
        mark = { pointsText(it) },
        description = "${stringResource(R.string.lead_over_second)}. ${leadText(leaders.last())}",
        chosen = chosen.round,
        onChoose = chosen.onChoose,
        modifier = chartSize(),
    )
}

@Composable
private fun leadText(leader: RoundLeader?) = when {
    leader == null -> stringResource(R.string.no_points)
    leader.second == null -> stringResource(R.string.leads_always, leader.leader)
    leader.lead == 0.0 -> stringResource(R.string.level_on_points, leader.leader)
    else -> stringResource(R.string.leads_by, leader.leader, leader.second, pointsText(leader.lead))
}

/** A box for each race, full in the ones after which [name] was the leader. */
@Composable
private fun LeaderRow(name: String, led: List<Int>, rounds: List<Int>) {
    val amount = pluralStringResource(R.plurals.races_led, led.size, led.size)
    val spoken = "$name, $amount: ${rangesText(led, stringResource(R.string.to))}"
    Column(modifier = Modifier.clearAndSetSemantics { contentDescription = spoken }, verticalArrangement = Arrangement.spacedBy(SPadding)) {
        Row {
            Text(text = name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text(text = amount, style = MaterialTheme.typography.bodyMedium)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            for (round in rounds) Spacer(
                Modifier
                    .weight(1f)
                    .height(barHeight)
                    .background(if (round in led) highlightColor else otherColor.copy(alpha = 0.25f), RoundedCornerShape(XSRadius))
            )
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun StandingsCard(
    data: TitleData, title: SeasonTitle, system: PointsSystem?, hasChanges: Boolean, champions: List<Pair<String, Int>>, chosen: ChosenRace,
    isTeams: Boolean = false,
) {
    val teamsOf = if (isTeams) emptyMap() else data.drivers.filterIsInstance<DriverSeason>().associate { it.name to it.teams.joinToString() }
    val tableOfDay = title.tables[chosen.round]
    val last = title.leaders.lastOrNull()?.round
    AnalysisCard(stringResource(R.string.final_standings)) {
        if (champions.isNotEmpty()) Text(text = championsText(champions), style = MaterialTheme.typography.titleSmall)
        if (last != null) {
            LeadChart(title.leaders, chosen)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 48.dp)) { // as tall with the button and without it
                Text(
                    text = if (tableOfDay == null && last == data.rounds.last()) stringResource(R.string.end_of_the_season)
                    else stringResource(R.string.after_round, if (tableOfDay == null) last else chosen.round!!),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                if (tableOfDay != null) TextButton(onClick = { chosen.onChoose(null) }) {
                    Text(text = stringResource(R.string.see_latest), color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        LookaheadScope { Column {
            (tableOfDay ?: title.standings).take(SHOWN_PLACES).forEachIndexed { index, entry -> key(entry.name) { Column(Modifier.animateBounds(this@LookaheadScope)) {
                if (index > 0) HorizontalDivider(thickness = XXSLineWidth, color = MaterialTheme.colorScheme.secondary)
                val points = pointsText(entry.points)
                val moved = if (!hasChanges || entry.change == 0) null
                else pluralStringResource(if (entry.change > 0) R.plurals.places_gained else R.plurals.places_lost, abs(entry.change), abs(entry.change))
                val spoken = listOfNotNull("${index + 1}. ${stringResource(R.string.points_of, entry.name, points)}", moved).joinToString()
                val teams = teamsOf[entry.name]
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MSpacing),
                    modifier = Modifier
                        .padding(vertical = SPadding)
                        .height(IntrinsicSize.Min)
                        .clearAndSetSemantics { contentDescription = listOfNotNull(spoken, teams).joinToString() },
                ) {
                    Text(text = "${index + 1}", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.weight(0.12f))
                    VerticalDivider(thickness = XSLineWidth, color = red400)
                    Column(modifier = Modifier.weight(0.5f)) {
                        Text(text = entry.name, style = MaterialTheme.typography.titleMedium)
                        if (teams != null) Text(text = teams, style = MaterialTheme.typography.bodySmall)
                    }
                    if (hasChanges) Text(
                        text = if (entry.change > 0) "▲ ${entry.change}" else if (entry.change < 0) "▼ ${-entry.change}" else "–",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.18f),
                    )
                    Text(
                        text = points,
                        color = seaShell,
                        style = MaterialTheme.typography.titleSmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(0.22f)
                            .background(red400, RoundedCornerShape(MRadius))
                            .padding(SPadding),
                    )
                }
            } } }
        } }
        val isRecount = system != null || data.real != null
        val hasFastestLap = (system ?: pointsSystemOf(data.year, isTeams = false)).fastestLap != FastestLapPoint.NO
        if (isRecount) Text(
            text = listOfNotNull(
                if (system != null && data.sprints.isNotEmpty()) stringResource(R.string.sprints_do_not_count) else null,
                if (hasFastestLap && data.year < FIRST_FASTEST_LAPS) stringResource(R.string.fastest_lap_unknown) else null,
                if (system != null) stringResource(R.string.other_rules_other_races) else null,
                if (data.real != null) stringResource(R.string.others_other_races) else null,
            ).joinToString(" "),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun championsText(champions: List<Pair<String, Int>>): String {
    val (name, systems) = champions.first()
    return if (champions.size == 1) stringResource(R.string.champion_with_all, name, systems)
    else stringResource(R.string.champion_with, "$name ($systems)", champions.drop(1).joinToString { "${it.first} (${it.second})" })
}

val previewTitle = TitleData(
    year = 2024, rounds = (1..6).toList(), results = previewResults, sprints = emptyMap(), roundWithoutTeams = null,
    drivers = previewDrivers.drivers, teams = getTeamSeasons(
        previewResults, emptyMap(), emptyMap(),
        listOf("McLaren" to "206", "Red Bull" to "154", "Ferrari" to "90").map { (team, points) -> ConstructorStanding("", "", points, "", Constructor(constructorId = team, name = team)) },
    ).teams,
)

@Preview(widthDp = 400, heightDp = 1100)
@Composable
fun TitleTabPreview() = CardPreview {
    Column(modifier = Modifier.padding(vertical = LPadding), verticalArrangement = Arrangement.spacedBy(MSpacing)) {
        TitleTab(previewTitle, rememberTitleChoice(), ChosenRace(4, "Japanese Grand Prix"))
    }
}

@Preview(widthDp = 400)
@Composable
fun StandingsCardPreview() = CardPreview {
    val system = pointsSystems(isTeams = false, everyRace = false, lastYear = 2026).first { 1988 in it.years }.system
    StandingsCard(previewTitle, getTitle(previewTitle, false, 1988, false), system, hasChanges = true, listOf("Norris" to 16, "Verstappen" to 12), ChosenRace(3, "Australian Grand Prix"))
}
