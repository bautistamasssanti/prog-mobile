package com.example.motorsportstats.raceWeekend

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.motorsportstats.R
import com.example.motorsportstats.functions.Track
import com.example.motorsportstats.ui.theme.LPadding
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.MotorsportStatsTheme
import com.example.motorsportstats.ui.theme.SLineWidth

private val TALLEST = 220.dp

/** The line of the circuit, as big as it fits, with the years it was used under it. */
@Composable
fun TrackDrawing(track: Track, circuitName: String, modifier: Modifier = Modifier) {
    val path = remember(track.path) { PathParser().parsePathString(track.path).toPath() }
    val bounds = remember(path) { path.getBounds() }
    val color = LocalContentColor.current
    val years = track.years?.let { stringResource(R.string.layout_used, it) }
    val spoken = listOfNotNull(stringResource(R.string.circuit_map, circuitName), years).joinToString()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MSpacing),
        modifier = modifier
            .padding(vertical = LPadding)
            .clearAndSetSemantics { contentDescription = spoken },
    ) {
        Canvas(modifier = Modifier.heightIn(max = TALLEST).aspectRatio(bounds.width / bounds.height)) {
            val line = SLineWidth.toPx()
            val scale = minOf((size.width - line) / bounds.width, (size.height - line) / bounds.height)
            withTransform({
                translate(center.x - bounds.center.x * scale, center.y - bounds.center.y * scale)
                scale(scale, scale, pivot = Offset.Zero)
            }) {
                drawPath(path, color, style = Stroke(line / scale, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        if (years != null) Text(
            text = years,
            color = MaterialTheme.colorScheme.secondary,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview(widthDp = 360)
@Composable
fun TrackDrawingPreview() {
    MotorsportStatsTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            // Zeltweg, 1964
            TrackDrawing(Track("M 20 400 L 300 120 C 340 80 400 80 440 120 L 480 160 L 450 190 L 400 140 C 380 125 350 125 330 140 L 45 425 Z", "1964"), "Zeltweg")
        }
    }
}
