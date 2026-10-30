package com.example.leaflen.feature.scan

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.leaflen.core.common.ErrorType
import com.example.leaflen.domain.repository.SpeciesMatch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanScreen(
    onPlantClick: (String) -> Unit = {},
    viewModel: ScanViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let(viewModel::identify) }

    fun pickImage() = picker.launch(
        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
    )

    Scaffold(
        topBar = { TopAppBar(title = { Text("Nhận dạng cây") }) }
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            when (val state = uiState) {

                ScanUiState.Idle -> Column(
                    Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Chọn một ảnh lá hoặc hoa để nhận dạng",
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { pickImage() }) {
                        Icon(Icons.Default.PhotoLibrary, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Chọn ảnh")
                    }
                }

                ScanUiState.Loading -> Column(
                    Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(16.dp))
                    Text("Đang nhận dạng…")
                }

                is ScanUiState.Success -> Column {
                    AsyncImage(
                        model = state.imagePath,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                    )
                    Spacer(Modifier.height(16.dp))

                    if (state.matches.isEmpty()) {
                        Text("Không nhận ra loài nào. Thử ảnh rõ hơn.")
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.matches, key = { it.plant.scientificName }) { match ->
                                MatchCard(match) { onPlantClick(match.plant.scientificName) }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    OutlinedButton(
                        onClick = { viewModel.reset() },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Chọn ảnh khác") }
                }

                is ScanUiState.Error -> Column(
                    Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(state.type.toMessage(), textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { pickImage() }) { Text("Thử lại") }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MatchCard(match: SpeciesMatch, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(match.plant.displayName, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${(match.score * 100).toInt()}%",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(match.plant.scientificName, style = MaterialTheme.typography.titleMedium)
            match.plant.commonNames.firstOrNull()?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { match.score },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun ErrorType.toMessage(): String = when (this) {
    ErrorType.NO_NETWORK -> "Không có kết nối mạng.\nKiểm tra Wi-Fi rồi thử lại."
    ErrorType.QUOTA_EXCEEDED -> "Đã hết lượt nhận dạng hôm nay.\nThử lại vào ngày mai."
    ErrorType.UNAUTHORIZED -> "Khoá API không hợp lệ."
    ErrorType.SERVER -> "Máy chủ Pl@ntNet đang bận.\nThử lại sau ít phút."
    ErrorType.UNKNOWN -> "Có lỗi xảy ra. Thử lại."
}