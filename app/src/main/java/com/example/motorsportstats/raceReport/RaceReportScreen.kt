package com.example.motorsportstats.raceReport

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.example.motorsportstats.R
import com.example.motorsportstats.components.commons.CircularLoader
import com.example.motorsportstats.components.commons.RetryButton
import com.example.motorsportstats.components.commons.RetryLoad
import com.example.motorsportstats.components.standings.PointsBadge
import com.example.motorsportstats.data.f1.race.KeyMoment
import com.example.motorsportstats.data.f1.race.RaceFact
import com.example.motorsportstats.data.f1.race.RaceFlag
import com.example.motorsportstats.data.f1.race.RaceReport
import com.example.motorsportstats.data.f1.race.ReportNumber
import com.example.motorsportstats.functions.ChampionshipChange
import com.example.motorsportstats.functions.PlaceChange
import com.example.motorsportstats.functions.Ranked
import com.example.motorsportstats.functions.ordinal
import com.example.motorsportstats.navigation.MotorsportStatsScreen
import com.example.motorsportstats.raceAnalysis.AnalysisCard
import com.example.motorsportstats.raceWeekend.ScreenLink
import com.example.motorsportstats.seasonAnalysis.pointsText
import com.example.motorsportstats.ui.theme.DriverPhotoHeight
import com.example.motorsportstats.ui.theme.DriverPhotoWidth
import com.example.motorsportstats.ui.theme.MLSpacing
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MRadius
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.MotorsportStatsTheme
import com.example.motorsportstats.ui.theme.SPadding
import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.XXSLineWidth
import com.example.motorsportstats.ui.theme.charcoal
import com.example.motorsportstats.ui.theme.flagRed
import com.example.motorsportstats.ui.theme.flagYellow
import com.example.motorsportstats.ui.theme.grey400
import com.example.motorsportstats.ui.theme.rainBlue
import com.example.motorsportstats.ui.theme.red400
import com.example.motorsportstats.ui.theme.seaShell
import kotlin.math.abs

@Composable
fun RaceReportScreen(season: Int, round: Int, onNavigate: (String) -> Unit) {
    val viewModel = hiltViewModel<RaceReportViewModel>()
    LaunchedEffect(season, round) { viewModel.load(season, round) }
    val report by viewModel.report.collectAsState()
    val photoUrl by viewModel.photoUrl.collectAsState()
    val showRetry by viewModel.showRetry.collectAsState()

    val ready = report
    if (ready != null) {
        RaceReportContent(ready, photoUrl, onNavigate, onRetry = { viewModel.load(season, round) })
    } else if (showRetry) {
        RetryLoad { viewModel.load(season, round) }
    } else {
        CircularLoader()
    }
}

@Composable
fun RaceReportContent(report: RaceReport, photoUrl: String, onNavigate: (String) -> Unit, onRetry: () -> Unit = {}) {
    val race = "${report.season}/${report.round}"
    val browser = LocalUriHandler.current
    Column(modifier = Modifier.fillMaxSize()) {
        Text(text = "${report.raceName} ${report.season}", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(MPadding))
        HorizontalDivider(thickness = XSLineWidth, color = red400)
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(vertical = MPadding),
            verticalArrangement = Arrangement.spacedBy(MSpacing),
        ) {
            AnalysisCard(factText(report.headline)) {
                Row(horizontalArrangement = Arrangement.spacedBy(MLSpacing)) {
                    if (photoUrl.isNotEmpty()) AsyncImage(
                        model = photoUrl,
                        contentDescription = null, // the headline already names the driver
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter, // faces are at the top
                        modifier = Modifier
                            .size(DriverPhotoWidth, DriverPhotoHeight)
                            .clip(RoundedCornerShape(MRadius)),
                    )
                    Text(text = summaryText(report), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                }
            }
            if (!report.isComplete) Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(R.string.report_incomplete), style = MaterialTheme.typography.bodyMedium)
                RetryButton(onClick = onRetry)
            }
            NumbersCard(report.numbers)
            if (report.moments.isNotEmpty()) MomentsCard(report.moments) { onNavigate("${MotorsportStatsScreen.RaceMap.name}/$race?lap=$it") }
            val moves = listOfNotNull(report.climber, report.loser)
            if (moves.isNotEmpty()) AnalysisCard(stringResource(R.string.up_and_down)) { PlaceChanges(moves) }
            if (report.drivers != null || report.teams != null) AnalysisCard(stringResource(R.string.in_the_championship)) {
                report.drivers?.let { Championship(stringResource(R.string.driver_standings), it) }
                report.teams?.let { Championship(stringResource(R.string.teams), it) }
            }
            AnalysisCard(stringResource(R.string.see_more)) {
                ScreenLink(R.string.race_link) { onNavigate("${MotorsportStatsScreen.RaceWeekend.name}/$race") }
                if (report.storyPage.isNotEmpty()) {
                    HorizontalDivider(thickness = XXSLineWidth, color = MaterialTheme.colorScheme.secondary)
                    ScreenLink(R.string.read_more_wikipedia) { browser.openUri(report.storyPage) }
                }
            }
            if (report.moments.isNotEmpty()) Text(
                text = stringResource(R.string.openf1_credit),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = MPadding),
            )
        }
    }
}

@Composable
private fun NumbersCard(numbers: List<Pair<ReportNumber, String>>) = AnalysisCard(stringResource(R.string.in_numbers)) {
    Row(horizontalArrangement = Arrangement.spacedBy(MSpacing)) {
        for ((number, value) in numbers) Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) {},
        ) {
            Text(text = value, style = MaterialTheme.typography.headlineMedium, maxLines = 1)
            Text(text = stringResource(number.label), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        }
    }
}

private val ReportNumber.label
    get() = when (this) {
        ReportNumber.LEADERS -> R.string.number_leaders
        ReportNumber.LAPS_LED -> R.string.number_laps_led
        ReportNumber.SECONDS_TO_SECOND -> R.string.number_gap
        ReportNumber.WINNER_GRID -> R.string.number_grid
        ReportNumber.FINISHERS -> R.string.number_finishers
    }

@Composable
private fun MomentsCard(moments: List<KeyMoment>, onOpen: (lap: Int) -> Unit) =
    AnalysisCard(stringResource(R.string.key_moments), stringResource(R.string.key_moments_help)) {
        Column {
            moments.forEachIndexed { index, moment ->
                if (index > 0) HorizontalDivider(thickness = XXSLineWidth, color = MaterialTheme.colorScheme.secondary)
                MomentRow(moment) { onOpen(moment.lap) }
            }
        }
    }

@Composable
private fun MomentRow(moment: KeyMoment, onClick: () -> Unit) {
    val lapText = stringResource(R.string.moment_lap, moment.lap)
    fun isLong(until: Int) = until > moment.lap
    @Composable fun laps(until: Int) = if (isLong(until)) stringResource(R.string.moment_laps, moment.lap, until) else lapText
    val (title, detail) = when (moment) {
        is KeyMoment.NewLeader ->
            if (moment.passed != null) stringResource(R.string.moment_pass, moment.name, moment.passed) to stringResource(R.string.moment_for_the_lead)
            else stringResource(R.string.moment_lead, moment.name) to null
        is KeyMoment.Flag -> stringResource(
            when (moment.flag) {
                RaceFlag.SAFETY_CAR -> R.string.safety_car
                RaceFlag.VIRTUAL_SAFETY_CAR -> R.string.virtual_safety_car
                RaceFlag.RED -> R.string.red_flag
            }
        ) to laps(moment.until)
        is KeyMoment.Rain -> stringResource(R.string.rain) to laps(moment.until)
        is KeyMoment.Retirement -> stringResource(R.string.moment_out, moment.name) to stringResource(R.string.moment_out_place, ordinal(moment.place))
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MLSpacing),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(vertical = SPadding),
    ) {
        val color = moment.color
        PointsBadge(
            points = "${moment.lap}",
            modifier = Modifier
                .widthIn(min = 40.dp)
                .semantics { contentDescription = lapText },
            style = MaterialTheme.typography.titleSmall,
            color = color,
            ink = if (color == red400) seaShell else charcoal,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            if (detail != null) Text(text = detail, style = MaterialTheme.typography.bodySmall)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
    }
}

private val KeyMoment.color: Color
    get() = when (this) {
        is KeyMoment.NewLeader -> red400
        is KeyMoment.Flag -> if (flag == RaceFlag.RED) flagRed else flagYellow
        is KeyMoment.Rain -> rainBlue
        is KeyMoment.Retirement -> grey400
    }

@Composable
private fun PlaceChanges(changes: List<PlaceChange>) = Column {
    changes.forEachIndexed { index, change ->
        if (index > 0) HorizontalDivider(thickness = XXSLineWidth, color = MaterialTheme.colorScheme.secondary)
        Row(
            horizontalArrangement = Arrangement.spacedBy(MSpacing),
            modifier = Modifier
                .padding(vertical = SPadding)
                .semantics(mergeDescendants = true) {},
        ) {
            val won = change.from - change.to
            Text(text = "${if (won > 0) "▲" else "▼"} ${abs(won)}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(0.2f))
            Text(text = change.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(0.5f))
            Text(
                text = stringResource(R.string.from_to, ordinal(change.from), ordinal(change.to)),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(0.4f),
            )
        }
    }
}

@Composable
private fun Championship(title: String, change: ChampionshipChange) = Column {
    Text(text = title, style = MaterialTheme.typography.titleMedium)
    change.second?.let { second ->
        val lead = if (change.lead == 0.0) stringResource(R.string.championship_level, change.leader.name, second.name)
        else stringResource(R.string.championship_lead, change.leader.name, second.name, pointsAmount(change.lead))
        val before = change.leadBefore?.takeIf { it != change.lead }?.let { stringResource(R.string.championship_lead_before, pointsText(it)) }
        Text(text = listOfNotNull(lead, before).joinToString(". ", postfix = "."), style = MaterialTheme.typography.bodyMedium)
    }
    if (change.moves.isNotEmpty()) PlaceChanges(change.moves)
    else Text(text = stringResource(R.string.no_place_changes), style = MaterialTheme.typography.bodySmall)
}

/** Abu Dhabi, 2026. */
val previewReport = RaceReport(
    raceName = "Abu Dhabi Grand Prix", season = 2026, round = 23, winner = "Verstappen", winnerGrid = 4, second = "Piastri", gap = "1.672",
    headline = RaceFact.LatePass("Verstappen", 57, 58), others = emptyList(),
    numbers = listOf(ReportNumber.LEADERS to "6", ReportNumber.LAPS_LED to "2", ReportNumber.SECONDS_TO_SECOND to "1.672"),
    moments = listOf(
        KeyMoment.NewLeader(1, "Antonelli", null), KeyMoment.Flag(38, RaceFlag.VIRTUAL_SAFETY_CAR, 39), KeyMoment.Rain(41, 41),
        KeyMoment.Retirement(44, "Russell", 3), KeyMoment.NewLeader(57, "Verstappen", "Piastri"),
    ),
    climber = PlaceChange("Bearman", 14, 10), loser = PlaceChange("Hadjar", 1, 8),
    drivers = ChampionshipChange(
        Ranked("a", "Antonelli", 1, 442.0), Ranked("v", "Verstappen", 2, 341.0), 111.0, hasNewLeader = false, isDecided = false, isSwing = false,
        moves = listOf(PlaceChange("Norris", 5, 4), PlaceChange("Hamilton", 4, 5)),
    ),
    teams = ChampionshipChange(
        Ranked("m", "Mercedes", 1, 736.0), Ranked("f", "Ferrari", 2, 545.0), null, hasNewLeader = false, isDecided = false, isSwing = false, moves = emptyList(),
    ),
    photoPage = "", storyPage = "https://en.wikipedia.org/wiki/2026_Abu_Dhabi_Grand_Prix",
)

@Preview(widthDp = 411, heightDp = 1300)
@Composable
fun RaceReportContentPreview() {
    MotorsportStatsTheme { Surface(color = MaterialTheme.colorScheme.background) { RaceReportContent(previewReport, photoUrl = "", onNavigate = {}) } }
}
