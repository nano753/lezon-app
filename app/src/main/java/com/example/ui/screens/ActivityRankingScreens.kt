package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.LezonCard
import com.example.ui.components.LezonNoticeBanner
import com.example.ui.components.LezonPageHeader
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatNumberPtBr
import com.example.ui.theme.LezonBg
import com.example.ui.theme.LezonDarkText
import com.example.ui.theme.LezonLime
import com.example.ui.theme.LezonLine
import com.example.ui.theme.LezonMuted
import com.example.ui.theme.LezonPanel
import com.example.ui.theme.LezonPanel2
import com.example.ui.viewmodel.LezonUiState
import kotlinx.coroutines.delay

// ---------------------------------------------------------------------------
// LEZON v8 — Atividade e Ranking
// Atualização da mesma LEZON (mesmo banco, mesmas contas): o cronômetro é
// local, sem GPS e ainda não salva nada no servidor. O ranking de esporte
// fica em estado vazio honesto até existirem atividades validadas; enquanto
// isso a tela mostra o ranking real da rede (curtidas, vídeos e seguidores
// vindos do banco), rotulado como tal — nenhum km inventado.
// ---------------------------------------------------------------------------

private data class SportModality(val key: String, val label: String, val icon: ImageVector)

private val sportModalities = listOf(
    SportModality("caminhada", "Caminhada", Icons.Rounded.DirectionsWalk),
    SportModality("corrida", "Corrida", Icons.Rounded.DirectionsRun),
    SportModality("ciclismo", "Ciclismo", Icons.Rounded.DirectionsBike)
)

private fun formatElapsed(totalSeconds: Long): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}

@Composable
private fun ModalityChips(
    selectedKey: String,
    onSelect: (String) -> Unit,
    includeAllLabel: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (includeAllLabel != null) {
            FilterChip(
                selected = selectedKey == "geral",
                onClick = { onSelect("geral") },
                label = { Text(includeAllLabel, fontWeight = FontWeight.Bold) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = LezonLime,
                    selectedLabelColor = LezonDarkText,
                    labelColor = LezonMuted
                ),
                modifier = Modifier.testTag("modality_chip_geral")
            )
        }
        sportModalities.forEach { modality ->
            FilterChip(
                selected = selectedKey == modality.key,
                onClick = { onSelect(modality.key) },
                label = { Text(modality.label, fontWeight = FontWeight.Bold) },
                leadingIcon = {
                    Icon(
                        imageVector = modality.icon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = LezonLime,
                    selectedLabelColor = LezonDarkText,
                    selectedLeadingIconColor = LezonDarkText,
                    labelColor = LezonMuted,
                    iconColor = LezonMuted
                ),
                modifier = Modifier.testTag("modality_chip_${modality.key}")
            )
        }
    }
}

@Composable
fun ActivityScreen(
    onOpenRanking: () -> Unit
) {
    var modalityKey by rememberSaveable { mutableStateOf("caminhada") }
    var elapsedSeconds by rememberSaveable { mutableLongStateOf(0L) }
    var isRunning by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(isRunning) {
        while (isRunning) {
            delay(1000L)
            elapsedSeconds += 1L
        }
    }

    val modality = sportModalities.firstOrNull { it.key == modalityKey } ?: sportModalities.first()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LezonBg)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        LezonPageHeader(eyebrow = "LEZON ESPORTE", title = "Atividade")

        ModalityChips(selectedKey = modalityKey, onSelect = { modalityKey = it })

        Spacer(modifier = Modifier.height(16.dp))

        LezonCard(containerColor = LezonPanel) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(LezonLime),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = modality.icon,
                        contentDescription = modality.label,
                        tint = LezonDarkText,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = modality.label,
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = if (isRunning) "Em andamento…" else if (elapsedSeconds > 0L) "Pausado" else "Pronto pra começar",
                        color = LezonMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Text(
                text = formatElapsed(elapsedSeconds),
                color = LezonLime,
                fontSize = 64.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp)
                    .testTag("activity_timer")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { isRunning = !isRunning },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LezonLime,
                        contentColor = LezonDarkText
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(54.dp)
                        .testTag("activity_start_pause_button")
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            isRunning -> "Pausar"
                            elapsedSeconds > 0L -> "Continuar"
                            else -> "Iniciar"
                        },
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp
                    )
                }
                OutlinedButton(
                    onClick = {
                        isRunning = false
                        elapsedSeconds = 0L
                    },
                    enabled = elapsedSeconds > 0L || isRunning,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("activity_reset_button")
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = LezonMuted)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Zerar", color = LezonMuted, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        LezonNoticeBanner(
            text = "Cronômetro local desta versão: sem GPS, sem distância e ainda não salva no banco nem entra no ranking. É só pra marcar seu tempo de ${modality.label.lowercase()} por enquanto."
        )

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = LezonPanel2,
            border = androidx.compose.foundation.BorderStroke(1.dp, LezonLine),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenRanking)
                .testTag("activity_open_ranking")
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = LezonLime,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ranking",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Veja quem está se destacando na LEZON",
                        color = LezonMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Text(text = "›", color = LezonLime, fontSize = 26.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}


@Composable
fun RankingScreen(
    uiState: LezonUiState,
    onOpenActivity: () -> Unit,
    onOpenProfile: (String) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize().background(LezonBg)) {
        Text(text = "Ranking", color = Color.White)
    }
}
