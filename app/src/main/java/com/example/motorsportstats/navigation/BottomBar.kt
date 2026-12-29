package com.example.motorsportstats.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person

import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

import androidx.compose.ui.graphics.vector.ImageVector

import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState


@Composable
fun BottomBar(
    navController: NavHostController,
){
    val homeTab = TabBarItem(
        MotorsportStatsScreen.Home.name,
        Icons.Filled.Home,
        Icons.Outlined.Home
    )
    val seasonsTab = TabBarItem(
        MotorsportStatsScreen.Seasons.name,
        Icons.AutoMirrored.Filled.List,
        Icons.AutoMirrored.Outlined.List
    )

    val userTab = TabBarItem(
        MotorsportStatsScreen.User.name,
        Icons.Filled.Person,
        Icons.Outlined.Person
    )

    val tabBarItems = listOf(homeTab, seasonsTab, userTab)
    TabView(tabBarItems, navController)
}

@Composable
fun TabView(tabBarItems: List<TabBarItem>, navController: NavHostController) {
    var selectedTab by rememberSaveable { mutableStateOf(tabBarItems.first().title) }
    val route = navController.currentBackStackEntryAsState().value?.destination?.route
    // Follows the back button. Inner screens keep the tab they were opened from
    LaunchedEffect(route) {
        if (route != null && tabBarItems.any { it.title == route }) selectedTab = route
    }

    NavigationBar (
        containerColor = MaterialTheme.colorScheme.surface,
    ){
        tabBarItems.forEach { tabBarItem ->
            val isSelected = selectedTab == tabBarItem.title
            NavigationBarItem(
                selected = isSelected,
                onClick = {
                    if (isSelected) {
                        navController.popBackStack(tabBarItem.title, inclusive = false)
                    } else {
                        selectedTab = tabBarItem.title
                        navController.navigate(tabBarItem.title) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                icon = {
                    TabBarIconView(
                        isSelected = isSelected,
                        selectedIcon = tabBarItem.selectedIcon,
                        unselectedIcon = tabBarItem.unselectedIcon,
                        title = tabBarItem.title,
                        badgeAmount = tabBarItem.badgeAmount
                    )
                },
                label = { Text(tabBarItem.title) },
                colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    selectedTextColor = MaterialTheme.colorScheme.tertiary,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    indicatorColor = MaterialTheme.colorScheme.tertiary
                )
            )
        }
    }
}

@Composable
fun TabBarIconView(
    isSelected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    title: String,
    badgeAmount: Int? = null
) {
    BadgedBox(badge = { TabBarBadgeView(badgeAmount) }) {
        Icon(
            imageVector = if (isSelected) {selectedIcon} else {unselectedIcon},
            contentDescription = title
        )
    }
}

@Composable
fun TabBarBadgeView(count: Int? = null) {
    if (count != null) {
        Badge {
            Text(count.toString())
        }
    }
}