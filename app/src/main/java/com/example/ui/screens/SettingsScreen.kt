package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.local.OfflineQuantityOption
import com.example.data.local.formatStorageSizePtBr
import com.example.ui.components.LezonNoticeBanner
import com.example.ui.components.LezonPageHeader
import com.example.ui.components.formatNumberPtBr
import com.example.ui.theme.LezonBg
import com.example.ui.theme.LezonDanger
import com.example.ui.theme.LezonDarkText
import com.example.ui.theme.LezonLime
import com.example.ui.theme.LezonLine
import com.example.ui.theme.LezonMuted
import com.example.ui.theme.LezonPanel
import com.example.ui.theme.LezonPanel2
import com.example.ui.theme.LezonPurple
import com.example.ui.viewmodel.LezonUiState
import com.example.util.LezonShareHelper

@Composable
fun SettingsScreen(
    uiState: LezonUiState,
    onBack: () -> Unit,
    onRefreshStorageStats: () -> Unit,
    onClearAppCache: () -> Unit,
    onSelectOfflineQuantity: (Int) -> Unit,
    onToggleAutoWifi: (Boolean) -> Unit,
    onDownloadOfflineNow: () -> Unit,
    onClearOfflineVideos: () -> Unit,
    onOpenAdmin: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    LaunchedEffect(Unit) {
        onRefreshStorageStats()
    }

    val context = LocalContext.current
    val currentUser = uiState.currentUser
    val offline = uiState.offlineStorage

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(LezonBg)
            .statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LezonPageHeader(
                eyebrow = "CONFIGURAÇÕES",
                title = "Preferências do app",
                trailing = {
                    OutlinedButton(
                        onClick = onBack,
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = LezonPanel2,
                            contentColor = Color.White
                        ),
                        border = BorderStroke(1.dp, LezonLine),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Text("Voltar", fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        // Convidar amigos
        if (currentUser != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = LezonPanel,
                    border = BorderStroke(1.dp, LezonLine),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonAdd,
                                contentDescription = null,
                                tint = LezonLime
                            )
                            Text(
                                text = "Convidar amigos",
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = "Compartilhe seu link ${LezonShareHelper.profileUrl(currentUser.username)} para amigos baixarem a LEZON e seguirem @${currentUser.username}.",
                            color = LezonMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Button(
                            onClick = {
                                LezonShareHelper.shareText(
                                    context = context,
                                    subject = "Convite LEZON @${currentUser.username}",
                                    text = LezonShareHelper.buildInviteShareText(currentUser),
                                    chooserTitle = "Convidar amigos para a LEZON"
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LezonLime,
                                contentColor = LezonDarkText
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_invite_friends_button")
                        ) {
                            Text("Convidar amigos", fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }

        // Cache do aplicativo
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = LezonPanel,
                border = BorderStroke(1.dp, LezonLine),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CleaningServices,
                                contentDescription = null,
                                tint = LezonLime
                            )
                            Text(
                                text = "Cache do aplicativo",
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = formatStorageSizePtBr(offline.cacheBytes),
                            color = LezonLime,
                            fontWeight = FontWeight.Black,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.testTag("settings_cache_size_text")
                        )
                    }
                    Text(
                        text = "Limpa arquivos temporários e miniaturas em cache no aparelho sem apagar sua conta nem seus vídeos offline.",
                        color = LezonMuted,
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedButton(
                        onClick = onClearAppCache,
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = LezonPanel2,
                            contentColor = Color.White
                        ),
                        border = BorderStroke(1.dp, LezonLine),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clear_cache_button")
                    ) {
                        Text("Limpar cache", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Vídeos offline
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = LezonPanel,
                border = BorderStroke(1.dp, LezonLine),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DownloadForOffline,
                                contentDescription = null,
                                tint = LezonLime
                            )
                            Text(
                                text = "Vídeos offline",
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = "${formatStorageSizePtBr(offline.offlineBytes)} • ${offline.offlineVideoCount} vídeo(s)",
                            color = LezonLime,
                            fontWeight = FontWeight.Black,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.testTag("settings_offline_size_text")
                        )
                    }

                    Text(
                        text = "Baixe vídeos para assistir mesmo sem internet. Os vídeos offline ficam guardados só no armazenamento do aplicativo no celular, nunca no servidor.",
                        color = LezonMuted,
                        style = MaterialTheme.typography.bodySmall
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(LezonBg)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Wifi,
                                contentDescription = null,
                                tint = LezonPurple
                            )
                            Column {
                                Text(
                                    text = "Baixar automaticamente no Wi-Fi",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "Mantém seus vídeos prontos quando estiver no Wi-Fi",
                                    color = LezonMuted,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        Switch(
                            checked = offline.autoDownloadOnWifi,
                            onCheckedChange = onToggleAutoWifi,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = LezonDarkText,
                                checkedTrackColor = LezonLime,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = LezonPanel2
                            ),
                            modifier = Modifier.testTag("offline_wifi_switch")
                        )
                    }

                    Text(
                        text = "Quantidade para baixar no Wi-Fi",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OfflineQuantityOption.entries.forEach { option ->
                            val selected = offline.offlineTargetCount == option.count
                            val approxMb = uiState.estimatedOfflineOptionMb(option.count)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) LezonLime.copy(alpha = 0.14f) else LezonBg,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) LezonLime else LezonLine
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(enabled = !offline.isDownloading) {
                                        onSelectOfflineQuantity(option.count)
                                    }
                                    .testTag("offline_option_${option.count}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${option.count} vídeos",
                                        color = if (selected) LezonLime else Color.White,
                                        fontWeight = FontWeight.Black,
                                        style = MaterialTheme.typography.labelLarge,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "~${formatNumberPtBr(approxMb)} MB",
                                        color = LezonMuted,
                                        style = MaterialTheme.typography.bodySmall,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    if (offline.isDownloading) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(LezonBg)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                color = LezonLime,
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = offline.downloadProgressText.ifBlank { "Baixando vídeos offline..." },
                                color = Color.White,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Button(
                        onClick = onDownloadOfflineNow,
                        enabled = !offline.isDownloading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LezonLime,
                            contentColor = LezonDarkText
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("download_offline_now_button")
                    ) {
                        Text(
                            text = if (offline.isDownloading) "Baixando vídeos..." else "Baixar vídeos offline agora",
                            fontWeight = FontWeight.Black
                        )
                    }

                    OutlinedButton(
                        onClick = onClearOfflineVideos,
                        enabled = !offline.isDownloading && offline.offlineVideoCount > 0,
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = LezonPanel2,
                            contentColor = Color(0xFFFFB3BA)
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (offline.offlineVideoCount > 0) LezonDanger.copy(alpha = 0.5f) else LezonLine
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clear_offline_videos_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Apagar vídeos offline", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Administração (se admin) + Sair
        if (currentUser?.role == "admin") {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, LezonLime.copy(alpha = 0.4f)),
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    LezonLime.copy(alpha = 0.14f),
                                    LezonPurple.copy(alpha = 0.18f)
                                )
                            )
                        )
                        .clickable(onClick = onOpenAdmin)
                        .testTag("settings_admin_entry")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = LezonLime
                        )
                        Column {
                            Text(
                                text = "Painel do administrador",
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Usuários, vídeos, denúncias e moderação",
                                color = LezonMuted,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }

        item {
            LezonNoticeBanner(
                text = "Seus dados de conta pertencem a você e não dependem do chip do celular. Vídeos offline nunca são enviados ao servidor."
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = LezonPanel,
                border = BorderStroke(1.dp, LezonLine),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Versão atual do aplicativo",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        color = LezonLime,
                        fontWeight = FontWeight.Black,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.testTag("settings_app_version_text")
                    )
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onLogout,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = LezonPanel2,
                    contentColor = Color.White
                ),
                border = BorderStroke(1.dp, LezonLine),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_logout_button")
            ) {
                Text("Sair da conta", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
