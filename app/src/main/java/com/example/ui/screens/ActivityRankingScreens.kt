package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.LezonBg
import com.example.ui.viewmodel.LezonUiState

@Composable
fun ActivityScreen(onOpenRanking: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(LezonBg)) {
        Text(text = "Atividade", color = Color.White)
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
