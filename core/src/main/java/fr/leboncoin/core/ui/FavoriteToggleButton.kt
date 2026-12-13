package fr.leboncoin.core.ui

import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.adevinta.spark.ExperimentalSparkApi
import com.adevinta.spark.components.iconbuttons.toggle.IconToggleButtonGhost
import com.adevinta.spark.components.iconbuttons.toggle.IconToggleButtonIcons
import com.adevinta.spark.icons.FavoriteFill
import com.adevinta.spark.icons.FavoriteOutline
import com.adevinta.spark.icons.SparkIcons
import fr.leboncoin.core.R

@OptIn(ExperimentalSparkApi::class)
@Composable
fun FavoriteToggleButton(
    checked: Boolean,
    albumTitle: String,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    IconToggleButtonGhost(
        checked = checked,
        onCheckedChange = onCheckedChange,
        icons = IconToggleButtonIcons(
            checked = SparkIcons.FavoriteFill,
            unchecked = SparkIcons.FavoriteOutline,
        ),
        contentDescription = stringResource(
            if (checked) {
                R.string.favorite_remove_description
            } else {
                R.string.favorite_add_description
            },
            albumTitle,
        ),
        // Guarantee an accessible touch target regardless of the icon's visual size.
        modifier = modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
    )
}
