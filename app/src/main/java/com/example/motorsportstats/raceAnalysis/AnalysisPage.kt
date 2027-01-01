package com.example.motorsportstats.raceAnalysis

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.motorsportstats.R
import com.example.motorsportstats.components.standings.f1.StandingsTabButton
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.MotorsportStatsTheme
import com.example.motorsportstats.ui.theme.SPadding
import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.red400

/** The title, the [tabs] and the [selectors] stay while the [content] moves. */
@Composable
internal fun AnalysisPage(
    title: String,
    @StringRes tabs: List<Int>,
    chosen: Int,
    onChoose: (Int) -> Unit,
    selectors: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) = BoxWithConstraints {
    val isOnItsSide = maxWidth > maxHeight // there they would take half of the height, so they move too
    val scroll = key(chosen) { rememberScrollState() } // each tab begins at its top
    Column(modifier = Modifier.fillMaxSize().then(if (isOnItsSide) Modifier.verticalScroll(scroll) else Modifier)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier
                .fillMaxWidth()
                .padding(MPadding),
        )
        HorizontalDivider(thickness = XSLineWidth, color = red400)
        Row(modifier = Modifier.padding(MPadding)) {
            tabs.forEachIndexed { index, name ->
                StandingsTabButton(index == chosen, { onChoose(index) }, name, Modifier.weight(1f), sidePadding = SPadding)
            }
        }
        selectors()
        Column(
            modifier = Modifier
                .then(if (isOnItsSide) Modifier else Modifier.verticalScroll(scroll))
                .padding(vertical = MPadding),
            verticalArrangement = Arrangement.spacedBy(MSpacing),
            content = content,
        )
    }
}

@Preview(widthDp = 411, heightDp = 300)
@Composable
fun AnalysisPagePreview() {
    MotorsportStatsTheme {
        Surface { AnalysisPage("2024 season", listOf(R.string.teams, R.string.driver_standings), 0, {}) { Text("...") } }
    }
}
