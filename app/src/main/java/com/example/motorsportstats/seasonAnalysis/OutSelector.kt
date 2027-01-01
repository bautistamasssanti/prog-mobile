package com.example.motorsportstats.seasonAnalysis

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.motorsportstats.R
import com.example.motorsportstats.functions.Out
import com.example.motorsportstats.functions.TitleData
import com.example.motorsportstats.functions.lineUp
import com.example.motorsportstats.ui.theme.LPadding
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MRadius
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.XXSLineWidth
import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.red400
import com.example.motorsportstats.ui.theme.seaShell

private const val BIG_TEAMS = 4

/** Says who was taken out, and opens the list to change it. */
@Composable
internal fun OutSelector(data: TitleData, out: Out, onChange: (Out) -> Unit) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val names = (data.teams.filter { it.id in out.teams } + data.drivers.filter { it.id in out.drivers }).joinToString { it.name }
    OutlinedButton(
        onClick = { isOpen = true },
        shape = RoundedCornerShape(MRadius),
        contentPadding = PaddingValues(MPadding),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (out.isNobody) stringResource(R.string.everyone_races) else stringResource(R.string.without, names),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(if (out.isNobody) R.string.everyone_races_help else R.string.without_help),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
    }
    if (isOpen) OutSheet(data, out, onChange) { isOpen = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OutSheet(data: TitleData, out: Out, onChange: (Out) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
    ) { OutList(data, out, onChange) }
}

/** What is marked does not race. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OutList(data: TitleData, out: Out, onChange: (Out) -> Unit) {
    val lineUp = remember(data) { data.lineUp() }
    val champion = data.drivers.first()
    val shortcuts = listOfNotNull(
        stringResource(R.string.everyone_races) to Out(),
        stringResource(R.string.without, champion.name) to Out(drivers = setOf(champion.id)),
        if (data.teams.size > BIG_TEAMS) stringResource(R.string.best_of_the_rest) to Out(teams = data.teams.take(BIG_TEAMS).map { it.id }.toSet()) else null,
    )
    LazyColumn(contentPadding = PaddingValues(start = LPadding, end = LPadding, bottom = LPadding)) {
        item {
            Text(text = stringResource(R.string.take_out), style = MaterialTheme.typography.headlineMedium)
            HorizontalDivider(thickness = XSLineWidth, color = red400)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(MSpacing)) {
                for ((name, shortcut) in shortcuts) FilterChip(
                    selected = out == shortcut,
                    onClick = { onChange(shortcut) },
                    label = { Text(text = name) },
                    colors = FilterChipDefaults.filterChipColors(
                        labelColor = MaterialTheme.colorScheme.onBackground, selectedContainerColor = red400, selectedLabelColor = seaShell,
                    ),
                )
            }
        }
        items(lineUp, key = { (team, _) -> team.id }) { (team, drivers) ->
            val isTeamOut = team.id in out.teams
            Column {
                HorizontalDivider(thickness = XXSLineWidth, color = MaterialTheme.colorScheme.secondary)
                OutRow(team.name, isTeamOut, MaterialTheme.typography.titleMedium) { onChange(out.copy(teams = out.teams.with(team.id, it))) }
                for (driver in drivers) OutRow(
                    name = driver.name,
                    isOut = isTeamOut || driver.id in out.drivers,
                    style = MaterialTheme.typography.bodyLarge,
                    isEnabled = !isTeamOut,
                    modifier = Modifier.padding(start = LPadding),
                ) { onChange(out.copy(drivers = out.drivers.with(driver.id, it))) }
            }
        }
    }
}

private fun Set<String>.with(id: String, isIn: Boolean) = if (isIn) this + id else this - id

@Composable
private fun OutRow(name: String, isOut: Boolean, style: TextStyle, modifier: Modifier = Modifier, isEnabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(isOut, enabled = isEnabled, role = Role.Checkbox, onValueChange = onChange)
            .heightIn(min = 48.dp)
            .then(modifier),
    ) {
        Text(text = name, style = style, modifier = Modifier.weight(1f))
        Checkbox(
            checked = isOut, onCheckedChange = null, enabled = isEnabled,
            colors = CheckboxDefaults.colors(checkedColor = red400, checkmarkColor = Color.White),
        )
    }
}

@Preview(widthDp = 400)
@Composable
fun OutSelectorPreview() = CardPreview {
    Column(verticalArrangement = Arrangement.spacedBy(MSpacing)) {
        OutSelector(previewTitle, Out()) {}
        OutSelector(previewTitle, Out(drivers = setOf(previewTitle.drivers[1].id), teams = setOf(previewTitle.teams[2].id))) {}
    }
}

@Preview(widthDp = 400, heightDp = 700)
@Composable
fun OutListPreview() = CardPreview { OutList(previewTitle, Out(drivers = setOf(previewTitle.drivers[1].id), teams = setOf(previewTitle.teams[2].id))) {} }
