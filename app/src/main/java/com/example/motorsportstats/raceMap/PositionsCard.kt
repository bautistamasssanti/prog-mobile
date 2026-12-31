package com.example.motorsportstats.raceMap

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.motorsportstats.R
import com.example.motorsportstats.data.f1.race.MapDriver
import com.example.motorsportstats.data.f1.race.Overtake
import com.example.motorsportstats.data.f1.race.PositionRow
import com.example.motorsportstats.raceWeekend.TyreBadge
import com.example.motorsportstats.raceWeekend.label
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MRadius
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.MotorsportStatsTheme
import com.example.motorsportstats.ui.theme.SPadding
import com.example.motorsportstats.ui.theme.SRadius
import com.example.motorsportstats.ui.theme.XSPadding
import com.example.motorsportstats.ui.theme.charcoal
import com.example.motorsportstats.ui.theme.flagYellow

private const val MOVE_MILLIS = 600

/** Every row slides to its new place. Only the overtakes on track turn green. */
@Composable
fun PositionsCard(
    rows: List<PositionRow>,
    overtakes: List<Overtake>,
    isAnimated: Boolean,
    highlighted: MapDriver?,
    onHighlight: (MapDriver) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fontScale = LocalDensity.current.fontScale
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        BoxWithConstraints(modifier = Modifier.weight(1f).padding(horizontal = SPadding).padding(top = SPadding)) {
            // They share the height of the card, but if they do not fit the table scrolls
            val rowHeight = (maxHeight / rows.size.coerceAtLeast(1)).coerceIn((23 * fontScale).dp, (40 * fontScale).dp)
            Box(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .fillMaxWidth()
                    .height(rowHeight * rows.size)
                    .semantics { isTraversalGroup = true },
            ) {
                // Always in the same order, so each driver keeps its row and only the place changes
                for (row in rows.sortedBy { it.driver.code + it.driver.name }) key(row.driver) {
                    val top by animateDpAsState(
                        targetValue = rowHeight * (row.position - 1),
                        animationSpec = if (isAnimated) tween(MOVE_MILLIS) else snap(),
                        label = "position",
                    )
                    PositionLine(
                        row = row,
                        passed = overtakes.lastOrNull { it.driver == row.driver }?.passed?.code,
                        modifier = Modifier
                            .offset { IntOffset(0, top.roundToPx()) }
                            .fillMaxWidth()
                            .height(rowHeight)
                            .semantics { traversalIndex = row.position.toFloat() }
                            .selectable(selected = row.driver == highlighted, onClick = { onHighlight(row.driver) })
                            .then(if (row.driver == highlighted) Modifier.border(3.dp, highlightColor, RoundedCornerShape(MRadius)) else Modifier),
                    )
                }
            }
        }
        Text(
            text = stringResource(R.string.later_penalties),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(MPadding),
        )
    }
}

@Composable
private fun PositionLine(row: PositionRow, passed: String?, modifier: Modifier = Modifier) {
    val fontScale = LocalDensity.current.fontScale
    val background by animateColorAsState(if (passed == null) overtakeGreen.copy(alpha = 0f) else overtakeGreen, label = "overtake")
    val ink = if (passed == null) MaterialTheme.colorScheme.onSurface else Color.White
    val pit = stringResource(R.string.in_pits_short)
    val out = stringResource(R.string.out_short)
    val spoken = listOfNotNull("${row.position}", row.driver.name, stringResource(row.tyre.label), pit.takeIf { row.inPits }, out.takeIf { row.isOut })
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MSpacing),
        modifier = modifier
            .clearAndSetSemantics { contentDescription = spoken.joinToString() }
            .background(background, RoundedCornerShape(MRadius))
            .padding(horizontal = SPadding)
            .alpha(if (row.isOut) 0.6f else 1f),
    ) {
        Text(
            text = "${row.position}",
            color = ink,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.End,
            modifier = Modifier.width((20 * fontScale).dp),
        )
        TeamBar(row.driver.color)
        Text(text = row.driver.code, color = ink, style = MaterialTheme.typography.titleSmall, modifier = Modifier.width((40 * fontScale).dp))
        Text(
            text = row.driver.name,
            color = ink,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (passed != null) Text(text = "▲ $passed", color = ink, style = MaterialTheme.typography.labelMedium)
        if (row.isOut) {
            Text(text = out, color = ink, style = MaterialTheme.typography.labelMedium)
        } else if (row.inPits) {
            Text(
                text = pit,
                color = charcoal,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier
                    .background(flagYellow, RoundedCornerShape(SRadius))
                    .padding(horizontal = SPadding, vertical = XSPadding),
            )
        }
        TyreBadge(row.tyre)
    }
}

@Preview(widthDp = 400, heightDp = 300)
@Composable
fun PositionsCardPreview() {
    MotorsportStatsTheme { PositionsCard(previewRaceMap.frameAt(3.6).rows, previewRaceMap.overtakes, isAnimated = false, previewRaceMap.drivers[2], onHighlight = {}) }
}

@Preview(widthDp = 400, heightDp = 300)
@Composable
fun PositionsCardPitAndOutPreview() {
    MotorsportStatsTheme { PositionsCard(previewRaceMap.frameAt(5.1).rows, emptyList(), isAnimated = false, highlighted = null, onHighlight = {}) }
}
