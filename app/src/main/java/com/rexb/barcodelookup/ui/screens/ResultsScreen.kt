package com.rexb.barcodelookup.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rexb.barcodelookup.data.models.MatchType
import com.rexb.barcodelookup.data.models.MediaType
import com.rexb.barcodelookup.ui.components.CdResultCard
import com.rexb.barcodelookup.ui.components.DvdResultCard
import com.rexb.barcodelookup.ui.theme.CdAccent
import com.rexb.barcodelookup.ui.theme.DarkBackground
import com.rexb.barcodelookup.ui.theme.DarkSurface
import com.rexb.barcodelookup.ui.theme.DvdAccent
import com.rexb.barcodelookup.ui.theme.NoMatchRed
import com.rexb.barcodelookup.ui.theme.ScannerGreen
import com.rexb.barcodelookup.viewmodel.ScannerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultsScreen(
    viewModel: ScannerViewModel,
    onScanAgain: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val product = uiState.product
    val results = uiState.results
    val exactMatches = results.filter { it.matchType == MatchType.EXACT }
    val similarMatches = results.filter { it.matchType == MatchType.SIMILAR }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Results") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkBackground,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground)
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Product info card (from barcode lookup)
            if (product != null) {
                item {
                    ProductInfoCard(
                        title = product.title,
                        artist = product.artist,
                        year = product.year,
                        barcode = product.barcode,
                        mediaType = product.mediaType,
                        source = product.source
                    )
                }
            }

            // Error state
            if (uiState.error != null) {
                item {
                    ErrorMessage(error = uiState.error!!)
                }
            }

            // Exact matches section
            if (exactMatches.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "✅ In Your Collection (${exactMatches.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = ScannerGreen,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(exactMatches) { result ->
                    if (result.cdAlbum != null) {
                        CdResultCard(result = result)
                    } else if (result.dvdMovie != null) {
                        DvdResultCard(result = result)
                    }
                }
            }

            // Similar matches section
            if (similarMatches.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "🔍 Similar Items (${similarMatches.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = DvdAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(similarMatches.take(10)) { result ->
                    if (result.cdAlbum != null) {
                        CdResultCard(result = result)
                    } else if (result.dvdMovie != null) {
                        DvdResultCard(result = result)
                    }
                }
            }

            // No results
            if (results.isEmpty() && uiState.error == null) {
                item {
                    NoResultsMessage()
                }
            }

            // Scan again button
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        viewModel.resetScanner()
                        onScanAgain()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = ScannerGreen),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = DarkBackground
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Scan Another",
                        color = DarkBackground,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun ProductInfoCard(
    title: String,
    artist: String?,
    year: String?,
    barcode: String,
    mediaType: MediaType,
    source: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = when (mediaType) {
                        MediaType.CD -> Icons.Default.Album
                        MediaType.DVD -> Icons.Default.Movie
                        MediaType.UNKNOWN -> Icons.Default.Album
                    },
                    contentDescription = null,
                    tint = when (mediaType) {
                        MediaType.CD -> CdAccent
                        MediaType.DVD -> DvdAccent
                        MediaType.UNKNOWN -> MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Scanned Product",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (!artist.isNullOrBlank()) {
                Text(
                    text = artist,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row {
                Text(
                    text = "Barcode: $barcode",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                )
                if (source.isNotBlank() && source != "none") {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "via $source",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                    )
                }
            }
        }
    }
}

@Composable
private fun NoResultsMessage() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Default.SearchOff,
            contentDescription = null,
            tint = NoMatchRed.copy(alpha = 0.6f),
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Not in Your Collection",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "No matching CDs or DVDs found in your database",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ErrorMessage(error: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = NoMatchRed.copy(alpha = 0.1f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Lookup Error",
                style = MaterialTheme.typography.titleMedium,
                color = NoMatchRed
            )
            Text(
                text = error,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
        }
    }
}
