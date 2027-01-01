package com.example.motorsportstats.components.sessionResults

import android.annotation.SuppressLint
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
import com.example.motorsportstats.data.f1.race.ConstructorResult
import com.example.motorsportstats.data.f1.race.FastestLap
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.data.f1.race.Time
import com.example.motorsportstats.navigation.MotorsportStatsScreen
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MRadius
import com.example.motorsportstats.ui.theme.SSpacing
import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.XSPadding
import com.example.motorsportstats.ui.theme.gold
import com.example.motorsportstats.ui.theme.red400
import com.example.motorsportstats.ui.theme.seaShell
import java.util.Locale

@Composable
fun ConstructorResults(
    results: List<ConstructorResult>,
    onNavigate: (String) -> Unit,
) {
    Column (
        modifier = Modifier.fillMaxSize()
    ) {
        Column {
            Text(text = "${stringResource(R.string.constructor_standings)} ${stringResource(R.string.results).lowercase(Locale.getDefault())}",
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
                ConstructorResultItem(
                    result = result,
                    position = index + 1,
                    onNavigate = onNavigate
                )
                if (index != results.lastIndex) {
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
fun ConstructorResultItem(
    result: ConstructorResult,
    position: Int,
    onNavigate: (String) -> Unit,
) {
    val color = if (position == 1) gold else red400
    Row (
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SSpacing),
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(MPadding)
            .clickable {
                onNavigate(MotorsportStatsScreen.Constructor.name + "/${result.constructor.constructorId}")
            }
    ){
        Box(
            modifier = Modifier
                .weight(0.15f)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center,

            ) {
            Text(
                text = position.toString(),
                style = MaterialTheme.typography.titleLarge
            )
        }
        VerticalDivider(
            thickness = XSLineWidth,
            color = color
        )
        Row (
            modifier = Modifier
                .weight(0.65f)
                .fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = result.constructor.name,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(0.6f).padding(end = MPadding) // it must not touch the line of the drivers
            )
            ConstructorDrivers(
                results = result.driverResults,
                dividerColor = color,
                modifier = Modifier.weight(0.4f)
            )
        }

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
fun ConstructorDrivers(
    results: List<Result>,
    dividerColor: Color = red400,
    @SuppressLint("ModifierParameter") modifier: Modifier = Modifier
) {
    Column (
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ){
        results.forEachIndexed { index, result ->
            Text(
                text = result.Driver.familyName,
                style = MaterialTheme.typography.titleMedium
            )
            if (index != results.lastIndex) {
                HorizontalDivider(
                    thickness = XSLineWidth,
                    color = dividerColor
                )
            }
        }
    }
}

val driverPreview = Driver(
    driverId = "piastri",
    permanentNumber = "81",
    code = "PIA",
    url = "http://en.wikipedia.org/wiki/Oscar_Piastri",
    givenName = "Oscar",
    familyName = "Piastri",
    dateOfBirth = "2001-04-06",
    nationality = "Australian"
)

val constructorPreview = Constructor(
    constructorId = "mclaren",
    url = "http://en.wikipedia.org/wiki/McLaren",
    name = "McLaren",
    nationality = "British"
)

val previewRaceResult =
    Result(
        number = "1",
        position = "1",
        positionText = "1",
        points = "25",
        Driver = driverPreview,
        Constructor = constructorPreview,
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

val constructorResultsPreview =
    ConstructorResult(
        constructor = constructorPreview,
        points = "50",
        driverResults = listOf(previewRaceResult, previewRaceResult, previewRaceResult)
    )

@Preview(showBackground = true)
@Composable
fun ConstructorResultsPreview() {
    ConstructorResults(
        results = listOf(constructorResultsPreview, constructorResultsPreview),
        onNavigate = {}
    )
}

@Preview(showBackground = true)
@Composable
fun ConstructorResultItemPreview() {
    ConstructorResultItem(
        result = constructorResultsPreview,
        position = 1,
        onNavigate = {}
    )
}

@Preview(showBackground = true)
@Composable
fun ConstructorDriversPreview() {
    ConstructorDrivers(
        results = listOf(previewRaceResult, previewRaceResult),
        dividerColor = red400
    )
}