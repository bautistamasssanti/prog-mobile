package com.example.motorsportstats.navigation

import com.example.motorsportstats.circuit.CircuitScreen
import com.example.motorsportstats.raceReport.RaceReportScreen
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding

import androidx.compose.runtime.Composable

import androidx.compose.ui.Modifier

import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument

import com.example.motorsportstats.constructor.ConstructorScreen
import com.example.motorsportstats.driver.DriverScreen
import com.example.motorsportstats.home.HomeScreen
import com.example.motorsportstats.raceAnalysis.RaceAnalysisScreen
import com.example.motorsportstats.seasonAnalysis.SeasonAnalysisScreen
import com.example.motorsportstats.raceMap.RaceMapScreen
import com.example.motorsportstats.raceWeekend.RaceWeekendScreen
import com.example.motorsportstats.season.SeasonScreen
import com.example.motorsportstats.seasons.SeasonsScreen
import com.example.motorsportstats.user.UserScreen


@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
@Composable
fun NavHostComposable(innerPadding: PaddingValues, navController: NavHostController){
    NavHost(
        navController = navController,
        startDestination = MotorsportStatsScreen.Home.name,
        modifier = Modifier.fillMaxSize().padding(innerPadding).padding(
        //poner dp aca
        )
    ) {
        composable(route = MotorsportStatsScreen.Home.name) {
            HomeScreen (
                onNavigate = { navController.navigate(it) }
            )
        }

        composable(route = MotorsportStatsScreen.User.name) {
            UserScreen (
                onNavigate = { navController.navigate(it) }
            )
        }

        composable(route = MotorsportStatsScreen.Seasons.name) {
            SeasonsScreen (
                onNavigate = { navController.navigate(it) }
            )
        }

        composable(
            route = "${MotorsportStatsScreen.Season.name}/{season}",
            arguments = listOf(navArgument("season") { type = NavType.StringType })
        ) { backStackEntry ->
            val season = backStackEntry.arguments?.getString("season")
            if (season != null) {
                SeasonScreen(
                    season = season.toInt(),
                    onNavigate = { navController.navigate(it) }
                )
            }
        }

        composable(
            route = "${MotorsportStatsScreen.Driver.name}/{driverId}",
            arguments = listOf(navArgument("driverId") { type = NavType.StringType })
        ) {backStackEntry ->
            val driverId = backStackEntry.arguments?.getString("driverId")
            if (driverId != null) {
                DriverScreen(
                    driverId = driverId,
                    onNavigate = { navController.navigate(it) }
                )
            }
        }

        composable(
            route = "${MotorsportStatsScreen.Constructor.name}/{constructorId}",
            arguments = listOf(navArgument("constructorId") { type = NavType.StringType })
        ) {backStackEntry ->
            val constructorId = backStackEntry.arguments?.getString("constructorId")
            if (constructorId != null) {
                ConstructorScreen (
                    constructorId = constructorId,
                    onNavigate = { navController.navigate(it) }
                )
            }
        }

        composable(
            route = "${MotorsportStatsScreen.RaceWeekend.name}/{year}/{round}",
            arguments = listOf(
                navArgument("year") { type = NavType.IntType },
                navArgument("round") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val year = backStackEntry.arguments?.getInt("year")
            val round = backStackEntry.arguments?.getInt("round")
            if (year != null && round != null) {
                RaceWeekendScreen(
                    season = year,
                    round = round,
                    onNavigate = { navController.navigate(it) }
                )
            }
        }

        composable(
            route = "${MotorsportStatsScreen.RaceMap.name}/{year}/{round}?lap={lap}",
            arguments = listOf(
                navArgument("year") { type = NavType.IntType },
                navArgument("round") { type = NavType.IntType },
                navArgument("lap") { type = NavType.IntType; defaultValue = 0 } // 0 to play it from the start
            )
        ) { backStackEntry ->
            val year = backStackEntry.arguments?.getInt("year")
            val round = backStackEntry.arguments?.getInt("round")
            val lap = backStackEntry.arguments?.getInt("lap")?.takeIf { it > 0 }
            if (year != null && round != null) RaceMapScreen(season = year, round = round, lap = lap)
        }

        composable(
            route = "${MotorsportStatsScreen.Circuit.name}/{circuitId}/{year}/{round}",
            arguments = listOf(
                navArgument("circuitId") { type = NavType.StringType },
                navArgument("year") { type = NavType.IntType },
                navArgument("round") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val circuitId = backStackEntry.arguments?.getString("circuitId")
            val year = backStackEntry.arguments?.getInt("year")
            val round = backStackEntry.arguments?.getInt("round")
            if (circuitId != null && year != null && round != null) CircuitScreen(circuitId, season = year, round = round, onNavigate = { navController.navigate(it) })
        }

        composable(
            route = "${MotorsportStatsScreen.RaceReport.name}/{year}/{round}",
            arguments = listOf(
                navArgument("year") { type = NavType.IntType },
                navArgument("round") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val year = backStackEntry.arguments?.getInt("year")
            val round = backStackEntry.arguments?.getInt("round")
            if (year != null && round != null) RaceReportScreen(season = year, round = round, onNavigate = { navController.navigate(it) })
        }

        composable(
            route = "${MotorsportStatsScreen.RaceAnalysis.name}/{year}/{round}",
            arguments = listOf(
                navArgument("year") { type = NavType.IntType },
                navArgument("round") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val year = backStackEntry.arguments?.getInt("year")
            val round = backStackEntry.arguments?.getInt("round")
            if (year != null && round != null) RaceAnalysisScreen(season = year, round = round)
        }

        composable(
            route = "${MotorsportStatsScreen.SeasonAnalysis.name}/{year}",
            arguments = listOf(navArgument("year") { type = NavType.IntType })
        ) { backStackEntry ->
            backStackEntry.arguments?.getInt("year")?.let { SeasonAnalysisScreen(season = it) }
        }
    }
}