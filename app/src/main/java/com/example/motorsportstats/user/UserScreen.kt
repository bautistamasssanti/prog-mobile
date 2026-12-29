package com.example.motorsportstats.user

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.SubcomposeAsyncImage
import com.example.motorsportstats.R
import com.example.motorsportstats.components.commons.CircularLoader
import com.example.motorsportstats.components.commons.RetryLoad
import com.example.motorsportstats.data.entity.FavoriteDriver
import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.circuit.Circuit
import com.example.motorsportstats.data.f1.circuit.Location
import com.example.motorsportstats.data.f1.race.FastestLap
import com.example.motorsportstats.data.f1.race.Race
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.data.f1.race.Time
import com.example.motorsportstats.navigation.MotorsportStatsScreen
import com.example.motorsportstats.notification.SessionNotifications
import com.example.motorsportstats.ui.theme.ImageSize
import com.example.motorsportstats.ui.theme.LPadding
import com.example.motorsportstats.ui.theme.LRadius
import com.example.motorsportstats.ui.theme.LSpacing
import com.example.motorsportstats.ui.theme.MCardHeight
import com.example.motorsportstats.ui.theme.MIcon
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MRadius
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.SMCardHeight
import com.example.motorsportstats.ui.theme.SPadding
import com.example.motorsportstats.ui.theme.SSpacing
import com.example.motorsportstats.ui.theme.XLRadius
import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.XSPadding
import com.example.motorsportstats.ui.theme.XXLPadding
import com.example.motorsportstats.ui.theme.XXSLineWidth
import com.example.motorsportstats.ui.theme.XXXLIcon
import com.example.motorsportstats.ui.theme.bronze
import com.example.motorsportstats.ui.theme.gold
import com.example.motorsportstats.ui.theme.red400
import com.example.motorsportstats.ui.theme.silver
import java.util.Locale

@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
@Composable
fun UserScreen(
    onNavigate: (String) -> Unit
) {
    val viewModel = hiltViewModel<UserScreenViewModel>()
    val userData = viewModel.userData.collectAsStateWithLifecycle()
    val favoriteDrivers by viewModel.favoriteDrivers.collectAsState(listOf())
    val driverRaces by viewModel.favoriteDriverRaces.collectAsState(listOf())
    val driverImage by viewModel.favoriteDriverImageUrl.collectAsState()
    val isDriverRacesLoading by viewModel.isFavoriteDriverRacesLoading.collectAsState()
    val isDriverRacesError by viewModel.isFavoriteDriverRacesError.collectAsState()
    val favoriteConstructors by viewModel.favoriteConstructors.collectAsState(listOf())
    val favoriteRaceWeekends by viewModel.favoriteRaceWeekends.collectAsState(listOf())
    val firstDriverId = favoriteDrivers.firstOrNull()?.driverId
    LaunchedEffect(firstDriverId) {
        firstDriverId?.let { viewModel.loadFavoriteDriverLastResults(it) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (userData.value == null) {
            LoginBox(
                modifier = Modifier,
                onClick = viewModel::launchCredentialManager
            )
        } else {
            LazyColumn (
                verticalArrangement = Arrangement.spacedBy(LSpacing),
            ){
                item {
                    UserScreenTop(
                        onNavigate = onNavigate,
                        signOut = viewModel::signOut
                    )
                }
                if (favoriteDrivers.isNotEmpty()) {
                    item {
                        FavoriteDrivers(
                            favoriteDrivers = favoriteDrivers,
                            driverRaces = driverRaces,
                            onNavigate = onNavigate,
                            driverImageUrl = driverImage,
                            loadDriverRaces = {driverId -> viewModel.loadFavoriteDriverLastResults(driverId)},
                            isLoading = isDriverRacesLoading,
                            isError = isDriverRacesError
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LoginBox(
    onClick: () -> Unit,
    modifier: Modifier
) {
    Box(
    ) {
        Column (
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = SPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(LSpacing)
        ){
            Row (
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LSpacing, Alignment.CenterHorizontally)
            ){
                Image(
                    modifier = Modifier.size(XXXLIcon),
                    painter = painterResource(R.mipmap.launcher_foreground),
                    contentDescription = null,
                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(
                        MaterialTheme.colorScheme.tertiary
                    )
                )
                VerticalDivider(
                    thickness = XSLineWidth,
                    color = red400
                )
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineLarge
                )

            }
            Text(
                text = stringResource(R.string.log_in_text),
                style = MaterialTheme.typography.headlineMedium
            )
            HorizontalDivider(
                thickness = XSLineWidth,
                color = MaterialTheme.colorScheme.secondary
            )
            GoogleButton(
                modifier = modifier,
                onClick = onClick,
            )
        }
    }
}

@Composable
private fun GoogleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        modifier = modifier
            .height(IntrinsicSize.Min),
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.tertiary
        ),
        shape = RoundedCornerShape(XLRadius),
        contentPadding = PaddingValues(horizontal = XXLPadding, vertical = LPadding)
    ) {
        Row (
            horizontalArrangement = Arrangement.spacedBy(MSpacing, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ){
            Image(
                modifier = Modifier.size(MIcon),
                painter = painterResource(R.drawable.google_icon),
                contentDescription = null
            )
            VerticalDivider(
                thickness = XSLineWidth,
                color = MaterialTheme.colorScheme.tertiary
            )
            Text(
                text = stringResource(R.string.log_in),
                style = MaterialTheme.typography.titleLarge
            )
        }

    }
}


//can't do a preview because it calls notification which has a viewModel inside
@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
@Composable
fun UserScreenTop(
    onNavigate: (String) -> Unit,
    signOut: () -> Unit,
) {
    Row (
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(horizontal = SPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column (
            modifier = Modifier
                .weight(0.65f)
                .height(IntrinsicSize.Min),
            verticalArrangement = Arrangement.spacedBy(MSpacing)
        ){
            Text(
                text = stringResource(R.string.notifications),
                style = MaterialTheme.typography.displaySmall
            )
            HorizontalDivider(
                thickness = XSLineWidth,
                color = red400
            )
            SessionNotifications()
        }
        Box (
            modifier = Modifier
                .weight(0.05f)
                .fillMaxHeight()
            ,
            contentAlignment = Alignment.Center
        ) {
            VerticalDivider(
                thickness = XSLineWidth,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        Button(
            onClick = signOut,
            modifier = Modifier
                .weight(0.3f),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.tertiary
            ),
            shape = RoundedCornerShape(LRadius)
        ) {
            Text(
                text = stringResource(R.string.sign_out),
                modifier = Modifier.padding(horizontal = SPadding, vertical = MPadding),
                style = MaterialTheme.typography.titleMedium
            )
        }

    }

}

@Composable
fun FavoriteDrivers(
    favoriteDrivers: List<FavoriteDriver>,
    driverRaces: List<Race>,
    driverImageUrl: String = "",
    onNavigate: (String) -> Unit,
    loadDriverRaces: (String) -> Unit,
    isLoading: Boolean,
    isError: Boolean,
) {
    var selectedDriverIndex by remember { mutableIntStateOf(0) } //defaults to the first driver, modifies with use
    fun handleClick(driver: FavoriteDriver, index : Int) {
        loadDriverRaces(driver.driverId)
        selectedDriverIndex = index
    }

    Card (
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SPadding),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column (
            modifier = Modifier
                .fillMaxWidth()
                .padding(MPadding)
            ,
            verticalArrangement = Arrangement.spacedBy(SSpacing),
        ) {
            Text(
                text = "${stringResource(R.string.favorite)} ${
                    stringResource(R.string.driver_standings).lowercase(
                        Locale.ROOT
                    )}",
                style = MaterialTheme.typography.displaySmall

            )
            HorizontalDivider(
                thickness = XSLineWidth,
                color = red400
            )
            if (favoriteDrivers.isEmpty()) {
                Text(
                    text="${stringResource(R.string.no_favorite_drivers)}."
                )
            } else {
                if (favoriteDrivers.size > 1) {
                    LazyRow {
                        itemsIndexed(favoriteDrivers) { index, favoriteDriver ->
                            Row(
                                modifier = Modifier.height(IntrinsicSize.Min)
                            ) {
                                FavoriteDriverItem(
                                    driver = favoriteDriver,
                                    isSelected = index == selectedDriverIndex,
                                    handleClick = { driver -> handleClick(driver, index)}
                                )
                                if (index != favoriteDrivers.lastIndex) {
                                    VerticalDivider(
                                        modifier = Modifier
                                            .fillMaxHeight(),
                                        thickness = XSLineWidth,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(
                        thickness = XXSLineWidth,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                FavoriteDriverData(
                    driver = favoriteDrivers[selectedDriverIndex],
                    races = driverRaces,
                    imageUrl = driverImageUrl,
                    isLoading = isLoading,
                    isError = isError ,
                    onNavigate = onNavigate,
                    retryCall = {loadDriverRaces(favoriteDrivers[selectedDriverIndex].driverId)}
                )
            }
        }
    }
}

@Composable
fun FavoriteDriverItem(
    driver: FavoriteDriver,
    isSelected: Boolean,
    handleClick: (FavoriteDriver) -> Unit
) {
    Column (
        modifier = Modifier
            .width(IntrinsicSize.Max)
            .height(IntrinsicSize.Max)
            .padding(MPadding)
            .clickable { handleClick(driver) }
    ){
        Text(
            text = "${driver.driverName} ${driver.driverSurname}",
        )
        if (isSelected) {
            HorizontalDivider(
                thickness = XXSLineWidth,
                color = red400
            )
        }
    }
}

@Composable
fun FavoriteDriverData(
    driver: FavoriteDriver,
    races: List<Race>,
    imageUrl: String = "",
    isLoading: Boolean,
    isError: Boolean,
    onNavigate: (String) -> Unit,
    retryCall: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .width(MCardHeight)
            .height(SMCardHeight)
    ) {
        var url by remember { mutableStateOf(imageUrl) }
        LaunchedEffect(imageUrl) {
            url = imageUrl
        }
//        if (driver.driverNumber.isNotEmpty()) {
////            Text(
////                text = driver.driverNumber,
////                modifier = Modifier.align(Alignment.BottomEnd),
////               style = TextStyle(
////                   fontSize = 250.sp,
////                   fontWeight = FontWeight.Bold,
////                   fontFamily = FontFamily.Monospace,
////                   color = red400.copy(alpha = 0.2f)
////               )
////            )
//        }
        Column {
            Text(
                text = "${driver.driverName} ${driver.driverSurname}",
                style = MaterialTheme.typography.titleLarge,
            )
            HorizontalDivider(
                thickness = XSLineWidth,
                color = red400
            )
            if (isLoading) {
                CircularLoader()
            } else {
                Row (
                    modifier = Modifier.padding(SPadding)
                ){
                    Column (
                        modifier = Modifier.width(IntrinsicSize.Max).fillMaxHeight().padding(end = SPadding),
                        verticalArrangement = Arrangement.SpaceBetween
                    ){
                        SubcomposeAsyncImage(
                            model = imageUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            loading = {
                                CircularLoader()
                            },
                            modifier = Modifier
                                .width(ImageSize)
                                .height(ImageSize * 1.5f)
                                .clip(RoundedCornerShape(topStart = MRadius, bottomStart = MRadius)),
                        )
                        Row (
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(MPadding)
                                .clickable {
                                    onNavigate("${MotorsportStatsScreen.Driver}/${driver.driverId}")
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ){
                            Text(
                                text = stringResource(R.string.see_page),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                            )
                        }
                    }
                    VerticalDivider(
                        modifier = Modifier
                            .fillMaxHeight(),
                        thickness = XSLineWidth,
                        color = red400
                    )
                    LazyColumn(modifier = Modifier.padding(SPadding)) {
                        item {
                            Text(
                                text = "${stringResource(R.string.last)} ${stringResource(R.string.results).lowercase(
                                    Locale.getDefault()
                                )}",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            HorizontalDivider(
                                thickness = XSLineWidth,
                                color = red400
                            )
                        }
                        item {
                            when {
                                isError -> RetryLoad(
                                    retryApiCall = { retryCall(favoriteDriver.driverId) }
                                )
                            }
                        }
                        if (!isError) {
                            itemsIndexed(races.reversed()) { index, race ->
                                DriverRaceResult(
                                    race = race,
                                    onNavigate = onNavigate
                                )
                                if (index != races.lastIndex) {
                                    HorizontalDivider(
                                        thickness = XSLineWidth,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DriverRaceResult(
    race: Race,
    onNavigate: (String) -> Unit
) {
    val color =
        when (race.Results.first().positionText) {
            "1" -> {
                gold
            }
            "2" -> {
                silver
            }
            "3" -> {
                bronze
            }
            else -> {
                red400
            }
        }
    val showPosition = race.Results.first().positionText !in listOf("W", "R", "D", "-")
    val resultText = when (race.Results.first().positionText) {
        "W" -> stringResource(R.string.DNS)
        "R" -> stringResource(R.string.DNF)
        "D" -> stringResource(R.string.DSQ)
        "-" -> stringResource(R.string.not_qualified)
        else -> race.Results.first().positionText
    }

    Row (
        modifier = Modifier
            .fillMaxWidth()
            .padding(MPadding)
            .clickable {
                onNavigate("${MotorsportStatsScreen.RaceWeekend}/${race.season}/${race.round}")
                       }
        ,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ){
        Row (
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(0.9f)
        ){
            Column (modifier = Modifier
                .weight(0.8f)
                .height(intrinsicSize = IntrinsicSize.Min)
            ) {
                Text(
                    text = race.raceName,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = race.date,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(MRadius))
                    .background(color)
                    .padding(horizontal = XSPadding, vertical = MPadding)
                    .weight(0.2f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${ if (showPosition) {
                        stringResource(R.string.p)
                    } else {
                        ""
                    }
                    }${resultText}",
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            modifier = Modifier.weight(0.1f)
        )
    }
}

val favoriteDriver = FavoriteDriver(
    driverId = "leclerc",
    driverName = "Charles",
    driverSurname = "Leclerc",
    driverNationality = "Monegasque",
    driverNumber = "16",
    driverUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/7/7b/2024-08-25_Motorsport%2C_Formel_1%2C_Gro%C3%9Fer_Preis_der_Niederlande_2024_STP_3978_by_Stepro_%28cropped2%29.jpg/330px-2024-08-25_Motorsport%2C_Formel_1%2C_Gro%C3%9Fer_Preis_der_Niederlande_2024_STP_3978_by_Stepro_%28cropped2%29.jpg"
)

val race = Race(
    season = "2025",
    round = "1",
    url = "https://en.wikipedia.org/wiki/2025_Australian_Grand_Prix",
    raceName = "Australian Grand Prix",
    Circuit = Circuit(
        circuitId = "albert_park",
        url = "https://en.wikipedia.org/wiki/Albert_Park_Circuit",
        circuitName = "Albert Park Grand Prix Circuit",
        Location = Location(
            lat = "-37.8497",
            long = "144.9681",
            locality = "Melbourne",
            country = "Australia"
        )
    ),
    date = "2025-03-16",
    time = "04:00:00Z",
    Results = listOf(
        Result(
            number = "81",
            position = "1",
            positionText = "1",
            points = "25",
            Driver = Driver(
                driverId = "piastri",
                permanentNumber = "81",
                code = "PIA",
                url = "http://en.wikipedia.org/wiki/Oscar_Piastri",
                givenName = "Oscar",
                familyName = "Piastri",
                dateOfBirth = "2001-04-06",
                nationality = "Australian"
            ),
            Constructor = Constructor(
                constructorId = "mclaren",
                url = "http://en.wikipedia.org/wiki/McLaren",
                name = "McLaren",
                nationality = "British"
            ),
            grid = "4",
            laps = "57",
            status = "Finished",
            Time = Time(millis = "5331587", time = "1:28:51.587"),
            FastestLap = FastestLap(
                rank = "2",
                lap = "35",
                Time = Time(millis = null , time = "1:29.822")
            )
        ),
    )
)

@Preview(showBackground = true)
@Composable
fun FavoriteDriversPreview() {
    FavoriteDrivers(
        favoriteDrivers = listOf(favoriteDriver, favoriteDriver, favoriteDriver, favoriteDriver),
        driverRaces = listOf(race, race, race, race, race),
        onNavigate = {},
        loadDriverRaces = {},
        isLoading = false,
        isError = false
    )
}

@Preview(showBackground = true)
@Composable
fun FavoriteDriverItemPreview() {
    FavoriteDriverItem(
        driver = favoriteDriver,
        isSelected = true,
        handleClick = {}
    )
}

@Preview(showBackground = true)
@Composable
fun FavoriteDriverDataPreview() {
    FavoriteDriverData(
        driver = favoriteDriver,
        races = listOf(race, race, race, race, race),
        isLoading = false,
        isError = false,
        onNavigate = {},
        retryCall = {}
    )
}

@Preview(showBackground = true)
@Composable
fun DriverRaceResultPreview() {
    DriverRaceResult(
        race = race,
        onNavigate = {}
    )
}

@Preview(showBackground = true)
@Composable
fun LoginBoxPreview() {
    LoginBox(
        onClick = {},
        modifier = Modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GoogleButtonPreview() {
    GoogleButton(
        onClick = {},
        modifier = Modifier
    )
}