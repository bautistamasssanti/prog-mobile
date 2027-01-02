package com.example.motorsportstats.components.standings

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MRadius
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.SPadding
import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.red400
import com.example.motorsportstats.ui.theme.seaShell

/** A driver or a team in its championship. Without a [position] there was no championship, and only the name is shown. */
@Composable
fun StandingRow(position: String?, name: String, points: String, onClick: () -> Unit, detail: String? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MSpacing),
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(MPadding)
            .clickable(onClick = onClick)
    ) {
        if (position != null) {
            Box(
                modifier = Modifier
                    .weight(0.1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                // "DSQ" is longer than any number
                Text(text = position, style = if (position.length > 2) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge)
            }
            VerticalDivider(thickness = XSLineWidth, color = red400)
        }
        Column(modifier = Modifier.weight(0.6f)) {
            Text(text = name, style = MaterialTheme.typography.titleLarge)
            if (detail != null) Text(text = detail)
        }
        if (position != null) {
            Row(modifier = Modifier.weight(0.3f), verticalAlignment = Alignment.CenterVertically) {
                PointsBadge(points, Modifier.weight(0.5f))
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, modifier = Modifier.weight(0.4f))
            }
        } else {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
    }
}

@Composable
fun PointsBadge(
    points: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = red400,
    ink: Color = seaShell,
) = Text(
    text = points,
    color = ink,
    style = style,
    textAlign = TextAlign.Center,
    modifier = modifier
        .background(color, RoundedCornerShape(MRadius))
        .padding(SPadding)
)

@Preview(showBackground = true, widthDp = 400)
@Composable
fun StandingRowPreview() {
    Column {
        StandingRow("1", "Max Verstappen", "437", onClick = {}, detail = "Red Bull")
        StandingRow("DSQ", "McLaren", "0", onClick = {})
        StandingRow(null, "Ferrari", "0", onClick = {})
    }
}
