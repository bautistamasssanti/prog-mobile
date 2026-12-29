package com.example.motorsportstats.components.standings.f1

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text

import androidx.compose.runtime.Composable

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview

import com.example.motorsportstats.R
import com.example.motorsportstats.data.f1.standings.ConstructorStanding
import com.example.motorsportstats.data.f1.standings.DriverStanding
import com.example.motorsportstats.data.f1.standings.StandingEnum

import com.example.motorsportstats.ui.theme.LPadding
import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.LRadius
import com.example.motorsportstats.ui.theme.XLPadding
import com.example.motorsportstats.ui.theme.charcoal
import com.example.motorsportstats.ui.theme.red400


@Composable
fun Standings(
    onNavigate: (String) -> Unit,
    showDriversOrConstructors: StandingEnum,
    roundNumber: String,
    driverStandings: List<DriverStanding>,
    constructorStandings: List<ConstructorStanding>,
    showDrivers: () -> Unit,
    showConstructors: () -> Unit,
    showRounds: Boolean
){
    Column (
        modifier = Modifier.padding(LPadding),
        verticalArrangement = Arrangement.spacedBy(MSpacing)
    ){
        if (showRounds) {
            Text(text = stringResource(R.string.standings) + " " + roundNumber,
                style = MaterialTheme.typography.titleLarge,
            )
            HorizontalDivider(
                thickness = XSLineWidth,
                color = red400
            )
        }
        // There was no constructors championship before 1958
        if (constructorStandings.isNotEmpty()) {
            Row (
                modifier = Modifier.fillMaxWidth()
            ){
                StandingsTabButton(
                    isActive = showDriversOrConstructors == StandingEnum.Driver,
                    onClick = {
                        showDrivers()
                    },
                    R.string.driver_standings,
                    modifier = Modifier.weight(1f)
                )
                StandingsTabButton(
                    isActive = showDriversOrConstructors == StandingEnum.Constructor,
                    onClick = {
                        showConstructors()
                    },
                    R.string.constructor_standings,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        if (showDriversOrConstructors == StandingEnum.Driver){
            DriverStandings(
                onNavigate,
                driverStandings
            )
        } else {
            ConstructorStandings(
                onNavigate,
                constructorStandings
            )
        }
    }
}

@Composable
fun StandingsTabButton(
    isActive: Boolean,
    onClick: () -> Unit,
    text: Int,
    modifier: Modifier = Modifier
) {
    val borderModifier = if (isActive) {
        Modifier.drawBehind {
            val strokeWidth = XSLineWidth.toPx()
            val w = size.width
            val h = size.height
            val cornerRadius = LRadius.toPx() // radio de la esquina redondeada
            val color = red400

            val path = Path().apply {
                // Línea inferior (izquierda a antes del redondeo)
                moveTo(0f, h)
                lineTo(w - cornerRadius, h)

                // Curva de esquina inferior derecha (cuarto de círculo)
                arcTo(
                    rect = Rect(
                        left = w - 2 * cornerRadius,
                        top = h - 2 * cornerRadius,
                        right = w,
                        bottom = h
                    ),
                    startAngleDegrees = 90f,
                    sweepAngleDegrees = -90f,
                    forceMoveTo = false
                )

                // Línea derecha (desde después de la curva hacia arriba)
                lineTo(w, 0f)
            }

            drawPath(path, color, style = Stroke(width = strokeWidth))
        }
    } else Modifier

    Surface(
        color = Color.Transparent,
        modifier = modifier
            .then(borderModifier)
            .clickable(onClick = onClick)
            .padding(horizontal = XLPadding, vertical = MPadding)
        ,
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(text),
                style = MaterialTheme.typography.titleLarge,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun StandingsPreview() {
    Standings(
        onNavigate = {},
        showDriversOrConstructors = StandingEnum.Constructor,
        roundNumber = "1",
        driverStandings = emptyList(),
        constructorStandings = emptyList(),
        showDrivers = {},
        showConstructors = {},
        showRounds = true
    )
}