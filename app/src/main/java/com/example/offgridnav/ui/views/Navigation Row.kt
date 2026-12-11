package com.example.offgridnav.ui.views

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.compose.ui.res.painterResource
import com.example.offgridnav.R

@Composable
fun NavigationRow(
    modifier: Modifier,
    navController: NavController
){
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .navigationBarsPadding()
            .height(64.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = { navigateToTab(navController, "Map") },
        ) {
            Icon(
                painter = painterResource(id = R.drawable.map),
                contentDescription = "Return to map"
            )
        }
        IconButton(
            onClick = { navigateToTab(navController, "Explore") },
        ) {
            Icon(
                painter = painterResource(id = R.drawable.explore),
                contentDescription = "Explore"
            )
        }
        IconButton(
            onClick = { navigateToTab(navController, "Favorite") },
        ) {
            Icon(
                painter = painterResource(id = R.drawable.favorite_filled),
                contentDescription = "Favorite"
            )
        }
    }
}

private fun navigateToTab(navController: NavController, route: String) {
    val currentRoute = navController.currentDestination?.route
    if (currentRoute == route) return

    navController.navigate(route) {
        popUpTo(navController.graph.startDestinationId) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}