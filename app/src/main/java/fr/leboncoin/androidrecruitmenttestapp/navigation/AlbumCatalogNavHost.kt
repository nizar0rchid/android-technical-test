package fr.leboncoin.androidrecruitmenttestapp.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.adevinta.spark.components.scaffold.Scaffold
import fr.leboncoin.androidrecruitmenttestapp.R
import fr.leboncoin.feature.albums.ui.AlbumsScreen

object AlbumCatalogDestinations {

    const val ALBUMS_ROUTE = "albums"
    const val ALBUM_ID_ARGUMENT = "albumId"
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
        ) { backStackEntry ->
            DetailPlaceholderScreen(
                albumId = backStackEntry.arguments
                    ?.getInt(AlbumCatalogDestinations.ALBUM_ID_ARGUMENT)
                    ?: 0,
                onBack = { navController.navigateUp() },
            )
        }
    }
}

@Composable
private fun DetailPlaceholderScreen(
    albumId: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.detail_placeholder_title),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = stringResource(R.string.detail_album_id, albumId),
                style = MaterialTheme.typography.bodyLarge,
            )
            TextButton(onClick = onBack) {
                Text(text = stringResource(R.string.action_back))
            }
        }
    }
}
