package com.example.motorsportstats.raceMap

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.motorsportstats.R
import com.example.motorsportstats.data.f1.race.RaceFlag
import com.example.motorsportstats.raceAnalysis.ChoiceBox
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.MotorsportStatsTheme
import com.example.motorsportstats.ui.theme.SSpacing
import com.example.motorsportstats.ui.theme.flagRed
import com.example.motorsportstats.ui.theme.flagYellow
import com.example.motorsportstats.ui.theme.seaShell
import kotlin.math.roundToInt

private val RaceFlag.label get() = when (this) {
    RaceFlag.SAFETY_CAR -> R.string.safety_car
    RaceFlag.VIRTUAL_SAFETY_CAR -> R.string.virtual_safety_car
    RaceFlag.RED -> R.string.red_flag
}

@Composable
fun PlaybackControls(playback: Playback, firstLap: Int, laps: Int, flag: RaceFlag?, modifier: Modifier = Modifier) {
    val lap by remember(playback) { derivedStateOf { playback.lap.toInt().coerceAtMost(laps) } }
    // Ten steps per lap are enough for the bar to move smoothly
    val barLap by remember(playback) { derivedStateOf { (playback.lap * 10).toInt() / 10f } }
    val lapText = stringResource(R.string.lap_of, lap, laps)
    val lapName = stringResource(R.string.lap)
    Column(modifier = modifier.padding(horizontal = MPadding)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MSpacing)) {
            FilledIconButton(onClick = playback::toggle, colors = IconButtonDefaults.filledIconButtonColors(contentColor = seaShell)) {
                if (playback.isPlaying) Icon(painterResource(R.drawable.ic_pause), stringResource(R.string.pause))
                else Icon(Icons.Filled.PlayArrow, stringResource(R.string.play))
            }
            Slider(
                value = barLap,
                onValueChange = { playback.jumpTo(it.roundToInt()) },
                valueRange = firstLap.toFloat()..(laps + 1).toFloat(),
                colors = SliderDefaults.colors(inactiveTrackColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
                modifier = Modifier
                    .weight(1f)
                    .semantics {
                        contentDescription = lapName
                        stateDescription = lapText
                    },
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MSpacing)) {
            Text(text = lapText, style = MaterialTheme.typography.titleSmall)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SSpacing),
                modifier = Modifier.weight(1f),
            ) {
                if (flag != null) {
                    Box(Modifier.size(10.dp).background(if (flag == RaceFlag.RED) flagRed else flagYellow, CircleShape))
                    Text(text = stringResource(flag.label), style = MaterialTheme.typography.bodySmall)
                }
            }
            SpeedMenu(playback.speed, onSelect = { playback.speed = it })
        }
    }
}

private val Double.speedText get() = "${toString().removeSuffix(".0")}×"

@Composable
private fun SpeedMenu(selected: Double, onSelect: (Double) -> Unit) {
    val spoken = stringResource(R.string.speed, selected.speedText)
    ChoiceBox(speeds, selected, onSelect, option = { Text(it.speedText) }) { open ->
        AssistChip(
            onClick = open,
            label = { Text(selected.speedText, Modifier.semantics { contentDescription = spoken }) },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) },
            colors = AssistChipDefaults.assistChipColors(trailingIconContentColor = MaterialTheme.colorScheme.onSurface),
        )
    }
}

@Preview(widthDp = 400)
@Composable
fun PlaybackControlsPreview() {
    MotorsportStatsTheme {
        Surface { PlaybackControls(Playback(1, 71).apply { jumpTo(31) }, 1, 71, RaceFlag.SAFETY_CAR) }
    }
}
