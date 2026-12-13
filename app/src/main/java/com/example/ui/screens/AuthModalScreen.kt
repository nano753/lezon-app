package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.ui.components.LezonLogoMark
import com.example.ui.components.LezonNoticeBanner
import com.example.ui.theme.LezonBg
import com.example.ui.theme.LezonDarkText
import com.example.ui.theme.LezonLime
import com.example.ui.theme.LezonLine
import com.example.ui.theme.LezonMuted
import com.example.ui.theme.LezonPanel
import com.example.ui.theme.LezonPanel2
import com.example.ui.theme.LezonPurple

@Composable
fun AuthModalScreen(
    isSupabaseConfigured: Boolean,
    isAuthLoading: Boolean,
    onLogin: (email: String, password: String) -> Unit,
    onRegister: (name: String, username: String, city: String, email: String, password: String) -> Unit,
    onRecoverPassword: (email: String, onDone: () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var isRegisterMode by rememberSaveable { mutableStateOf(false) }
    var showRecoverDialog by rememberSaveable { mutableStateOf(false) }

    var loginEmail by rememberSaveable { mutableStateOf("") }
    var loginPassword by rememberSaveable { mutableStateOf("") }

    var regName by rememberSaveable { mutableStateOf("") }
    var regUsername by rememberSaveable { mutableStateOf("") }
    var regCity by rememberSaveable { mutableStateOf("Portel/PA") }
    var regEmail by rememberSaveable { mutableStateOf("") }
    var regPassword by rememberSaveable { mutableStateOf("") }

    var recoverEmail by rememberSaveable { mutableStateOf("") }
    var recoverSubmitted by rememberSaveable { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = LezonLime,
        unfocusedBorderColor = LezonLine,
        focusedContainerColor = LezonBg,
        unfocusedContainerColor = LezonBg,
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedLabelColor = LezonLime,
        unfocusedLabelColor = LezonMuted,
        cursorColor = LezonLime
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(LezonPurple.copy(alpha = 0.25f), LezonBg)
                )
            )
            .safeDrawingPadding()
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(26.dp),
            color = LezonPanel,
            border = BorderStroke(1.dp, LezonLine),
            shadowElevation = 24.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LezonLogoMark(modifier = Modifier.size(86.dp))
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Sua conta é sua",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Na LEZON, seu @usuário não depende do chip do celular. Trocou de número? Sua conta continua com você.",
                    color = LezonMuted,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )

                if (!isSupabaseConfigured) {
                    Spacer(modifier = Modifier.height(14.dp))
                    LezonNoticeBanner(
                        text = "Configure SUPABASE_URL e SUPABASE_ANON_KEY nos Segredos do AI Studio para conectar o aplicativo ao seu Supabase."
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(LezonBg)
                        .padding(4.dp)
                ) {
                    AuthTabButton(
                        label = "Entrar",
                        selected = !isRegisterMode,
                        onClick = { isRegisterMode = false },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("auth_tab_login")
                    )
                    AuthTabButton(
                        label = "Criar conta",
                        selected = isRegisterMode,
                        onClick = { isRegisterMode = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("auth_tab_register")
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                if (!isRegisterMode) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = loginEmail,
                            onValueChange = { loginEmail = it },
                            label = { Text("E-mail") },
                            placeholder = { Text("voce@email.com", color = LezonMuted) },
                            singleLine = true,
                            enabled = !isAuthLoading,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            colors = fieldColors,
                            shape = RoundedCornerShape(13.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_email_input")
                        )
                        OutlinedTextField(
                            value = loginPassword,
                            onValueChange = { loginPassword = it },
                            label = { Text("Senha") },
                            placeholder = { Text("Sua senha", color = LezonMuted) },
                            singleLine = true,
                            enabled = !isAuthLoading,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            colors = fieldColors,
                            shape = RoundedCornerShape(13.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_password_input")
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Button(
                            onClick = { onLogin(loginEmail, loginPassword) },
                            enabled = !isAuthLoading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LezonLime,
                                contentColor = LezonDarkText
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("login_submit_button")
                        ) {
                            if (isAuthLoading) {
                                CircularProgressIndicator(
                                    color = LezonDarkText,
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.5.dp
                                )
                            } else {
                                Text("Entrar", fontWeight = FontWeight.Black)
                            }
                        }

                        TextButton(
                            onClick = {
                                recoverEmail = loginEmail
                                recoverSubmitted = false
                                showRecoverDialog = true
                            },
                            enabled = !isAuthLoading,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .testTag("forgot_password_button")
                        ) {
                            Text(
                                text = "Esqueci minha senha",
                                color = LezonLime,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = regName,
                            onValueChange = { regName = it.take(40) },
                            label = { Text("Nome") },
                            placeholder = { Text("Seu nome", color = LezonMuted) },
                            singleLine = true,
                            enabled = !isAuthLoading,
                            colors = fieldColors,
                            shape = RoundedCornerShape(13.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_name_input")
                        )
                        OutlinedTextField(
                            value = regUsername,
                            onValueChange = { regUsername = it.take(24) },
                            label = { Text("@usuário") },
                            placeholder = { Text("seu.nome", color = LezonMuted) },
                            singleLine = true,
                            enabled = !isAuthLoading,
                            colors = fieldColors,
                            shape = RoundedCornerShape(13.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_username_input")
                        )
                        OutlinedTextField(
                            value = regCity,
                            onValueChange = { regCity = it.take(40) },
                            label = { Text("Cidade") },
                            placeholder = { Text("Portel/PA", color = LezonMuted) },
                            singleLine = true,
                            enabled = !isAuthLoading,
                            colors = fieldColors,
                            shape = RoundedCornerShape(13.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_city_input")
                        )
                        OutlinedTextField(
                            value = regEmail,
                            onValueChange = { regEmail = it },
                            label = { Text("E-mail") },
                            placeholder = { Text("voce@email.com", color = LezonMuted) },
                            singleLine = true,
                            enabled = !isAuthLoading,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            colors = fieldColors,
                            shape = RoundedCornerShape(13.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_email_input")
                        )
                        OutlinedTextField(
                            value = regPassword,
                            onValueChange = { regPassword = it },
                            label = { Text("Senha") },
                            placeholder = { Text("Mínimo de 6 caracteres", color = LezonMuted) },
                            singleLine = true,
                            enabled = !isAuthLoading,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            colors = fieldColors,
                            shape = RoundedCornerShape(13.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_password_input")
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Button(
                            onClick = {
                                onRegister(regName, regUsername, regCity, regEmail, regPassword)
                            },
                            enabled = !isAuthLoading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LezonLime,
                                contentColor = LezonDarkText
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("register_submit_button")
                        ) {
                            if (isAuthLoading) {
                                CircularProgressIndicator(
                                    color = LezonDarkText,
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.5.dp
                                )
                            } else {
                                Text("Criar minha conta", fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Autenticação segura via Supabase Auth • Vídeos no Cloudflare R2.",
                    color = LezonMuted,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    if (showRecoverDialog) {
        Dialog(onDismissRequest = { if (!isAuthLoading) showRecoverDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = LezonPanel,
                border = BorderStroke(1.dp, LezonLine),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Recuperar senha",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    if (recoverSubmitted) {
                        LezonNoticeBanner(
                            text = "Se esse e-mail estiver cadastrado, você vai receber um e-mail para criar uma nova senha. Verifique também o spam.",
                            modifier = Modifier.testTag("recover_confirmation_banner")
                        )
                        Button(
                            onClick = { showRecoverDialog = false },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LezonLime,
                                contentColor = LezonDarkText
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recover_done_button")
                        ) {
                            Text("Entendi", fontWeight = FontWeight.Black)
                        }
                    } else {
                        Text(
                            text = "Digite o e-mail cadastrado para receber o código ou link de recuperação.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = LezonMuted
                        )
                        OutlinedTextField(
                            value = recoverEmail,
                            onValueChange = { recoverEmail = it },
                            label = { Text("E-mail") },
                            placeholder = { Text("voce@email.com", color = LezonMuted) },
                            singleLine = true,
                            enabled = !isAuthLoading,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            colors = fieldColors,
                            shape = RoundedCornerShape(13.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recover_email_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showRecoverDialog = false },
                                enabled = !isAuthLoading,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = LezonPanel2,
                                    contentColor = Color.White
                                ),
                                border = BorderStroke(1.dp, LezonLine),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Cancelar", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = {
                                    onRecoverPassword(recoverEmail) {
                                        recoverSubmitted = true
                                    }
                                },
                                enabled = !isAuthLoading,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LezonLime,
                                    contentColor = LezonDarkText
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("recover_submit_button")
                            ) {
                                if (isAuthLoading) {
                                    CircularProgressIndicator(
                                        color = LezonDarkText,
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text("Enviar código", fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) LezonPanel2 else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else LezonMuted,
            fontWeight = FontWeight.Black,
            style = MaterialTheme.typography.labelLarge
        )
    }
}
