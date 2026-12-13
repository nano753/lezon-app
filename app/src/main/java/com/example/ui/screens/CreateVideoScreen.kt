package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.LezonNoticeBanner
import com.example.ui.components.LezonPageHeader
import com.example.ui.components.LezonVideoSurface
import com.example.ui.theme.LezonBg
import com.example.ui.theme.LezonDarkText
import com.example.ui.theme.LezonLime
import com.example.ui.theme.LezonLine
import com.example.ui.theme.LezonMuted
import com.example.ui.theme.LezonPanel
import com.example.ui.theme.LezonPanel2
import com.example.ui.viewmodel.CreateVideoDraft
import com.example.ui.viewmodel.LezonViewModel

@Composable
fun CreateVideoScreen(
    draft: CreateVideoDraft,
    isR2SignerConfigured: Boolean,
    isRouteActive: Boolean,
    viewModel: LezonViewModel,
    onPublished: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.onVideoPickedFromGallery(uri)
        }
    }

    val stickerOptions = listOf(
        "" to "Sem adesivo",
        "📍 Portel/PA" to "📍 Portel/PA",
        "🌊 Rio Pacajá" to "🌊 Rio Pacajá",
        "⚽ Futebol" to "⚽ Futebol",
        "🛍️ Comércio local" to "🛍️ Comércio local",
        "🎉 Festa" to "🎉 Festa"
    )

    val audioOptions = listOf(
        "Áudio original do vídeo",
        "Maré Livre — instrumental livre de direitos",
        "Rio Calmo — instrumental livre de direitos",
        "Festa na Orla — instrumental livre de direitos"
    )

    val visibilityOptions = listOf(
        "public" to "Todo mundo",
        "followers" to "Somente seguidores",
        "private" to "Somente eu"
    )

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = LezonLime,
        unfocusedBorderColor = LezonLine,
        focusedContainerColor = LezonPanel,
        unfocusedContainerColor = LezonPanel,
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedLabelColor = LezonLime,
        unfocusedLabelColor = LezonMuted,
        cursorColor = LezonLime
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LezonBg)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        LezonPageHeader(
            eyebrow = "CRIAR",
            title = "Publique seu vídeo"
        )

        Box(
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .aspectRatio(9f / 13f)
                .align(Alignment.CenterHorizontally)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF3B1470), Color(0xFF11111B))
                    )
                )
                .border(1.dp, LezonLine, RoundedCornerShape(24.dp))
        ) {
            if (draft.previewUri.isNotBlank()) {
                LezonVideoSurface(
                    videoUri = draft.previewUri,
                    isActive = isRouteActive,
                    saturate = draft.filterSaturate,
                    brightness = draft.filterBrightness,
                    contrast = draft.filterContrast,
                    startMuted = true,
                    onTapPlayToggle = {},
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(LezonLime),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = LezonDarkText,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Escolha um vídeo do aparelho",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Vertical funciona melhor. Máximo de 3 minutos.",
                        color = LezonMuted,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (draft.overlayText.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 48.dp, start = 16.dp, end = 16.dp)
                        .rotate(-2f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.58f))
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = draft.overlayText,
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (draft.sticker.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 104.dp, start = 14.dp)
                        .rotate(-4f)
                        .clip(RoundedCornerShape(999.dp))
                        .background(LezonLime)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = draft.sticker,
                        color = LezonDarkText,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp
                    )
                }
            }

            if (draft.isProcessingPick || draft.isPublishing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = LezonLime)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    videoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                    )
                },
                enabled = !draft.isPublishing,
                colors = ButtonDefaults.buttonColors(
                    containerColor = LezonLime,
                    contentColor = LezonDarkText
                ),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 13.dp, horizontal = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("pick_video_button")
            ) {
                Text("Escolher vídeo", fontWeight = FontWeight.Black)
            }
            OutlinedButton(
                onClick = { viewModel.useSampleVideo() },
                enabled = !draft.isPublishing,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = LezonPanel2,
                    contentColor = Color.White
                ),
                border = BorderStroke(1.dp, LezonLine),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 13.dp, horizontal = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("use_sample_video_button")
            ) {
                Text("Usar vídeo de exemplo", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
        }

        Text(
            text = draft.fileHint,
            color = LezonMuted,
            style = MaterialTheme.typography.bodySmall
        )

        if (draft.localFilePath.isNotBlank() && !isR2SignerConfigured) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = LezonPanel,
                border = BorderStroke(1.dp, LezonLine),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Cloudflare R2 (URL assinada)",
                        color = LezonLime,
                        fontWeight = FontWeight.Black,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Os arquivos vão direto para o Cloudflare R2. Cole a URL assinada (PUT) gerada pelo seu servidor ou configure R2_SIGN_ENDPOINT nos Segredos.",
                        color = LezonMuted,
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = draft.r2SignedPutUrl,
                        onValueChange = viewModel::updateDraftR2SignedPutUrl,
                        label = { Text("URL assinada do R2 (PUT)") },
                        placeholder = { Text("https://...r2.cloudflarestorage.com/...", color = LezonMuted) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("r2_signed_url_input")
                    )
                    OutlinedTextField(
                        value = draft.r2PublicUrl,
                        onValueChange = viewModel::updateDraftR2PublicUrl,
                        label = { Text("URL pública do vídeo (opcional)") },
                        placeholder = { Text("https://pub-xxx.r2.dev/video.mp4", color = LezonMuted) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("r2_public_url_input")
                    )
                }
            }
        }

        OutlinedTextField(
            value = draft.caption,
            onValueChange = viewModel::updateDraftCaption,
            label = { Text("Legenda") },
            placeholder = { Text("Conta pra Portel o que está acontecendo...", color = LezonMuted) },
            minLines = 3,
            maxLines = 4,
            colors = fieldColors,
            shape = RoundedCornerShape(13.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("create_caption_input")
        )

        OutlinedTextField(
            value = draft.hashtags,
            onValueChange = viewModel::updateDraftHashtags,
            label = { Text("Hashtags") },
            placeholder = { Text("#Portel #Pará #Marajó", color = LezonMuted) },
            singleLine = true,
            colors = fieldColors,
            shape = RoundedCornerShape(13.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("create_hashtags_input")
        )

        OutlinedTextField(
            value = draft.overlayText,
            onValueChange = viewModel::updateDraftOverlayText,
            label = { Text("Texto sobre o vídeo") },
            placeholder = { Text("Ex.: Pôr do sol no Pacajá", color = LezonMuted) },
            singleLine = true,
            colors = fieldColors,
            shape = RoundedCornerShape(13.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("create_overlay_input")
        )

        LezonDropdownField(
            label = "Adesivo",
            selectedLabel = stickerOptions.firstOrNull { it.first == draft.sticker }?.second ?: "Sem adesivo",
            options = stickerOptions,
            onSelect = { viewModel.updateDraftSticker(it) }
        )

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = LezonBg,
            border = BorderStroke(1.dp, LezonLine),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(15.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Filtros simples",
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    style = MaterialTheme.typography.titleSmall
                )
                FilterSliderRow(
                    label = "Cor",
                    value = draft.filterSaturate,
                    range = 0f..200f,
                    onValueChange = { viewModel.updateDraftFilters(saturate = it) }
                )
                FilterSliderRow(
                    label = "Brilho",
                    value = draft.filterBrightness,
                    range = 50f..150f,
                    onValueChange = { viewModel.updateDraftFilters(brightness = it) }
                )
                FilterSliderRow(
                    label = "Contraste",
                    value = draft.filterContrast,
                    range = 50f..150f,
                    onValueChange = { viewModel.updateDraftFilters(contrast = it) }
                )
                TextButton(
                    onClick = viewModel::resetDraftFilters,
                    modifier = Modifier.align(Alignment.Start)
                ) {
                    Text(
                        text = "Voltar ao normal",
                        color = LezonLime,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        LezonDropdownField(
            label = "Áudio",
            selectedLabel = draft.audio,
            options = audioOptions.map { it to it },
            onSelect = { viewModel.updateDraftAudio(it) }
        )

        LezonNoticeBanner(
            text = "🎵 A LEZON não usa músicas famosas sem licença. Use o áudio original ou músicas livres de direitos para não ter o vídeo removido."
        )

        LezonDropdownField(
            label = "Quem pode ver",
            selectedLabel = visibilityOptions.firstOrNull { it.first == draft.visibility }?.second ?: "Todo mundo",
            options = visibilityOptions,
            onSelect = { viewModel.updateDraftVisibility(it) }
        )

        Button(
            onClick = { viewModel.publishDraft(onPublished) },
            enabled = !draft.isPublishing && !draft.isProcessingPick,
            colors = ButtonDefaults.buttonColors(
                containerColor = LezonLime,
                contentColor = LezonDarkText
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("publish_video_button")
        ) {
            if (draft.isPublishing) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        color = LezonDarkText,
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.5.dp
                    )
                    Text("Publicando na LEZON...", fontWeight = FontWeight.Black)
                }
            } else {
                Text("Publicar na LEZON", fontWeight = FontWeight.Black, fontSize = 16.sp)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun FilterSliderRow(
    label: String,
    value: Int,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Int) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = Color.White, style = MaterialTheme.typography.titleSmall)
            Text("$value%", color = LezonMuted, style = MaterialTheme.typography.bodySmall)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.toInt()) },
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = LezonLime,
                activeTrackColor = LezonLime,
                inactiveTrackColor = LezonPanel2
            )
        )
    }
}

@Composable
fun LezonDropdownField(
    label: String,
    selectedLabel: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.titleSmall
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(13.dp),
                color = LezonPanel,
                border = BorderStroke(1.dp, LezonLine),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedLabel,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.ArrowDropDown,
                        contentDescription = null,
                        tint = LezonMuted
                    )
                }
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(LezonPanel2)
            ) {
                options.forEach { (value, display) ->
                    DropdownMenuItem(
                        text = { Text(display, color = Color.White) },
                        onClick = {
                            onSelect(value)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}
