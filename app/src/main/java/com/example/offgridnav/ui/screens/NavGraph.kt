package com.example.offgridnav.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

@Composable
fun NavGraph(modifier: Modifier = Modifier) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "Map") {
        composable(route = "Map") {
            MapScreen(navController = navController)
        }
        composable(route = "Explore") {
            PoiListScreen(navController = navController,
                onPoiClick = { poi ->
                    navController.navigate("poi_detail/${poi.id}")
                }
            )
        }
        composable(
            route = "poi_detail/{poiId}",
            arguments = listOf(navArgument("poiId") { type = NavType.LongType })
        ) { backStackEntry ->
            val poiId = backStackEntry.arguments?.getLong("poiId") ?: return@composable
            PoiDetailScreen(
                poiId = poiId,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = "Favorite"
        ){
            FavoriteScreen(
                navController = navController,
                onPoiClick = { poi ->
                    navController.navigate("poi_detail/${poi.id}")
                }
            )
        }
    }

    
}