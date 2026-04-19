package com.rexb.barcodelookup.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rexb.barcodelookup.data.models.MatchType
import com.rexb.barcodelookup.data.models.SearchResult
import com.rexb.barcodelookup.ui.theme.CardBackground
import com.rexb.barcodelookup.ui.theme.CdAccent
import com.rexb.barcodelookup.ui.theme.DvdAccent
import com.rexb.barcodelookup.ui.theme.ExactMatchGreen
import com.rexb.barcodelookup.ui.theme.NoMatchRed
import com.rexb.barcodelookup.ui.theme.SimilarMatchAmber

/**
 * Displays a match confidence indicator as a colored bar with percentage.
 */
@Composable
fun MatchConfidence(
    confidence: Float,
    matchType: MatchType,
    modifier: Modifier = Modifier
) {
    val color by animateColorAsState(
        targetValue = when (matchType) {
            MatchType.EXACT -> ExactMatchGreen
            MatchType.SIMILAR -> SimilarMatchAmber
            MatchType.NOT_FOUND -> NoMatchRed
        },
        label = "matchColor"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        LinearProgressIndicator(
            progress = { confidence },
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = color.copy(alpha = 0.2f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "${(confidence * 100).toInt()}%",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

/**
 * Card displaying a CD album match result.
 */
@Composable
fun CdResultCard(
    result: SearchResult,
    modifier: Modifier = Modifier
) {
    val album = result.cdAlbum ?: return

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            // CD icon with accent
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(CdAccent.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Album,
                    contentDescription = "CD",
                    tint = CdAccent,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                // Match type badge
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (result.isExact) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = "Exact match",
                            tint = ExactMatchGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "OWNED",
                            style = MaterialTheme.typography.labelLarge,
                            color = ExactMatchGreen,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Icon(
                            Icons.Default.HelpOutline,
                            contentDescription = "Similar match",
                            tint = SimilarMatchAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "SIMILAR",
                            style = MaterialTheme.typography.labelLarge,
                            color = SimilarMatchAmber,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Album name
                Text(
                    text = album.albumName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // Artist
                Text(
                    text = album.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )

                // Track count
                Text(
                    text = "${album.trackCount} tracks",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Confidence bar
                MatchConfidence(
                    confidence = result.confidence,
                    matchType = result.matchType
                )
            }
        }
    }
}

/**
 * Card displaying a DVD/movie match result.
 */
@Composable
fun DvdResultCard(
    result: SearchResult,
    modifier: Modifier = Modifier
) {
    val movie = result.dvdMovie ?: return

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Movie icon with accent
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(DvdAccent.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Movie,
                    contentDescription = "DVD",
                    tint = DvdAccent,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                // Match type badge
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (result.isExact) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = "Exact match",
                            tint = ExactMatchGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "OWNED",
                            style = MaterialTheme.typography.labelLarge,
                            color = ExactMatchGreen,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Icon(
                            Icons.Default.HelpOutline,
                            contentDescription = "Similar match",
                            tint = SimilarMatchAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "SIMILAR",
                            style = MaterialTheme.typography.labelLarge,
                            color = SimilarMatchAmber,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Movie title
                Text(
                    text = movie.title.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // Director and year
                Text(
                    text = buildString {
                        append(movie.director.orEmpty())
                        if (!movie.releaseYear.isNullOrBlank()) {
                            append(" (${movie.releaseYear})")
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )

                // Edition / Box set info
                val extraInfo = buildString {
                    if (!movie.edition.isNullOrBlank()) append(movie.edition)
                    if (!movie.boxSet.isNullOrBlank()) {
                        if (isNotBlank()) append(" • ")
                        append(movie.boxSet)
                    }
                    if (!movie.runningTime.isNullOrBlank()) {
                        if (isNotBlank()) append(" • ")
                        append(movie.runningTime)
                    }
                }
                if (extraInfo.isNotBlank()) {
                    Text(
                        text = extraInfo,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Confidence bar
                MatchConfidence(
                    confidence = result.confidence,
                    matchType = result.matchType
                )
            }
        }
    }
}
