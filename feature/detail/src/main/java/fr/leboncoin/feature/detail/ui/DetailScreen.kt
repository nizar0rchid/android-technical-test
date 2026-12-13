package fr.leboncoin.feature.detail.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.SubcomposeAsyncImage
import com.adevinta.spark.ExperimentalSparkApi
import com.adevinta.spark.SparkTheme
import com.adevinta.spark.components.appbar.TopAppBar
import com.adevinta.spark.components.chips.ChipTinted
import com.adevinta.spark.components.iconbuttons.IconButtonGhost
import com.adevinta.spark.components.scaffold.Scaffold
import com.adevinta.spark.icons.ArrowLeft
import com.adevinta.spark.icons.SparkIcons
import fr.leboncoin.core.ui.FavoriteErrorEffect
import fr.leboncoin.core.ui.FavoriteToggleButton
import fr.leboncoin.domain.model.Album
import fr.leboncoin.feature.detail.DetailUiState
import fr.leboncoin.feature.detail.DetailViewModel
import fr.leboncoin.feature.detail.R

@OptIn(ExperimentalSparkApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    viewModel: DetailViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val contentState = uiState as? DetailUiState.Content
    val snackbarHostState = remember { SnackbarHostState() }

    FavoriteErrorEffect(
        hasError = contentState?.favoriteError == true,
        snackbarHostState = snackbarHostState,
        onErrorConsumed = viewModel::dismissFavoriteError,
    )

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.detail_title)) },
                navigationIcon = {
                    IconButtonGhost(
                        icon = SparkIcons.ArrowLeft,
                        onClick = onBack,
                        contentDescription = stringResource(R.string.detail_back),
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
                    )
                },
                actions = {
                    contentState?.let { state ->
                        FavoriteToggleButton(
                            checked = state.album.isFavorite,
                            albumTitle = state.album.title,
                            onCheckedChange = viewModel::setFavorite,
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)

        when (val state = uiState) {
            DetailUiState.Loading -> LoadingContent(modifier = contentModifier)
            DetailUiState.NotFound -> NotFoundContent(
                onBack = onBack,
                modifier = contentModifier,
            )
            is DetailUiState.Content -> DetailContent(
                album = state.album,
                modifier = contentModifier,
            )
        }
    }
}

@Composable
private fun DetailContent(
    album: Album,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
    ) {
        SubcomposeAsyncImage(
            model = album.url,
            contentDescription = stringResource(
                R.string.detail_image_description,
                album.title,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
            contentScale = ContentScale.Crop,
            error = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.detail_image_error),
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            },
        )

        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = album.title,
                style = SparkTheme.typography.headline1,
            )
            Spacer(Modifier.height(16.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ChipTinted(
                    text = stringResource(
                        R.string.detail_album_grouping,
                        album.albumGroupingId,
                    ),
                )
                ChipTinted(
                    text = stringResource(
                        R.string.detail_album_identifier,
                        album.id,
                    ),
                )
            }
        }
    }
}

@Composable
private fun LoadingContent(modifier: Modifier = Modifier) {
    val loadingDescription = stringResource(R.string.detail_loading_description)
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.semantics { contentDescription = loadingDescription },
        )
    }
}

@Composable
private fun NotFoundContent(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.detail_not_found_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.detail_not_found_message),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onBack) {
            Text(text = stringResource(R.string.detail_back))
        }
    }
}
