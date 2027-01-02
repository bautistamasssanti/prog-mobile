package com.example.motorsportstats.raceAnalysis

import androidx.compose.ui.text.style.TextAlign
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.example.motorsportstats.R
import com.example.motorsportstats.data.f1.race.AnalyzedDriver
import com.example.motorsportstats.data.f1.race.QualifyingLap
import com.example.motorsportstats.data.f1.race.RaceAnalysis
import com.example.motorsportstats.data.f1.race.RaceStart
import com.example.motorsportstats.raceMap.highlightColor
import com.example.motorsportstats.ui.theme.LPadding
import com.example.motorsportstats.ui.theme.MLPadding
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MRadius
import com.example.motorsportstats.ui.theme.SLineWidth
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.MotorsportStatsTheme
import com.example.motorsportstats.ui.theme.SPadding
import com.example.motorsportstats.ui.theme.SRadius
import com.example.motorsportstats.ui.theme.SSpacing
import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.XXSLineWidth
import com.example.motorsportstats.ui.theme.grey400
import com.example.motorsportstats.ui.theme.red400

/** Two of the same team would look the same with its color. This one and the magenta are different for everyone. */
internal val secondColor @Composable get() = if (isSystemInDarkTheme()) Color(0xFFC2971F) else Color(0xFF7A5B00)

/** For the drivers that are not compared. */
internal val otherColor @Composable get() = if (isSystemInDarkTheme()) grey400 else Color(0xFF756C67)

internal val AnalyzedDriver.color get() = teamColor?.let { Color(it) } ?: grey400

internal val codeWidth: Dp @Composable get() = (44 * LocalDensity.current.fontScale).dp
internal val barHeight = 14.dp

/** The two drivers or teams on screen, and how to change them. */
class Compared<T>(val first: T, val second: T, val onFirst: (T) -> Unit, val onSecond: (T) -> Unit)

/** Begins with the first two [options]. Choosing the other one swaps them. */
@Composable
internal fun <T> rememberCompared(options: List<T>, id: (T) -> String): Compared<T> {
    var firstId by rememberSaveable { mutableStateOf(id(options.first())) }
    var secondId by rememberSaveable { mutableStateOf(id(options.getOrElse(1) { options.first() })) }
    return Compared(
        first = options.first { id(it) == firstId },
        second = options.first { id(it) == secondId },
        onFirst = {
            if (id(it) == secondId) secondId = firstId
            firstId = id(it)
        },
        onSecond = {
            if (id(it) == firstId) firstId = secondId
            secondId = id(it)
        },
    )
}

@Composable
internal fun AnalysisCard(title: String, help: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SPadding),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(LPadding), verticalArrangement = Arrangement.spacedBy(MSpacing)) {
            Column {
                Text(text = title, style = MaterialTheme.typography.titleLarge)
                HorizontalDivider(thickness = XSLineWidth, color = red400)
            }
            if (help != null) Text(text = help, style = MaterialTheme.typography.bodySmall)
            content()
        }
    }
}

/** Each big number with what it is under it. */
@Composable
internal fun NumbersRow(numbers: List<Pair<String, String>>) = Row(horizontalArrangement = Arrangement.spacedBy(MSpacing)) {
    for ((value, text) in numbers) Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .weight(1f)
            .semantics(mergeDescendants = true) {},
    ) {
        Text(text = value, style = MaterialTheme.typography.headlineMedium, maxLines = 1)
        Text(text = text, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun DriverSelectors(compared: Compared<AnalyzedDriver>, drivers: List<AnalyzedDriver>) =
    Selectors(compared, drivers, R.string.compare_driver) { it.name }

/** [spoken] says what the button changes. */
@Composable
internal fun <T> Selectors(compared: Compared<T>, options: List<T>, @StringRes spoken: Int, name: (T) -> String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MSpacing),
        modifier = Modifier.padding(horizontal = SPadding),
    ) {
        Selector(compared.first, highlightColor, options, spoken, name, compared.onFirst, Modifier.weight(1f))
        Text(text = stringResource(R.string.versus), style = MaterialTheme.typography.bodyMedium)
        Selector(compared.second, secondColor, options, spoken, name, compared.onSecond, Modifier.weight(1f))
    }
}

@Composable
private fun <T> Selector(
    chosen: T,
    color: Color,
    options: List<T>,
    @StringRes spoken: Int,
    name: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(spoken, name(chosen))
    ChoiceBox(options.sortedBy(name), chosen, onSelect, modifier, option = { Text(name(it)) }) { open ->
        OutlinedButton(
            onClick = open,
            shape = RoundedCornerShape(MRadius),
            contentPadding = PaddingValues(horizontal = MPadding),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .semantics { contentDescription = description },
        ) {
            ColorKey(color)
            Text(
                text = name(chosen),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = MPadding),
            )
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
        }
    }
}

/** A [button] with its [options] under it, as wide as it is. */
@Composable
internal fun <T> ChoiceBox(
    options: List<T>,
    chosen: T,
    onChoose: (T) -> Unit,
    modifier: Modifier = Modifier,
    option: @Composable (T) -> Unit,
    button: @Composable (open: () -> Unit) -> Unit,
) {
    var isOpen by remember { mutableStateOf(false) }
    var width by remember { mutableIntStateOf(0) }
    Box(modifier = modifier.onSizeChanged { width = it.width }) {
        button { isOpen = true }
        DropdownMenu(
            expanded = isOpen,
            onDismissRequest = { isOpen = false },
            offset = DpOffset(0.dp, SSpacing), // the two borders do not touch
            shape = RoundedCornerShape(MRadius),
            containerColor = MaterialTheme.colorScheme.surface,
            border = BorderStroke(XXSLineWidth, MaterialTheme.colorScheme.secondary),
            modifier = Modifier.width(with(LocalDensity.current) { width.toDp() }),
        ) {
            options.forEachIndexed { index, one ->
                if (index > 0) HorizontalDivider(
                    thickness = XXSLineWidth,
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f),
                    modifier = Modifier.padding(horizontal = MLPadding), // as the text of the options
                )
                DropdownMenuItem(
                    text = { option(one) },
                    onClick = {
                        onChoose(one)
                        isOpen = false
                    },
                    modifier = Modifier
                        .semantics { selected = one == chosen }
                        .drawBehind { if (one == chosen) drawRect(red400, size = Size(SLineWidth.toPx(), size.height)) },
                )
            }
        }
    }
}

@Composable
internal fun ColorKey(color: Color) = Spacer(
    Modifier
        .size(12.dp)
        .background(color, RoundedCornerShape(SRadius))
)

/** A bar to the right for a positive [part] of the longest one, and to the left for a negative one. */
@Composable
internal fun TwoSidedBar(part: Float, text: String, color: Color, textRoom: Int, modifier: Modifier = Modifier, spoken: String = text) {
    Row(modifier = modifier.clearAndSetSemantics { contentDescription = spoken }, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { if (part < 0) BarAndText(-part, text, color, textRoom, isLeft = true) }
        Spacer(
            Modifier
                .width(XXSLineWidth)
                .height(barHeight * 2)
                .background(MaterialTheme.colorScheme.onSurface)
        )
        Box(Modifier.weight(1f)) { if (part > 0) BarAndText(part, text, color, textRoom) }
    }
}

/** The longest bar leaves [textRoom] free, in sp, so its number always fits. */
@Composable
internal fun BarAndText(part: Float, text: String, color: Color, textRoom: Int, modifier: Modifier = Modifier, isLeft: Boolean = false) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val longest = (maxWidth - (textRoom * LocalDensity.current.fontScale).dp).coerceAtLeast(0.dp)
        val bar = @Composable {
            Spacer(
                Modifier
                    .width((longest * part).coerceAtLeast(2.dp))
                    .height(barHeight)
                    .background(color, RoundedCornerShape(SRadius))
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SSpacing, if (isLeft) Alignment.End else Alignment.Start),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (!isLeft) bar()
            Text(text = text, style = MaterialTheme.typography.bodySmall, maxLines = 1, softWrap = false)
            if (isLeft) bar()
        }
    }
}

private fun previewDriver(code: String, name: String, color: Long, pace: Double) =
    AnalyzedDriver(code, name, color, (2..40).associateWith { pace + (it % 7 - 3) * 0.2 }, pace)

/** Austria 2024, with less drivers. */
val previewAnalysis = run {
    val verstappen = previewDriver("VER", "Verstappen", 0xFF3671C6, -1.06)
    val norris = previewDriver("NOR", "Norris", 0xFFFF8000, -0.91)
    val russell = previewDriver("RUS", "Russell", 0xFF27F4D2, -0.66)
    val piastri = previewDriver("PIA", "Piastri", 0xFFFF8000, -0.64)
    val leclerc = AnalyzedDriver("LEC", "Leclerc", 0xFFE80020, mapOf(2 to 0.1), null)
    RaceAnalysis(
        laps = 71,
        firstLap = 1,
        drivers = listOf(verstappen, norris, russell, piastri, leclerc),
        leaders = listOf(verstappen to 1..23, piastri to 24..24, norris to 25..63, russell to 64..71),
        starts = listOf(RaceStart(piastri, 5, 2), RaceStart(norris, 2, 3), RaceStart(leclerc, 1, 13), RaceStart(russell, null, 4), RaceStart(verstappen, 6, null)),
        qualifying = listOf(
            QualifyingLap("VER", "Q3", 64.314, listOf(16.254, 28.791, 19.269)),
            QualifyingLap("NOR", "Q3", 64.718, listOf(16.377, 28.847, 19.494)),
            QualifyingLap("PIA", "Q3", 64.786, listOf(16.422, 28.924, 19.440)),
            QualifyingLap("LEC", "Q1", 65.044, listOf(16.200, 29.044, 19.800)),
        ),
    )
}

internal val previewCompared = Compared(previewAnalysis.drivers[0], previewAnalysis.drivers[1], {}, {})

@Preview(widthDp = 400)
@Composable
fun DriverSelectorsPreview() {
    MotorsportStatsTheme { Surface { DriverSelectors(previewCompared, previewAnalysis.drivers) } }
}

@Preview(widthDp = 300)
@Composable
fun TwoSidedBarPreview() {
    MotorsportStatsTheme {
        Surface {
            Column {
                TwoSidedBar(-1f, "0.225 s", highlightColor, textRoom = 52)
                TwoSidedBar(0.3f, "0.056 s", secondColor, textRoom = 52)
            }
        }
    }
}
