package com.example.offgridnav.ui.views

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.offgridnav.R
import com.example.offgridnav.clases.PoiDao
import com.example.offgridnav.clases.PoiEntry
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

@Composable
fun PoiDetailContent(
    poi: PoiEntry,
    onToggleFavorite: suspend (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    var isFavorite by remember (poi.isFavorite) {
        mutableStateOf(poi.isFavorite)
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = poi.title,
            style = MaterialTheme.typography.headlineSmall
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AssistChip(
                onClick = {},
                label = { Text(poi.category) }
            )
            if (poi.subcategory.isNotBlank()) {
                AssistChip(
                    onClick = {},
                    label = { Text(poi.subcategory) }
                )
            }
            Text(
                text = "★ ${poi.rating ?: "-"} (${poi.reviewCount ?: 0})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )

            IconButton(
                onClick = {
                    val nextState = !isFavorite
                    isFavorite = nextState
                    coroutineScope.launch {
                        onToggleFavorite(poi.id)
                    }
                }
            ) {
                Icon(
                    painter = painterResource(
                        id = if (isFavorite) {
                            R.drawable.favorite_filled
                        } else {
                            R.drawable.favorite_empty
                        }
                    ),
                    contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        if (poi.openingTime == "00:00" && poi.closingTime == "23:59") {
            Text(
                text = "Open all the time",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else if (!poi.openingTime.isNullOrBlank() || !poi.closingTime.isNullOrBlank()) {
            Text(
                text = "Hours: ${poi.openingTime ?: "?"} – ${poi.closingTime ?: "?"}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Text(
                text = "Temporary CLOSED",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        val entranceFee = poi.entranceFee
        if (entranceFee == 0.0) {
            Text(
                text = "Visit is free of charge",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Text(
                text = "Price for visit $entranceFee",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Text(
            text = poi.description,
            style = MaterialTheme.typography.bodyMedium
        )


        Spacer(modifier = Modifier.height(12.dp))
    }
}