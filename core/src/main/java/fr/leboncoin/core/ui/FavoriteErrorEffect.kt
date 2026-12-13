package fr.leboncoin.core.ui

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import fr.leboncoin.core.R

@Composable
fun FavoriteErrorEffect(
    hasError: Boolean,
    snackbarHostState: SnackbarHostState,
    onErrorConsumed: () -> Unit,
) {
    val message = stringResource(R.string.favorite_error_message)
    var snackbarEvent by remember { mutableIntStateOf(0) }

    LaunchedEffect(hasError) {
        if (hasError) {
            snackbarEvent++
            onErrorConsumed()
        }
    }

    LaunchedEffect(snackbarEvent) {
        if (snackbarEvent > 0) {
            snackbarHostState.showSnackbar(message)
        }
    }
}
