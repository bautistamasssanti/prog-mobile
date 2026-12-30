package com.example.motorsportstats.components.sessionResults

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import com.example.motorsportstats.data.f1.qualifying.QualifyingResult
import com.example.motorsportstats.navigation.MotorsportStatsScreen
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MRadius
import com.example.motorsportstats.ui.theme.SPadding
import com.example.motorsportstats.ui.theme.SSpacing
import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.XSSpacing
import com.example.motorsportstats.ui.theme.gold
import com.example.motorsportstats.ui.theme.red400
import java.util.Locale

@Composable
fun QualifyingSessionResults(
    titleText: String, //meant to be used if in a future sprint qualifying is recorded in jolpica
    results: List<QualifyingResult>,
    onNavigate: (String) -> Unit,
) {
    val isMultipleSessions = results.firstOrNull()?.Q2 != null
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
                QualifyingSessionResult(
                    result = result,
                    isMultipleSessions = isMultipleSessions,
                    onNavigate = onNavigate
                )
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
fun QualifyingSessionResult (
    result: QualifyingResult,
    isMultipleSessions: Boolean,
    onNavigate: (String) -> Unit,
) {
    val color = if (result.position == "1") gold else red400
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SSpacing),
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(MPadding)
            // The reserves of a practice have no page
            .then(if (result.Driver.driverId.isEmpty()) Modifier else Modifier.clickable {
                onNavigate(MotorsportStatsScreen.Driver.name + "/${result.Driver.driverId}")
            })
    ) {
        Box(
            modifier = Modifier
                .weight(0.15f)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center,

            ) {
            Text(
                text = result.position,
                style = MaterialTheme.typography.titleLarge
            )
        }
        VerticalDivider(
            thickness = XSLineWidth,
            color = color
        )
        Row (
            modifier = Modifier
                .weight(0.85f)
                .fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround,
        ){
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
            QualifyingSessionResultTimes(
                result = result,
                isMultipleSessions = isMultipleSessions,
            )
        }
    }
}

@Composable
fun QualifyingSessionResultTimes(
    result: QualifyingResult,
    isMultipleSessions: Boolean,
) {
    val firstTimeTitle = if (isMultipleSessions) stringResource(R.string.Q1) else stringResource(R.string.time)
    val isPolePosition = result.position == "1"
    Column (
        modifier = Modifier.width(IntrinsicSize.Max),
        verticalArrangement = Arrangement.spacedBy(SSpacing),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        QualifyingTime(
            session = firstTimeTitle,
            time = result.Q1,
            color = if (isMultipleSessions) Color.Transparent else if (isPolePosition) gold else Color.Transparent
        )
        if (isMultipleSessions) {
            HorizontalDivider(
                thickness = XSLineWidth,
                color = if (isPolePosition) gold else red400,
            )
            QualifyingTime(
                session = stringResource(R.string.Q2),
                time = result.Q2 ?: "",
                color = if (isPolePosition && result.Q3 == null) gold else Color.Transparent
            )
            HorizontalDivider(
                thickness = XSLineWidth,
                color = if (isPolePosition) gold else red400,
            )
            QualifyingTime(
                session = stringResource(R.string.Q3),
                time = result.Q3 ?: "",
                color = if (isPolePosition && result.Q3 != null) gold else Color.Transparent
            )
        }
    }
}

@Composable
fun QualifyingTime (
    session: String,
    time: String = "",
    color: Color,
) {
    Row(
        modifier = Modifier.wrapContentWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
    ) {
        Text(
            text = "${session}:",
            maxLines = 1,
            softWrap = false
        )
        Spacer(modifier = Modifier.width(XSSpacing))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(MRadius))
                .background(color)
                .padding(SPadding)
            ,
        ) {
            Text(
                text = if (time.isEmpty()) {
                    stringResource(R.string.lap_placeholder)
                } else {
                    // Si el tiempo ya contiene ":", lo mostramos tal cual, si no, lo formateamos
                    if (time.contains(":")) {
                        time
                    } else {
                        val parts = time.split(".")
                        val seconds = parts.getOrNull(0)?.padStart(2, '0') ?: "00"
                        val millis = parts.getOrNull(1)?.padEnd(3, '0') ?: "000"
                        "0:$seconds.$millis"
                    }
                },
                maxLines = 1,
                softWrap = false,
                color = if (time.isEmpty()) Color.Transparent else Color.Unspecified
            )
        }
    }
}

val qualifyingDriverPreview = Driver(
    driverId = "bottas",
    permanentNumber = "77",
    code = "BOT",
    url = "http://en.wikipedia.org/wiki/Valtteri_Bottas",
    givenName = "Valtteri",
    familyName = "Bottas",
    dateOfBirth = "1989-08-28",
    nationality = "Finnish"
)

val qualifyingConstructorPreview = Constructor(
    constructorId = "mercedes",
    url = "http://en.wikipedia.org/wiki/Mercedes-Benz_in_Formula_One",
    name = "Mercedes",
    nationality = "German"
)

val qualifyingResultPreview = QualifyingResult(
    number = "1",
    position = "1",
    Driver = qualifyingDriverPreview,
    Constructor = qualifyingConstructorPreview,
    Q1 = "53.904",
    Q2 = "53.803",
    Q3 = "53.377",
)
@Preview(showBackground = true)
@Composable
fun QualifyingSessionResultsPreview() {
    QualifyingSessionResults(
        titleText = "Sprint",
        results = listOf(qualifyingResultPreview, qualifyingResultPreview, qualifyingResultPreview),
        onNavigate = {}
    )
}


@Preview(showBackground = true)
@Composable
fun QualifyingSessionResultPreview() {
    QualifyingSessionResult(
        result = qualifyingResultPreview,
        isMultipleSessions = true,
        onNavigate = {}
    )
}

@Preview(showBackground = true)
@Composable
fun PracticeResultsPreview() {
    QualifyingSessionResults(
        titleText = "Free practice 1",
        results = listOf(
            qualifyingResultPreview.copy(Q1 = "1:27.128", Q2 = null, Q3 = null),
            qualifyingResultPreview.copy(
                position = "2", Driver = Driver(familyName = "Hirakawa"), Q1 = "1:27.480", Q2 = null, Q3 = null
            ),
        ),
        onNavigate = {}
    )
}

@Preview(showBackground = true)
@Composable
fun QualifyingSessionResultFalsePreview() {
    QualifyingSessionResult(
        result = qualifyingResultPreview,
        isMultipleSessions = false,
        onNavigate = {}
    )
}

@Preview(showBackground = true)
@Composable
fun QualifyingSessionResultTimesPreview() {
    QualifyingSessionResultTimes(
        result = qualifyingResultPreview,
        isMultipleSessions = true,
    )
}

@Preview(showBackground = true)
@Composable
fun QualifyingSessionResultTimesFalsePreview() {
    QualifyingSessionResultTimes(
        result = qualifyingResultPreview,
        isMultipleSessions = false,
    )
}

@Preview(showBackground = true)
@Composable
fun QualifyingTimePreview() {
    QualifyingTime(
        session = "Q3",
        time = "53.377",
        color = gold
    )
}