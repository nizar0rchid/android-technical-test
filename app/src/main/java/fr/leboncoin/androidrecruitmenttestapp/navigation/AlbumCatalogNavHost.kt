package fr.leboncoin.androidrecruitmenttestapp.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import fr.leboncoin.feature.albums.ui.AlbumsScreen
import fr.leboncoin.feature.detail.DetailViewModel
import fr.leboncoin.feature.detail.ui.DetailScreen

object AlbumCatalogDestinations {

    const val ALBUMS_ROUTE = "albums"
    const val ALBUM_ID_ARGUMENT = DetailViewModel.ALBUM_ID_ARGUMENT
    const val DETAIL_ROUTE = "detail/{$ALBUM_ID_ARGUMENT}"

    fun detailRoute(albumId: Int): String = "detail/$albumId"
}

@Composable
fun AlbumCatalogNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    NavHost(
        navController = navController,
        startDestination = AlbumCatalogDestinations.ALBUMS_ROUTE,
        modifier = modifier,
    ) {
        composable(AlbumCatalogDestinations.ALBUMS_ROUTE) {
            AlbumsScreen(
                viewModel = hiltViewModel(),
                onAlbumClick = { albumId ->
                    navController.navigate(AlbumCatalogDestinations.detailRoute(albumId))
                },
            )
        }

        composable(
            route = AlbumCatalogDestinations.DETAIL_ROUTE,
            arguments = listOf(
                navArgument(AlbumCatalogDestinations.ALBUM_ID_ARGUMENT) {
                    type = NavType.IntType
                },
            ),
        ) {
            DetailScreen(
                viewModel = hiltViewModel(),
                onBack = { navController.navigateUp() },
            )
        }
    }
}
