package com.example.motorsportstats.components.sessionResults

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.motorsportstats.R
import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.race.FastestLap
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.data.f1.race.Time
import com.example.motorsportstats.navigation.MotorsportStatsScreen
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MRadius
import com.example.motorsportstats.ui.theme.SPadding
import com.example.motorsportstats.ui.theme.SSpacing
import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.XSPadding
import com.example.motorsportstats.ui.theme.XSSpacing
import com.example.motorsportstats.ui.theme.bronze
import com.example.motorsportstats.ui.theme.gold
import com.example.motorsportstats.ui.theme.purple
import com.example.motorsportstats.ui.theme.red400
import com.example.motorsportstats.ui.theme.seaShell
import com.example.motorsportstats.ui.theme.silver
import java.util.Locale

@Composable
fun RaceResults(
    titleText: String,
    results: List<Result>,
    onNavigate: (String) -> Unit,
) {
    Column (
        modifier = Modifier.fillMaxSize()
    ) {
        Column {
            Text(text = "$titleText ${stringResource(R.string.results).lowercase(Locale.getDefault())}",
                style = MaterialTheme.typography.titleLarge,
            )
            HorizontalDivider(
                thickness = XSLineWidth,
                color = red400
            )
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
        ) {
            itemsIndexed(results) { index, result ->
                RaceResult(result = result, onNavigate = onNavigate)
                if (index < results.lastIndex) {
                    HorizontalDivider(
                        thickness = XSLineWidth,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}

@Composable
fun RaceResult(
    result: Result,
    onNavigate: (String) -> Unit,
) {
    val resultText = when (result.positionText) {
        "W" -> stringResource(R.string.DNS)
        "R" -> stringResource(R.string.DNF)
        "D" -> stringResource(R.string.DSQ)
        "-" -> stringResource(R.string.not_qualified)
        else -> result.positionText
    }

    val resultTextSize =
        if (result.positionText in listOf("W", "R", "D", "-"))
            MaterialTheme.typography.titleMedium
        else
            MaterialTheme.typography.titleLarge

    val color =
        when (result.positionText) {
            "1" -> {
                gold
            }
            "2" -> {
                silver
            }
            "3" -> {
                bronze
            }
            else -> {
                red400
            }
        }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SSpacing),
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(MPadding)
            .clickable {
                onNavigate(MotorsportStatsScreen.Driver.name + "/${result.Driver.driverId}")
            }
    ) {
        Box(
            modifier = Modifier
                .weight(0.15f)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center,

        ) {
            Text(
                text = resultText,
                style = resultTextSize
            )
        }
        VerticalDivider(
            thickness = XSLineWidth,
            color = color
        )
        Column (
            modifier = Modifier
                .weight(0.4f)
                .height(IntrinsicSize.Min)
        ) {
            Text(
                text = result.Driver.familyName,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = result.Constructor.name,
            )
        }
        ResultTimes (
            result = result,
            color = color,
        )
        Box(
            modifier = Modifier
                .weight(0.15f)
                .clip(RoundedCornerShape(MRadius))
                .background(color = color)
                .padding(horizontal = XSPadding, vertical = MPadding),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = result.points,
                color = seaShell
            )
        }
    }
}

@Composable
fun ResultTimes(
    result: Result,
    color: Color,
) {
    val timeText =
        if (result.Time != null) {
            if (result.status == "Lapped") {
                stringResource(R.string.lapped)
            } else {
                result.Time.time
            }
        } else {
            stringResource(R.string.not_available)
        }

    Column (
        modifier = Modifier.width(IntrinsicSize.Max),
        verticalArrangement = Arrangement.spacedBy(SSpacing),
    ) {
        if (result.Time != null) {
            Row(
                modifier = Modifier.wrapContentWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(XSSpacing),
            ) {
                Text(
                    text = "${stringResource(R.string.time)}:",
                    maxLines = 1,
                    softWrap = false
                )
                Box(
                    modifier = Modifier.padding(SPadding)
                ) {
                    Text(
                        text = timeText,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        if (result.Time != null && result.FastestLap != null) {
            Box(
                modifier = Modifier.wrapContentWidth()
            ) {
                HorizontalDivider(
                    thickness = XSLineWidth,
                    color = color,
                )
            }
        }
        if (result.FastestLap != null) {
            Row(
                modifier = Modifier.wrapContentWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SSpacing),
            ) {
                Text(
                    text = "${stringResource(R.string.fastest_lap)}:",
                    maxLines = 1,
                    softWrap = false
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(MRadius))
                        .background(
                            if (result.FastestLap.rank == "1")
                                purple
                            else
                                Color.Transparent
                        )
                        .padding(SPadding)
                ) {
                    Text(
                        text = result.FastestLap.Time.time,
                        maxLines = 1,
                        softWrap = false,
                        color = if (result.FastestLap.rank == "1") seaShell else Color.Unspecified
                    )
                }
            }
        } else {
            // Invisible row for mantaining layout consistency
            Row(
                modifier = Modifier.wrapContentWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SSpacing),
            ) {
                Text(
                    text = "${stringResource(R.string.fastest_lap)}:",
                    maxLines = 1,
                    softWrap = false,
                    color = Color.Transparent
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(MRadius))
                        .background(
                            Color.Transparent
                        )
                        .padding(SPadding)
                ) {
                    Text(
                        //dummy value that will not be shown
                        text = stringResource(R.string.lap_placeholder),
                        maxLines = 1,
                        softWrap = false,
                        color = Color.Transparent
                    )
                }
            }
        }
    }
}

val previewResult =
    Result(
        number = "1",
        position = "1",
        positionText = "1",
        points = "25",
        Driver = Driver(
            driverId = "piastri",
            permanentNumber = "81",
            code = "PIA",
            url = "http://en.wikipedia.org/wiki/Oscar_Piastri",
            givenName = "Oscar",
            familyName = "Piastri",
            dateOfBirth = "2001-04-06",
            nationality = "Australian"
        ),
        Constructor = Constructor(
            constructorId = "mclaren",
            url = "http://en.wikipedia.org/wiki/McLaren",
            name = "McLaren",
            nationality = "British"
        ),
        grid = "1",
        laps = "58",
        status = "Finished",
        Time = Time(
            millis = "5493199",
            time = "1:31:33.199"
        ),
        FastestLap = FastestLap(
            rank = "1",
            lap = "58",
            Time = Time(
                millis = null,
                time = "1:31.456"
            ),
        )
    )

@Preview(showBackground = true)
@Composable
fun RaceResultsPreview() {
    RaceResults(
        titleText = "Sprint",
        results = listOf(previewResult, previewResult),
        onNavigate = {}
    )
}

@Preview(showBackground = true)
@Composable
fun RaceResultPreview() {
    RaceResult(
        result = previewResult,
        onNavigate = {}
    )
}

@Preview(showBackground = true)
@Composable
fun ResultTimesPreview () {
    ResultTimes(
        result = previewResult,
        color = gold
    )
}